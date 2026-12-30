package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.VolumeControlState
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioMotion
import com.example.ui.theme.BlurHaptics
import com.example.ui.theme.BlurSurfaceTier
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.LocalOverlayBlurHazeState
import com.example.ui.theme.LocalOverlayLiquidState
import com.example.ui.theme.adaptiveSurface
import com.example.ui.theme.blurGlassSurface
import com.example.ui.theme.liquidGlass
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

// Track partition geometry: 0..100% takes 40%, then 150%, 200%, 300%, 400% chambers take 15% each.
private const val FRAC_100 = 0.40f
private const val FRAC_150 = 0.55f
private const val FRAC_200 = 0.70f
private const val FRAC_300 = 0.85f

private val DecelerateExpoEasing = AuxioMotion.DecelerateExpo
private val AccelerateExitEasing = AuxioMotion.AccelerateExit

/**
 * Motion-Directed Flagship Stepped Volume & 300% Sonic Boost HUD.
 *
 * Follows LottieFiles Motion Design Skill principles:
 * - Three Pillars: Clear loudness & boost hierarchy (WHY), GPU transform/Canvas motion only (WHAT),
 *   Precision/Energetic Audio personality (HOW).
 * - Asymmetric Timing: Entrance 340ms Decelerate ExpoOut vs Exit 210ms Accelerate EaseIn.
 * - Area-Conserving Squash & Stretch + Boundary Anticipation Kick on 0% / 300% limits.
 * - Multi-layer Follow-Through: Lead spring fill + lagging kinetic energy ribbon + staggered
 *   harmonic equalizer micro-bars that ripple both when rising AND dropping.
 * - Strictly monochrome (White / Gray / Black) in [AppVisualStyle.BLUR_THEME]; radiant amber-to-plasma
 *   boost spectrum in all other themes.
 */
@Composable
fun VolumeBoostOverlay(
    volumeState: VolumeControlState,
    boostFeatureEnabled: Boolean,
    reduceMotion: Boolean,
    onSelectPercent: (Int) -> Unit,
    onHoldOpen: () -> Unit,
    onReleaseHold: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppVisualStyle.current
    val isBlur = style == AppVisualStyle.BLUR_THEME
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isM3 = style == AppVisualStyle.MATERIAL3
    val overlayBlurHazeState = LocalOverlayBlurHazeState.current
    val overlayLiquidState = LocalOverlayLiquidState.current
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val view = LocalView.current

    val targetPercent =
        if (!boostFeatureEnabled) volumeState.systemPercent
        else volumeState.effectivePercent
    val targetProgress =
        remember(volumeState.effectivePercent, volumeState.systemPercent, boostFeatureEnabled) {
            if (!boostFeatureEnabled) {
                (volumeState.systemPercent / 100f).coerceIn(0f, 1f)
            } else {
                percentToTrackFraction(volumeState.effectivePercent)
            }
        }

    // Lead spring + lagging velocity tail so both Volume Up and Volume Down leave a clear kinetic trail
    val animatedFraction by
        animateFloatAsState(
            targetValue = targetProgress,
            animationSpec =
                if (reduceMotion) tween(1)
                else spring(dampingRatio = 0.64f, stiffness = 250f),
            label = "volume_hud_lead",
        )
    val trailingFraction by
        animateFloatAsState(
            targetValue = targetProgress,
            animationSpec =
                if (reduceMotion) tween(1)
                else tween(durationMillis = 410, easing = DecelerateExpoEasing),
            label = "volume_hud_trail",
        )
    val animatedPercent by
        animateIntAsState(
            targetValue = targetPercent,
            animationSpec =
                if (reduceMotion) tween(1)
                else tween(durationMillis = 260, easing = DecelerateExpoEasing),
            label = "volume_hud_percent_roll",
        )

    val isBoosted = targetPercent > 100
    val boostLevelIntensity = ((targetPercent - 100) / 300f).coerceIn(0f, 1f)

    // Continuous harmonic energy shimmer when boosted
    val shimmerPhase =
        if (volumeState.hudVisible && isBoosted && !reduceMotion) {
            val infinite = rememberInfiniteTransition(label = "boost_sonic_wave")
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 1400, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "boost_shimmer_phase",
            ).value
        } else {
            0f
        }

    // Kinetic Motion Director channels: Impulse, Shockwave, Squash/Stretch, Boundary Kick & Entrance Sweep
    var prevEventSeq by remember { mutableIntStateOf(-1) }
    var lastObservedPercent by remember { mutableIntStateOf(targetPercent) }
    var wasHudVisible by remember { mutableStateOf(false) }
    var lastStepDirection by remember { mutableIntStateOf(1) }
    var isDraggingBar by remember { mutableStateOf(false) }

    val impulseAnim = remember { Animatable(0f) }
    val shockwaveAnim = remember { Animatable(1f) }
    val boundaryKickX = remember { Animatable(0f) }
    val speakerRecoilX = remember { Animatable(0f) }
    val entranceSweep = remember { Animatable(1f) }

    LaunchedEffect(volumeState.eventSeq, targetPercent, volumeState.hudVisible) {
        val delta = targetPercent - lastObservedPercent
        val seqChanged = prevEventSeq != volumeState.eventSeq.toInt()
        val justEntered = volumeState.hudVisible && !wasHudVisible
        wasHudVisible = volumeState.hudVisible
        prevEventSeq = volumeState.eventSeq.toInt()
        lastObservedPercent = targetPercent

        if (reduceMotion) {
            entranceSweep.snapTo(1f)
            return@LaunchedEffect
        }
        if (!volumeState.hudVisible) return@LaunchedEffect

        if (justEntered) {
            launch {
                // Follow-through cascade sweep on HUD arrival (LottieFiles Staging & Follow-Through)
                entranceSweep.snapTo(0.22f)
                entranceSweep.animateTo(
                    1f,
                    animationSpec = tween(durationMillis = AuxioMotion.STANDARD_ENTER_MS, easing = DecelerateExpoEasing),
                )
            }
        }

        val dir =
            when {
                delta > 0 -> 1
                delta < 0 -> -1
                volumeState.lastDirection != 0 -> volumeState.lastDirection
                else -> 0
            }
        if (dir != 0) {
            lastStepDirection = dir
        }

        if (delta != 0 || justEntered) {
            launch {
                impulseAnim.snapTo(if (delta != 0) 1f else 0.72f)
                impulseAnim.animateTo(
                    0f,
                    animationSpec = AuxioMotion.energeticSpring(),
                )
            }
            if (dir != 0) {
                launch {
                    // Disney Anticipation: speaker cone briefly recoils opposite wave blast
                    speakerRecoilX.snapTo(-dir * 3.2f)
                    speakerRecoilX.animateTo(
                        0f,
                        animationSpec = spring(dampingRatio = 0.54f, stiffness = 380f),
                    )
                }
            }
            if ((delta > 0 || justEntered) && targetPercent > 100) {
                launch {
                    shockwaveAnim.snapTo(0f)
                    shockwaveAnim.animateTo(
                        1f,
                        animationSpec = tween(durationMillis = 440, easing = DecelerateExpoEasing),
                    )
                }
            }
        } else if (seqChanged && dir != 0) {
            // Hitting 400% ceiling or 0% floor: snappy horizontal boundary rebound
            launch {
                boundaryKickX.snapTo(dir * 7f)
                boundaryKickX.animateTo(
                    0f,
                    animationSpec = spring(dampingRatio = 0.44f, stiffness = 520f),
                )
            }
            launch {
                impulseAnim.snapTo(0.65f)
                impulseAnim.animateTo(0f, AuxioMotion.energeticSpring())
            }
        }
    }

    val effectiveLeadFraction = (animatedFraction * entranceSweep.value).coerceIn(0f, 1f)

    val dragScale by
        animateFloatAsState(
            targetValue = if (isDraggingBar) 1.022f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            label = "hud_drag_scale",
        )

    // Asymmetric Entrance (340ms Decelerate) vs Exit (210ms Accelerate) per LottieFiles Motion Skill
    AnimatedVisibility(
        visible = volumeState.hudVisible,
        enter =
            if (reduceMotion) {
                fadeIn(tween(1))
            } else {
                slideInVertically(
                    animationSpec = tween(durationMillis = 340, easing = DecelerateExpoEasing),
                    initialOffsetY = { -it - 72 },
                ) + fadeIn(tween(240, easing = DecelerateExpoEasing)) +
                    scaleIn(
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
                        initialScale = 0.90f,
                    )
            },
        exit =
            if (reduceMotion) {
                fadeOut(tween(1))
            } else {
                slideOutVertically(
                    animationSpec = tween(durationMillis = 210, easing = AccelerateExitEasing),
                    targetOffsetY = { -it - 72 },
                ) + fadeOut(tween(180, easing = AccelerateExitEasing)) +
                    scaleOut(tween(190, easing = AccelerateExitEasing), targetScale = 0.92f)
            },
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 10.dp, start = 14.dp, end = 14.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val shape = remember { RoundedCornerShape(26.dp) }
            // True area-conserving Squash & Stretch
            val stretchAmount = impulseAnim.value * 0.016f
            val hudScaleX = dragScale * (1f + stretchAmount)
            val hudScaleY = dragScale * (1f - stretchAmount * 0.75f)

            val accentTint by
                animateColorAsState(
                    targetValue =
                        when {
                            isBlur -> MaterialTheme.colorScheme.onSurface
                            targetPercent >= 400 -> if (d >= 0.5f) Color(0xFF1DE9B6) else Color(0xFF00897B)
                            targetPercent >= 300 -> Color(0xFFFF5722)
                            targetPercent >= 200 -> Color(0xFFFF7A00)
                            isBoosted -> Color(0xFFFF9E00)
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    animationSpec = tween(220, easing = DecelerateExpoEasing),
                    label = "hud_accent_tint",
                )

            val content: @Composable () -> Unit = {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Row 1: Kinetic Speaker Cone + Dynamic Mode Label + Boost Multiplier Pill + Rolling Odometer %
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .animateContentSize(
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                                ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedSonicSpeakerIcon(
                            fraction = animatedFraction,
                            isBoosted = isBoosted,
                            boostIntensity = boostLevelIntensity,
                            impulse = impulseAnim.value,
                            recoilX = speakerRecoilX.value,
                            shimmerPhase = shimmerPhase,
                            tint = accentTint,
                        )

                        AnimatedContent(
                            targetState = isBoosted,
                            transitionSpec = {
                                (fadeIn(tween(190, easing = DecelerateExpoEasing)) +
                                    slideInVertically(tween(220, easing = DecelerateExpoEasing)) { it / 2 }) togetherWith
                                    (fadeOut(tween(130, easing = AccelerateExitEasing)) +
                                        slideOutVertically(tween(130, easing = AccelerateExitEasing)) { -it / 2 })
                            },
                            label = "volume_title_mode",
                            modifier = Modifier.weight(1f),
                        ) { boosted ->
                            Text(
                                text =
                                    if (boosted) stringResource(R.string.lbl_volume_boost_active)
                                    else stringResource(R.string.lbl_volume),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }

                        AnimatedVisibility(
                            visible = isBoosted,
                            enter =
                                fadeIn(tween(180, easing = DecelerateExpoEasing)) +
                                    scaleIn(spring(dampingRatio = 0.66f, stiffness = 360f), initialScale = 0.72f),
                            exit =
                                fadeOut(tween(130, easing = AccelerateExitEasing)) +
                                    scaleOut(tween(130, easing = AccelerateExitEasing), targetScale = 0.76f),
                        ) {
                            val tierBucket =
                                when {
                                    targetPercent >= 400 -> 4
                                    targetPercent >= 300 -> 3
                                    targetPercent >= 200 -> 2
                                    else -> 1
                                }
                            val badgeBg by
                                animateColorAsState(
                                    targetValue =
                                        when {
                                            isBlur && tierBucket >= 3 ->
                                                lerp(Color(0xFF141414), Color(0xFFFFFFFF), d)
                                            isBlur && tierBucket == 2 ->
                                                lerp(Color(0x40000000), Color(0x47FFFFFF), d)
                                            isBlur -> lerp(Color(0x22000000), Color(0x2BFFFFFF), d)
                                            tierBucket == 4 -> Color(0xFF00BFA5)
                                            tierBucket == 3 -> Color(0xFFFF4D00)
                                            tierBucket == 2 -> Color(0xFFFF7A00)
                                            else -> Color(0x36FF9800)
                                        },
                                    animationSpec = tween(220, easing = DecelerateExpoEasing),
                                    label = "boost_badge_bg",
                                )
                            val badgeFg by
                                animateColorAsState(
                                    targetValue =
                                        when {
                                            isBlur && tierBucket >= 3 ->
                                                lerp(Color.White, Color.Black, d)
                                            isBlur -> MaterialTheme.colorScheme.onSurface
                                            tierBucket >= 2 -> Color.White
                                            else -> Color(0xFFE65100)
                                        },
                                    animationSpec = tween(220, easing = DecelerateExpoEasing),
                                    label = "boost_badge_fg",
                                )
                            val badgeShape = remember { RoundedCornerShape(10.dp) }
                            val ultraFireBrush =
                                remember {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF00C853), Color(0xFF00B8D4), Color(0xFF2962FF)),
                                    )
                                }
                            Box(
                                modifier =
                                    Modifier
                                        .clip(badgeShape)
                                        .then(
                                            if (!isBlur && tierBucket == 4) Modifier.background(ultraFireBrush)
                                            else Modifier.background(badgeBg),
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                AnimatedContent(
                                    targetState = tierBucket,
                                    transitionSpec = {
                                        val rollDir = if (targetState >= initialState) 1 else -1
                                        (fadeIn(tween(150, easing = DecelerateExpoEasing)) +
                                            slideInVertically(tween(170, easing = DecelerateExpoEasing)) { rollDir * it / 2 }) togetherWith
                                            (fadeOut(tween(100, easing = AccelerateExitEasing)) +
                                                slideOutVertically(tween(100, easing = AccelerateExitEasing)) { -rollDir * it / 2 })
                                    },
                                    label = "boost_badge_tier",
                                ) { tier ->
                                    Text(
                                        text =
                                            when (tier) {
                                                4 -> stringResource(R.string.lbl_volume_boost_ultra)
                                                3 -> stringResource(R.string.lbl_volume_boost_max)
                                                2 -> stringResource(R.string.lbl_volume_boost_turbo)
                                                else -> stringResource(R.string.lbl_volume_boost_tag)
                                            },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeFg,
                                    )
                                }
                            }
                        }

                        // Rolling odometer percentage readout (snappy vertical kick + tabular numerals)
                        AnimatedContent(
                            targetState = animatedPercent,
                            transitionSpec = {
                                val rollDir = if (targetState >= initialState) 1 else -1
                                (fadeIn(tween(110, easing = DecelerateExpoEasing)) +
                                    slideInVertically(tween(130, easing = DecelerateExpoEasing)) {
                                        rollDir * (it / 3)
                                    }) togetherWith
                                    (fadeOut(tween(80, easing = AccelerateExitEasing)) +
                                        slideOutVertically(tween(80, easing = AccelerateExitEasing)) {
                                            -rollDir * (it / 3)
                                        })
                            },
                            label = "odometer_percent",
                            modifier =
                                Modifier
                                    .testTag("volume_boost_percent_label")
                                    .graphicsLayer {
                                        val numPop = 1f + impulseAnim.value * 0.14f
                                        scaleX = numPop
                                        scaleY = numPop
                                    },
                        ) { displayPct ->
                            Text(
                                text = "$displayPct%",
                                style =
                                    MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                color = accentTint,
                            )
                        }
                    }

                    // Keep harmonic reactor gauge & tier steps strictly LTR left-to-right
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        HarmonicReactorVolumeBar(
                            leadFraction = effectiveLeadFraction,
                            trailFraction = trailingFraction,
                            targetFraction = targetProgress,
                            stepDirection = lastStepDirection,
                            impulse = impulseAnim.value,
                            shockwave = shockwaveAnim.value,
                            shimmerPhase = shimmerPhase,
                            isDragging = isDraggingBar,
                            boostFeatureEnabled = boostFeatureEnabled,
                            isBlurTheme = isBlur,
                            darkProgress = d,
                            onDragStateChange = { dragging ->
                                isDraggingBar = dragging
                                if (dragging) onHoldOpen() else onReleaseHold()
                            },
                            onSelectPercent = { pct ->
                                if (isBlur) BlurHaptics.tick(view)
                                onSelectPercent(pct)
                            },
                        )
                        if (boostFeatureEnabled) {
                            SteppedTierPillsRow(
                                activePercent = targetPercent,
                                isBlurTheme = isBlur,
                                darkProgress = d,
                                reduceMotion = reduceMotion,
                                onTapTier = { pct ->
                                    if (isBlur) BlurHaptics.tick(view)
                                    onSelectPercent(pct)
                                    onReleaseHold()
                                },
                            )
                        }
                    }
                }
            }

            val cardModifier =
                Modifier
                    .widthIn(max = 382.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = hudScaleX
                        scaleY = hudScaleY
                        translationX = boundaryKickX.value.dp.toPx()
                    }
                    .testTag("volume_boost_hud")

            when {
                isBlur -> {
                    Box(
                        modifier =
                            cardModifier.blurGlassSurface(
                                shape = shape,
                                tier = BlurSurfaceTier.ELEVATED,
                                hazeStateOverride = overlayBlurHazeState,
                            ),
                    ) {
                        content()
                    }
                }
                isLiquid -> {
                    Box(
                        modifier =
                            cardModifier.liquidGlass(
                                shape = shape,
                                preset = LiquidGlassPreset.BAR,
                                stateOverride = overlayLiquidState,
                            ),
                    ) {
                        content()
                    }
                }
                isM3 -> {
                    Surface(
                        modifier = cardModifier,
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 8.dp,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        content()
                    }
                }
                else -> {
                    Box(
                        modifier =
                            cardModifier.adaptiveSurface(
                                containerColor = MaterialTheme.colorScheme.surface,
                                ink = MaterialTheme.colorScheme.outline,
                                cornerRadius = 26.dp,
                                seed = 9101,
                            ),
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedSonicSpeakerIcon(
    fraction: Float,
    isBoosted: Boolean,
    boostIntensity: Float,
    impulse: Float,
    recoilX: Float,
    shimmerPhase: Float,
    tint: Color,
) {
    Canvas(modifier = Modifier.size(28.dp)) {
        val s = size.minDimension / 24f
        val strokePx = 1.85.dp.toPx()

        // Speaker cone recoils slightly opposite audio wave burst (Disney Anticipation)
        translate(left = recoilX * 0.45f * s) {
            val cone =
                Path().apply {
                    moveTo(3.2f * s, 9.5f * s)
                    lineTo(6.8f * s, 9.5f * s)
                    lineTo(11.4f * s, 5.4f * s)
                    lineTo(11.4f * s, 18.6f * s)
                    lineTo(6.8f * s, 14.5f * s)
                    lineTo(3.2f * s, 14.5f * s)
                    close()
                }
            drawPath(
                path = cone,
                color = tint,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        if (fraction <= 0.01f) {
            drawLine(
                color = tint.copy(alpha = 0.75f),
                start = Offset(15.0f * s, 9.0f * s),
                end = Offset(20.2f * s, 15.0f * s),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tint.copy(alpha = 0.75f),
                start = Offset(20.2f * s, 9.0f * s),
                end = Offset(15.0f * s, 15.0f * s),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
            return@Canvas
        }

        val wavePulse = if (isBoosted) (sin(shimmerPhase * 2f * PI).toFloat() * 0.5f + 0.5f) else 0f
        val arc1Alpha = (fraction * 4.2f).coerceIn(0f, 1f)
        val arc2Alpha = ((fraction - 0.18f) * 3.6f).coerceIn(0f, 1f)
        val arc3Alpha = ((fraction - FRAC_100 + 0.02f) * 3.2f).coerceIn(0f, 1f)
        val arc4Alpha = ((fraction - FRAC_200 + 0.04f) * 3.5f).coerceIn(0f, 1f)

        val expand = impulse * 1.4f * s + wavePulse * boostIntensity * 1.0f * s

        if (arc1Alpha > 0.04f) {
            drawArc(
                color = tint.copy(alpha = arc1Alpha),
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(12.6f * s + expand * 0.15f, 8.8f * s),
                size = Size(3.2f * s, 6.4f * s),
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        if (arc2Alpha > 0.04f) {
            drawArc(
                color = tint.copy(alpha = arc2Alpha),
                startAngle = -46f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(14.3f * s + expand * 0.35f, 6.6f * s),
                size = Size(4.6f * s, 10.8f * s),
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        if (arc3Alpha > 0.04f) {
            drawArc(
                color = tint.copy(alpha = arc3Alpha * (0.78f + 0.22f * wavePulse)),
                startAngle = -50f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(16.0f * s + expand * 0.65f, 4.4f * s),
                size = Size(5.8f * s, 15.2f * s),
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        if (arc4Alpha > 0.04f) {
            drawArc(
                color = tint.copy(alpha = arc4Alpha * (0.55f + 0.45f * wavePulse)),
                startAngle = -54f,
                sweepAngle = 108f,
                useCenter = false,
                topLeft = Offset(17.5f * s + expand, 2.4f * s),
                size = Size(6.8f * s, 19.2f * s),
                style = Stroke(width = strokePx * 0.9f, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun HarmonicReactorVolumeBar(
    leadFraction: Float,
    trailFraction: Float,
    targetFraction: Float,
    stepDirection: Int,
    impulse: Float,
    shockwave: Float,
    shimmerPhase: Float,
    isDragging: Boolean,
    boostFeatureEnabled: Boolean,
    isBlurTheme: Boolean,
    darkProgress: Float,
    onDragStateChange: (Boolean) -> Unit,
    onSelectPercent: (Int) -> Unit,
) {
    val latestSelect by rememberUpdatedState(onSelectPercent)
    val latestDragState by rememberUpdatedState(onDragStateChange)
    val view = LocalView.current
    var lastHapticBucket by remember { mutableIntStateOf(-1) }

    val trackBg =
        if (isBlurTheme) lerp(Color(0x14000000), Color(0x1FFFFFFF), darkProgress)
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val trackBorder =
        if (isBlurTheme) lerp(Color(0x21000000), Color(0x29FFFFFF), darkProgress)
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val unlitBarColor =
        if (isBlurTheme) lerp(Color(0x26000000), Color(0x2EFFFFFF), darkProgress)
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)

    val baseStart =
        if (isBlurTheme) lerp(Color(0xFF424242), Color(0xFFB5B5B5), darkProgress)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
    val baseEnd =
        if (isBlurTheme) lerp(Color(0xFF1E1E1E), Color(0xFFE0E0E0), darkProgress)
        else MaterialTheme.colorScheme.primary

    val boost150Color =
        if (isBlurTheme) lerp(Color(0xFF1A1A1A), Color(0xFFE5E5E5), darkProgress)
        else Color(0xFFFFA726)
    val boost200Color =
        if (isBlurTheme) lerp(Color(0xFF0E0E0E), Color(0xFFF2F2F2), darkProgress)
        else Color(0xFFFF7043)
    val boost300Color =
        if (isBlurTheme) lerp(Color(0xFF050505), Color(0xFFF8F8F8), darkProgress)
        else Color(0xFFFF3D00)
    val boost400Green =
        if (isBlurTheme) lerp(Color(0xFF000000), Color(0xFFFFFFFF), darkProgress)
        else Color(0xFF00E676)
    val boost400Cyan =
        if (isBlurTheme) lerp(Color(0xFF000000), Color(0xFFFFFFFF), darkProgress)
        else Color(0xFF00E5FF)
    val boost400Blue =
        if (isBlurTheme) lerp(Color(0xFF000000), Color(0xFFFFFFFF), darkProgress)
        else Color(0xFF2979FF)

    val cursorGlowColor =
        when {
            isBlurTheme -> lerp(Color(0xFF000000), Color(0xFFFFFFFF), darkProgress)
            targetFraction > FRAC_300 -> Color(0xFF00D6FF)
            targetFraction > FRAC_100 -> Color(0xFFFF6D00)
            else -> MaterialTheme.colorScheme.primary
        }

    fun fractionToPercent(rawFraction: Float): Int {
        val f = rawFraction.coerceIn(0f, 1f)
        if (!boostFeatureEnabled) return (f * 100f).roundToInt().coerceIn(0, 100)
        return when {
            f <= FRAC_100 -> ((f / FRAC_100) * 100f).roundToInt().coerceIn(0, 100)
            f <= (FRAC_100 + FRAC_150) * 0.5f -> 100
            f <= (FRAC_150 + FRAC_200) * 0.5f -> 150
            f <= (FRAC_200 + FRAC_300) * 0.5f -> 200
            f <= (FRAC_300 + 1f) * 0.5f -> 300
            else -> 400
        }
    }

    fun emitStepIfCrossed(pct: Int) {
        val bucket =
            when {
                pct >= 400 -> 14
                pct >= 300 -> 13
                pct >= 200 -> 12
                pct >= 150 -> 11
                pct == 100 -> 10
                else -> (pct / 12)
            }
        if (bucket != lastHapticBucket) {
            lastHapticBucket = bucket
            BlurHaptics.tick(view)
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .pointerInput(boostFeatureEnabled) {
                    detectTapGestures { offset ->
                        latestDragState(true)
                        val raw = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val pct = fractionToPercent(raw)
                        emitStepIfCrossed(pct)
                        latestSelect(pct)
                        latestDragState(false)
                    }
                }
                .pointerInput(boostFeatureEnabled) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            latestDragState(true)
                            val raw = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val pct = fractionToPercent(raw)
                            emitStepIfCrossed(pct)
                            latestSelect(pct)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val raw = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val pct = fractionToPercent(raw)
                            emitStepIfCrossed(pct)
                            latestSelect(pct)
                        },
                        onDragEnd = {
                            lastHapticBucket = -1
                            latestDragState(false)
                        },
                        onDragCancel = {
                            lastHapticBucket = -1
                            latestDragState(false)
                        },
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(38.dp),
        ) {
            val capsuleH = (32f + impulse * 2.4f + if (isDragging) 1.5f else 0f).dp.toPx()
            val y = (size.height - capsuleH) / 2f
            val cornerR = CornerRadius(14.dp.toPx())
            val capsulePath =
                Path().apply {
                    addRoundRect(RoundRect(Rect(0f, y, size.width, y + capsuleH), cornerR))
                }

            val leadX = size.width * leadFraction.coerceIn(0f, 1f)
            val trailX = size.width * trailFraction.coerceIn(0f, 1f)
            val split100X = if (boostFeatureEnabled) size.width * FRAC_100 else size.width

            // Outer recessed housing
            drawRoundRect(
                color = trackBg,
                topLeft = Offset(0f, y),
                size = Size(size.width, capsuleH),
                cornerRadius = cornerR,
            )

            clipPath(capsulePath) {
                // 1. Directional velocity ribbon (lights up gap between lead and trail when rising OR dropping)
                val minRibbon = minOf(leadX, trailX)
                val maxRibbon = maxOf(leadX, trailX)
                if (maxRibbon - minRibbon > 2f) {
                    val ribbonColor =
                        if (stepDirection >= 0) {
                            if (maxRibbon > split100X) boost200Color else baseEnd
                        } else {
                            if (maxRibbon > split100X) boost150Color else baseStart
                        }
                    drawRect(
                        brush =
                            Brush.horizontalGradient(
                                colors =
                                    listOf(
                                        ribbonColor.copy(alpha = 0.14f),
                                        ribbonColor.copy(alpha = 0.42f),
                                        ribbonColor.copy(alpha = 0.14f),
                                    ),
                                startX = minRibbon,
                                endX = maxRibbon,
                            ),
                        topLeft = Offset(minRibbon, y),
                        size = Size(maxRibbon - minRibbon, capsuleH),
                    )
                }

                // 2. Base 0%–100% Harmonic Equalizer Micro-Bars (16 bars with staggered follow-through pop!)
                val barCount = if (boostFeatureEnabled) 14 else 24
                val zoneStart = 6.dp.toPx()
                val zoneEnd = (split100X - 5.dp.toPx()).coerceAtLeast(zoneStart + 16.dp.toPx())
                val zoneW = zoneEnd - zoneStart
                val pitch = zoneW / barCount
                val barW = (pitch * 0.56f).coerceIn(2.2.dp.toPx(), 5.5.dp.toPx())

                for (i in 0 until barCount) {
                    val barFrac = (i + 0.5f) / barCount.toFloat()
                    val cx = zoneStart + barFrac * zoneW
                    val barStartX = cx - barW / 2f
                    val fillRatio =
                        ((leadX - barStartX) / (pitch * 1.15f)).coerceIn(0f, 1f)

                    // Traveling Gaussian wave near active head for clear visual follow-through on both Up & Down
                    val distToHead = abs(cx - leadX) / (size.width * 0.10f).coerceAtLeast(1f)
                    val headEnvelope = exp(-distToHead * distToHead)
                    val kineticBoost = impulse * headEnvelope * 0.24f

                    // Organic acoustic silhouette across bars
                    val baseProfile = 0.44f + 0.22f * sin(i * 0.65f).let { abs(it) }
                    val activeHeightFrac =
                        (baseProfile + fillRatio * 0.30f + kineticBoost).coerceIn(0.32f, 0.90f)
                    val barH = capsuleH * activeHeightFrac
                    val barY = y + (capsuleH - barH) / 2f
                    val barColor = lerp(baseStart, baseEnd, barFrac)
                    val drawnColor = lerp(unlitBarColor, barColor, fillRatio)

                    drawRoundRect(
                        color = drawnColor,
                        topLeft = Offset(barStartX, barY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f),
                    )
                }

                // 3. Sculpted High-Output Boost Chambers (150%, 200%, 300%, and 400% Green-Blue Fire Ultra)
                if (boostFeatureEnabled) {
                    val gap = 4.dp.toPx()
                    val chamberStarts = listOf(FRAC_100, FRAC_150, FRAC_200, FRAC_300)
                    val chamberEnds = listOf(FRAC_150, FRAC_200, FRAC_300, 1f)
                    val chamberPalettes =
                        listOf(
                            listOf(boost150Color, boost150Color),
                            listOf(boost150Color, boost200Color),
                            listOf(boost200Color, boost300Color),
                            listOf(boost400Green, boost400Cyan, boost400Blue),
                        )

                    for (idx in 0..3) {
                        val cStart = size.width * chamberStarts[idx] + if (idx == 0) 2.dp.toPx() else gap / 2f
                        val cEnd = size.width * chamberEnds[idx] - if (idx == 3) 4.dp.toPx() else gap / 2f
                        val cW = (cEnd - cStart).coerceAtLeast(4f)

                        val chamberFill = ((leadX - cStart) / cW).coerceIn(0f, 1f)
                        val pulseLift =
                            if (chamberFill > 0.05f) {
                                val dist = abs((cStart + cW * 0.5f) - leadX) / (cW * 1.4f)
                                impulse * exp(-dist * dist) * 0.12f
                            } else {
                                0f
                            }
                        val cH = capsuleH * (0.64f + chamberFill * 0.14f + pulseLift).coerceIn(0.60f, 0.88f)
                        val cY = y + (capsuleH - cH) / 2f
                        val cRadius = CornerRadius(8.dp.toPx())

                        // Recessed unlit chamber frame
                        drawRoundRect(
                            color = unlitBarColor.copy(alpha = 0.65f),
                            topLeft = Offset(cStart, cY),
                            size = Size(cW, cH),
                            cornerRadius = cRadius,
                        )

                        // Energized chamber fill
                        if (chamberFill > 0.01f) {
                            val chamberPath =
                                Path().apply {
                                    addRoundRect(RoundRect(Rect(cStart, cY, cStart + cW, cY + cH), cRadius))
                                }
                            clipPath(chamberPath) {
                                val filledW = cW * chamberFill
                                drawRect(
                                    brush = Brush.horizontalGradient(chamberPalettes[idx], cStart, cEnd),
                                    topLeft = Offset(cStart, cY),
                                    size = Size(filledW, cH),
                                )

                                // Harmonic shimmer wave gliding across active boost chambers
                                val shimmerW = cW * 0.65f
                                val phaseOffset = (shimmerPhase + idx * 0.14f) % 1f
                                val sCenter = cStart - shimmerW + (cW + shimmerW * 2f) * phaseOffset
                                drawRect(
                                    brush =
                                        Brush.horizontalGradient(
                                            colors =
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = if (isBlurTheme) 0.28f else 0.42f),
                                                    Color.Transparent,
                                                ),
                                            startX = sCenter - shimmerW,
                                            endX = sCenter + shimmerW,
                                        ),
                                    topLeft = Offset(cStart, cY),
                                    size = Size(filledW, cH),
                                )

                                // Internal micro-harmonic stripes inside energized chamber
                                val stripes = 3
                                val stripeStep = cW / (stripes + 1)
                                for (sIdx in 1..stripes) {
                                    val sx = cStart + stripeStep * sIdx
                                    if (sx < cStart + filledW - 2.dp.toPx()) {
                                        val harmonicWave =
                                            0.36f + 0.18f * sin(shimmerPhase * 2f * PI + sIdx).toFloat()
                                        val sh = cH * harmonicWave
                                        drawLine(
                                            color =
                                                if (isBlurTheme) lerp(Color.White, Color.Black, darkProgress).copy(alpha = 0.24f)
                                                else Color.White.copy(alpha = 0.34f),
                                            start = Offset(sx, cY + (cH - sh) / 2f),
                                            end = Offset(sx, cY + (cH + sh) / 2f),
                                            strokeWidth = 1.6.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Ignition shockwave sweeping across capsule when boosting up
                if (shockwave in 0.02f..0.96f) {
                    val waveX = split100X + (size.width - split100X) * shockwave
                    val waveAlpha = (1f - shockwave) * 0.58f
                    drawRect(
                        brush =
                            Brush.horizontalGradient(
                                colors =
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = waveAlpha),
                                        Color.Transparent,
                                    ),
                                startX = waveX - 24.dp.toPx(),
                                endX = waveX + 24.dp.toPx(),
                            ),
                        topLeft = Offset(0f, y),
                        size = Size(size.width, capsuleH),
                    )
                }

                // 5. Tactile Energy Cursor Pill tracking lead position smoothly
                if (leadX > 4.dp.toPx()) {
                    val cursorRadius = (if (isDragging) 6.5f else 4.5f + impulse * 1.4f).dp.toPx()
                    val cursorCx = leadX.coerceIn(cursorRadius + 2.dp.toPx(), size.width - cursorRadius - 2.dp.toPx())
                    val cursorCy = y + capsuleH / 2f
                    drawCircle(
                        color = cursorGlowColor.copy(alpha = 0.28f),
                        radius = cursorRadius * 1.8f,
                        center = Offset(cursorCx, cursorCy),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = if (isBlurTheme && darkProgress < 0.5f) 0.9f else 0.95f),
                        radius = cursorRadius,
                        center = Offset(cursorCx, cursorCy),
                    )
                    drawCircle(
                        color = cursorGlowColor,
                        radius = cursorRadius * 0.52f,
                        center = Offset(cursorCx, cursorCy),
                    )
                }
            }

            // Crisp hairline perimeter
            drawRoundRect(
                color = trackBorder,
                topLeft = Offset(0f, y),
                size = Size(size.width, capsuleH),
                cornerRadius = cornerR,
                style = Stroke(width = 0.75.dp.toPx()),
            )
        }
    }
}

@Composable
private fun SteppedTierPillsRow(
    activePercent: Int,
    isBlurTheme: Boolean,
    darkProgress: Float,
    reduceMotion: Boolean,
    onTapTier: (Int) -> Unit,
) {
    // Clean proportional stepped pills aligned under 0-100%, 100%, 150%, 200%, 300%, 400% Ultra
    val tiers =
        listOf(
            Triple(50, "0–100%", 0.22f),
            Triple(100, "100%", 0.15f),
            Triple(150, "150%", 0.155f),
            Triple(200, "200%", 0.155f),
            Triple(300, "300%", 0.155f),
            Triple(400, "400%", 0.165f),
        )
    val ultraFireBrush =
        remember {
            Brush.horizontalGradient(
                listOf(Color(0xFF00C853), Color(0xFF00B8D4), Color(0xFF2962FF)),
            )
        }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tiers.forEach { (tapPct, label, weight) ->
            val selected =
                when (tapPct) {
                    50 -> activePercent < 100
                    100 -> activePercent == 100
                    150 -> activePercent in 101..174
                    200 -> activePercent in 175..249
                    300 -> activePercent in 250..349
                    else -> activePercent >= 350
                }
            val isBoostTier = tapPct > 100
            val activeBg =
                when {
                    !selected -> Color.Transparent
                    isBlurTheme && tapPct >= 300 -> lerp(Color(0xFF141414), Color(0xFFFFFFFF), darkProgress)
                    isBlurTheme -> lerp(Color(0x1E000000), Color(0x2EFFFFFF), darkProgress)
                    tapPct >= 400 -> Color(0xFF00BFA5)
                    tapPct >= 300 -> Color(0xFFFF4D00)
                    tapPct >= 200 -> Color(0xFFFF7A00)
                    isBoostTier -> Color(0x36FF9800)
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                }
            val activeFg =
                when {
                    !selected -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    isBlurTheme && tapPct >= 300 -> lerp(Color.White, Color.Black, darkProgress)
                    isBlurTheme -> MaterialTheme.colorScheme.onSurface
                    tapPct >= 200 -> Color.White
                    isBoostTier -> Color(0xFFE65100)
                    else -> MaterialTheme.colorScheme.primary
                }
            val pillBg by animateColorAsState(
                targetValue = activeBg,
                animationSpec = if (reduceMotion) tween(1) else tween(200, easing = DecelerateExpoEasing),
                label = "tier_pill_bg_$tapPct",
            )
            val pillFg by animateColorAsState(
                targetValue = activeFg,
                animationSpec = if (reduceMotion) tween(1) else tween(180, easing = DecelerateExpoEasing),
                label = "tier_pill_fg_$tapPct",
            )
            val pillScale by animateFloatAsState(
                targetValue = if (selected) 1.04f else 1f,
                animationSpec =
                    if (reduceMotion) tween(1)
                    else spring(dampingRatio = 0.68f, stiffness = 360f),
                label = "tier_pill_scale_$tapPct",
            )

            Box(
                modifier =
                    Modifier
                        .weight(weight)
                        .heightIn(min = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onTapTier(tapPct) },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                val pillShape = RoundedCornerShape(10.dp)
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .clip(pillShape)
                            .then(
                                if (selected && !isBlurTheme && tapPct >= 400) {
                                    Modifier.background(ultraFireBrush)
                                } else {
                                    Modifier.background(pillBg)
                                },
                            )
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        0.65.dp,
                                        if (isBlurTheme) lerp(Color(0x33000000), Color(0x3DFFFFFF), darkProgress)
                                        else pillFg.copy(alpha = 0.28f),
                                        pillShape,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                        color = pillFg,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun percentToTrackFraction(effectivePercent: Int): Float {
    val p = effectivePercent.coerceIn(0, 400)
    return when {
        p <= 100 -> (p / 100f) * FRAC_100
        p <= 150 -> FRAC_100 + ((p - 100f) / 50f) * (FRAC_150 - FRAC_100)
        p <= 200 -> FRAC_150 + ((p - 150f) / 50f) * (FRAC_200 - FRAC_150)
        p <= 300 -> FRAC_200 + ((p - 200f) / 100f) * (FRAC_300 - FRAC_200)
        else -> FRAC_300 + ((p - 300f) / 100f) * (1f - FRAC_300)
    }.coerceIn(0f, 1f)
}
