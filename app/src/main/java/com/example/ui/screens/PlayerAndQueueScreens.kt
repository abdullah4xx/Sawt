package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.AuxioSettings
import com.example.data.PlaybackState
import com.example.data.RepeatModeState
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.components.AuxioTopBar
import com.example.ui.components.ChalkMiniEqualizer
import com.example.ui.components.ChalkVinylStage
import com.example.ui.components.ChalkWaveformRibbon
import com.example.ui.components.InkCoverArt
import com.example.ui.components.InkStateMessage
import com.example.ui.theme.AdaptiveBadge as InkletBadge
import com.example.ui.theme.AdaptiveCard as InkletCard
import com.example.ui.theme.AdaptiveIconButton as InkletIconButton
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurAmbientBackdrop
import com.example.ui.theme.LiquidGlassBackdropCanvas
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalBlurAmbientState
import com.example.ui.theme.LocalBlurHazeState
import com.example.ui.theme.LocalLiquidState
import com.example.ui.theme.NothingDotBackdrop
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidTouchPointTracker
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.ggoggam.inklet.material3.InkletVariant
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    settings: AuxioSettings,
    favoriteIds: Set<Long>,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val song = playbackState.currentSong
    val style = LocalAppVisualStyle.current
    val isM3 = style == AppVisualStyle.MATERIAL3
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isBlur = style == AppVisualStyle.BLUR_THEME
    val isNothing = style == AppVisualStyle.NOTHING_OS
    val playerLiquidState = if (isLiquid) rememberLayerBackdrop() else null

    if (isNothing && song != null) {
        NothingNowPlayingScreen(
            song = song,
            playbackState = playbackState,
            favoriteIds = favoriteIds,
            sleepTimerRemainingSec = sleepTimerRemainingSec,
            viewModel = viewModel,
            onClose = onClose,
            onOpenQueue = onOpenQueue,
            modifier = modifier,
        )
        return
    }

    if (isBlur && song != null) {
        BlurNowPlayingScreen(
            song = song,
            playbackState = playbackState,
            favoriteIds = favoriteIds,
            sleepTimerRemainingSec = sleepTimerRemainingSec,
            viewModel = viewModel,
            onClose = onClose,
            onOpenQueue = onOpenQueue,
            modifier = modifier,
        )
        return
    }

    if (isLiquid && song != null && playerLiquidState != null) {
        CompositionLocalProvider(LocalLiquidState provides playerLiquidState) {
            AppleLiquidNowPlayingScreen(
                song = song,
                playbackState = playbackState,
                favoriteIds = favoriteIds,
                sleepTimerRemainingSec = sleepTimerRemainingSec,
                viewModel = viewModel,
                liquidState = playerLiquidState,
                onClose = onClose,
                onOpenQueue = onOpenQueue,
                modifier = modifier,
            )
        }
        return
    }

    CompositionLocalProvider(LocalLiquidState provides (playerLiquidState ?: LocalLiquidState.current)) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        ) {
            AuxioTopBar(
                title = stringResource(R.string.lbl_playback),
                showBack = true,
                borderlessInkletBack = !isM3 && !isLiquid && !isBlur,
                onBack = onClose,
                actions = {
                    if (song != null) {
                        InkletIconButton(
                            onClick = { viewModel.openSheet(ActiveSheet.SongDetail(song)) },
                            variant = InkletVariant.Outline,
                            modifier = Modifier.testTag("now_playing_info"),
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.Info,
                                contentDescription = stringResource(R.string.lbl_details),
                            )
                        }
                    }
                    InkletIconButton(
                        onClick = onOpenQueue,
                        variant = InkletVariant.Outline,
                        modifier = Modifier.testTag("now_playing_queue_button"),
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.QueueMusic,
                            contentDescription = stringResource(R.string.lbl_queue),
                        )
                    }
                },
            )

            if (song == null) {
                InkStateMessage(
                    title = stringResource(R.string.empty_queue_title),
                    description = stringResource(R.string.empty_queue_desc),
                    actionLabel = stringResource(R.string.lbl_cancel),
                    onAction = onClose,
                    modifier = Modifier.weight(1f),
                )
            } else if (!isM3) {
                EditorialInkletNowPlayingBody(
                    song = song,
                    playbackState = playbackState,
                    favoriteIds = favoriteIds,
                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                var isSeeking by remember { mutableStateOf(false) }
                var seekPosition by remember { mutableFloatStateOf(0f) }
                val durationMs = playbackState.durationMs.coerceAtLeast(1L)
                val sliderValue =
                    if (isSeeking) {
                        seekPosition
                    } else {
                        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    }

                val contentReveal = remember { Animatable(0f) }
                LaunchedEffect(song.id) {
                    contentReveal.snapTo(0f)
                    contentReveal.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                }
                val bgInk = MaterialTheme.colorScheme.outlineVariant

                val ambientTop = MaterialTheme.colorScheme.primaryContainer
                val ambientBottom = MaterialTheme.colorScheme.tertiaryContainer
                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Soft feathered radial aurora glow fading smoothly into background (zero hard edges)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                ambientTop.copy(alpha = 0.28f),
                                                ambientBottom.copy(alpha = 0.08f),
                                                Color.Transparent,
                                            ),
                                        center = Offset(size.width * 0.5f, size.height * 0.26f),
                                        radius = size.width * 0.92f,
                                    ),
                            )
                        }

                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = AuxioSpace.lg, vertical = AuxioSpace.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AuxioSpace.lg),
                    ) {
                        ChalkVinylStage(
                            isPlaying = playbackState.isPlaying,
                            seed = song.id.hashCode(),
                            progress = sliderValue,
                            modifier =
                                Modifier
                                    .widthIn(max = 310.dp)
                                    .fillMaxWidth(0.84f)
                                    .aspectRatio(1f),
                        ) {
                            InkCoverArt(
                                uri = song.albumArtUri,
                                contentDescription = song.album,
                                seed = song.id.hashCode(),
                                round = true,
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = AuxioRadius.lg,
                            )
                        }

                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = contentReveal.value
                                        translationY = (1f - contentReveal.value) * 18.dp.toPx()
                                    },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                        ) {
                            Text(
                                text = song.title,
                                style =
                                    if (isM3) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
                                    else MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Unified interactive waveform / chalk wave + time seek bar
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ChalkWaveformRibbon(
                                    progress = sliderValue,
                                    isPlaying = playbackState.isPlaying,
                                    seed = song.id.hashCode(),
                                    onSeek = { value ->
                                        isSeeking = true
                                        seekPosition = value
                                    },
                                    onSeekFinished = {
                                        viewModel.seekTo((seekPosition * durationMs).toLong())
                                        isSeeking = false
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("now_playing_slider"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.sm),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text =
                                            formatDuration(
                                                if (isSeeking) (seekPosition * durationMs).toLong()
                                                else playbackState.positionMs,
                                            ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatDuration(playbackState.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                    // Primary transport controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconToggleButton(
                                checked = playbackState.shuffleEnabled,
                                onCheckedChange = { viewModel.toggleShuffle() },
                                colors =
                                    IconButtonDefaults.filledTonalIconToggleButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                modifier = Modifier.size(48.dp).testTag("now_playing_shuffle"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Shuffle,
                                    contentDescription = stringResource(R.string.lbl_shuffle),
                                )
                            }

                        val playCorner by
                            animateDpAsState(
                                targetValue = if (playbackState.isPlaying) 22.dp else 36.dp,
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                                label = "m3_play_corner",
                            )
                        val playWidth by
                            animateDpAsState(
                                targetValue = if (playbackState.isPlaying) 90.dp else 70.dp,
                                animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMediumLow),
                                label = "m3_play_width",
                            )

                        FilledTonalIconButton(
                                onClick = { viewModel.skipToPrevious() },
                                shape = CircleShape,
                                modifier = Modifier.size(56.dp).testTag("now_playing_prev"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.SkipPrevious,
                                    contentDescription = stringResource(R.string.cd_previous),
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            FilledIconButton(
                                onClick = { viewModel.togglePlayPause() },
                                shape = RoundedCornerShape(playCorner),
                                modifier = Modifier.size(width = playWidth, height = 70.dp).testTag("now_playing_play_pause"),
                            ) {
                                AuxioThemedIcon(
                                    icon =
                                        if (playbackState.isPlaying) AuxioIcon.Pause
                                        else AuxioIcon.Play,
                                    contentDescription =
                                        stringResource(
                                            if (playbackState.isPlaying) R.string.cd_pause
                                            else R.string.lbl_play,
                                        ),
                                    modifier = Modifier.size(34.dp),
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { viewModel.skipToNext() },
                                shape = CircleShape,
                                modifier = Modifier.size(56.dp).testTag("now_playing_next"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.SkipNext,
                                    contentDescription = stringResource(R.string.cd_next),
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                        FilledTonalIconToggleButton(
                                checked = playbackState.repeatMode != RepeatModeState.OFF,
                                onCheckedChange = { viewModel.cycleRepeatMode() },
                                colors =
                                    IconButtonDefaults.filledTonalIconToggleButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                modifier = Modifier.size(48.dp).testTag("now_playing_repeat"),
                            ) {
                                AuxioThemedIcon(
                                    icon =
                                        if (playbackState.repeatMode == RepeatModeState.ONE) {
                                            AuxioIcon.RepeatOne
                                        } else {
                                            AuxioIcon.Repeat
                                        },
                                    contentDescription = stringResource(R.string.lbl_repeat),
                                )
                            }
                    }

                    // Secondary actions: floating Liquid Glass capsule, M3 tonal pill, or calm sketched trio
                    val isFavorite = song.id in favoriteIds
                    Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 2.dp,
                            modifier = Modifier.padding(top = AuxioSpace.sm),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs),
                                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.lg),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalIconToggleButton(
                                    checked = isFavorite,
                                    onCheckedChange = { viewModel.toggleFavorite(song.id) },
                                    colors =
                                        IconButtonDefaults.filledTonalIconToggleButtonColors(
                                            containerColor = Color.Transparent,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    modifier = Modifier.size(48.dp).testTag("now_playing_favorite"),
                                ) {
                                    AuxioThemedIcon(
                                        icon = if (isFavorite) AuxioIcon.Favorite else AuxioIcon.FavoriteBorder,
                                        contentDescription = stringResource(R.string.lbl_favorites),
                                    )
                                }
                                FilledTonalIconToggleButton(
                                    checked = sleepTimerRemainingSec > 0L,
                                    onCheckedChange = { viewModel.openSheet(ActiveSheet.SleepTimer) },
                                    colors =
                                        IconButtonDefaults.filledTonalIconToggleButtonColors(
                                            containerColor = Color.Transparent,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    modifier = Modifier.size(48.dp).testTag("now_playing_sleep_timer"),
                                ) {
                                    AuxioThemedIcon(
                                        icon = AuxioIcon.Timer,
                                        contentDescription = stringResource(R.string.lbl_sleep_timer),
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.openSheet(ActiveSheet.AddToPlaylist(listOf(song))) },
                                    modifier = Modifier.size(48.dp).testTag("now_playing_add_playlist"),
                                ) {
                                    AuxioThemedIcon(
                                        icon = AuxioIcon.PlaylistAdd,
                                        contentDescription = stringResource(R.string.lbl_playlist_add),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    if (sleepTimerRemainingSec > 0L || playbackState.playbackSpeed != 1.0f) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (sleepTimerRemainingSec > 0L) {
                                InkletBadge(
                                    text =
                                        "${stringResource(R.string.lbl_sleep_timer)}: ${formatDuration(sleepTimerRemainingSec * 1000L)}",
                                    seed = 738,
                                )
                            }
                            if (playbackState.playbackSpeed != 1.0f) {
                                InkletBadge(
                                    text =
                                        String.format(
                                            java.util.Locale.getDefault(),
                                            "%.2gx",
                                            playbackState.playbackSpeed,
                                        ),
                                    seed = 739,
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        }
    }
    }
}

@Composable
fun QueueScreen(
    playbackState: PlaybackState,
    viewModel: AuxioViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val density = LocalDensity.current
    val view = LocalView.current
    val visualStyle = LocalAppVisualStyle.current
    val isLiquid = visualStyle == AppVisualStyle.LIQUID_GLASS
    val isBlur = visualStyle == AppVisualStyle.BLUR_THEME
    val queueLiquidState = if (isLiquid) rememberLayerBackdrop() else null
    val rowStepPx = remember(density) { with(density) { 68.dp.toPx() } }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    CompositionLocalProvider(
        LocalLiquidState provides (queueLiquidState ?: LocalLiquidState.current),
    ) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (isBlur) {
                com.example.ui.theme.BlurFloatingTopBarScaffold(
                    topBar = { haze ->
                        AuxioTopBar(
                            title = stringResource(R.string.lbl_queue),
                            subtitle = stringResource(R.string.fmt_song_count, playbackState.queue.size),
                            showBack = true,
                            blurHazeStateOverride = haze,
                            onBack = onClose,
                            actions = {
                                if (playbackState.queue.isNotEmpty()) {
                                    InkletIconButton(
                                        onClick = { viewModel.clearQueue() },
                                        variant = InkletVariant.Outline,
                                        modifier = Modifier.testTag("queue_clear_button"),
                                    ) {
                                        AuxioThemedIcon(
                                            icon = AuxioIcon.DeleteSweep,
                                            contentDescription = stringResource(R.string.lbl_clear_queue),
                                        )
                                    }
                                }
                            },
                        )
                    },
                ) { topPad ->
                    if (playbackState.queue.isEmpty()) {
                        InkStateMessage(
                            title = stringResource(R.string.empty_queue_title),
                            description = stringResource(R.string.empty_queue_desc),
                            modifier = Modifier.fillMaxSize().padding(top = topPad),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                            contentPadding = PaddingValues(start = AuxioSpace.md, end = AuxioSpace.md, top = AuxioSpace.md + topPad, bottom = AuxioSpace.md),
                            verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            itemsIndexed(
                                items = playbackState.queue,
                                key = { index, song -> "${song.id}_$index" },
                            ) { index, song ->
                                val isCurrent = index == playbackState.currentIndex
                                val isDragging = index == draggingIndex
                                val offsetY = if (isDragging) dragOffsetY.roundToInt() else 0
                                val rowModifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 2f else 0f)
                                        .offset { IntOffset(0, offsetY) }
                                        .clip(RoundedCornerShape(AuxioRadius.md))
                                        .clickable { viewModel.skipToQueueIndex(index) }
                                        .testTag("queue_item_$index")
                                InkletCard(
                                    modifier = rowModifier,
                                    containerColor =
                                        if (isCurrent) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surface,
                                    ink =
                                        if (isCurrent || isDragging) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                    cornerRadius = AuxioRadius.md,
                                    seed = song.id.hashCode() + index,
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                                    ) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .size(48.dp)
                                                    .pointerInput(index, playbackState.queue.size) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = {
                                                                draggingIndex = index
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragEnd = {
                                                                draggingIndex = -1
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragCancel = {
                                                                draggingIndex = -1
                                                                dragOffsetY = 0f
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetY += dragAmount.y
                                                                val steps = (dragOffsetY / rowStepPx).toInt()
                                                                if (steps != 0) {
                                                                    val from = draggingIndex
                                                                    val to =
                                                                        (from + steps).coerceIn(
                                                                            0,
                                                                            playbackState.queue.lastIndex,
                                                                        )
                                                                    if (from != to && from >= 0) {
                                                                        viewModel.moveQueueItem(from, to)
                                                                        draggingIndex = to
                                                                        dragOffsetY -= steps * rowStepPx
                                                                    }
                                                                }
                                                            },
                                                        )
                                                    },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AuxioThemedIcon(
                                                icon = AuxioIcon.DragHandle,
                                                contentDescription = stringResource(R.string.cd_drag_reorder),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${song.artist} • ${formatDuration(song.durationMs)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (isCurrent) {
                                            ChalkMiniEqualizer(isPlaying = playbackState.isPlaying)
                                            InkletBadge(
                                                text = stringResource(R.string.lbl_now_playing_short),
                                                color = MaterialTheme.colorScheme.primary,
                                                scribble = false,
                                                seed = 755,
                                            )
                                        }
                                        InkletIconButton(
                                            onClick = { viewModel.removeQueueItem(index) },
                                            variant = InkletVariant.Outline,
                                            modifier = Modifier.testTag("queue_remove_$index"),
                                        ) {
                                            AuxioThemedIcon(
                                                icon = AuxioIcon.Close,
                                                contentDescription = stringResource(R.string.lbl_delete),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
            Box(modifier = Modifier.fillMaxSize()) {
                if (visualStyle == AppVisualStyle.NOTHING_OS) {
                    NothingDotBackdrop(modifier = Modifier.fillMaxSize())
                }
                if (isLiquid && queueLiquidState != null) {
                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    LiquidGlassBackdropCanvas(
                        isDark = isDark,
                        phaseProvider = { 0.7f },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .layerBackdrop(queueLiquidState),
                    )
                }

                Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                    AuxioTopBar(
                        title = stringResource(R.string.lbl_queue),
                        subtitle = stringResource(R.string.fmt_song_count, playbackState.queue.size),
                        showBack = true,
                        onBack = onClose,
                        actions = {
                            if (playbackState.queue.isNotEmpty()) {
                                InkletIconButton(
                                    onClick = { viewModel.clearQueue() },
                                    variant = InkletVariant.Outline,
                                    modifier = Modifier.testTag("queue_clear_button"),
                                ) {
                                    AuxioThemedIcon(
                                        icon = AuxioIcon.DeleteSweep,
                                        contentDescription = stringResource(R.string.lbl_clear_queue),
                                    )
                                }
                            }
                        },
                    )

                    if (playbackState.queue.isEmpty()) {
                        InkStateMessage(
                            title = stringResource(R.string.empty_queue_title),
                            description = stringResource(R.string.empty_queue_desc),
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(AuxioSpace.md),
                            verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            itemsIndexed(
                                items = playbackState.queue,
                                key = { index, song -> "${song.id}_$index" },
                            ) { index, song ->
                                val isCurrent = index == playbackState.currentIndex
                                val isDragging = index == draggingIndex
                                val offsetY = if (isDragging) dragOffsetY.roundToInt() else 0
                                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                                var focalPoint by remember { mutableStateOf(Offset(0.5f, 0.5f)) }

                                val rowModifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 2f else 0f)
                                        .offset { IntOffset(0, offsetY) }
                                        .then(
                                            if (isLiquid) {
                                                Modifier
                                                    .liquidTouchPointTracker { focalPoint = it }
                                                    .graphicsLayer {
                                                        if (isDragging) {
                                                            scaleX = 1.025f
                                                            scaleY = 1.025f
                                                            rotationZ = 1.2f
                                                        }
                                                    }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clip(RoundedCornerShape(if (isLiquid) 20.dp else AuxioRadius.md))
                                        .clickable {
                                            if (isLiquid) LiquidGlassHaptics.tap(view)
                                            viewModel.skipToQueueIndex(index)
                                        }
                                        .testTag("queue_item_$index")

                                val rowBody: @Composable () -> Unit = {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                                    ) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .size(48.dp)
                                                    .pointerInput(index, playbackState.queue.size) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = {
                                                                if (isLiquid) LiquidGlassHaptics.snapThreshold(view)
                                                                draggingIndex = index
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragEnd = {
                                                                if (isLiquid) LiquidGlassHaptics.tap(view)
                                                                draggingIndex = -1
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragCancel = {
                                                                draggingIndex = -1
                                                                dragOffsetY = 0f
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetY += dragAmount.y
                                                                val steps = (dragOffsetY / rowStepPx).toInt()
                                                                if (steps != 0) {
                                                                    val from = draggingIndex
                                                                    val to =
                                                                        (from + steps).coerceIn(
                                                                            0,
                                                                            playbackState.queue.lastIndex,
                                                                        )
                                                                    if (from != to && from >= 0) {
                                                                        if (isLiquid) LiquidGlassHaptics.tick(view)
                                                                        viewModel.moveQueueItem(from, to)
                                                                        draggingIndex = to
                                                                        dragOffsetY -= steps * rowStepPx
                                                                    }
                                                                }
                                                            },
                                                        )
                                                    },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AuxioThemedIcon(
                                                icon = AuxioIcon.DragHandle,
                                                contentDescription = stringResource(R.string.cd_drag_reorder),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${song.artist} • ${formatDuration(song.durationMs)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (isCurrent) {
                                            ChalkMiniEqualizer(isPlaying = playbackState.isPlaying)
                                            InkletBadge(
                                                text = stringResource(R.string.lbl_now_playing_short),
                                                color = MaterialTheme.colorScheme.primary,
                                                scribble = false,
                                                seed = 755,
                                            )
                                        }
                                        InkletIconButton(
                                            onClick = {
                                                if (isLiquid) LiquidGlassHaptics.tap(view)
                                                viewModel.removeQueueItem(index)
                                            },
                                            variant = InkletVariant.Outline,
                                            modifier = Modifier.testTag("queue_remove_$index"),
                                        ) {
                                            AuxioThemedIcon(
                                                icon = AuxioIcon.Close,
                                                contentDescription = stringResource(R.string.lbl_delete),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                if (isLiquid) {
                                    val cardShape = RoundedCornerShape(20.dp)
                                    val activeTint =
                                        when {
                                            isDragging ->
                                                if (isDark) Color.White.copy(alpha = 0.24f)
                                                else Color.White.copy(alpha = 0.28f)
                                            isCurrent ->
                                                if (isDark) Color.White.copy(alpha = 0.16f)
                                                else Color.Black.copy(alpha = 0.09f)
                                            else -> null
                                        }
                                    Box(
                                        modifier =
                                            rowModifier.liquidGlass(
                                                shape = cardShape,
                                                preset = if (isDragging) LiquidGlassPreset.BAR else LiquidGlassPreset.CARD,
                                                tintOverride = activeTint,
                                                pressProgress = { if (isDragging) 0.9f else 0f },
                                                focalPoint = { focalPoint },
                                            ),
                                    ) {
                                        rowBody()
                                    }
                                } else {
                                    InkletCard(
                                        modifier = rowModifier,
                                        containerColor =
                                            if (isCurrent) MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                        ink =
                                            if (isCurrent || isDragging) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                        cornerRadius = AuxioRadius.md,
                                        seed = song.id.hashCode() + index,
                                    ) {
                                        rowBody()
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
