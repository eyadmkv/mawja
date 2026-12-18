package com.eyadmkv.mawja

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.eyadmkv.mawja.core.model.LayoutMode
import com.eyadmkv.mawja.core.model.ThemeMode
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.playback.PlaybackService
import com.eyadmkv.mawja.core.playback.WaveformBus
import com.eyadmkv.mawja.core.playback.toMediaItem
import com.eyadmkv.mawja.core.ui.component.MawjaNavItem
import com.eyadmkv.mawja.core.ui.component.MawjaNavigationBar
import com.eyadmkv.mawja.core.ui.theme.MawjaTheme
import com.eyadmkv.mawja.core.ui.theme.rememberMotionReduced
import com.eyadmkv.mawja.feature.home.HomeScreen
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.feature.explore.ExploreScreen
import com.eyadmkv.mawja.feature.explore.ExploreViewModel
import com.eyadmkv.mawja.feature.favorites.FavoritesScreen
import com.eyadmkv.mawja.feature.home.HomeViewModel
import com.eyadmkv.mawja.feature.player.MawjaPlayerBar
import com.eyadmkv.mawja.feature.podcasts.PodcastsScreen
import com.eyadmkv.mawja.feature.podcasts.PodcastsViewModel
import com.eyadmkv.mawja.feature.podcasts.ShowScreen
import com.eyadmkv.mawja.feature.podcasts.DownloadsScreen
import com.eyadmkv.mawja.feature.podcasts.DownloadsViewModel
import com.eyadmkv.mawja.feature.podcasts.EpisodePlayerScreen
import com.eyadmkv.mawja.feature.podcasts.EpisodePosition
import com.eyadmkv.mawja.feature.podcasts.ShowViewModel
import com.eyadmkv.mawja.feature.podcasts.TranscriptUi
import com.eyadmkv.mawja.feature.settings.SettingsScreen
import com.eyadmkv.mawja.feature.player.NowPlayingScreen
import com.eyadmkv.mawja.feature.player.PlayerBarState
import com.eyadmkv.mawja.feature.player.SleepTimerSheet
import com.eyadmkv.mawja.feature.search.SearchScreen
import com.eyadmkv.mawja.feature.search.SearchViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** The station id from a link, cold or warm; the app clears it once it has acted on it. */
    private val incomingLink = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingLink.value = DeepLink.stationId(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingLink.value = DeepLink.stationId(intent)
        enableEdgeToEdge()
        val graph = (application as MawjaApplication).graph
        setContent {
            // The phone's setting decides unless the user chose otherwise in Settings.
            val themeModeFlow = remember { graph.themeStore.themeMode }
            val themeMode by themeModeFlow.collectAsState(initial = ThemeMode.System)
            val dark = when (themeMode) {
                ThemeMode.System -> androidx.compose.foundation.isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark, ThemeMode.Amoled -> true
            }
            MawjaTheme(darkTheme = dark, amoled = themeMode == ThemeMode.Amoled) {
                // Arabic only: the layout direction is the app's, not the device's.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MawjaApp(graph, incomingLink, themeMode)
                }
            }
        }
    }
}

private enum class Screen {
    Home, Explore, Favorites, Podcasts, PodcastShow, EpisodePlayer, Downloads, Search, Settings,
    CustomStations, NowPlaying,
}

/**
 * The tab roots, in the order the bar shows them. The bar appears on these screens and only these:
 * search, settings and now playing are pushed over a tab rather than living inside the bar.
 */
private val TAB_SCREENS = listOf(Screen.Home, Screen.Explore, Screen.Favorites, Screen.Podcasts)

/**
 * The screens the bar is drawn on. A show page is pushed over the podcasts tab but keeps the bar,
 * because the show is still inside the podcasts tab rather than a place of its own.
 */
private val BAR_SCREENS = TAB_SCREENS + Screen.PodcastShow + Screen.EpisodePlayer + Screen.Downloads

/** M3's short navigation bar is 64dp tall, before the system navigation inset it adds itself. */
private val NAV_BAR_HEIGHT = 64.dp

/**
 * The app's transitions (M3): the artwork is one shared element across the playing card, the
 * persistent bar and Now Playing, so the same picture travels instead of two pictures fading.
 * Exactly one of the card and the bar holds the key at a time, decided by the scroll position, so
 * there is never a second candidate for the same element.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MawjaApp(
    graph: AppGraph,
    incomingLink: MutableState<String?>,
    themeMode: ThemeMode,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = graph.stationRepository
    // The market is chosen, never derived from the phone's locale. Egypt on first run.
    val countryCode = remember { graph.countryStore.countryCode }
    // Rows or tiles: a preference, remembered, and shared by Home and Search.
    val layoutMode = remember { graph.layoutStore.layoutMode }
    val layout by layoutMode.collectAsState(initial = LayoutMode.List)
    // Downloads stay on wifi unless this says otherwise, and it is off by default.
    val downloadsOverMobileData by graph.downloadsStore.overMobileData.collectAsState(initial = false)
    val toggleLayout: () -> Unit = {
        scope.launch {
            graph.layoutStore.setLayoutMode(
                if (layout == LayoutMode.Grid) LayoutMode.List else LayoutMode.Grid,
            )
        }
    }
    val selectCountry: (String) -> Unit = { code ->
        scope.launch { graph.countryStore.setCountry(code) }
    }

    var screen by remember { mutableStateOf(Screen.Home) }
    // The tab under whatever is pushed on top of it, so back returns where the user came from.
    var tab by remember { mutableStateOf(Screen.Home) }
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var favoriteStations by remember { mutableStateOf<List<Station>>(emptyList()) }
    // How many stations were typed in by hand, for the settings row's count.
    var customStationCount by remember { mutableIntStateOf(0) }
    // The backup rows in settings: one message under the screen, and the two file pickers.
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val exportBackup = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = graph.backupService.export()
            val written = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(text.toByteArray())
                } ?: error("no stream")
            }.isSuccess
            backupMessage = context.getString(
                if (written) {
                    com.eyadmkv.mawja.feature.settings.R.string.settings_backup_done
                } else {
                    com.eyadmkv.mawja.feature.settings.R.string.settings_backup_failed
                },
            )
        }
    }
    val importBackup = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()
            if (text == null) {
                backupMessage = context.getString(com.eyadmkv.mawja.feature.settings.R.string.settings_backup_read_failed)
                return@launch
            }
            backupMessage = when (val outcome = graph.backupService.restore(text)) {
                is com.eyadmkv.mawja.core.data.RestoreOutcome.Refused ->
                    context.getString(com.eyadmkv.mawja.feature.settings.R.string.settings_backup_refused)
                is com.eyadmkv.mawja.core.data.RestoreOutcome.Restored ->
                    context.getString(
                        com.eyadmkv.mawja.feature.settings.R.string.settings_backup_restored,
                        outcome.report.favorites,
                        outcome.report.subscriptions,
                    )
            }
            favorites = repository.favoriteIds()
            favoriteStations = repository.favorites()
            customStationCount = graph.stationRepository.customStations().size
        }
    }
    var nowPlaying by remember { mutableStateOf<Station?>(null) }
    var playerState by remember { mutableStateOf(PlayerBarState()) }
    var heroCollapse by remember { mutableFloatStateOf(0f) }
    // The sleep timer: the minute the dial is showing, when it ends, and what is left of it.
    var sleepMinutes by remember { mutableIntStateOf(30) }
    var sleepEndsAt by remember { mutableStateOf<Long?>(null) }
    var sleepRemainingMs by remember { mutableLongStateOf(0L) }
    var showSleepSheet by remember { mutableStateOf(false) }
    // Movement becomes an instant change when the phone has animations off.
    val motionReduced = rememberMotionReduced()

    val levels by WaveformBus.levels.collectAsState()
    val controller = rememberPlaybackController()

    val showBar = screen in BAR_SCREENS
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Room for the bar where it shows, so the last row of a list is never trapped under it.
    // Room for the tab bar, and for the floating player bar when one is showing.
    val bottomBarHeight = (if (showBar) NAV_BAR_HEIGHT + navigationInset else 0.dp) +
        (if (playerState.station != null) PLAYER_BAR_HEIGHT else 0.dp)
    val navItems = listOf(
        MawjaNavItem(stringResource(R.string.tab_home), com.eyadmkv.mawja.core.ui.R.drawable.ic_home),
        MawjaNavItem(
            stringResource(R.string.tab_explore),
            com.eyadmkv.mawja.core.ui.R.drawable.ic_search_radio,
        ),
        MawjaNavItem(stringResource(R.string.tab_favorites), com.eyadmkv.mawja.core.ui.R.drawable.ic_favorite),
        MawjaNavItem(stringResource(R.string.tab_podcasts), com.eyadmkv.mawja.core.ui.R.drawable.ic_mic),
    )
    val selectTab: (Screen) -> Unit = { next ->
        tab = next
        screen = next
    }

    // A pushed screen goes back to its tab. A tab root has no handler, so the system leaves the app.
    BackHandler(enabled = screen != tab) { screen = tab }

    // The show whose page is open, if any. It is pushed over the podcasts tab.
    var openShow by remember { mutableStateOf<PodcastShow?>(null) }
    // The episode being played, its show and that show's episodes, so the player can say which
    // episode of how many and walk to the next one. A station has none of this.
    var playingEpisode by remember { mutableStateOf<PodcastEpisode?>(null) }
    var playingShow by remember { mutableStateOf<PodcastShow?>(null) }
    var playingEpisodes by remember { mutableStateOf<List<PodcastEpisode>>(emptyList()) }
    var episodePositionMs by remember { mutableLongStateOf(0L) }
    var episodeDurationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var transcriptUi by remember { mutableStateOf<TranscriptUi>(TranscriptUi.Loading) }
    val currentCountry by countryCode.collectAsState(initial = Countries.default.code)

    LaunchedEffect(Unit) {
        favorites = repository.favoriteIds()
        favoriteStations = repository.favorites()
        customStationCount = graph.stationRepository.customStations().size
    }

    // A live stream has no position, so the radio side never needed this; an episode does, and the
    // controller only reports it when asked.
    LaunchedEffect(screen, controller, playingEpisode) {
        if (screen == Screen.EpisodePlayer && playingEpisode != null) {
            while (true) {
                controller?.let { media ->
                    episodePositionMs = media.currentPosition.coerceAtLeast(0L)
                    episodeDurationMs = media.duration.coerceAtLeast(0L)
                }
                kotlinx.coroutines.delay(POSITION_POLL_MS)
            }
        }
    }

    // The publisher's own transcript, chosen by format: one with timings first, because a transcript
    // without them cannot follow the audio.
    LaunchedEffect(playingEpisode) {
        val episode = playingEpisode ?: return@LaunchedEffect
        transcriptUi = TranscriptUi.Loading
        val ref = episode.transcripts.minByOrNull { transcriptRank(it.mimeType, it.url) }
        if (ref == null) {
            transcriptUi = TranscriptUi.Absent
            return@LaunchedEffect
        }
        transcriptUi = when (val result = graph.podcastRepository.transcript(ref)) {
            is com.eyadmkv.mawja.core.podcast.TranscriptResult.Ok -> TranscriptUi.Ready(result.transcript)
            is com.eyadmkv.mawja.core.podcast.TranscriptResult.Empty -> TranscriptUi.Absent
            is com.eyadmkv.mawja.core.podcast.TranscriptResult.Unsupported -> TranscriptUi.Unreadable
        }
    }

    // The last ten seconds fade rather than cut, then the player pauses itself.
    LaunchedEffect(sleepEndsAt, controller) {
        val endsAt = sleepEndsAt
        if (endsAt == null) {
            sleepRemainingMs = 0L
            controller?.volume = 1f
            return@LaunchedEffect
        }
        while (true) {
            val left = endsAt - System.currentTimeMillis()
            sleepRemainingMs = left.coerceAtLeast(0L)
            if (left <= 0L) {
                controller?.pause()
                controller?.volume = 1f
                sleepEndsAt = null
                break
            }
            if (left <= SLEEP_FADE_MS) {
                controller?.volume = left.toFloat() / SLEEP_FADE_MS
            }
            kotlinx.coroutines.delay(200)
        }
    }

    DisposableEffect(controller) {
        val active = controller ?: return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playerState = playerState.copy(playing = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                playerState = playerState.copy(buffering = playbackState == Player.STATE_BUFFERING)
            }

            // A stream that fails must stop looking like it is playing: the bar and the play
            // control are the only place the user can see what the player actually thinks.
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playerState = playerState.copy(playing = false, buffering = false)
            }
        }
        active.addListener(listener)
        onDispose { active.removeListener(listener) }
    }

    // The update prompt: dismissible, at most once a day, and it never blocks the app. Every
    // failure inside the checker ends in no prompt rather than an error.
    var update by remember { mutableStateOf<com.eyadmkv.mawja.update.UpdateResult.Available?>(null) }
    LaunchedEffect(Unit) {
        val today = com.eyadmkv.mawja.update.UpdateChecker.today()
        val lastPrompted = graph.updatePromptStore.lastPromptedOn.first()
        val result = graph.updateChecker.check(BuildConfig.VERSION_NAME)
        if (result is com.eyadmkv.mawja.update.UpdateResult.Available &&
            com.eyadmkv.mawja.core.model.Update.shouldPrompt(
                installed = BuildConfig.VERSION_NAME,
                latest = result.version,
                lastPromptedOn = lastPrompted,
                today = today,
            )
        ) {
            update = result
        }
    }

    // Asked the first time something is playing, not at launch: the notification is only worth
    // anything once there is something to control, and a refusal changes nothing about playback.
    RequestNotificationPermission(shouldAsk = playerState.station != null)

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(repository, countryCode, selectCountry),
    )
    val homeState by homeViewModel.state.collectAsStateWithLifecycleCompat()

    val play: (Station) -> Unit = { station ->
        // Tapping the station that is already playing, or still buffering, opens it rather than
        // restarting the stream under the user's finger.
        if (station.id == nowPlaying?.id && playerState.station != null) {
            screen = Screen.NowPlaying
        } else {
        nowPlaying = station
        playerState = PlayerBarState(station = station, playing = true, buffering = true)
        controller?.let { active ->
            active.setMediaItem(station.toMediaItem(context))
            active.prepare()
            active.play()
        }
        scope.launch { repository.reportPlay(station) }
        }
    }

    // An episode plays from the phone when it has been downloaded and from the network when it has
    // not. The player is built around a URL, so the local file is handed to it as the URL rather
    // than teaching the player a second way to open media.
    suspend fun playEpisode(episode: PodcastEpisode, show: PodcastShow) {
        val local = graph.episodeDownloads.fileFor(episode.id)
        play(episode.asStation(show, localPath = local?.absolutePath))
    }

    // A link opens the station it names, from the cache when it can and from the directory when it
    // cannot. Nothing is shown until the station is in hand, so a dead link does not open a screen.
    val linkId by incomingLink
    LaunchedEffect(linkId) {
        val id = linkId ?: return@LaunchedEffect
        incomingLink.value = null
        repository.stationById(id)?.let { station ->
            play(station)
            screen = Screen.NowPlaying
        }
    }

    val togglePlay: () -> Unit = {
        controller?.let { active ->
            if (active.isPlaying) {
                active.pause()
                // A manual pause during the sleep fade must not leave the player quiet later.
                if (sleepRemainingMs > 0L) active.volume = 1f
            } else {
                active.play()
            }
        }
    }

    val toggleFavorite: (Station, Boolean) -> Unit = { station, saved ->
        favorites = if (saved) favorites + station.id else favorites - station.id
        scope.launch {
            repository.setFavorite(station.id, saved)
            favoriteStations = repository.favorites()
        }
    }

    val share: (Station) -> Unit = { station ->
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.share_station, station.name, DeepLink.linkFor(station.id)),
            )
        }
        context.startActivity(Intent.createChooser(send, null))
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        SharedTransitionLayout {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    if (motionReduced) {
                        fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                    } else {
                        (fadeIn(tween(TRANSITION_MS)) + slideInVertically(tween(TRANSITION_MS)) { it / 24 })
                            .togetherWith(fadeOut(tween(TRANSITION_MS / 2)))
                    }
                },
                label = "screen",
            ) { target ->
                val sharedArt = Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = PLAYING_ART_KEY),
                    animatedVisibilityScope = this,
                    boundsTransform = { _, _ ->
                        if (motionReduced) snap()
                        else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    },
                )
                // The card owns the artwork until it has scrolled away; then the bar does.
                val cardArt = if (heroCollapse < 0.5f) sharedArt else Modifier
                val barArt = if (heroCollapse >= 0.5f) sharedArt else Modifier

                // A show's artwork is one picture at two sizes: 56dp in the list and 120dp on the
                // show page. The page grows out of the card the finger touched, so the eye follows
                // the show rather than cutting to a new screen.
                val showArt = Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = SHOW_ART_KEY),
                    animatedVisibilityScope = this,
                    boundsTransform = { _, _ ->
                        if (motionReduced) snap()
                        else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    },
                )

            Box(modifier = Modifier.fillMaxSize()) {
            when (target) {
                Screen.Home -> HomeScreen(
                    state = homeState,
                    favorites = favorites,
                    playing = nowPlaying,
                    isPlaying = playerState.playing,
                    buffering = playerState.buffering,
                    levels = levels,
                    onPlay = play,
                    onToggleFavorite = toggleFavorite,
                    onTogglePlay = togglePlay,
                    onOpenNowPlaying = { if (nowPlaying != null) screen = Screen.NowPlaying },
                    layout = layout,
                    onSearch = { screen = Screen.Search },
                    onToggleLayout = toggleLayout,
                    onFavorites = { selectTab(Screen.Favorites) },
                    onSettings = { screen = Screen.Settings },
                    onCountrySelected = homeViewModel::selectCountry,
                    onCollapseChange = { heroCollapse = it },
                    artworkModifier = cardArt,
                    bottomBarHeight = bottomBarHeight,
                )

                Screen.Podcasts -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    val podcastsViewModel: PodcastsViewModel = viewModel(
                        factory = PodcastsViewModel.factory(graph.podcastRepository, countryCode),
                    )
                    val podcastsState by podcastsViewModel.state.collectAsState()
                    PodcastsScreen(
                        state = podcastsState,
                        countryName = Countries.byCode(currentCountry)?.arabicName.orEmpty(),
                        onQueryChange = podcastsViewModel::onQueryChange,
                        onGenre = podcastsViewModel::selectGenre,
                        onToggleSubscription = podcastsViewModel::toggleSubscription,
                        onOpenShow = { show ->
                            openShow = show
                            screen = Screen.PodcastShow
                        },
                        onRetry = podcastsViewModel::retry,
                        onDownloads = { screen = Screen.Downloads },
                        sharedArtworkShowId = openShow?.id,
                        sharedArtwork = showArt,
                        bottomBarHeight = bottomBarHeight,
                    )
                }

                Screen.Downloads -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    val downloadsViewModel: DownloadsViewModel = viewModel(
                        factory = DownloadsViewModel.factory(graph.episodeDownloads),
                    )
                    val downloadsState by downloadsViewModel.state.collectAsState()
                    // Refresh on entry: a download may have finished while another screen was open.
                    LaunchedEffect(Unit) { downloadsViewModel.refresh() }
                    DownloadsScreen(
                        state = downloadsState,
                        onPlay = { downloaded ->
                            // Offline by design: the show and the episode are rebuilt from the index
                            // and the audio is the file on the phone, so nothing here needs a feed.
                            val show = com.eyadmkv.mawja.core.podcast.PodcastShow(
                                id = downloaded.showId,
                                title = downloaded.showTitle,
                                imageUrl = downloaded.imageUrl,
                            )
                            val episode = com.eyadmkv.mawja.core.podcast.PodcastEpisode(
                                id = downloaded.episodeId,
                                showId = downloaded.showId,
                                title = downloaded.title,
                                audioUrl = downloaded.audioUrl.ifBlank { downloaded.path },
                                imageUrl = downloaded.imageUrl,
                            )
                            playingEpisode = episode
                            playingShow = show
                            playingEpisodes = listOf(episode)
                            scope.launch { playEpisode(episode, show) }
                            screen = Screen.EpisodePlayer
                        },
                        onDelete = { downloadsViewModel.delete(it.episodeId) },
                        onRestore = { downloadsViewModel.restore(it) },
                        onBack = { screen = Screen.Podcasts },
                        bottomBarHeight = bottomBarHeight,
                    )
                }

                Screen.PodcastShow -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    val show = openShow
                    if (show == null) {
                        LaunchedEffect(Unit) { screen = Screen.Podcasts }
                    } else {
                        val showViewModel: ShowViewModel = viewModel(
                            key = "show-${show.id}",
                            factory = ShowViewModel.factory(
                                repository = graph.podcastRepository,
                                downloads = graph.episodeDownloads,
                                overMobileData = graph.downloadsStore.overMobileData,
                                metered = { com.eyadmkv.mawja.core.data.DownloadPolicy.isMetered(context) },
                                show = show,
                            ),
                        )
                        val showState by showViewModel.state.collectAsState()
                        ShowScreen(
                            state = showState,
                            playingEpisodeId = nowPlaying?.id,
                            artworkModifier = showArt,
                            onBack = { screen = Screen.Podcasts },
                            onToggleSubscription = showViewModel::toggleSubscription,
                            onPlayEpisode = { episode ->
                                // The episode plays through the app's one player and media session,
                                // as a station whose stream is the episode's audio; the episode itself
                                // is kept so the player opens on it rather than on a station.
                                playingEpisode = episode
                                playingShow = show
                                playingEpisodes = showState.episodes
                                scope.launch { playEpisode(episode, show) }
                            },
                            onDownload = { showViewModel.requestDownload(it) },
                            onCancelDownload = showViewModel::cancelDownload,
                            onRemoveDownload = showViewModel::removeDownload,
                            onDownloadAnyway = { showViewModel.requestDownload(it, anyway = true) },
                            onDismissBlocked = showViewModel::dismissBlocked,
                            onShareEpisode = { shareEpisode(context, show, it) },
                            onRetry = showViewModel::retry,
                            bottomBarHeight = bottomBarHeight,
                        )
                    }
                }

                Screen.EpisodePlayer -> {
                    val episode = playingEpisode
                    val show = playingShow
                    if (episode == null || show == null) {
                        LaunchedEffect(Unit) { screen = Screen.Podcasts }
                    } else {
                        val index = playingEpisodes.indexOfFirst { it.id == episode.id }
                        // The player's own download state, kept beside the screen so the control
                        // answers the tap immediately and survives a trip to another tab.
                        var episodeDownload by remember(episode.id) {
                            mutableStateOf<com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState>(
                                com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.NotDownloaded,
                            )
                        }
                        var downloadJob by remember(episode.id) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                        var downloadBlocked by remember(episode.id) { mutableStateOf(false) }
                        LaunchedEffect(episode.id) {
                            val onPhone = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                graph.episodeDownloads.downloaded()
                            }
                            if (onPhone.any { it.episodeId == episode.id }) {
                                episodeDownload = com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.Downloaded
                            }
                        }
                        val startEpisodeDownload: (Boolean) -> Unit = { anyway ->
                            downloadBlocked = false
                            downloadJob = scope.launch {
                                val allowed = anyway || com.eyadmkv.mawja.core.data.DownloadPolicy.allows(
                                    overMobileData = graph.downloadsStore.overMobileData.first(),
                                    metered = com.eyadmkv.mawja.core.data.DownloadPolicy.isMetered(context),
                                )
                                if (!allowed) {
                                    downloadBlocked = true
                                    return@launch
                                }
                                episodeDownload =
                                    com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.Downloading(0f)
                                val outcome = graph.episodeDownloads.download(episode, show) { written, total ->
                                    if (total > 0L) {
                                        episodeDownload = com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.Downloading(
                                            (written.toFloat() / total).coerceIn(0f, 1f),
                                        )
                                    }
                                }
                                episodeDownload = when (outcome) {
                                    is com.eyadmkv.mawja.core.data.DownloadOutcome.Done ->
                                        com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.Downloaded
                                    com.eyadmkv.mawja.core.data.DownloadOutcome.Cancelled ->
                                        com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.NotDownloaded
                                    is com.eyadmkv.mawja.core.data.DownloadOutcome.Failed ->
                                        com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.Failed
                                }
                            }
                        }
                        if (downloadBlocked) {
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = { downloadBlocked = false },
                                title = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.eyadmkv.mawja.feature.podcasts.R.string.podcasts_mobile_data_blocked)) },
                                text = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.eyadmkv.mawja.feature.podcasts.R.string.podcasts_mobile_data_blocked_body)) },
                                confirmButton = {
                                    androidx.compose.material3.TextButton(onClick = { startEpisodeDownload(true) }) {
                                        androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.eyadmkv.mawja.feature.podcasts.R.string.podcasts_download_anyway))
                                    }
                                },
                                dismissButton = {
                                    androidx.compose.material3.TextButton(onClick = { downloadBlocked = false }) {
                                        androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.eyadmkv.mawja.feature.podcasts.R.string.podcasts_cancel))
                                    }
                                },
                            )
                        }
                        EpisodePlayerScreen(
                            show = show,
                            episode = episode,
                            playing = playerState.playing,
                            buffering = playerState.buffering,
                            saved = episode.id in favorites,
                            positionMs = episodePositionMs,
                            durationMs = episodeDurationMs,
                            speed = playbackSpeed,
                            transcript = transcriptUi,
                            position = if (index >= 0) {
                                EpisodePosition(index + 1, playingEpisodes.size)
                            } else {
                                null
                            },
                            onBack = { screen = Screen.PodcastShow },
                            onTogglePlay = togglePlay,
                            onSeekTo = { controller?.seekTo(it) },
                            onSeekBy = { delta ->
                                val target = (episodePositionMs + delta).coerceIn(0L, episodeDurationMs)
                                controller?.seekTo(target)
                            },
                            onSpeed = {
                                val next = when (playbackSpeed) {
                                    1f -> 1.25f
                                    1.25f -> 1.5f
                                    1.5f -> 2f
                                    else -> 1f
                                }
                                playbackSpeed = next
                                controller?.setPlaybackSpeed(next)
                            },
                            onSleepTimer = { showSleepSheet = true },
                            onToggleFavorite = {
                                toggleFavorite(episode.asStation(show), episode.id !in favorites)
                            },
                            onShare = { shareEpisode(context, show, episode) },
                            onPrevious = {
                                playingEpisodes.getOrNull(index - 1)?.let { previous ->
                                    playingEpisode = previous
                                    scope.launch { playEpisode(previous, show) }
                                }
                            },
                            onNext = {
                                playingEpisodes.getOrNull(index + 1)?.let { following ->
                                    playingEpisode = following
                                    scope.launch { playEpisode(following, show) }
                                }
                            },
                            bottomBarHeight = bottomBarHeight,
                            download = episodeDownload,
                            onDownload = { startEpisodeDownload(false) },
                            onCancelDownload = {
                                downloadJob?.cancel()
                                downloadJob = null
                                episodeDownload =
                                    com.eyadmkv.mawja.feature.podcasts.EpisodeDownloadState.NotDownloaded
                            },
                        )
                    }
                }

                Screen.Search -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    val searchViewModel: SearchViewModel = viewModel(
                        factory = SearchViewModel.factory(repository, countryCode),
                    )
                    val searchState by searchViewModel.state.collectAsStateWithLifecycleCompat()
                    SearchScreen(
                        state = searchState,
                        layout = layout,
                        playingId = nowPlaying?.id,
                        levels = levels,
                        favorites = favorites,
                        onQueryChange = searchViewModel::onQueryChange,
                        onPlay = play,
                        onToggleFavorite = toggleFavorite,
                        onBack = { screen = Screen.Home },
                        bottomBarHeight = bottomBarHeight,
                    )
                }

                Screen.Explore -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    val exploreViewModel: ExploreViewModel = viewModel(
                        factory = ExploreViewModel.factory(repository),
                    )
                    val exploreState by exploreViewModel.state.collectAsState()
                    ExploreScreen(
                        state = exploreState,
                        favorites = favorites,
                        playingId = nowPlaying?.id,
                        onPlay = play,
                        onToggleFavorite = toggleFavorite,
                        onGenre = exploreViewModel::selectGenre,
                        onLanguage = exploreViewModel::selectLanguage,
                        onCountry = exploreViewModel::selectCountry,
                        onOrder = exploreViewModel::selectOrder,
                        onClearFilters = exploreViewModel::clearFilters,
                        onRetry = exploreViewModel::retry,
                        onSearch = { screen = Screen.Search },
                        bottomBarHeight = bottomBarHeight,
                    )
                }

                Screen.Favorites -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    FavoritesScreen(
                        stations = favoriteStations,
                        playingId = nowPlaying?.id,
                        onPlay = play,
                        onMove = { id, index ->
                            favoriteStations = moved(favoriteStations, id, index)
                            scope.launch {
                                repository.moveFavorite(id, index)
                                favoriteStations = repository.favorites()
                            }
                        },
                        onRemove = { station -> toggleFavorite(station, false) },
                        onBack = { selectTab(Screen.Home) },
                        showBack = false,
                        bottomBarHeight = bottomBarHeight,
                    )
                }

                Screen.Settings -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    SettingsScreen(
                        countryCode = countryCode.collectAsState(initial = com.eyadmkv.mawja.core.model.Countries.default.code).value,
                        sleepTimerValue = if (sleepRemainingMs > 0L) formatRemaining(sleepRemainingMs)
                        else stringResource(com.eyadmkv.mawja.feature.settings.R.string.settings_sleep_timer_off),
                        countryLabel = homeState.countryLabel,
                        favoritesCount = favoriteStations.size,
                        versionName = BuildConfig.VERSION_NAME,
                        onCountrySelected = homeViewModel::selectCountry,
                        onFavorites = { selectTab(Screen.Favorites) },
                        onSleepTimer = { showSleepSheet = true },
                        themeMode = themeMode,
                        onThemeSelected = { mode -> scope.launch { graph.themeStore.setThemeMode(mode) } },
                        downloadsOverMobileData = downloadsOverMobileData,
                        onDownloadsOverMobileData = { allowed ->
                            scope.launch { graph.downloadsStore.setOverMobileData(allowed) }
                        },
                        customStationsCount = customStationCount,
                        onCustomStations = { screen = Screen.CustomStations },
                        onExportBackup = { exportBackup.launch("mawja-backup.json") },
                        onImportBackup = { importBackup.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        backupMessage = backupMessage,
                        onBack = { screen = Screen.Home },
                    )
                }

                Screen.CustomStations -> {
                    val customStationsViewModel: com.eyadmkv.mawja.feature.settings.CustomStationsViewModel =
                        viewModel(
                            key = "custom-stations",
                            factory = com.eyadmkv.mawja.feature.settings.CustomStationsViewModel.factory(
                                graph.stationRepository,
                            ),
                        )
                    val customState by customStationsViewModel.state.collectAsState()
                    LaunchedEffect(customState.stations) { customStationCount = customState.stations.size }
                    com.eyadmkv.mawja.feature.settings.CustomStationsScreen(
                        state = customState,
                        onNameChange = customStationsViewModel::onNameChange,
                        onUrlChange = customStationsViewModel::onUrlChange,
                        onAdd = customStationsViewModel::add,
                        onAskDelete = customStationsViewModel::askDelete,
                        onDismissDelete = customStationsViewModel::dismissDelete,
                        onConfirmDelete = customStationsViewModel::confirmDelete,
                        onBack = { screen = Screen.Settings },
                    )
                }

                Screen.NowPlaying -> {
                    val station = nowPlaying
                    if (station == null) {
                        screen = Screen.Home
                    } else {
                        NowPlayingScreen(
                            station = station,
                            playing = playerState.playing,
                            buffering = playerState.buffering,
                            saved = station.id in favorites,
                            levels = levels,
                            onBack = { screen = Screen.Home },
                            onTogglePlay = togglePlay,
                            onToggleFavorite = { toggleFavorite(station, station.id !in favorites) },
                            onShare = { share(station) },
                            sleepRemaining = if (sleepRemainingMs > 0L) formatRemaining(sleepRemainingMs) else null,
                            onSleepTimer = { showSleepSheet = true },
                            artworkModifier = sharedArt,
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = target != Screen.NowPlaying && playerState.station != null,
                enter = if (motionReduced) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    slideInVertically(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)) { it / 2 } +
                        fadeIn(tween(180))
                },
                exit = if (motionReduced) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    androidx.compose.animation.slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(160))
                },
            ) {
                MawjaPlayerBar(
                    state = playerState.copy(
                        sleepRemaining = if (sleepRemainingMs > 0L) formatRemaining(sleepRemainingMs) else null,
                    ),
                    levels = levels,
                    onToggle = togglePlay,
                    onOpen = {
                        when {
                            playingEpisode != null -> screen = Screen.EpisodePlayer
                            nowPlaying != null -> screen = Screen.NowPlaying
                        }
                    },
                    artworkModifier = barArt,
                    // Only Home has a card to hand over from; everywhere else the bar is simply there.
                    appear = if (target == Screen.Home) heroCollapse else 1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        // The bar carries the system inset itself, so the player bar only needs
                        // that padding when the bar is not there.
                        .then(if (showBar) Modifier else Modifier.navigationBarsPadding()),
                )
            }

            if (showBar) {
                MawjaNavigationBar(
                    items = navItems,
                    selectedIndex = TAB_SCREENS.indexOf(tab).coerceAtLeast(0),
                    onSelect = { index -> selectTab(TAB_SCREENS[index]) },
                )
            }
            }
            }
            }
        }
    }
    update?.let { available ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                update = null
                scope.launch {
                    graph.updatePromptStore.setLastPromptedOn(
                        com.eyadmkv.mawja.update.UpdateChecker.today(),
                    )
                }
            },
            title = { androidx.compose.material3.Text(stringResource(R.string.update_title)) },
            text = {
                androidx.compose.material3.Text(
                    stringResource(R.string.update_body, available.version, BuildConfig.VERSION_NAME),
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val url = available.apkUrl
                        update = null
                        scope.launch {
                            graph.updatePromptStore.setLastPromptedOn(
                                com.eyadmkv.mawja.update.UpdateChecker.today(),
                            )
                            graph.updateChecker.downloadAndInstall(url)
                        }
                    },
                ) {
                    androidx.compose.material3.Text(stringResource(R.string.update_now))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        update = null
                        scope.launch {
                            graph.updatePromptStore.setLastPromptedOn(
                                com.eyadmkv.mawja.update.UpdateChecker.today(),
                            )
                        }
                    },
                ) {
                    androidx.compose.material3.Text(stringResource(R.string.update_later))
                }
            },
        )
    }

    if (showSleepSheet) {
        SleepTimerSheet(
            minutes = sleepMinutes,
            onMinutesChange = { sleepMinutes = it },
            remaining = if (sleepRemainingMs > 0L) formatRemaining(sleepRemainingMs) else null,
            onStart = {
                sleepEndsAt = System.currentTimeMillis() + sleepMinutes * 60_000L
                showSleepSheet = false
            },
            onStop = {
                sleepEndsAt = null
                showSleepSheet = false
            },
            onDismiss = { showSleepSheet = false },
        )
    }
}

/** The same move the repository makes, applied to the list on screen so the row does not jump back. */
private fun moved(stations: List<Station>, id: String, toIndex: Int): List<Station> {
    val from = stations.indexOfFirst { it.id == id }
    if (from < 0) return stations
    val list = stations.toMutableList()
    list.add(toIndex.coerceIn(0, list.lastIndex), list.removeAt(from))
    return list
}

/** Minutes and seconds, Western digits, the way the app writes every number. */
private fun formatRemaining(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

private const val SLEEP_FADE_MS = 10_000L

/** The floating bar's height, so a list's last row can clear it. */
private val PLAYER_BAR_HEIGHT = 88.dp
private const val TRANSITION_MS = 260
private const val PLAYING_ART_KEY = "playingArt"

/** The show's artwork, shared between its card in the list and its hero on the show page. */
private const val SHOW_ART_KEY = "showArt"

@Composable
private fun <T> kotlinx.coroutines.flow.StateFlow<T>.collectAsStateWithLifecycleCompat() =
    collectAsState()

/** The controller is the only way the UI touches playback; the player lives in the service. */
@Composable
private fun rememberPlaybackController(): MediaController? {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            { controller = runCatching { future.get() }.getOrNull() },
            androidx.core.content.ContextCompat.getMainExecutor(context),
        )
        onDispose {
            controller = null
            MediaController.releaseFuture(future)
        }
    }
    return controller
}

/**
 * Asks for the media notification permission in context: the first time something is playing, and
 * after a one-line explanation of what it is for. A refusal costs the notification and nothing else,
 * so playback is never gated on the answer.
 */
@Composable
private fun RequestNotificationPermission(shouldAsk: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    var asked by remember { mutableStateOf(false) }
    var showRationale by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(shouldAsk) {
        if (!shouldAsk || asked) return@LaunchedEffect
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return@LaunchedEffect
        asked = true
        showRationale = true
    }

    if (showRationale) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRationale = false },
            title = { androidx.compose.material3.Text(stringResource(R.string.notification_rationale_title)) },
            text = { androidx.compose.material3.Text(stringResource(R.string.notification_rationale_body)) },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showRationale = false
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                ) {
                    androidx.compose.material3.Text(stringResource(R.string.notification_rationale_allow))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showRationale = false }) {
                    androidx.compose.material3.Text(stringResource(R.string.notification_rationale_not_now))
                }
            },
        )
    }
}

/**
 * An episode as the player sees it: the same Station type the radio side uses, so the notification,
 * the media session and the player bar stay one implementation. The show's artwork stands in when
 * the episode has none.
 */
private fun PodcastEpisode.asStation(show: PodcastShow, localPath: String? = null) = Station(
    id = id,
    name = title,
    // A downloaded episode plays from its file; the network is only used when there is no file.
    streamUrl = localPath ?: audioUrl,
    logoUrl = imageUrl ?: show.imageUrl,
)

/** Which transcript to read first: cues with timings before a page that has none. */
private fun transcriptRank(mimeType: String?, url: String?): Int {
    val type = mimeType?.lowercase().orEmpty()
    val path = url?.lowercase().orEmpty()
    return when {
        "subrip" in type || "srt" in type || path.endsWith(".srt") -> 0
        "vtt" in type || path.endsWith(".vtt") -> 1
        "json" in type || path.endsWith(".json") -> 2
        "text/plain" in type || path.endsWith(".txt") -> 3
        "html" in type || path.endsWith(".html") -> 4
        else -> 5
    }
}

private const val POSITION_POLL_MS = 500L

private fun shareEpisode(context: android.content.Context, show: PodcastShow, episode: PodcastEpisode) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            android.content.Intent.EXTRA_TEXT,
            "${episode.title}\n${show.title}\n${episode.audioUrl}",
        )
    }
    context.startActivity(android.content.Intent.createChooser(send, null))
}
