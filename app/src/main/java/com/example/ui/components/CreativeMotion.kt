package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.BlurSurfaceTier
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppReduceMotion
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalBlurHazeState
import com.example.ui.theme.LocalLiquidState
import com.example.ui.theme.LocalOverlayBlurHazeState
import com.example.ui.theme.LocalOverlayLiquidState
import com.example.ui.theme.blurGlassSurface
import com.example.ui.theme.liquidGlass
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * GPU-only staggered spring reveal (zero recomposition per frame).
 * Caps delay so long lists feel snappy while first-screen items cascade smoothly.
 */
fun Modifier.creativeItemEntrance(
    index: Int,
    slideDistancePx: Float = 42f,
    maxStaggerSteps: Int = 8,
): Modifier = composed {
    val reduceMotion = LocalAppReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            val delayMs = (index.coerceIn(0, maxStaggerSteps) * 42L)
            if (delayMs > 0L) delay(delayMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }
    this.graphicsLayer {
        val t = progress.value
        alpha = t.coerceIn(0f, 1f)
        translationY = (1f - t) * slideDistancePx
        val s = 0.96f + 0.04f * t
        scaleX = s
        scaleY = s
    }
}

/**
 * Tactile damped-spring press bounce evaluated strictly in `graphicsLayer`.
 */
fun Modifier.creativePressBounce(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val reduceMotion = LocalAppReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
        label = "creative_press_bounce",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Wraps the active track's cover art with a living orbital halo and smooth vinyl spin
 * ONLY when `isPlaying == true` so non-active rows incur zero infinite-animation overhead.
 */
@Composable
fun SpinningCoverHalo(
    isPlaying: Boolean,
    isCurrent: Boolean,
    round: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    ringPadding: Dp = 3.dp,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalAppReduceMotion.current
    val style = LocalAppVisualStyle.current
    val spinActive = isCurrent && isPlaying && !reduceMotion

    val spinState =
        if (spinActive) {
            val inf = rememberInfiniteTransition(label = "cover_halo_spin")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
                label = "cover_halo_deg",
            )
        } else {
            null
        }
    val pulseState =
        if (spinActive) {
            val inf = rememberInfiniteTransition(label = "cover_halo_pulse")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "cover_halo_pulse_val",
            )
        } else {
            null
        }

    val ringColor = accentColor

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (isCurrent) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val deg = spinState?.value ?: 0f
                val pulse = pulseState?.value ?: 0.25f
                val r = (size.minDimension / 2f) - 1.dp.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Subtle pulsing outer glow
                if (round || style == AppVisualStyle.LIQUID_GLASS || style == AppVisualStyle.BLUR_THEME) {
                    drawCircle(
                        color = ringColor.copy(alpha = 0.14f + 0.16f * pulse),
                        radius = r + (2.5.dp.toPx() * pulse),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                // Rotating orbital sweep arc
                drawArc(
                    color = ringColor.copy(alpha = 0.72f),
                    startAngle = deg,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = ringColor.copy(alpha = 0.28f),
                    startAngle = deg + 180f,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .padding(if (isCurrent) ringPadding else 0.dp)
                    .graphicsLayer {
                        if (round && spinActive) {
                            rotationZ = (spinState?.value ?: 0f) * 0.5f
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

/**
 * Unconventional acoustic sine-wave playback progress bar with a pulsing head crest.
 * Smoothly flattens when paused and evaluates everything inside `Canvas`.
 */
@Composable
fun LivingProgressWaveBar(
    progress: () -> Float,
    isPlaying: Boolean,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppReduceMotion.current
    val style = LocalAppVisualStyle.current
    val waveActive = isPlaying && !reduceMotion

    val phaseState =
        if (waveActive) {
            val inf = rememberInfiniteTransition(label = "living_progress_wave")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
                label = "wave_phase",
            )
        } else {
            null
        }
    val ampFactor by animateFloatAsState(
        targetValue = if (waveActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "wave_amp",
    )

    val activeAccent = color

    Canvas(modifier = modifier.fillMaxWidth().height(12.dp)) {
        val cy = size.height / 2f
        val p = progress().coerceIn(0f, 1f)
        val endX = size.width * p
        val strokePx = 2.6.dp.toPx()
        val phase = phaseState?.value ?: 0f

        drawLine(
            color = trackColor.copy(alpha = 0.42f),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Active acoustic wave path
        if (endX > 1f) {
            val maxAmp = 2.9.dp.toPx() * ampFactor
            val path = Path()
            val step = 3.dp.toPx()
            val freq = if (style == AppVisualStyle.INKLET) 0.14f else 0.11f
            path.moveTo(0f, cy + sin(-phase) * maxAmp)
            var x = step
            while (x < endX) {
                val edgeTaper = ((endX - x) / 14.dp.toPx()).coerceIn(0f, 1f)
                val y = cy + sin(x * freq - phase * 1.5f) * maxAmp * edgeTaper
                path.lineTo(x, y)
                x += step
            }
            path.lineTo(endX, cy)
            drawPath(
                path = path,
                color = activeAccent,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Glowing playback head orb
            val glowR = (5.dp.toPx() * (0.65f + 0.35f * ampFactor))
            drawCircle(
                color = activeAccent.copy(alpha = 0.24f),
                radius = glowR,
                center = Offset(endX, cy),
            )
            drawCircle(
                color = activeAccent,
                radius = 3.dp.toPx(),
                center = Offset(endX, cy),
            )
        }
    }
}

/**
 * Unconventional signature kinetic hero banner for the Settings Hub.
 * Each visual style displays its own completely distinct live geometric artwork.
 */
@Composable
fun AudioStyleHeroBanner(
    styleLabel: String,
    subtitle: String,
    badge: String,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppVisualStyle.current
    val reduceMotion = LocalAppReduceMotion.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val phaseState =
        if (!reduceMotion) {
            val inf = rememberInfiniteTransition(label = "hero_style_canvas")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(5400, easing = LinearEasing), RepeatMode.Restart),
                label = "hero_phase",
            )
        } else {
            null
        }

    val shape =
        when (style) {
            AppVisualStyle.LIQUID_GLASS -> RoundedCornerShape(28.dp)
            AppVisualStyle.BLUR_THEME -> RoundedCornerShape(26.dp)
            else -> RoundedCornerShape(22.dp)
        }
    val bgBrush =
        when (style) {
            AppVisualStyle.LIQUID_GLASS ->
                Brush.linearGradient(
                    if (isDark) listOf(Color(0x38283458), Color(0x281A223A))
                    else listOf(Color(0xB8F0F6FF), Color(0x98E3EEFF)),
                )
            AppVisualStyle.BLUR_THEME ->
                Brush.linearGradient(
                    if (isDark) listOf(Color(0x4018244E), Color(0x302B194D))
                    else listOf(Color(0xCCE8EEFF), Color(0xB4F1EBFF)),
                )
            else ->
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f),
                    ),
                )
        }
    val borderColor =
        when (style) {
            AppVisualStyle.LIQUID_GLASS, AppVisualStyle.BLUR_THEME ->
                if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.85f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(shape)
                .background(bgBrush)
                .border(0.9.dp, borderColor, shape),
    ) {
        // Style-unique living kinetic art layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ph = phaseState?.value ?: 0.8f
            val w = size.width
            val h = size.height
            when (style) {
                AppVisualStyle.LIQUID_GLASS -> {
                    // Drifting crystalline caustic rings & fluid sine horizon
                    for (i in 0..3) {
                        val ox = w * (0.2f + i * 0.24f) + sin(ph + i * 1.7f) * 20.dp.toPx()
                        val oy = h * (0.35f + (i % 2) * 0.28f) + cos(ph * 1.2f + i) * 10.dp.toPx()
                        val rad = (24f + i * 10f).dp.toPx()
                        drawCircle(
                            color = (if (i % 2 == 0) primary else secondary).copy(alpha = if (isDark) 0.16f else 0.12f),
                            radius = rad,
                            center = Offset(ox, oy),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = if (isDark) 0.14f else 0.42f),
                            radius = rad,
                            center = Offset(ox, oy),
                            style = Stroke(width = 0.9.dp.toPx()),
                        )
                    }
                }
                AppVisualStyle.BLUR_THEME -> {
                    // Dual frosted aurora harmonic ribbons
                    val ribbon1 = Path()
                    val ribbon2 = Path()
                    val step = 10.dp.toPx()
                    ribbon1.moveTo(0f, h)
                    ribbon2.moveTo(0f, h)
                    var x = 0f
                    while (x <= w + step) {
                        val nx = x / w
                        val y1 = h * 0.56f + sin(nx * 2f * PI.toFloat() + ph) * 16.dp.toPx()
                        val y2 = h * 0.68f + cos(nx * 2.4f * PI.toFloat() - ph * 1.3f) * 14.dp.toPx()
                        ribbon1.lineTo(x, y1)
                        ribbon2.lineTo(x, y2)
                        x += step
                    }
                    ribbon1.lineTo(w, h)
                    ribbon1.close()
                    ribbon2.lineTo(w, h)
                    ribbon2.close()
                    drawPath(ribbon1, color = primary.copy(alpha = 0.16f))
                    drawPath(ribbon2, color = secondary.copy(alpha = 0.18f))
                }
                AppVisualStyle.INKLET -> {
                    // Hand-drawn sweeping calligraphic ink arcs + playful dots
                    val inkPath = Path()
                    inkPath.moveTo(0f, h * 0.72f)
                    val step = 12.dp.toPx()
                    var x = step
                    while (x <= w + step) {
                        val y = h * 0.72f + sin(x * 0.025f + ph) * 13.dp.toPx()
                        inkPath.lineTo(x, y)
                        x += step
                    }
                    drawPath(inkPath, primary.copy(alpha = 0.28f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(
                        color = primary.copy(alpha = 0.22f),
                        radius = 22.dp.toPx(),
                        center = Offset(w * 0.85f + sin(ph) * 6.dp.toPx(), h * 0.34f),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                    drawCircle(
                        color = secondary.copy(alpha = 0.26f),
                        radius = 6.dp.toPx(),
                        center = Offset(w * 0.76f, h * 0.26f + cos(ph * 1.3f) * 5.dp.toPx()),
                    )
                }
                AppVisualStyle.MATERIAL3 -> {
                    // Kinetic asymmetric sound capsules
                    val count = 10
                    val barW = 8.dp.toPx()
                    val spacing = (w * 0.42f) / count
                    val startX = w * 0.56f
                    for (i in 0 until count) {
                        val norm = (sin(ph * 1.8f + i * 0.65f) + 1f) * 0.5f
                        val barH = (16f + norm * 48f).dp.toPx()
                        val bx = startX + i * spacing
                        drawRoundRect(
                            color = (if (i % 3 == 0) secondary else primary).copy(alpha = 0.20f + norm * 0.14f),
                            topLeft = Offset(bx, h - barH - 10.dp.toPx()),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }
            }
        }

        // Foreground asymmetric typography & live style badge
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(primary.copy(alpha = if (isDark) 0.22f else 0.14f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = primary,
                        maxLines = 1,
                    )
                }
                Text(
                    text = styleLabel,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = onVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Lightweight in-memory anchor tracker recording the root coordinates of the last tapped
 * three-dots menu button so the Song Menu expands straight from it like a water droplet.
 */
object SongMenuAnchorRegistry {
    @Volatile
    private var lastTapInRoot: Offset? = null

    @Volatile
    private var lastTapTimestampMs: Long = 0L

    fun record(offsetInRoot: Offset) {
        lastTapInRoot = offsetInRoot
        lastTapTimestampMs = System.currentTimeMillis()
    }

    fun readRecent(maxAgeMs: Long = 1_500L): Offset? {
        val ts = lastTapTimestampMs
        val pt = lastTapInRoot ?: return null
        return if (System.currentTimeMillis() - ts <= maxAgeMs) pt else null
    }
}

/**
 * Apple-style liquid water-bubble context menu overlay that erupts directly out of the
 * tapped three-dots icon using GPU-only spring physics (`scaleX`/`scaleY` jelly overshoot,
 * dynamic `TransformOrigin`, droplet launch ripple, and smooth collapse on dismiss).
 * Provides null for `LocalLiquidState`/`LocalBlurHazeState` inside the card to prevent
 * any nested `drawBackdrop`/`hazeBlur` passes.
 */
@Composable
fun WaterBubbleSongMenuOverlay(
    isLiquid: Boolean,
    isBlur: Boolean,
    darkProgress: Float,
    onDismiss: () -> Unit,
    content: @Composable (requestDismiss: () -> Unit) -> Unit,
) {
    val reduceMotion = LocalAppReduceMotion.current
    val style = LocalAppVisualStyle.current
    val d = darkProgress.coerceIn(0f, 1f)
    val anchor = remember { SongMenuAnchorRegistry.readRecent() }
    val overlayLiquid = LocalOverlayLiquidState.current
    val overlayBlur = LocalOverlayBlurHazeState.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val scaleXAnim = remember { Animatable(if (reduceMotion) 1f else 0.16f) }
    val scaleYAnim = remember { Animatable(if (reduceMotion) 1f else 0.10f) }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val rippleAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var isDismissing by remember { mutableStateOf(false) }

    val triggerDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            if (reduceMotion) {
                onDismiss()
            } else {
                scope.launch {
                    val j1 = launch {
                        scaleXAnim.animateTo(0.18f, tween(155, easing = FastOutSlowInEasing))
                    }
                    val j2 = launch {
                        scaleYAnim.animateTo(0.12f, tween(155, easing = FastOutSlowInEasing))
                    }
                    val j3 = launch {
                        alphaAnim.animateTo(0f, tween(145, easing = FastOutSlowInEasing))
                    }
                    j1.join()
                    j2.join()
                    j3.join()
                    onDismiss()
                }
            }
        }
    }

    BackHandler(onBack = triggerDismiss)

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            coroutineScope {
                launch {
                    alphaAnim.animateTo(1f, tween(155, easing = FastOutSlowInEasing))
                }
                launch {
                    scaleXAnim.animateTo(
                        1f,
                        spring(dampingRatio = 0.64f, stiffness = 360f),
                    )
                }
                launch {
                    scaleYAnim.animateTo(
                        1f,
                        spring(dampingRatio = 0.58f, stiffness = 305f),
                    )
                }
                launch {
                    rippleAnim.animateTo(1f, tween(430, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val scrimColor =
        when {
            isLiquid -> lerp(Color(0x400E1424), Color(0x6E040508), d)
            isBlur -> lerp(Color(0x280E1424), Color(0x52040508), d)
            else -> MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f)
        }
    val shellShape =
        when (style) {
            AppVisualStyle.LIQUID_GLASS -> RoundedCornerShape(30.dp)
            AppVisualStyle.BLUR_THEME -> RoundedCornerShape(28.dp)
            else -> RoundedCornerShape(28.dp)
        }
    val fallbackBg =
        when {
            isLiquid -> lerp(Color(0xE8F4F7FC), Color(0xE8121620), d)
            isBlur -> lerp(Color(0xECF3F6FA), Color(0xEC161B26), d)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val shellBorder =
        when {
            isLiquid || isBlur ->
                lerp(
                    Color.White.copy(alpha = 0.78f),
                    Color.White.copy(alpha = 0.20f),
                    d,
                )
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        }

    var rootPosInRoot by remember { mutableStateOf(Offset.Zero) }
    var cardSizePx by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootPosInRoot = it.positionInRoot() },
    ) {
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }
        val marginPx = with(density) { 14.dp.toPx() }
        val maxCardWidthDp = (maxWidth - 28.dp).coerceAtMost(360.dp)
        val estimatedWidthPx = with(density) { maxCardWidthDp.toPx() }

        val localAnchor =
            if (anchor != null) anchor - rootPosInRoot else Offset(rootWidthPx / 2f, rootHeightPx * 0.75f)

        val cardW = if (cardSizePx.width > 0) cardSizePx.width.toFloat() else estimatedWidthPx
        val cardH = if (cardSizePx.height > 0) cardSizePx.height.toFloat() else with(density) { 380.dp.toPx() }
        val minTopPx = with(density) { 52.dp.toPx() }
        val maxBottomPx = (rootHeightPx - with(density) { 36.dp.toPx() }).coerceAtLeast(minTopPx + 120f)

        val targetLeftPx =
            if (localAnchor.x < rootWidthPx / 2f) {
                (localAnchor.x - cardW * 0.15f)
                    .coerceIn(marginPx, (rootWidthPx - cardW - marginPx).coerceAtLeast(marginPx))
            } else {
                (localAnchor.x - cardW * 0.85f)
                    .coerceIn(marginPx, (rootWidthPx - cardW - marginPx).coerceAtLeast(marginPx))
            }
        val gapPx = with(density) { 6.dp.toPx() }
        val fitsBelow = localAnchor.y + gapPx + cardH <= maxBottomPx
        val preferredTopPx =
            if (fitsBelow) localAnchor.y + gapPx
            else localAnchor.y - cardH - gapPx
        val targetTopPx =
            preferredTopPx.coerceIn(minTopPx, (maxBottomPx - cardH).coerceAtLeast(minTopPx))

        val pivotX = ((localAnchor.x - targetLeftPx) / cardW.coerceAtLeast(1f)).coerceIn(0.06f, 0.94f)
        val pivotY = ((localAnchor.y - targetTopPx) / cardH.coerceAtLeast(1f)).coerceIn(0.04f, 0.96f)

        // Soft backdrop scrim (frosted base blur for Blur theme)
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = alphaAnim.value.coerceIn(0f, 1f) }
                    .then(
                        if (isBlur && overlayBlur != null) {
                            Modifier.blurGlassSurface(
                                shape = RectangleShape,
                                tier = BlurSurfaceTier.BASE,
                                hazeStateOverride = overlayBlur,
                            )
                        } else {
                            Modifier.background(scrimColor)
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = triggerDismiss,
                    ),
        )

        // Water-droplet launch ripple radiating from the exact three dots tapped
        if (anchor != null && !reduceMotion && rippleAnim.value < 0.99f) {
            val rippleAccent = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = rippleAnim.value.coerceIn(0f, 1f)
                val r = with(density) { (8.dp + 30.dp * t).toPx() }
                drawCircle(
                    color = rippleAccent.copy(alpha = (1f - t) * 0.58f),
                    radius = r,
                    center = localAnchor,
                    style = Stroke(width = with(density) { (2.4.dp * (1f - t * 0.65f)).toPx() }),
                )
            }
        }

        // Single optical shell — zero nested drawBackdrop/hazeBlur inside!
        CompositionLocalProvider(
            LocalLiquidState provides null,
            LocalBlurHazeState provides null,
        ) {
            Column(
                modifier =
                    Modifier
                        .absoluteOffset { IntOffset(targetLeftPx.toInt(), targetTopPx.toInt()) }
                        .widthIn(max = maxCardWidthDp)
                        .fillMaxWidth()
                        .heightIn(max = (maxHeight - 88.dp).coerceAtLeast(240.dp))
                        .onSizeChanged { cardSizePx = it }
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(pivotX, pivotY)
                            scaleX = scaleXAnim.value
                            scaleY = scaleYAnim.value
                            alpha = alphaAnim.value.coerceIn(0f, 1f)
                            val pull = (1f - alphaAnim.value.coerceIn(0f, 1f)) * 0.14f
                            translationX = (localAnchor.x - (targetLeftPx + cardW / 2f)) * pull
                            translationY = (localAnchor.y - (targetTopPx + cardH / 2f)) * pull
                        }
                        .then(
                            when {
                                isLiquid && overlayLiquid != null ->
                                    Modifier.liquidGlass(
                                        shape = shellShape,
                                        preset = LiquidGlassPreset.SHEET,
                                        stateOverride = overlayLiquid,
                                    )
                                isBlur && overlayBlur != null ->
                                    Modifier.blurGlassSurface(
                                        shape = shellShape,
                                        tier = BlurSurfaceTier.SHEET,
                                        hazeStateOverride = overlayBlur,
                                    )
                                else ->
                                    Modifier
                                        .shadow(elevation = 16.dp, shape = shellShape)
                                        .clip(shellShape)
                                        .background(fallbackBg)
                                        .border(0.9.dp, shellBorder, shellShape)
                            },
                        )
                        .clip(shellShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content(triggerDismiss)
            }
        }
    }
}

