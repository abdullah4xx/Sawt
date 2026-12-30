package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LibraryLoadState
import com.example.data.MusicLibrary
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.RootDestination
import com.example.ui.SettingsCategory
import com.example.ui.components.AuxioDialogsHost
import com.example.ui.components.CornerDockMenu
import com.example.ui.components.LaunchIntroOverlay
import com.example.ui.components.MiniPlaybackBar
import com.example.ui.components.OnboardingTourOverlay
import com.example.ui.components.TabletNavigationRail
import com.example.ui.components.TabletNowPlayingPane
import com.example.ui.components.VolumeBoostOverlay
import com.example.ui.screens.AudioDevicesScreen
import com.example.ui.screens.DetailRouteScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.update.EXTRA_OPEN_UPDATES
import com.example.update.UpdateWorker
import com.example.update.Updater
import com.example.ui.theme.AppBackground
import com.example.ui.theme.AppBackgroundLayer
import com.example.ui.theme.AppIconSwitcher
import com.example.ui.theme.AppLanguageManager
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioInkTheme
import com.example.ui.theme.AuxioMotion
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.BlurAmbientBackdrop
import com.example.ui.theme.BlurMotion
import com.example.ui.theme.LiquidGlassBackdropCanvas
import com.example.ui.theme.LiquidGlassMotion
import com.example.ui.theme.LocalBlurAmbientState
import com.example.ui.theme.LocalBlurHazeState
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.LocalLiquidState
import com.example.ui.theme.LocalOverlayBlurHazeState
import com.example.ui.theme.LocalOverlayLiquidState
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.rememberLiquidSurfacePhase
import dev.chrisbanes.haze.hazeSource
import com.kyant.backdrop.backdrops.layerBackdrop

class MainActivity : ComponentActivity() {
    private var desiredDarkIcon: Boolean? = null
    private var desiredVisualStyle: AppVisualStyle? = null
    private var volumeKeyInterceptor: ((KeyEvent) -> Boolean)? = null
    private var openNowPlayingRequest = mutableStateOf(0)
    private var openUpdatesRequest = mutableStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        val savedLanguage = AppLanguageManager.getSavedLanguage(newBase)
        super.attachBaseContext(AppLanguageManager.wrapBaseContext(newBase, savedLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(com.example.widget.AuxioMusicWidgetProvider.EXTRA_OPEN_NOW_PLAYING, false) == true) {
            openNowPlayingRequest.value += 1
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_UPDATES, false) == true) {
            openUpdatesRequest.value += 1
        }
        Updater.adoptDownloaded(applicationContext)
        AppBackground.load(applicationContext)
        Updater.maybeCheck(applicationContext)
        UpdateWorker.schedule(applicationContext)
        setContent {
            AuxioInkApp(
                openNowPlayingSignal = openNowPlayingRequest.value,
                openUpdatesSignal = openUpdatesRequest.value,
                onResolvedIconStateChanged = { style, isDark ->
                    desiredVisualStyle = style
                    desiredDarkIcon = isDark
                },
                onRegisterVolumeKeyHandler = { handler -> volumeKeyInterceptor = handler },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(com.example.widget.AuxioMusicWidgetProvider.EXTRA_OPEN_NOW_PLAYING, false)) {
            openNowPlayingRequest.value += 1
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_UPDATES, false)) {
            openUpdatesRequest.value += 1
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (volumeKeyInterceptor?.invoke(event) == true) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val useDark = desiredDarkIcon
            val style = desiredVisualStyle
            if (useDark != null && style != null) {
                AppIconSwitcher.applyAppIcon(applicationContext, style, useDark)
            }
        }
    }
}

@Composable
private fun AuxioInkApp(
    openNowPlayingSignal: Int,
    openUpdatesSignal: Int = 0,
    onResolvedIconStateChanged: (AppVisualStyle, Boolean) -> Unit,
    onRegisterVolumeKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    viewModel: AuxioViewModel = viewModel(),
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val rootDestination by viewModel.rootDestination.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val sortOptions by viewModel.sortOptions.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val historyEntries by viewModel.historyEntries.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val showFavoritesOnly by viewModel.showFavoritesOnly.collectAsStateWithLifecycle()
    val settingsCategory by viewModel.settingsCategory.collectAsStateWithLifecycle()
    val sleepTimerRemainingSec by viewModel.sleepTimerRemainingSec.collectAsStateWithLifecycle()
    val volumeState by viewModel.volumeState.collectAsStateWithLifecycle()

    DisposableEffect(viewModel, settings.volumeBoostEnabled) {
        if (!settings.volumeBoostEnabled) {
            onRegisterVolumeKeyHandler(null)
        } else {
            val handler: (KeyEvent) -> Boolean = { event ->
                when (event.keyCode) {
                    KeyEvent.KEYCODE_VOLUME_UP -> {
                        if (event.action == KeyEvent.ACTION_DOWN) {
                            viewModel.onHardwareVolumeUp(isRepeat = event.repeatCount > 0)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_VOLUME_DOWN -> {
                        if (event.action == KeyEvent.ACTION_DOWN) {
                            viewModel.onHardwareVolumeDown(isRepeat = event.repeatCount > 0)
                        }
                        true
                    }
                    else -> false
                }
            }
            onRegisterVolumeKeyHandler(handler)
        }
        onDispose { onRegisterVolumeKeyHandler(null) }
    }

    var touching by remember { mutableStateOf(false) }
    var showIntro by rememberSaveable { mutableStateOf(openNowPlayingSignal == 0) }
    var dockMenuExpanded by remember { mutableStateOf(false) }
    var pendingWidgetOpen by remember { mutableStateOf(openNowPlayingSignal > 0) }

    LaunchedEffect(openNowPlayingSignal) {
        if (openNowPlayingSignal > 0) {
            showIntro = false
            pendingWidgetOpen = true
        }
    }

    LaunchedEffect(openUpdatesSignal) {
        if (openUpdatesSignal > 0) {
            showIntro = false
            dockMenuExpanded = false
            viewModel.openSettings(SettingsCategory.ABOUT)
        }
    }

    LaunchedEffect(pendingWidgetOpen, playbackState.currentSong) {
        if (pendingWidgetOpen && playbackState.currentSong != null) {
            pendingWidgetOpen = false
            dockMenuExpanded = false
            viewModel.openSheet(ActiveSheet.NowPlaying)
        }
    }

    val audioPermission = remember { StartupPermissions.audioPermission() }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val audioGranted = results[audioPermission] ?: StartupPermissions.hasAudioPermission(context)
            viewModel.onPermissionResult(audioGranted)
            viewModel.onBluetoothPermissionsResult()
        }

    LaunchedEffect(Unit) {
        viewModel.onPermissionResult(StartupPermissions.hasAudioPermission(context))
    }

    var startupPermissionsPrompted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(settingsLoaded, showIntro, onboardingDone, settings.onboardingCompleted) {
        if (settingsLoaded && !showIntro && (onboardingDone || settings.onboardingCompleted) && !startupPermissionsPrompted) {
            startupPermissionsPrompted = true
            val missing = StartupPermissions.missingPermissions(context)
            if (missing.isNotEmpty()) {
                permissionLauncher.launch(missing.toTypedArray())
            }
        }
    }

    val library = (libraryState as? LibraryLoadState.Ready)?.library ?: MusicLibrary()

    BackHandler(
        enabled =
            detailStack.isNotEmpty() ||
                (rootDestination == RootDestination.SETTINGS && settingsCategory != SettingsCategory.HUB) ||
                rootDestination != RootDestination.LIBRARY,
    ) {
        viewModel.navigateBack()
    }

    val systemDark = isSystemInDarkTheme()
    val resolvedDark =
        when (settings.themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> systemDark
        }
    LaunchedEffect(settings.visualStyle, resolvedDark) {
        onResolvedIconStateChanged(settings.visualStyle, resolvedDark)
    }

    if (!settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F4)))
        return
    }

    var themeSettled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        themeSettled = true
    }

    AuxioInkTheme(
        themeMode = settings.themeMode,
        visualStyle = settings.visualStyle,
        reduceMotion = settings.reduceMotion,
        animateThemeChanges = themeSettled,
        customWallpaperPath = settings.customWallpaperPath,
        customWallpaperDim = settings.customWallpaperDim,
        customWallpaperEnabled = settings.customWallpaperEnabled,
        customWallpaperAllThemes = settings.customWallpaperAllThemes,
        holdBoil = { touching },
    ) {
        val liquidState = LocalLiquidState.current
        val overlayLiquidState = LocalOverlayLiquidState.current
        val blurHazeState = LocalBlurHazeState.current
        val overlayBlurHazeState = LocalOverlayBlurHazeState.current
        val blurAmbientState = LocalBlurAmbientState.current
        val isLiquidStyle = settings.visualStyle == AppVisualStyle.LIQUID_GLASS
        val isBlurStyle = settings.visualStyle == AppVisualStyle.BLUR_THEME
        val causticPhase = rememberLiquidSurfacePhase(active = isLiquidStyle, periodMillis = 7200)
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                touching = event.changes.any { it.pressed }
                            }
                        }
                    },
        ) {
            Crossfade(
                targetState = settings.visualStyle,
                animationSpec =
                    if (!themeSettled || settings.reduceMotion) tween(durationMillis = 1)
                    else tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "backdrop_style_crossfade",
                modifier = Modifier.fillMaxSize(),
            ) { activeStyle ->
                if (AppBackground.uri != null) {
                    // A photo the user picked is the backdrop itself, tagged as the haze and liquid
                    // source, so the blur and glass surfaces refract the photo instead of covering it.
                    AppBackgroundLayer(
                        style = activeStyle,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .then(
                                    when {
                                        activeStyle == AppVisualStyle.BLUR_THEME && blurHazeState != null ->
                                            Modifier.hazeSource(blurHazeState)
                                        activeStyle == AppVisualStyle.LIQUID_GLASS && liquidState != null ->
                                            Modifier.layerBackdrop(liquidState)
                                        else -> Modifier
                                    },
                                ),
                    )
                } else {
                when (activeStyle) {
                    AppVisualStyle.BLUR_THEME -> {
                        if (blurHazeState != null) {
                            BlurAmbientBackdrop(
                                ambientState = blurAmbientState,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .hazeSource(blurHazeState),
                            )
                        }
                    }
                    AppVisualStyle.LIQUID_GLASS -> {
                        if (liquidState != null) {
                            LiquidGlassBackdropCanvas(
                                isDark = resolvedDark,
                                phaseProvider = { causticPhase?.value ?: 0.8f },
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .layerBackdrop(liquidState),
                            )
                        }
                    }
                    else -> {
                        com.example.ui.theme.CustomWallpaperBackdrop(
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                }
            }

            // Container-based responsive breakpoint (Expanded tablet / landscape >= 840.dp)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpandedTablet = maxWidth >= 840.dp

                // Layer 1: Scrolling UI content tagged ONLY for floating MiniPlaybackBar, CornerDockMenu & In-Window Dialogs
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(
                                when {
                                    isBlurStyle && overlayBlurHazeState != null ->
                                        Modifier.hazeSource(overlayBlurHazeState)
                                    isLiquidStyle && overlayLiquidState != null ->
                                        Modifier.layerBackdrop(overlayLiquidState)
                                    else -> Modifier
                                },
                            ),
                ) {
                if (isBlurStyle) {
                    BlurAmbientBackdrop(
                        ambientState = blurAmbientState,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpandedTablet) {
                        TabletNavigationRail(
                            selected = rootDestination,
                            isDark = resolvedDark,
                            onSelectDestination = { viewModel.selectRoot(it) },
                            onOpenAudioDevices = { viewModel.openSheet(ActiveSheet.AudioDevices) },
                            onToggleTheme = {
                                viewModel.updateSettings { current ->
                                    current.copy(themeMode = if (resolvedDark) ThemeMode.LIGHT else ThemeMode.DARK)
                                }
                            },
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.weight(1f)) {
                            val activeDetail = detailStack.lastOrNull()
                            val effectiveDetail =
                                if (rootDestination == RootDestination.LIBRARY) activeDetail else null
                        val isM3Style = settings.visualStyle == AppVisualStyle.MATERIAL3
                        AnimatedContent(
                            targetState = rootDestination to effectiveDetail,
                            transitionSpec = {
                                val enteringDetail = targetState.second != null && initialState.second == null
                                val leavingDetail = targetState.second == null && initialState.second != null
                                val decelerateOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
                                val accelerateExit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
                                val glideSpec =
                                    if (isBlurStyle) BlurMotion.screenSpring()
                                    else if (isLiquidStyle) LiquidGlassMotion.screenSpring()
                                    else spring(dampingRatio = 0.84f, stiffness = 300f)

                                if (settings.reduceMotion) {
                                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                } else if (enteringDetail) {
                                    (fadeIn(tween(280, easing = decelerateOut)) +
                                        slideInHorizontally(glideSpec) { (it * 0.38f).toInt() } +
                                        scaleIn(
                                            spring(dampingRatio = 0.82f, stiffness = 320f),
                                            initialScale = 0.95f,
                                        )) togetherWith
                                        (fadeOut(tween(190, easing = accelerateExit)) +
                                            slideOutHorizontally(tween(210, easing = accelerateExit)) { -(it * 0.16f).toInt() } +
                                            scaleOut(tween(200, easing = accelerateExit), targetScale = 0.96f))
                                } else if (leavingDetail) {
                                    (fadeIn(tween(280, easing = decelerateOut)) +
                                        slideInHorizontally(glideSpec) { -(it * 0.20f).toInt() } +
                                        scaleIn(tween(300, easing = decelerateOut), initialScale = 0.96f)) togetherWith
                                        (fadeOut(tween(190, easing = accelerateExit)) +
                                            slideOutHorizontally(tween(210, easing = accelerateExit)) { (it * 0.36f).toInt() } +
                                            scaleOut(tween(200, easing = accelerateExit), targetScale = 0.95f))
                                } else {
                                    // Vertical directional glide matching vertical menu hierarchy (Library -> Search -> Settings)
                                    val dir = if (targetState.first.ordinal >= initialState.first.ordinal) 1 else -1
                                    (fadeIn(tween(320, easing = decelerateOut)) +
                                        slideInVertically(tween(360, easing = decelerateOut)) { (it * 0.38f).toInt() * dir } +
                                        scaleIn(
                                            tween(340, easing = decelerateOut),
                                            initialScale = 0.95f,
                                        )) togetherWith
                                        (fadeOut(tween(200, easing = accelerateExit)) +
                                            slideOutVertically(tween(220, easing = accelerateExit)) { -(it * 0.22f).toInt() * dir } +
                                            scaleOut(tween(210, easing = accelerateExit), targetScale = 0.96f))
                                }
                            },
                            label = "root_and_detail_destination",
                        ) { (destination, detail) ->
                            val playbackMeta =
                                remember(
                                    playbackState.currentSong,
                                    playbackState.isPlaying,
                                    playbackState.queue.size,
                                    playbackState.repeatMode,
                                    playbackState.shuffleEnabled,
                                    playbackState.playbackSpeed,
                                ) {
                                    playbackState.copy(positionMs = 0L)
                                }
                            if (detail != null && destination == RootDestination.LIBRARY) {
                                DetailRouteScreen(
                                    route = detail,
                                    library = library,
                                    settings = settings,
                                    playbackState = playbackMeta,
                                    favoriteIds = favoriteIds,
                                    historyEntries = historyEntries,
                                    viewModel = viewModel,
                                )
                            } else {
                                when (destination) {
                                    RootDestination.LIBRARY -> {
                                        LibraryScreen(
                                            loadState = libraryState,
                                            selectedTab = selectedTab,
                                            settings = settings,
                                            playbackState = playbackMeta,
                                            sortOptions = sortOptions,
                                            favoriteIds = favoriteIds,
                                            historyEntries = historyEntries,
                                            showFavoritesOnly = showFavoritesOnly,
                                            viewModel = viewModel,
                                            onRequestPermission = {
                                                val missing = StartupPermissions.missingPermissions(context)
                                                val targets =
                                                    if (missing.isNotEmpty()) missing.toTypedArray()
                                                    else arrayOf(audioPermission)
                                                permissionLauncher.launch(targets)
                                            },
                                        )
                                    }
                                    RootDestination.SEARCH -> {
                                        SearchScreen(
                                            library = library,
                                            query = searchQuery,
                                            filter = searchFilter,
                                            settings = settings,
                                            playbackState = playbackMeta,
                                            viewModel = viewModel,
                                        )
                                    }
                                    RootDestination.SETTINGS -> {
                                        SettingsScreen(
                                            settings = settings,
                                            category = settingsCategory,
                                            playbackSpeed = playbackState.playbackSpeed,
                                            sleepTimerRemainingSec = sleepTimerRemainingSec,
                                            viewModel = viewModel,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // In BLUR_THEME and LIQUID_GLASS, let scrolling rows glide directly beneath the floating
                    // mini player & corner dock so Haze/Liquid genuinely blur & refract live items underneath.
                    if (!isExpandedTablet && !isBlurStyle && !isLiquidStyle) {
                        if (playbackState.currentSong != null) {
                            Spacer(modifier = Modifier.navigationBarsPadding().padding(bottom = 84.dp))
                        } else {
                            Spacer(modifier = Modifier.navigationBarsPadding())
                        }
                    }
                }
                if (isExpandedTablet) {
                    val activeSong = playbackState.currentSong
                    TabletNowPlayingPane(
                        playbackState = playbackState,
                        roundCovers = settings.roundCovers,
                        isFavorite = activeSong != null && activeSong.id in favoriteIds,
                        canShuffleAll = library.songs.isNotEmpty(),
                        onShuffleAll = {
                            if (library.songs.isNotEmpty()) {
                                viewModel.playSongs(library.songs, startIndex = 0, shuffle = true)
                            }
                        },
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onPrevious = { viewModel.skipToPrevious() },
                        onNext = { viewModel.skipToNext() },
                        onSeekTo = { viewModel.seekTo(it) },
                        onToggleShuffle = { viewModel.toggleShuffle() },
                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                        onToggleFavorite = {
                            activeSong?.let { viewModel.toggleFavorite(it.id) }
                        },
                        onOpenQueue = { viewModel.openSheet(ActiveSheet.Queue) },
                        onExpandNowPlaying = { viewModel.openSheet(ActiveSheet.NowPlaying) },
                    )
                }
                }
                }

                // Phone-only floating MiniPlaybackBar & CornerDockMenu (outside layerBackdrop/hazeSource for real refraction!)
                if (!isExpandedTablet) {
                    if (playbackState.currentSong != null) {
                        MiniPlaybackBar(
                            playbackState = playbackState,
                            roundCovers = settings.roundCovers,
                            onExpand = {
                                dockMenuExpanded = false
                                viewModel.openSheet(ActiveSheet.NowPlaying)
                            },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.skipToNext() },
                            modifier =
                                Modifier
                                    .align(androidx.compose.ui.Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .absolutePadding(right = 76.dp)
                                    .padding(bottom = AuxioSpace.md),
                        )
                    }

                    CornerDockMenu(
                        selected = rootDestination,
                        selectedSettingsCategory = settingsCategory,
                        isDark = resolvedDark,
                        isPlaying = playbackState.isPlaying,
                        expanded = dockMenuExpanded,
                        onExpandedChange = { dockMenuExpanded = it },
                        onSelectDestination = { viewModel.selectRoot(it) },
                        onOpenSettingsCategory = { viewModel.openSettings(it) },
                        onToggleTheme = {
                            viewModel.updateSettings { current ->
                                current.copy(themeMode = if (resolvedDark) ThemeMode.LIGHT else ThemeMode.DARK)
                            }
                        },
                        onOpenAudioDevices = {
                            dockMenuExpanded = false
                            viewModel.openSheet(ActiveSheet.AudioDevices)
                        },
                    )
                }
            }

            // Full-screen Now Playing overlay with asymmetric Decelerate-Enter / Accelerate-Exit curves
            val isM3NowPlaying = settings.visualStyle == AppVisualStyle.MATERIAL3
            AnimatedVisibility(
                visible = activeSheet == ActiveSheet.NowPlaying,
                enter =
                    when {
                        settings.reduceMotion -> fadeIn(tween(1))
                        isBlurStyle ->
                            slideInVertically(AuxioMotion.screenSlideSpring(AppVisualStyle.BLUR_THEME)) { (it * 0.38f).toInt() } +
                                scaleIn(AuxioMotion.precisionSpring(), initialScale = 0.94f) +
                                fadeIn(AuxioMotion.enterTween(300))
                        isLiquidStyle ->
                            slideInVertically(AuxioMotion.screenSlideSpring(AppVisualStyle.LIQUID_GLASS)) { (it * 0.45f).toInt() } +
                                scaleIn(AuxioMotion.smoothSpring(), initialScale = 0.92f) +
                                fadeIn(AuxioMotion.enterTween(280))
                        isM3NowPlaying ->
                            slideInVertically(AuxioMotion.enterTween(AuxioMotion.SCREEN_ENTER_MS)) { it / 4 } +
                                scaleIn(AuxioMotion.enterTween(AuxioMotion.SCREEN_ENTER_MS), initialScale = 0.88f) +
                                fadeIn(AuxioMotion.enterTween(260))
                        else ->
                            slideInVertically(AuxioMotion.screenSlideSpring(AppVisualStyle.INKLET)) { it / 2 } +
                                scaleIn(AuxioMotion.enterTween(280), initialScale = 0.94f) +
                                fadeIn(AuxioMotion.enterTween(240))
                    },
                exit =
                    when {
                        settings.reduceMotion -> fadeOut(tween(1))
                        else ->
                            slideOutVertically(AuxioMotion.exitTween(AuxioMotion.SCREEN_EXIT_MS)) { it / 3 } +
                                scaleOut(AuxioMotion.exitTween(200), targetScale = 0.94f) +
                                fadeOut(AuxioMotion.exitTween(180))
                    },
            ) {
                NowPlayingScreen(
                    playbackState = playbackState,
                    settings = settings,
                    favoriteIds = favoriteIds,
                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                    viewModel = viewModel,
                    onClose = { viewModel.closeSheet() },
                    onOpenQueue = { viewModel.openSheet(ActiveSheet.Queue) },
                )
            }

            // Full-screen Queue overlay
            AnimatedVisibility(
                visible = activeSheet == ActiveSheet.Queue,
                enter =
                    if (settings.reduceMotion) {
                        fadeIn(tween(1))
                    } else {
                        slideInVertically(AuxioMotion.screenSlideSpring(settings.visualStyle)) { it / 3 } +
                            scaleIn(AuxioMotion.enterTween(300), initialScale = 0.95f) +
                            fadeIn(AuxioMotion.enterTween(240))
                    },
                exit =
                    if (settings.reduceMotion) {
                        fadeOut(tween(1))
                    } else {
                        slideOutVertically(AuxioMotion.exitTween(200)) { it / 3 } +
                            scaleOut(AuxioMotion.exitTween(190), targetScale = 0.95f) +
                            fadeOut(AuxioMotion.exitTween(170))
                    },
            ) {
                QueueScreen(
                    playbackState = playbackState,
                    viewModel = viewModel,
                    onClose = { viewModel.openSheet(ActiveSheet.NowPlaying) },
                )
            }

            // Full-screen Audio Device Intelligence & Visual Library overlay
            AnimatedVisibility(
                visible = activeSheet == ActiveSheet.AudioDevices,
                enter =
                    if (settings.reduceMotion) {
                        fadeIn(tween(1))
                    } else {
                        slideInVertically(AuxioMotion.screenSlideSpring(settings.visualStyle)) { it / 3 } +
                            scaleIn(AuxioMotion.enterTween(300), initialScale = 0.95f) +
                            fadeIn(AuxioMotion.enterTween(240))
                    },
                exit =
                    if (settings.reduceMotion) {
                        fadeOut(tween(1))
                    } else {
                        slideOutVertically(AuxioMotion.exitTween(200)) { it / 3 } +
                            scaleOut(AuxioMotion.exitTween(190), targetScale = 0.95f) +
                            fadeOut(AuxioMotion.exitTween(170))
                    },
            ) {
                AudioDevicesScreen(
                    viewModel = viewModel,
                    onClose = { viewModel.closeSheet() },
                )
            }

            // All dialogs and bottom sheets
            AuxioDialogsHost(
                activeSheet = activeSheet,
                selectedTab = selectedTab,
                sortOptions = sortOptions,
                settings = settings,
                playlists = playlists,
                favoriteIds = favoriteIds,
                playbackSpeed = playbackState.playbackSpeed,
                sleepTimerRemainingSec = sleepTimerRemainingSec,
                viewModel = viewModel,
            )

            // Animated per-theme launch intro locked to the saved style (starts on clean light canvas)
            if (showIntro) {
                LaunchIntroOverlay(
                    style = settings.visualStyle,
                    reduceMotion = settings.reduceMotion,
                    onFinished = { showIntro = false },
                )
            }

            // First-install onboarding setup (shown once on initial install)
            AnimatedVisibility(
                visible = settingsLoaded && !showIntro && !onboardingDone && !settings.onboardingCompleted,
                enter = fadeIn(if (settings.reduceMotion) tween(1) else tween(320)),
                exit = fadeOut(if (settings.reduceMotion) tween(1) else tween(220)),
                modifier = Modifier.zIndex(40f),
            ) {
                OnboardingTourOverlay(
                    settings = settings,
                    onSelectLanguage = { chosen ->
                        viewModel.updateSettings { it.copy(appLanguage = chosen) }
                        AppLanguageManager.applyLanguage(context, chosen)
                    },
                    onSelectStyle = { chosen ->
                        viewModel.updateSettings { it.copy(visualStyle = chosen) }
                    },
                    onSelectThemeMode = { chosen ->
                        viewModel.updateSettings { it.copy(themeMode = chosen) }
                    },
                    onFinish = { viewModel.completeOnboarding() },
                )
            }

            // Top Oppo-style stepped Volume & 300% Boost pill HUD
            VolumeBoostOverlay(
                volumeState = volumeState,
                boostFeatureEnabled = settings.volumeBoostEnabled,
                reduceMotion = settings.reduceMotion,
                onSelectPercent = { viewModel.setTargetVolumePercent(it) },
                onHoldOpen = { viewModel.holdVolumeHudOpen() },
                onReleaseHold = { viewModel.scheduleVolumeHudAutoHide() },
                modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter).zIndex(50f),
            )
        }
    }
}
