package com.eyadmkv.mawja.core.playback
import android.os.Bundle
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink.DefaultAudioProcessorChain
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaSession
import com.eyadmkv.mawja.core.model.ArabicText
import com.eyadmkv.mawja.core.model.BroadcastStations
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext


/**
 * The playback service (docs/ARCHITECTURE.md).
 *
 * A [MediaLibraryService] rather than a plain [androidx.media3.session.MediaSessionService] so
 * the directory can be browsed through the same session in M2; the library half is empty for now.
 * The UI never touches the player: it talks to this service through a MediaController.
 */
class PlaybackService : MediaLibraryService() {

    private lateinit var player: ExoPlayer
    private lateinit var session: MediaLibraryService.MediaLibrarySession

    private val waveformTap = WaveformTap { level -> WaveformBus.push(level) }

    /**
     * The service's own work: the car's lookups and a reconnect that has to resolve a fresh
     * rendition first. It lives as long as the service, so nothing outlives playback.
     */
    private val work = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** When playback last stopped being live, or null while it is live. */
    private var leftLiveEdgeAtMs: Long? = null
    private var reconnecting = false
    private var reconnectAttempts = 0
    private var retry: Job? = null
    private var sleep: Job? = null

    /** Held in memory only, so a restarted service never brings back an old timer. */
    private fun setSleep(endsAt: Long) {
        sleep?.cancel()
        player.volume = 1f
        session.setSessionExtras(Bundle().apply { putLong(SleepCommand.ENDS_AT, endsAt) })
        if (endsAt <= 0L) return
        sleep = work.launch(Dispatchers.Main) {
            while (true) {
                val left = endsAt - System.currentTimeMillis()
                if (left <= 0L) break
                if (left <= SleepCommand.FADE_MS) player.volume = left.toFloat() / SleepCommand.FADE_MS
                delay(200L)
            }
            player.pause()
            player.volume = 1f
            session.setSessionExtras(Bundle())
        }
    }

    /** A network coming back is worth a fresh set of attempts for a station that had failed. */
    private val network = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (player.playerError == null || !player.playWhenReady) return
            reconnectAttempts = 0
            scheduleRetry()
        }
    }

    override fun onCreate() {
        super.onCreate()

        player = ExoPlayer.Builder(this)
            .setRenderersFactory(waveformRenderersFactory())
            .setMediaSourceFactory(radioSourceFactory())
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(LiveEdgeListener())
        getSystemService(ConnectivityManager::class.java)
            .registerDefaultNetworkCallback(network, Handler(Looper.getMainLooper()))
        player.addListener(
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (events.containsAny(
                            Player.EVENT_IS_PLAYING_CHANGED,
                            Player.EVENT_PLAYBACK_STATE_CHANGED,
                            Player.EVENT_MEDIA_METADATA_CHANGED,
                        )
                    ) {
                        sendBroadcast(Intent("com.eyadmkv.mawja.widget.REFRESH").setPackage(packageName))
                    }
                }
            },
        )

        // The session sees the live wrapper, never the raw ExoPlayer, so the notification and the
        // lock screen present a live stream instead of a 00:00 timeline.
        session = MediaLibraryService.MediaLibrarySession.Builder(
            this,
            LiveRadioPlayer(player),
            LibraryCallback(),
        )
            // The notification and the lock screen draw the station's artwork from the metadata;
            // without a loader that can fetch a remote URL, they fall back to the app icon.
            .setBitmapLoader(DataSourceBitmapLoader(this))
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(NOTIFICATION_CHANNEL_ID)
                .setChannelName(R.string.playback_notification_channel_name)
                .build()
        )
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo,
    ): MediaLibraryService.MediaLibrarySession = session

    /**
     * Reconnects at the live edge: a fresh connection starts at the broadcast as it is now,
     * instead of continuing from whatever was buffered when playback stopped.
     */
    private fun scheduleRetry() {
        val wait = ReconnectBackoff.delayMs(reconnectAttempts + 1) ?: return
        reconnectAttempts++
        retry?.cancel()
        retry = work.launch(Dispatchers.Main) {
            delay(wait)
            reconnectAtLiveEdge()
        }
    }

    private fun reconnectAtLiveEdge() {
        val item = player.currentMediaItem ?: return
        val source = CarLibrary.source
        if (source != null && BroadcastStations.isBroadcast(item.mediaId)) {
            // A broadcaster's URL is signed and short-lived: by the time a stream has been down it
            // has expired, and reconnecting on it can only fail again. A fresh one is resolved
            // first, and the item keeps its id and its metadata so the notification does not change.
            work.launch {
                val rendition = runCatching { source.rendition(item.mediaId) }.getOrNull()
                withContext(Dispatchers.Main) {
                    // The listener may have moved to another station while this one was resolving.
                    if (player.currentMediaItem?.mediaId != item.mediaId) return@withContext
                    if (rendition == null) return@withContext scheduleRetry()
                    reconnect(item.buildUpon().setUri(rendition.url).build())
                }
            }
            return
        }
        reconnect(item)
    }

    private fun reconnect(item: MediaItem) {
        reconnecting = true
        leftLiveEdgeAtMs = null
        try {
            player.setMediaItem(item)
            player.prepare()
            player.play()
        } finally {
            reconnecting = false
        }
    }

    private inner class LiveEdgeListener : Player.Listener {

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (reconnecting) return
            if (!isPlaying) {
                if (leftLiveEdgeAtMs == null) leftLiveEdgeAtMs = SystemClock.elapsedRealtime()
                WaveformBus.reset()
                return
            }
            val leftAt = leftLiveEdgeAtMs
            leftLiveEdgeAtMs = null
            reconnectAttempts = 0
            if (LiveEdge.isStale(SystemClock.elapsedRealtime(), leftAt)) {
                reconnectAtLiveEdge()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // A dropped stream would otherwise resume from the buffered position, which for live
            // radio is stale audio. Reconnect a bounded number of times rather than looping.
            scheduleRetry()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reconnecting) return
            retry?.cancel()
            reconnectAttempts = 0
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady) retry?.cancel()
        }
    }

    /** A browse node as the car's media3 session needs it. */
    private fun BrowseNode.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(subtitle)
            .setIsBrowsable(browsable)
            .setIsPlayable(playable)
        artworkUrl?.let { metadata.setArtworkUri(Uri.parse(it)) }
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(metadata.build())
            .build()
    }

    /**
     * Radio streams are the awkward half of the internet: many answer http and redirect to https,
     * a few refuse a request that has no browser user agent, and the default data source follows
     * neither. This is the configuration M1 played a station with, made explicit.
     */
    private fun radioSourceFactory(): DefaultMediaSourceFactory {
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(TIMEOUT_MS)
            .setReadTimeoutMs(TIMEOUT_MS)
        return DefaultMediaSourceFactory(dataSource)
    }

    /**
     * The wave's tap lives in the audio path: every decoded buffer passes through it, so the
     * levels on screen come from the stream rather than from an animation.
     */
    @OptIn(UnstableApi::class)
    private fun waveformRenderersFactory(): DefaultRenderersFactory =
        object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessorChain(
                    DefaultAudioProcessorChain(*arrayOf<AudioProcessor>(waveformTap)),
                )
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .build()
        }

    /** Swiping the app away stops playback; there is no sleep timer yet (M4). */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(network)
        work.cancel()
        session.release()
        player.release()
        super.onDestroy()
    }

    /** No browsing yet: M2 fills this in with the Radio Browser tree. */
    /**
     * The car's half of the session: a browse tree of the stations and the favourites.
     *
     * It answers from [CarLibrary.source], which the app fills in at startup, and it answers even
     * when nothing is cached — the two categories are always there, and empty ones say so. Nothing
     * here touches the phone app's screens or its player.
     */
    private inner class LibraryCallback : MediaLibraryService.MediaLibrarySession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
            if (controller.packageName == packageName) {
                commands.add(SessionCommand(SleepCommand.ACTION, Bundle.EMPTY))
            }
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands.build())
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == SleepCommand.ACTION) setSleep(args.getLong(SleepCommand.ENDS_AT))
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onGetLibraryRoot(
            session: MediaLibraryService.MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> = answerItem {
            LibraryResult.ofItem(CarBrowseTree.root(carTitles()).toMediaItem(), params)
        }

        override fun onGetChildren(
            session: MediaLibraryService.MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = answerItems {
            val tree = tree()
            LibraryResult.ofItemList(
                CarBrowseTree.childrenOf(tree, parentId).map { it.toMediaItem() },
                params,
            )
        }

        override fun onGetItem(
            session: MediaLibraryService.MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> = answerItem {
            val node = CarBrowseTree.nodeOf(tree(), mediaId)
            if (node == null) {
                LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
            } else {
                LibraryResult.ofItem(node.toMediaItem(), null)
            }
        }

        /**
         * A browsed station comes back to the session with an id and nothing else; this is where
         * it becomes something the player can actually open, with its stream URL.
         *
         * A broadcaster's station is the exception: the URL its row holds is the broadcaster's
         * page, so the audio has to be resolved here, exactly as the app's own screen does it.
         */
        override fun onAddMediaItems(
            session: MediaSession,
            browser: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = future {
            val source = CarLibrary.source
            val stations = if (source == null) {
                emptyMap()
            } else {
                (source.stations() + source.favorites()).associateBy { it.id }
            }
            mediaItems.map { item ->
                // The app's own screen resolves a broadcast before it hands the item over, so an
                // item that already carries a URL is finished: resolving it again would only make
                // the listener wait for a second metadata and master fetch.
                if (item.localConfiguration?.uri != null) return@map item
                // A spoken request ("play … on Mawja") arrives as a query with no id.
                val query = item.requestMetadata.searchQuery
                val station = if (query == null) {
                    stations[item.mediaId]
                } else {
                    stations.values.firstOrNull { ArabicText.matches(it.name, query) }
                        ?: source?.favorites()?.firstOrNull().takeIf { query.isBlank() }
                } ?: return@map item
                if (!BroadcastStations.isBroadcast(station.id)) {
                    return@map station.toMediaItem(this@PlaybackService)
                }
                val rendition = source?.rendition(station.id)
                    ?: throw IllegalStateException("no broadcast rendition for ${station.id}")
                station.toBroadcastMediaItem(
                    this@PlaybackService,
                    station.broadcastPlayback(rendition.url, rendition.artworkUrl),
                )
            }.toMutableList()
        }

        /** The car's labels, in the language the app resolved for itself. */
        private fun carTitles(): CarTitles = CarTitles(
            root = getString(R.string.car_root_title),
            stations = getString(R.string.car_stations_title),
            favorites = getString(R.string.car_favorites_title),
        )

        private fun carLanguage(): String = resources.configuration.locales[0].language

        private fun tree(): BrowseNode = runBlocking {
            val source = CarLibrary.source
            if (source == null) {
                CarBrowseTree.build(emptyList(), emptyList(), carTitles(), carLanguage())
            } else {
                CarBrowseTree.build(source.stations(), source.favorites(), carTitles(), carLanguage())
            }
        }

        /** Run the work off the main thread and answer the car with whatever it produced. */
        private fun answerItem(
            block: () -> LibraryResult<MediaItem>,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val future = SettableFuture.create<LibraryResult<MediaItem>>()
            work.launch {
                future.set(
                    runCatching { block() }.getOrNull()
                        ?: LibraryResult.ofError(LibraryResult.RESULT_ERROR_UNKNOWN),
                )
            }
            return future
        }

        private fun answerItems(
            block: () -> LibraryResult<ImmutableList<MediaItem>>,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            work.launch {
                future.set(
                    runCatching { block() }.getOrNull()
                        ?: LibraryResult.ofError(LibraryResult.RESULT_ERROR_UNKNOWN),
                )
            }
            return future
        }

        private fun <T> future(block: suspend () -> T): ListenableFuture<T> {
            val future = SettableFuture.create<T>()
            work.launch {
                // A block that throws must fail the request: a future that is never completed
                // leaves the car waiting on an answer that is not coming.
                try {
                    future.set(block())
                } catch (throwable: Throwable) {
                    future.setException(throwable)
                }
            }
            return future
        }
    }

    private companion object {
        const val NOTIFICATION_CHANNEL_ID = "mawja_playback"

        /** Bounded so a dead station cannot turn into an endless reconnect loop. */
        const val USER_AGENT = "Mawja/0.2 (Android radio player)"
        const val TIMEOUT_MS = 15_000
    }
}
