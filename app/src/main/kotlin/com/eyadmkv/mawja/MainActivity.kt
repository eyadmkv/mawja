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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.playback.PlaybackService
import com.eyadmkv.mawja.core.playback.WaveformBus
import com.eyadmkv.mawja.core.playback.toMediaItem
import com.eyadmkv.mawja.core.ui.theme.MawjaTheme
import com.eyadmkv.mawja.feature.home.HomeScreen
import com.eyadmkv.mawja.feature.home.HomeViewModel
import com.eyadmkv.mawja.feature.player.MawjaPlayerBar
import com.eyadmkv.mawja.feature.player.NowPlayingScreen
import com.eyadmkv.mawja.feature.player.PlayerBarState
import com.eyadmkv.mawja.feature.search.SearchScreen
import com.eyadmkv.mawja.feature.search.SearchViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val graph = (application as MawjaApplication).graph
        setContent {
            MawjaTheme {
                // Arabic only: the layout direction is the app's, not the device's.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MawjaApp(graph)
                }
            }
        }
    }
}

private enum class Screen { Home, Search, NowPlaying }

@Composable
private fun MawjaApp(graph: AppGraph) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = graph.stationRepository
    // The market is chosen, never derived from the phone's locale. Egypt on first run.
    val countryCode = remember { graph.countryStore.countryCode }
    val selectCountry: (String) -> Unit = { code ->
        scope.launch { graph.countryStore.setCountry(code) }
    }

    var screen by remember { mutableStateOf(Screen.Home) }
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var nowPlaying by remember { mutableStateOf<Station?>(null) }
    var playerState by remember { mutableStateOf(PlayerBarState()) }

    val levels by WaveformBus.levels.collectAsState()
    val controller = rememberPlaybackController()

    LaunchedEffect(Unit) {
        favorites = repository.favoriteIds()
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
            active.setMediaItem(station.toMediaItem())
            active.prepare()
            active.play()
        }
        scope.launch { repository.reportPlay(station) }
    }

    val togglePlay: () -> Unit = {
        controller?.let { active ->
            if (active.isPlaying) active.pause() else active.play()
        }
    }

    val toggleFavorite: (Station, Boolean) -> Unit = { station, saved ->
        favorites = if (saved) favorites + station.id else favorites - station.id
        scope.launch { repository.setFavorite(station.id, saved) }
    }

    val share: (Station) -> Unit = { station ->
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${station.name}\n${station.streamUrl}")
        }
        context.startActivity(Intent.createChooser(send, null))
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (screen) {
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
                    onSearch = { screen = Screen.Search },
                    onCountrySelected = homeViewModel::selectCountry,
                    onCollapseChange = { },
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
                        favorites = favorites,
                        onQueryChange = searchViewModel::onQueryChange,
                        onPlay = play,
                        onToggleFavorite = toggleFavorite,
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
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        )
                    }
                }
            }

            if (screen != Screen.NowPlaying) {
                MawjaPlayerBar(
                    state = playerState,
                    levels = levels,
                    onToggle = togglePlay,
                    onOpen = { if (nowPlaying != null) screen = Screen.NowPlaying },
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 0.dp),
                )
            }
        }
    }
}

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
