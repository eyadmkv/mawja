package com.eyadmkv.mawja

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.playback.PlaybackService
import com.eyadmkv.mawja.core.playback.WaveformBus
import com.eyadmkv.mawja.core.playback.toMediaItem
import com.eyadmkv.mawja.core.ui.theme.MawjaTheme
import com.eyadmkv.mawja.core.ui.theme.rememberMotionReduced
import com.eyadmkv.mawja.feature.home.HomeScreen
import com.eyadmkv.mawja.feature.favorites.FavoritesScreen
import com.eyadmkv.mawja.feature.home.HomeViewModel
import com.eyadmkv.mawja.feature.player.MawjaPlayerBar
import com.eyadmkv.mawja.feature.settings.SettingsScreen
import com.eyadmkv.mawja.feature.player.NowPlayingScreen
import com.eyadmkv.mawja.feature.player.PlayerBarState
import com.eyadmkv.mawja.feature.player.SleepTimerSheet
import com.eyadmkv.mawja.feature.search.SearchScreen
import com.eyadmkv.mawja.feature.search.SearchViewModel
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
            MawjaTheme {
                // Arabic only: the layout direction is the app's, not the device's.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MawjaApp(graph, incomingLink)
                }
            }
        }
    }
}

private enum class Screen { Home, Search, Favorites, Settings, NowPlaying }

/**
 * The app's transitions (M3): the artwork is one shared element across the playing card, the
 * persistent bar and Now Playing, so the same picture travels instead of two pictures fading.
 * Exactly one of the card and the bar holds the key at a time, decided by the scroll position, so
 * there is never a second candidate for the same element.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MawjaApp(graph: AppGraph, incomingLink: MutableState<String?>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = graph.stationRepository
    // The market is chosen, never derived from the phone's locale. Egypt on first run.
    val countryCode = remember { graph.countryStore.countryCode }
    // Rows or tiles: a preference, remembered, and shared by Home and Search.
    val layoutMode = remember { graph.layoutStore.layoutMode }
    val layout by layoutMode.collectAsState(initial = LayoutMode.List)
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
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var favoriteStations by remember { mutableStateOf<List<Station>>(emptyList()) }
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

    LaunchedEffect(Unit) {
        favorites = repository.favoriteIds()
        favoriteStations = repository.favorites()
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
        }
        active.addListener(listener)
        onDispose { active.removeListener(listener) }
    }

    RequestNotificationPermission()

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(repository, countryCode, selectCountry),
    )
    val homeState by homeViewModel.state.collectAsStateWithLifecycleCompat()

    val play: (Station) -> Unit = { station ->
        nowPlaying = station
        playerState = PlayerBarState(station = station, playing = true, buffering = true)
        controller?.let { active ->
            active.setMediaItem(station.toMediaItem(context))
            active.prepare()
            active.play()
        }
        scope.launch { repository.reportPlay(station) }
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
                    onFavorites = { screen = Screen.Favorites },
                    onSettings = { screen = Screen.Settings },
                    onCountrySelected = homeViewModel::selectCountry,
                    onCollapseChange = { heroCollapse = it },
                    artworkModifier = cardArt,
                )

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
                        onBack = { screen = Screen.Home },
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
                        onFavorites = { screen = Screen.Favorites },
                        onSleepTimer = { showSleepSheet = true },
                        onBack = { screen = Screen.Home },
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
                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
            ) {
                MawjaPlayerBar(
                    state = playerState.copy(
                        sleepRemaining = if (sleepRemainingMs > 0L) formatRemaining(sleepRemainingMs) else null,
                    ),
                    levels = levels,
                    onToggle = togglePlay,
                    onOpen = { if (nowPlaying != null) screen = Screen.NowPlaying },
                    artworkModifier = barArt,
                    // Only Home has a card to hand over from; everywhere else the bar is simply there.
                    appear = if (target == Screen.Home) heroCollapse else 1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                )
            }
            }
            }
        }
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
private const val TRANSITION_MS = 260
private const val PLAYING_ART_KEY = "playingArt"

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

@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
