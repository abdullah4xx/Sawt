package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.rememberLiquidSurfacePhase
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Distinct per-theme launch intro overlay.
 *
 * Locks onto the resolved visual style at mount time and always opens on that style's
 * clean **light** canvas so themes never overlap or bleed into each other during startup,
 * then dissolves smoothly into the user's active Light or Dark app screen.
 */
@Composable
fun LaunchIntroOverlay(
    reduceMotion: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppVisualStyle = LocalAppVisualStyle.current,
) {
    // Lock the style for the entire intro duration so no mid-animation theme switch can bleed in.
    val lockedStyle = remember { style }

    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val emblemScale = remember { Animatable(if (reduceMotion) 1f else 0.72f) }
    val emblemRotation = remember { Animatable(if (reduceMotion) 0f else -18f) }
    val textAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val lineProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(420L)
            exitAlpha.animateTo(0f, tween(200))
            onFinished()
            return@LaunchedEffect
        }
        val easeOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
        launch {
            progress.animateTo(1f, tween(680, easing = easeOut))
        }
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec =
                    when (lockedStyle) {
                        AppVisualStyle.MATERIAL3,
                        AppVisualStyle.LIQUID_GLASS,
                        -> spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMediumLow)
                        AppVisualStyle.BLUR_THEME -> tween(660, easing = easeOut)
                        AppVisualStyle.INKLET -> tween(620, easing = FastOutSlowInEasing)
                    },
            )
        }
        launch {
            val targetAngle = 0f
            if (lockedStyle == AppVisualStyle.INKLET) {
                emblemRotation.animateTo(targetAngle, tween(680, easing = FastOutSlowInEasing))
            } else {
                emblemRotation.snapTo(0f)
            }
        }
        delay(240L)
        launch {
            textAlpha.animateTo(1f, tween(380, easing = easeOut))
        }
        launch {
            lineProgress.animateTo(1f, tween(460, easing = easeOut))
        }
        delay(700L)
        exitAlpha.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        onFinished()
    }

    // Light-first opening palette unique to each visual style (eliminates dark/light splash flicker)
    val palette =
        remember(lockedStyle) {
            when (lockedStyle) {
                AppVisualStyle.INKLET ->
                    IntroPalette(
                        background = Color(0xFFFAF7F2),
                        accent = Color(0xFF2B2622),
                        softContainer = Color(0xFFEAE3D8),
                        titleColor = Color(0xFF1F1B18),
                        subtitleColor = Color(0xFF665D54),
                    )
                AppVisualStyle.MATERIAL3 ->
                    IntroPalette(
                        background = Color(0xFFFEF7FF),
                        accent = Color(0xFF6750A4),
                        softContainer = Color(0xFFEADDFF),
                        titleColor = Color(0xFF1D1B20),
                        subtitleColor = Color(0xFF49454F),
                    )
                AppVisualStyle.LIQUID_GLASS ->
                    IntroPalette(
                        background = Color(0xFFF2F2F7),
                        accent = Color(0xFF0E1118),
                        softContainer = Color(0xFFE3E7F0),
                        titleColor = Color(0xFF0E1118),
                        subtitleColor = Color(0xB3121722),
                    )
                AppVisualStyle.BLUR_THEME ->
                    IntroPalette(
                        background = Color(0xFFEEF2FB),
                        accent = Color(0xFF4F46E5),
                        softContainer = Color(0xFFDCE4FF),
                        titleColor = Color(0xFF0E131D),
                        subtitleColor = Color(0xB3101828),
                    )
            }
        }

    when (lockedStyle) {
        AppVisualStyle.LIQUID_GLASS ->
            LiquidGlassIntro(
                palette = palette,
                frac = progress.value.coerceIn(0f, 1f),
                emblemScale = emblemScale.value,
                textAlpha = textAlpha.value,
                lineProgress = lineProgress.value,
                exitAlpha = exitAlpha.value,
                reduceMotion = reduceMotion,
                modifier = modifier,
            )

        AppVisualStyle.BLUR_THEME ->
            BlurThemeIntro(
                palette = palette,
                frac = progress.value.coerceIn(0f, 1f),
                emblemScale = emblemScale.value,
                textAlpha = textAlpha.value,
                lineProgress = lineProgress.value,
                exitAlpha = exitAlpha.value,
                reduceMotion = reduceMotion,
                modifier = modifier,
            )

        else ->
            StandardStyleIntro(
                style = lockedStyle,
                palette = palette,
                frac = progress.value.coerceIn(0f, 1f),
                emblemScale = emblemScale.value,
                emblemRotation = emblemRotation.value,
                textAlpha = textAlpha.value,
                lineProgress = lineProgress.value,
                exitAlpha = exitAlpha.value,
                reduceMotion = reduceMotion,
                modifier = modifier,
            )
    }
}

private data class IntroPalette(
    val background: Color,
    val accent: Color,
    val softContainer: Color,
    val titleColor: Color,
    val subtitleColor: Color,
)

@Composable
private fun LiquidGlassIntro(
    palette: IntroPalette,
    frac: Float,
    emblemScale: Float,
    textAlpha: Float,
    lineProgress: Float,
    exitAlpha: Float,
    reduceMotion: Boolean,
    modifier: Modifier,
) {
    val introLiquidState = rememberLayerBackdrop()
    val waterPhase = rememberLiquidSurfacePhase(active = !reduceMotion, periodMillis = 3000)
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exitAlpha }
                .background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(introLiquidState),
        ) {
            drawRect(color = palette.background)
            val cx = size.width / 2f
            val cy = size.height / 2f - 36.dp.toPx()
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.48f,
                    ),
                radius = size.minDimension * 0.48f,
                center = Offset(cx, cy),
            )
            // Twin concentric optical water ripples expanding outward
            for (i in 0..1) {
                val r = (78.dp.toPx() + (i * 28.dp.toPx()) + 48.dp.toPx() * frac)
                drawCircle(
                    color = palette.accent.copy(alpha = (0.11f - i * 0.04f) * (1f - frac * 0.35f)),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = (1.5f - i * 0.4f).dp.toPx()),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(AuxioSpace.lg),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(164.dp)
                        .graphicsLayer {
                            val s = 0.86f + 0.14f * emblemScale
                            scaleX = s
                            scaleY = s
                        }
                        .liquidGlass(
                            shape = CircleShape,
                            preset = LiquidGlassPreset.DROPLENS,
                            stateOverride = introLiquidState,
                            pressProgress = { (1f - frac) * 0.72f },
                            fluidPhase = waterPhase?.let { state -> { state.value } },
                        ),
            ) {
                IntroEmblemImage(
                    scale = emblemScale,
                    rotation = 0f,
                    reduceMotion = reduceMotion,
                    sizeDp = 124,
                )
            }
            IntroFooterText(
                palette = palette,
                textAlpha = textAlpha,
                lineProgress = lineProgress,
                trackHeightDp = 4,
                showTrack = true,
            )
        }
    }
}

@Composable
private fun BlurThemeIntro(
    palette: IntroPalette,
    frac: Float,
    emblemScale: Float,
    textAlpha: Float,
    lineProgress: Float,
    exitAlpha: Float,
    reduceMotion: Boolean,
    modifier: Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exitAlpha }
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF6F8FC), Color(0xFFE7EDF8)),
                    ),
                ),
        contentAlignment = Alignment.Center,
    ) {
        // Soft atmospheric mist/bokeh layers expanding peacefully behind the frosted disc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 32.dp.toPx()
            val drift = (1f - frac) * 32.dp.toPx()
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF9AC0FF).copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(cx - 56.dp.toPx() - drift, cy - 42.dp.toPx()),
                        radius = size.minDimension * (0.44f + 0.08f * frac),
                    ),
                radius = size.minDimension * (0.44f + 0.08f * frac),
                center = Offset(cx - 56.dp.toPx() - drift, cy - 42.dp.toPx()),
            )
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFBBD3FF).copy(alpha = 0.44f), Color.Transparent),
                        center = Offset(cx + 62.dp.toPx() + drift, cy + 54.dp.toPx()),
                        radius = size.minDimension * (0.42f + 0.06f * frac),
                    ),
                radius = size.minDimension * (0.42f + 0.06f * frac),
                center = Offset(cx + 62.dp.toPx() + drift, cy + 54.dp.toPx()),
            )
            drawCircle(
                color = palette.accent.copy(alpha = 0.14f * frac),
                radius = 90.dp.toPx() + 18.dp.toPx() * frac,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(AuxioSpace.lg),
        ) {
            // Satin frosted acrylic circular medallion (pure Compose, zero Haze self-cycle)
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(168.dp)
                        .graphicsLayer {
                            val s = 0.88f + 0.12f * emblemScale
                            scaleX = s
                            scaleY = s
                            alpha = (0.25f + 0.75f * frac).coerceIn(0f, 1f)
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.86f),
                                    Color(0xFFDDE8FA).copy(alpha = 0.62f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.2.dp,
                            brush =
                                Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.95f), palette.accent.copy(alpha = 0.22f)),
                                ),
                            shape = CircleShape,
                        ),
            ) {
                IntroEmblemImage(
                    scale = emblemScale,
                    rotation = 0f,
                    reduceMotion = reduceMotion,
                    sizeDp = 122,
                )
            }
            IntroFooterText(
                palette = palette,
                textAlpha = textAlpha,
                lineProgress = lineProgress,
                trackHeightDp = 5,
                showTrack = true,
            )
        }
    }
}

@Composable
private fun StandardStyleIntro(
    style: AppVisualStyle,
    palette: IntroPalette,
    frac: Float,
    emblemScale: Float,
    emblemRotation: Float,
    textAlpha: Float,
    lineProgress: Float,
    exitAlpha: Float,
    reduceMotion: Boolean,
    modifier: Modifier,
) {
    val isM3 = style == AppVisualStyle.MATERIAL3
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exitAlpha }
                .background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(AuxioSpace.lg),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(176.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    when (style) {
                        AppVisualStyle.MATERIAL3 -> {
                            drawCircle(
                                color = palette.softContainer.copy(alpha = 0.48f * frac),
                                radius = size.minDimension * 0.49f * frac,
                                center = Offset(cx, cy),
                            )
                            drawCircle(
                                color = palette.softContainer.copy(alpha = 0.85f * frac),
                                radius = size.minDimension * 0.42f * frac,
                                center = Offset(cx, cy),
                            )
                        }
                        else -> {
                            // Classic hand-inked double sweeping arcs for Inklet
                            val strokePx = 2.dp.toPx()
                            val inset = strokePx * 2f
                            val diameter = size.minDimension - inset * 2f
                            drawArc(
                                color = palette.accent,
                                startAngle = -90f,
                                sweepAngle = frac * 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(diameter, diameter),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                            val innerInset = inset + 7.dp.toPx()
                            val innerDiameter = size.minDimension - innerInset * 2f
                            drawArc(
                                color = palette.accent.copy(alpha = 0.36f),
                                startAngle = 90f,
                                sweepAngle = frac * 260f,
                                useCenter = false,
                                topLeft = Offset(innerInset, innerInset),
                                size = Size(innerDiameter, innerDiameter),
                                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                }
                IntroEmblemImage(
                    scale = emblemScale,
                    rotation = if (style == AppVisualStyle.INKLET) emblemRotation else 0f,
                    reduceMotion = reduceMotion,
                    sizeDp = 132,
                )
            }

            IntroFooterText(
                palette = palette,
                textAlpha = textAlpha,
                lineProgress = lineProgress,
                trackHeightDp = if (isM3) 6 else 4,
                showTrack = isM3,
            )
        }
    }
}

@Composable
private fun IntroEmblemImage(
    scale: Float,
    rotation: Float,
    reduceMotion: Boolean,
    sizeDp: Int,
) {
    Image(
        painter = painterResource(R.drawable.auxio_ink_icon_art_1798451257212),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Crop,
        modifier =
            Modifier
                .size(sizeDp.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rotation
                    alpha = if (reduceMotion) 1f else ((scale - 0.3f) / 0.7f).coerceIn(0f, 1f)
                }
                .clip(CircleShape),
    )
}

@Composable
private fun IntroFooterText(
    palette: IntroPalette,
    textAlpha: Float,
    lineProgress: Float,
    trackHeightDp: Int,
    showTrack: Boolean,
) {
    Spacer(modifier = Modifier.height(AuxioSpace.lg))
    Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = palette.titleColor,
        modifier = Modifier.alpha(textAlpha),
    )
    Spacer(modifier = Modifier.height(AuxioSpace.xs))
    Canvas(modifier = Modifier.fillMaxWidth(0.32f).height(trackHeightDp.dp)) {
        val strokePx = (if (showTrack) 3.5.dp else 1.8.dp).toPx()
        if (showTrack) {
            drawLine(
                color = palette.softContainer,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
        drawLine(
            color = palette.accent,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width * lineProgress, size.height / 2f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
    }
    Spacer(modifier = Modifier.height(AuxioSpace.sm))
    Text(
        text = stringResource(R.string.info_app_desc),
        style = MaterialTheme.typography.bodySmall,
        color = palette.subtitleColor,
        modifier = Modifier.alpha(textAlpha),
    )
}
