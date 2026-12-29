package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlaybackState
import com.example.data.RepeatModeState
import com.example.data.Song
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.components.ChalkVinylStage
import com.example.ui.components.ChalkWaveformRibbon
import com.example.ui.components.InkCoverArt
import com.example.ui.theme.AdaptiveBadge as InkletBadge
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.LiquidGlassBackdropCanvas
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LiquidGlassMotion
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidSquish
import com.example.ui.theme.liquidTouchPointTracker
import com.example.ui.theme.rememberLiquidPressProgress
import com.example.ui.theme.rememberLiquidSurfacePhase
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Apple iOS 26 Music Now Playing layout driven strictly by Kyant0/AndroidLiquidGlass
 * with living water-physics animations:
 * - Subtle drifting optical studio caustics inside `.layerBackdrop()`
 * - Touch-tiltable artwork with spring water rebound
 * - Magnifying droplet water scrubber sliding smoothly over the track & timestamps
 * - Jelly-squish `DROPLENS` transport droplets & breathing floating utility capsule
 */
@Composable
fun AppleLiquidNowPlayingScreen(
    song: Song,
    playbackState: PlaybackState,
    favoriteIds: Set<Long>,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    liquidState: LayerBackdrop,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val isFavorite = song.id in favoriteIds

    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableFloatStateOf(0f) }
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val sliderValue =
        if (isSeeking) seekPosition
        else (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val waterPhase = rememberLiquidSurfacePhase(active = playbackState.isPlaying, periodMillis = 4600)
    val artScaleState =
        animateFloatAsState(
            targetValue = if (playbackState.isPlaying) 1f else 0.88f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
            label = "apple_art_scale",
        )

    // Interactive artwork 3D liquid tilt + spring snap-back
    val artScope = rememberCoroutineScope()
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }

    // Sheet swipe-down rubber-band dismissal state
    val dismissOffsetY = remember { Animatable(0f) }

    // Smooth droplet icon springs when toggled (zero snapTo frame drop)
    val playIconPop =
        animateFloatAsState(
            targetValue = if (playbackState.isPlaying) 1.06f else 1f,
            animationSpec = LiquidGlassMotion.dropletSpring(),
            label = "apple_play_icon_scale",
        )
    val favIconPop =
        animateFloatAsState(
            targetValue = if (isFavorite) 1.12f else 1f,
            animationSpec = LiquidGlassMotion.dropletSpring(),
            label = "apple_fav_icon_scale",
        )

    val activeTint =
        if (isDark) Color.White.copy(alpha = 0.22f)
        else Color.White.copy(alpha = 0.26f)

    val scrubberLiquidState = rememberLayerBackdrop()

    Surface(
        modifier =
            modifier
                .fillMaxSize()
                .graphicsLayer {
                    val dy = dismissOffsetY.value.coerceAtLeast(0f)
                    translationY = dy
                    val shrink = (dy / 1600f).coerceIn(0f, 0.10f)
                    scaleX = 1f - shrink
                    scaleY = 1f - shrink
                    alpha = (1f - dy / 950f).coerceIn(0.45f, 1f)
                },
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Luminous Apple-style periwinkle/indigo optical backdrop tagged as .layerBackdrop(liquidState)
            LiquidGlassBackdropCanvas(
                isDark = isDark,
                phaseProvider = { waterPhase?.value ?: 0.6f },
                modifier =
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(liquidState),
            )

            BoxWithConstraints(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
            ) {
                val minScreenH = maxHeight
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = minScreenH)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Interactive Apple sheet dismiss grabber (tap OR swipe down to close)
                    val grabberInteraction = remember { MutableInteractionSource() }
                    val grabberPress = rememberLiquidPressProgress(grabberInteraction)
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { LiquidGlassHaptics.tap(view) },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            artScope.launch {
                                                dismissOffsetY.snapTo(
                                                    (dismissOffsetY.value + dragAmount).coerceIn(0f, 540f),
                                                )
                                            }
                                        },
                                        onDragEnd = {
                                            if (dismissOffsetY.value > 110.dp.toPx()) {
                                                LiquidGlassHaptics.snapThreshold(view)
                                                onClose()
                                            } else {
                                                artScope.launch {
                                                    dismissOffsetY.animateTo(0f, LiquidGlassMotion.snapReboundSpring())
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            artScope.launch {
                                                dismissOffsetY.animateTo(0f, LiquidGlassMotion.snapReboundSpring())
                                            }
                                        },
                                    )
                                }
                                .clickable(
                                    interactionSource = grabberInteraction,
                                    indication = null,
                                    onClick = {
                                        LiquidGlassHaptics.tap(view)
                                        onClose()
                                    },
                                )
                                .testTag("topbar_back_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .width(42.dp)
                                    .height(5.dp)
                                    .graphicsLayer {
                                        val g = grabberPress.value
                                        val pull = (dismissOffsetY.value / 180f).coerceIn(0f, 0.35f)
                                        scaleX = 1f + g * 0.25f + pull
                                        scaleY = 1f - g * 0.15f
                                    }
                                    .clip(CircleShape)
                                    .background(onBg.copy(alpha = if (isDark) 0.32f else 0.24f)),
                        )
                    }

                    Spacer(modifier = Modifier.weight(0.55f).heightIn(min = 10.dp))

                    // Interactive 3D tiltable Apple artwork tagged as .layerBackdrop() source + live specular sweep
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = 356.dp)
                                .aspectRatio(1f)
                                .pointerInput(song.id) {
                                    detectDragGestures(
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            artScope.launch {
                                                tiltX.snapTo((tiltX.value + dragAmount.x * 0.08f).coerceIn(-12f, 12f))
                                                tiltY.snapTo((tiltY.value - dragAmount.y * 0.08f).coerceIn(-12f, 12f))
                                            }
                                        },
                                        onDragEnd = {
                                            if (abs(tiltX.value) > 4f || abs(tiltY.value) > 4f) {
                                                LiquidGlassHaptics.snapThreshold(view)
                                            }
                                            artScope.launch {
                                                tiltX.animateTo(0f, LiquidGlassMotion.dropletSpring())
                                            }
                                            artScope.launch {
                                                tiltY.animateTo(0f, LiquidGlassMotion.dropletSpring())
                                            }
                                        },
                                        onDragCancel = {
                                            artScope.launch {
                                                tiltX.animateTo(0f, LiquidGlassMotion.dropletSpring())
                                            }
                                            artScope.launch {
                                                tiltY.animateTo(0f, LiquidGlassMotion.dropletSpring())
                                            }
                                        },
                                    )
                                }
                                .graphicsLayer {
                                    val s = artScaleState.value
                                    val wp = waterPhase?.value ?: 0f
                                    val gentleFloat = if (waterPhase != null) sin(wp) * 2.dp.toPx() else 0f
                                    scaleX = s
                                    scaleY = s
                                    translationY = gentleFloat
                                    rotationY = tiltX.value
                                    rotationX = tiltY.value
                                    cameraDistance = 16f * density
                                }
                                .layerBackdrop(liquidState),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artShape = RoundedCornerShape(22.dp)
                        InkCoverArt(
                            uri = song.albumArtUri,
                            contentDescription = song.album,
                            seed = song.id.hashCode(),
                            round = false,
                            cornerRadius = 22.dp,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .clip(artShape)
                                    .drawWithContent {
                                        drawContent()
                                        val tx = tiltX.value / 12f
                                        val ty = tiltY.value / 12f
                                        val tiltMag = ((abs(tx) + abs(ty)) * 0.5f).coerceIn(0f, 1f)
                                        if (tiltMag > 0.02f) {
                                            val cx = size.width * (0.5f + tx * 0.35f)
                                            val cy = size.height * (0.4f - ty * 0.35f)
                                            drawCircle(
                                                brush =
                                                    Brush.radialGradient(
                                                        colors =
                                                            listOf(
                                                                Color.White.copy(alpha = 0.24f * tiltMag),
                                                                Color.Transparent,
                                                            ),
                                                        center = Offset(cx, cy),
                                                        radius = size.maxDimension * 0.65f,
                                                    ),
                                                radius = size.maxDimension * 0.65f,
                                                center = Offset(cx, cy),
                                            )
                                        }
                                    },
                        )
                    }

                    Spacer(modifier = Modifier.weight(0.75f).heightIn(min = 20.dp))

                    // Title & artist row with trailing fluid DROPLENS favorite & info buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = onBg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                                color = secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        val favInteraction = remember { MutableInteractionSource() }
                        val favPress = rememberLiquidPressProgress(favInteraction)
                        var favFocal by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
                        IconToggleButton(
                            checked = isFavorite,
                            onCheckedChange = { next ->
                                LiquidGlassHaptics.toggle(view, next)
                                viewModel.toggleFavorite(song.id)
                            },
                            interactionSource = favInteraction,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .liquidTouchPointTracker { favFocal = it }
                                    .liquidSquish(
                                        pressProgress = { favPress.value },
                                        amplitude = 0.14f,
                                        breathPhase = waterPhase?.let { s -> { s.value } },
                                        breathAmplitude = 0.015f,
                                        tiltFocal = { favFocal },
                                        tiltDegrees = 6f,
                                    )
                                    .liquidGlass(
                                        shape = CircleShape,
                                        preset = LiquidGlassPreset.DROPLENS,
                                        tintOverride = if (isFavorite) activeTint else null,
                                        stateOverride = liquidState,
                                        pressProgress = { favPress.value },
                                        fluidPhase = waterPhase?.let { s -> { s.value } },
                                        focalPoint = { favFocal },
                                    )
                                    .testTag("now_playing_favorite"),
                        ) {
                            AuxioThemedIcon(
                                icon = if (isFavorite) AuxioIcon.Favorite else AuxioIcon.FavoriteBorder,
                                contentDescription = stringResource(R.string.lbl_favorites),
                                tint = if (isFavorite) onBg else secondary,
                                modifier =
                                    Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            val b = favIconPop.value
                                            scaleX = b
                                            scaleY = b
                                        },
                            )
                        }

                        val infoInteraction = remember { MutableInteractionSource() }
                        val infoPress = rememberLiquidPressProgress(infoInteraction)
                        var infoFocal by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
                        IconButton(
                            onClick = {
                                LiquidGlassHaptics.tap(view)
                                viewModel.openSheet(ActiveSheet.SongDetail(song))
                            },
                            interactionSource = infoInteraction,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .liquidTouchPointTracker { infoFocal = it }
                                    .liquidSquish(
                                        pressProgress = { infoPress.value },
                                        amplitude = 0.14f,
                                        tiltFocal = { infoFocal },
                                        tiltDegrees = 6f,
                                    )
                                    .liquidGlass(
                                        shape = CircleShape,
                                        preset = LiquidGlassPreset.DROPLENS,
                                        stateOverride = liquidState,
                                        pressProgress = { infoPress.value },
                                        focalPoint = { infoFocal },
                                    )
                                    .testTag("now_playing_info"),
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.Info,
                                contentDescription = stringResource(R.string.lbl_details),
                                tint = secondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Apple iOS 26 Magnifying Liquid Water Scrubber
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        AppleLiquidWaterScrubber(
                            progress = sliderValue,
                            positionText =
                                formatDuration(
                                    if (isSeeking) (seekPosition * durationMs).toLong()
                                    else playbackState.positionMs,
                                ),
                            durationText = formatDuration(playbackState.durationMs),
                            onSeek = { value ->
                                isSeeking = true
                                seekPosition = value
                            },
                            onSeekFinished = {
                                viewModel.seekTo((seekPosition * durationMs).toLong())
                                isSeeking = false
                            },
                            trackColor = onBg.copy(alpha = if (isDark) 0.22f else 0.16f),
                            activeColor = onBg,
                            secondaryTextColor = secondary,
                            isDark = isDark,
                            scrubberLiquidState = scrubberLiquidState,
                            modifier = Modifier.fillMaxWidth().testTag("now_playing_slider"),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Fluid water-droplet transport row (DROPLENS with jelly squish & morphing play droplet)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val prevInteraction = remember { MutableInteractionSource() }
                        val prevPress = rememberLiquidPressProgress(prevInteraction)
                        var prevFocal by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
                        Box(
                            modifier =
                                Modifier
                                    .size(60.dp)
                                    .liquidTouchPointTracker { prevFocal = it }
                                    .liquidSquish(
                                        pressProgress = { prevPress.value },
                                        amplitude = 0.14f,
                                        breathPhase = waterPhase?.let { s -> { s.value } },
                                        breathAmplitude = 0.015f,
                                        tiltFocal = { prevFocal },
                                        tiltDegrees = 7f,
                                    )
                                    .liquidGlass(
                                        shape = CircleShape,
                                        preset = LiquidGlassPreset.DROPLENS,
                                        stateOverride = liquidState,
                                        pressProgress = { prevPress.value },
                                        fluidPhase = waterPhase?.let { s -> { s.value } },
                                        focalPoint = { prevFocal },
                                    )
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = prevInteraction,
                                        indication = null,
                                        onClick = {
                                            LiquidGlassHaptics.tap(view)
                                            viewModel.skipToPrevious()
                                        },
                                    )
                                    .testTag("now_playing_prev"),
                            contentAlignment = Alignment.Center,
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous),
                                tint = onBg,
                                modifier = Modifier.size(32.dp),
                            )
                        }

                        val playInteraction = remember { MutableInteractionSource() }
                        val playPress = rememberLiquidPressProgress(playInteraction)
                        var playFocal by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
                        val playWidth by
                            animateDpAsState(
                                targetValue = if (playbackState.isPlaying) 92.dp else 76.dp,
                                animationSpec = spring(dampingRatio = 0.48f, stiffness = 380f),
                                label = "apple_play_width",
                            )
                        val playShape = RoundedCornerShape(38.dp)
                        Box(
                            modifier =
                                Modifier
                                    .size(width = playWidth, height = 74.dp)
                                    .liquidTouchPointTracker { playFocal = it }
                                    .liquidSquish(
                                        pressProgress = { playPress.value },
                                        amplitude = 0.14f,
                                        breathPhase = waterPhase?.let { s -> { s.value } },
                                        breathAmplitude = 0.025f,
                                        tiltFocal = { playFocal },
                                        tiltDegrees = 7f,
                                    )
                                    .liquidGlass(
                                        shape = playShape,
                                        preset = LiquidGlassPreset.DROPLENS,
                                        tintOverride = activeTint,
                                        stateOverride = liquidState,
                                        pressProgress = { playPress.value },
                                        fluidPhase = waterPhase?.let { s -> { s.value } },
                                        focalPoint = { playFocal },
                                    )
                                    .clip(playShape)
                                    .clickable(
                                        interactionSource = playInteraction,
                                        indication = null,
                                        onClick = {
                                            LiquidGlassHaptics.toggle(view, !playbackState.isPlaying)
                                            viewModel.togglePlayPause()
                                        },
                                    )
                                    .testTag("now_playing_play_pause"),
                            contentAlignment = Alignment.Center,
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
                                tint = onBg,
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .graphicsLayer {
                                            val b = playIconPop.value
                                            scaleX = b
                                            scaleY = b
                                        },
                            )
                        }

                        val nextInteraction = remember { MutableInteractionSource() }
                        val nextPress = rememberLiquidPressProgress(nextInteraction)
                        var nextFocal by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
                        Box(
                            modifier =
                                Modifier
                                    .size(60.dp)
                                    .liquidTouchPointTracker { nextFocal = it }
                                    .liquidSquish(
                                        pressProgress = { nextPress.value },
                                        amplitude = 0.14f,
                                        breathPhase = waterPhase?.let { s -> { s.value } },
                                        breathAmplitude = 0.015f,
                                        tiltFocal = { nextFocal },
                                        tiltDegrees = 7f,
                                    )
                                    .liquidGlass(
                                        shape = CircleShape,
                                        preset = LiquidGlassPreset.DROPLENS,
                                        stateOverride = liquidState,
                                        pressProgress = { nextPress.value },
                                        fluidPhase = waterPhase?.let { s -> { s.value } },
                                        focalPoint = { nextFocal },
                                    )
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = nextInteraction,
                                        indication = null,
                                        onClick = {
                                            LiquidGlassHaptics.tap(view)
                                            viewModel.skipToNext()
                                        },
                                    )
                                    .testTag("now_playing_next"),
                            contentAlignment = Alignment.Center,
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.SkipNext,
                                contentDescription = stringResource(R.string.cd_next),
                                tint = onBg,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(0.85f).heightIn(min = 20.dp))

                    if (sleepTimerRemainingSec > 0L || playbackState.playbackSpeed != 1.0f) {
                        Row(
                            modifier = Modifier.padding(bottom = AuxioSpace.sm),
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
                                            Locale.getDefault(),
                                            "%.2gx",
                                            playbackState.playbackSpeed,
                                        ),
                                    seed = 739,
                                )
                            }
                        }
                    }

                    // Breathing floating Liquid Glass utility capsule powered by FletchMcKee/liquid
                    val capsuleShape = RoundedCornerShape(32.dp)
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .liquidSquish(
                                    pressProgress = { 0f },
                                    breathPhase = waterPhase?.let { s -> { s.value } },
                                    breathAmplitude = 0.008f,
                                )
                                .liquidGlass(
                                    shape = capsuleShape,
                                    preset = LiquidGlassPreset.BAR,
                                    stateOverride = liquidState,
                                    fluidPhase = waterPhase?.let { s -> { s.value } },
                                )
                                .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.xs),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiquidCapsuleToggleIcon(
                            checked = playbackState.shuffleEnabled,
                            onCheckedChange = { viewModel.toggleShuffle() },
                            icon = AuxioIcon.Shuffle,
                            contentDescription = stringResource(R.string.lbl_shuffle),
                            activeTint = activeTint,
                            activeColor = onBg,
                            inactiveColor = secondary,
                            testTag = "now_playing_shuffle",
                        )
                        LiquidCapsuleToggleIcon(
                            checked = sleepTimerRemainingSec > 0L,
                            onCheckedChange = { viewModel.openSheet(ActiveSheet.SleepTimer) },
                            icon = AuxioIcon.Timer,
                            contentDescription = stringResource(R.string.lbl_sleep_timer),
                            activeTint = activeTint,
                            activeColor = onBg,
                            inactiveColor = secondary,
                            testTag = "now_playing_sleep_timer",
                        )
                        LiquidCapsuleActionIcon(
                            onClick = { viewModel.openSheet(ActiveSheet.AddToPlaylist(listOf(song))) },
                            icon = AuxioIcon.PlaylistAdd,
                            contentDescription = stringResource(R.string.lbl_playlist_add),
                            tint = secondary,
                            testTag = "now_playing_add_playlist",
                        )
                        LiquidCapsuleToggleIcon(
                            checked = playbackState.repeatMode != RepeatModeState.OFF,
                            onCheckedChange = { viewModel.cycleRepeatMode() },
                            icon =
                                if (playbackState.repeatMode == RepeatModeState.ONE) {
                                    AuxioIcon.RepeatOne
                                } else {
                                    AuxioIcon.Repeat
                                },
                            contentDescription = stringResource(R.string.lbl_repeat),
                            activeTint = activeTint,
                            activeColor = onBg,
                            inactiveColor = secondary,
                            testTag = "now_playing_repeat",
                        )
                        LiquidCapsuleActionIcon(
                            onClick = onOpenQueue,
                            icon = AuxioIcon.QueueMusic,
                            contentDescription = stringResource(R.string.lbl_queue),
                            tint = secondary,
                            testTag = "now_playing_queue_button",
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun LiquidCapsuleToggleIcon(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: AuxioIcon,
    contentDescription: String,
    activeTint: Color,
    activeColor: Color,
    inactiveColor: Color,
    testTag: String,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressProgress = rememberLiquidPressProgress(interactionSource)
    val pop =
        animateFloatAsState(
            targetValue = if (checked) 1.08f else 1f,
            animationSpec = LiquidGlassMotion.dropletSpring(),
            label = "capsule_toggle_scale",
        )
    IconToggleButton(
        checked = checked,
        onCheckedChange = { next ->
            LiquidGlassHaptics.toggle(view, next)
            onCheckedChange(next)
        },
        interactionSource = interactionSource,
        modifier =
            Modifier
                .size(48.dp)
                .graphicsLayer {
                    val p = pressProgress.value
                    val b = pop.value
                    scaleX = b * (1f + p * 0.12f)
                    scaleY = b * (1f - p * 0.14f)
                }
                .then(
                    if (checked) Modifier.clip(CircleShape).background(activeTint)
                    else Modifier,
                )
                .testTag(testTag),
    ) {
        AuxioThemedIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = if (checked) activeColor else inactiveColor,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun LiquidCapsuleActionIcon(
    onClick: () -> Unit,
    icon: AuxioIcon,
    contentDescription: String,
    tint: Color,
    testTag: String,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressProgress = rememberLiquidPressProgress(interactionSource)
    IconButton(
        onClick = {
            LiquidGlassHaptics.tap(view)
            onClick()
        },
        interactionSource = interactionSource,
        modifier =
            Modifier
                .size(48.dp)
                .liquidSquish(pressProgress = { pressProgress.value }, amplitude = 0.14f)
                .testTag(testTag),
    ) {
        AuxioThemedIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun AppleLiquidWaterScrubber(
    progress: Float,
    positionText: String,
    durationText: String,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    trackColor: Color,
    activeColor: Color,
    secondaryTextColor: Color,
    isDark: Boolean,
    scrubberLiquidState: LayerBackdrop,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var dragging by remember { mutableStateOf(false) }
    var lastHapticBucket by remember { mutableStateOf(-1) }
    val bloomState =
        animateFloatAsState(
            targetValue = if (dragging) 1f else 0f,
            animationSpec = LiquidGlassMotion.dropletSpring(),
            label = "water_scrubber_bloom",
        )
    val currentProgress by rememberUpdatedState(progress.coerceIn(0f, 1f))
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnSeekFinished by rememberUpdatedState(onSeekFinished)

    BoxWithConstraints(
        modifier =
            modifier
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        LiquidGlassHaptics.tap(view)
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        currentOnSeek(frac)
                        currentOnSeekFinished()
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            LiquidGlassHaptics.tap(view)
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            lastHapticBucket = (frac * 20f).toInt()
                            currentOnSeek(frac)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val bucket = (frac * 20f).toInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                LiquidGlassHaptics.tick(view)
                            }
                            currentOnSeek(frac)
                        },
                        onDragEnd = {
                            dragging = false
                            lastHapticBucket = -1
                            LiquidGlassHaptics.tap(view)
                            currentOnSeekFinished()
                        },
                        onDragCancel = {
                            dragging = false
                            lastHapticBucket = -1
                            currentOnSeekFinished()
                        },
                    )
                },
    ) {
        val totalW = maxWidth
        // Liquefiable source layer: scrubber track + time labels
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .layerBackdrop(scrubberLiquidState),
        ) {
            Canvas(
                modifier = Modifier.fillMaxWidth().height(26.dp),
            ) {
                val bloom = bloomState.value
                val barH = (6.dp + (bloom * 5f).dp).toPx()
                val cy = size.height / 2f
                val r = barH / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, cy - r),
                    size = Size(size.width, barH),
                    cornerRadius = CornerRadius(r, r),
                )
                val fillW = (size.width * currentProgress).coerceAtLeast(barH)
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - r),
                    size = Size(fillW.coerceAtMost(size.width), barH),
                    cornerRadius = CornerRadius(r, r),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = positionText,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryTextColor,
                )
                Text(
                    text = durationText,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryTextColor,
                )
            }
        }

        // Crystal-clear magnifying water-droplet lens: subtle bead aligned cleanly to 0%..100% at rest,
        // blooming into a full magnifying lens while dragging.
        val b = bloomState.value
        val dropW = 34.dp + (34.dp * b)
        val dropH = 20.dp + (16.dp * b)
        val xOffset = ((totalW - dropW) * currentProgress).coerceIn(0.dp, (totalW - dropW).coerceAtLeast(0.dp))
        val dropShape = remember { RoundedCornerShape(22.dp) }
        Box(
            modifier =
                Modifier
                    .offset(x = xOffset, y = 3.dp - (8.dp * b))
                    .size(width = dropW, height = dropH)
                    .graphicsLayer {
                        alpha = 0.94f + b * 0.06f
                    }
                    .liquidGlass(
                        shape = dropShape,
                        preset = LiquidGlassPreset.DROPLENS,
                        tintOverride =
                            if (isDark) Color.White.copy(alpha = 0.14f)
                            else Color.White.copy(alpha = 0.18f),
                        stateOverride = scrubberLiquidState,
                        pressProgress = { 0.25f + b * 0.95f },
                    ),
        )
    }
}

/**
 * Unconventional, asymmetric editorial chalkboard/vinyl-poster Now Playing layout
 * for Chalk / Ink & Paper (`INKLET`) mode:
 * - Freely floating vinyl turntable with live animated swinging tonearm (zero square box)
 * - Start-aligned oversized serif typography + compact duration stamp
 * - Flowing double chalk wave scrubber
 * - Borderless minimalist transport (zero wireframe circles!) with sculpted focal Play/Pause disc
 * - Notebook footer anchored gracefully at the bottom (zero dead void)
 */
@Composable
fun EditorialInkletNowPlayingBody(
    song: Song,
    playbackState: PlaybackState,
    favoriteIds: Set<Long>,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    modifier: Modifier = Modifier,
) {
    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableFloatStateOf(0f) }
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val sliderValue =
        if (isSeeking) seekPosition
        else (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val contentReveal = remember { Animatable(0f) }
    LaunchedEffect(song.id) {
        contentReveal.snapTo(0f)
        contentReveal.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }

    val onBg = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background
    val softInk = MaterialTheme.colorScheme.onSurfaceVariant
    val ruleInk = MaterialTheme.colorScheme.outlineVariant
    val isFavorite = song.id in favoriteIds

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val minH = maxHeight
        // Subtle chalk corner registration ticks drawn cleanly in the margins
        Canvas(modifier = Modifier.fillMaxSize()) {
            val reveal = contentReveal.value
            val tickLen = 14.dp.toPx() * reveal
            val pad = 16.dp.toPx()
            val c = ruleInk.copy(alpha = 0.55f * reveal)
            // Top-left corner mark
            drawLine(c, Offset(pad, pad), Offset(pad + tickLen, pad), 1.dp.toPx(), StrokeCap.Round)
            drawLine(c, Offset(pad, pad), Offset(pad, pad + tickLen), 1.dp.toPx(), StrokeCap.Round)
            // Bottom-right corner mark
            drawLine(
                c,
                Offset(size.width - pad, size.height - pad),
                Offset(size.width - pad - tickLen, size.height - pad),
                1.dp.toPx(),
                StrokeCap.Round,
            )
            drawLine(
                c,
                Offset(size.width - pad, size.height - pad),
                Offset(size.width - pad, size.height - pad - tickLen),
                1.dp.toPx(),
                StrokeCap.Round,
            )
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minH)
                    .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(0.55f).heightIn(min = 8.dp))

            // Freely floating vinyl turntable with live animated swinging chalk tonearm
            ChalkVinylStage(
                isPlaying = playbackState.isPlaying,
                seed = song.id.hashCode(),
                progress = sliderValue,
                modifier =
                    Modifier
                        .widthIn(max = 334.dp)
                        .fillMaxWidth(0.90f)
                        .aspectRatio(1f),
            ) {
                InkCoverArt(
                    uri = song.albumArtUri,
                    contentDescription = song.album,
                    seed = song.id.hashCode(),
                    round = true,
                    drawStaticTonearm = false,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = AuxioRadius.lg,
                )
            }

            Spacer(modifier = Modifier.weight(0.65f).heightIn(min = 16.dp))

            // Asymmetric editorial serif title + chalk dash artist + compact time stamp
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = contentReveal.value
                            translationY = (1f - contentReveal.value) * 16.dp.toPx()
                        },
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(22.dp)
                                .height(1.5.dp)
                                .background(onBg.copy(alpha = 0.65f)),
                    )
                    Text(
                        text =
                            if (playbackState.isPlaying) {
                                formatDuration(
                                    if (isSeeking) (seekPosition * durationMs).toLong()
                                    else playbackState.positionMs,
                                )
                            } else {
                                formatDuration(playbackState.durationMs)
                            },
                        style = MaterialTheme.typography.labelSmall,
                        color = softInk,
                    )
                }
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = onBg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "—  ${song.artist}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = softInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text =
                            "${
                                formatDuration(
                                    if (isSeeking) (seekPosition * durationMs).toLong()
                                    else playbackState.positionMs,
                                )
                            } / ${formatDuration(playbackState.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = softInk.copy(alpha = 0.85f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Unified flowing double chalk wave scrubber
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Minimalist borderless transport (zero wireframe circle clutter)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconToggleButton(
                        checked = playbackState.shuffleEnabled,
                        onCheckedChange = { viewModel.toggleShuffle() },
                        modifier = Modifier.size(48.dp).testTag("now_playing_shuffle"),
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Shuffle,
                            contentDescription = stringResource(R.string.lbl_shuffle),
                            tint = if (playbackState.shuffleEnabled) onBg else softInk.copy(alpha = 0.65f),
                        )
                    }
                    ChalkActiveDot(visible = playbackState.shuffleEnabled, color = onBg)
                }

                IconButton(
                    onClick = { viewModel.skipToPrevious() },
                    modifier = Modifier.size(56.dp).testTag("now_playing_prev"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = onBg,
                        modifier = Modifier.size(30.dp),
                    )
                }

                // Lone focal sculpture: solid chalk/ink disc framed by a delicate offset chalk ring
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.48f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawArc(
                            color = onBg.copy(alpha = 0.45f),
                            startAngle = -60f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = onBg.copy(alpha = 0.25f),
                            startAngle = 175f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(onBg)
                                .clickable(onClick = { viewModel.togglePlayPause() })
                                .testTag("now_playing_play_pause"),
                        contentAlignment = Alignment.Center,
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
                            tint = bg,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.skipToNext() },
                    modifier = Modifier.size(56.dp).testTag("now_playing_next"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = onBg,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconToggleButton(
                        checked = playbackState.repeatMode != RepeatModeState.OFF,
                        onCheckedChange = { viewModel.cycleRepeatMode() },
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
                            tint =
                                if (playbackState.repeatMode != RepeatModeState.OFF) onBg
                                else softInk.copy(alpha = 0.65f),
                        )
                    }
                    ChalkActiveDot(visible = playbackState.repeatMode != RepeatModeState.OFF, color = onBg)
                }
            }

            Spacer(modifier = Modifier.weight(1f).heightIn(min = 24.dp))

            if (sleepTimerRemainingSec > 0L || playbackState.playbackSpeed != 1.0f) {
                Row(
                    modifier = Modifier.padding(bottom = AuxioSpace.sm),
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
                                    Locale.getDefault(),
                                    "%.2gx",
                                    playbackState.playbackSpeed,
                                ),
                            seed = 739,
                        )
                    }
                }
            }

            // Editorial notebook footer anchored cleanly at the bottom beneath a single chalk line
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(onBg.copy(alpha = 0.16f)),
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = AuxioSpace.sm),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconToggleButton(
                        checked = isFavorite,
                        onCheckedChange = { viewModel.toggleFavorite(song.id) },
                        modifier = Modifier.size(48.dp).testTag("now_playing_favorite"),
                    ) {
                        AuxioThemedIcon(
                            icon = if (isFavorite) AuxioIcon.Favorite else AuxioIcon.FavoriteBorder,
                            contentDescription = stringResource(R.string.lbl_favorites),
                            tint = if (isFavorite) onBg else softInk,
                        )
                    }
                    ChalkActiveDot(visible = isFavorite, color = onBg)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconToggleButton(
                        checked = sleepTimerRemainingSec > 0L,
                        onCheckedChange = { viewModel.openSheet(ActiveSheet.SleepTimer) },
                        modifier = Modifier.size(48.dp).testTag("now_playing_sleep_timer"),
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Timer,
                            contentDescription = stringResource(R.string.lbl_sleep_timer),
                            tint = if (sleepTimerRemainingSec > 0L) onBg else softInk,
                        )
                    }
                    ChalkActiveDot(visible = sleepTimerRemainingSec > 0L, color = onBg)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { viewModel.openSheet(ActiveSheet.AddToPlaylist(listOf(song))) },
                        modifier = Modifier.size(48.dp).testTag("now_playing_add_playlist"),
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.PlaylistAdd,
                            contentDescription = stringResource(R.string.lbl_playlist_add),
                            tint = softInk,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun ChalkActiveDot(
    visible: Boolean,
    color: Color,
) {
    Box(
        modifier =
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (visible) color else Color.Transparent),
    )
}
