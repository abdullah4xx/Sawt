package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.NothingDotBackdrop
import com.example.ui.theme.NothingRed
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.rememberLiquidSurfacePhase
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LaunchIntroOverlay(
    reduceMotion: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ringSweep = remember { Animatable(if (reduceMotion) 360f else 0f) }
    val emblemScale = remember { Animatable(if (reduceMotion) 1f else 0.72f) }
    val emblemRotation = remember { Animatable(if (reduceMotion) 0f else -18f) }
    val textAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val lineProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(450L)
            exitAlpha.animateTo(0f, tween(200))
            onFinished()
            return@LaunchedEffect
        }
        launch {
            ringSweep.animateTo(360f, tween(680, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        }
        launch {
            emblemRotation.animateTo(0f, tween(680, easing = FastOutSlowInEasing))
        }
        delay(280L)
        launch {
            textAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            lineProgress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
        delay(760L)
        exitAlpha.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        onFinished()
    }

    val style = LocalAppVisualStyle.current
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isM3 = style == AppVisualStyle.MATERIAL3
    val isNothing = style == AppVisualStyle.NOTHING_OS
    val ink = if (isM3 || isLiquid || isNothing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val container = MaterialTheme.colorScheme.primaryContainer
    val background = MaterialTheme.colorScheme.background
    val isDark = background.luminance() < 0.5f

    if (isLiquid) {
        val introLiquidState = rememberLayerBackdrop()
        val waterPhase = rememberLiquidSurfacePhase(active = !reduceMotion, periodMillis = 3200)
        val frac = (ringSweep.value / 360f).coerceIn(0f, 1f)
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .alpha(exitAlpha.value)
                    .background(background),
            contentAlignment = Alignment.Center,
        ) {
            // Liquefiable monochrome caustic ripples beneath the crystal lens
            Canvas(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(introLiquidState),
            ) {
                drawRect(color = background)
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rippleColor = if (isDark) Color.White else Color.Black
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.10f else 0.72f),
                                    Color.Transparent,
                                ),
                            center = Offset(cx, cy - 36.dp.toPx()),
                            radius = size.minDimension * 0.45f,
                        ),
                    radius = size.minDimension * 0.45f,
                    center = Offset(cx, cy - 36.dp.toPx()),
                )
                drawCircle(
                    color = rippleColor.copy(alpha = 0.08f * frac),
                    radius = 96.dp.toPx() + 40.dp.toPx() * frac,
                    center = Offset(cx, cy - 36.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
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
                                val s = 0.86f + 0.14f * emblemScale.value
                                scaleX = s
                                scaleY = s
                            }
                            .liquidGlass(
                                shape = CircleShape,
                                preset = LiquidGlassPreset.DROPLENS,
                                stateOverride = introLiquidState,
                                pressProgress = { (1f - frac) * 0.7f },
                                fluidPhase = waterPhase?.let { state -> { state.value } },
                            ),
                ) {
                    Image(
                        painter =
                            painterResource(
                                if (isDark) R.drawable.auxio_ink_icon_dark
                                else R.drawable.auxio_ink_icon_art_1798451257212,
                            ),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .size(126.dp)
                                .graphicsLayer {
                                    scaleX = emblemScale.value
                                    scaleY = emblemScale.value
                                    alpha =
                                        if (reduceMotion) 1f
                                        else (emblemScale.value - 0.3f).coerceIn(0f, 1f) / 0.7f
                                }
                                .clip(CircleShape),
                    )
                }

                Spacer(modifier = Modifier.height(AuxioSpace.lg))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.alpha(textAlpha.value),
                )

                Spacer(modifier = Modifier.height(AuxioSpace.xs))

                Canvas(modifier = Modifier.fillMaxWidth(0.30f).height(4.dp)) {
                    val endX = size.width * lineProgress.value
                    drawLine(
                        color = ink.copy(alpha = 0.18f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = ink.copy(alpha = 0.85f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(endX, size.height / 2f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                Spacer(modifier = Modifier.height(AuxioSpace.sm))

                Text(
                    text = stringResource(R.string.info_app_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alpha(textAlpha.value),
                )
            }
        }
        return
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .alpha(exitAlpha.value)
                .background(background),
        contentAlignment = Alignment.Center,
    ) {
        if (isNothing) {
            NothingDotBackdrop(modifier = Modifier.fillMaxSize())
        }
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
                    if (isNothing) {
                        val frac = (ringSweep.value / 360f).coerceIn(0f, 1f)
                        val dotCount = 24
                        val ringRadius = size.minDimension * 0.45f
                        val litCount = (dotCount * frac).toInt()
                        for (i in 0 until dotCount) {
                            val angleRad = Math.toRadians((-90.0 + (360.0 / dotCount) * i))
                            val dx = cx + kotlin.math.cos(angleRad).toFloat() * ringRadius
                            val dy = cy + kotlin.math.sin(angleRad).toFloat() * ringRadius
                            val isLit = i <= litCount
                            val isHead = i == litCount && frac in 0.02f..0.98f
                            drawCircle(
                                color =
                                    when {
                                        isHead -> NothingRed
                                        isLit -> ink
                                        else -> ink.copy(alpha = 0.22f)
                                    },
                                radius = if (isHead) 3.4.dp.toPx() else 2.2.dp.toPx(),
                                center = Offset(dx, dy),
                            )
                        }
                    } else if (isM3) {
                        val frac = (ringSweep.value / 360f).coerceIn(0f, 1f)
                        drawCircle(
                            color = container.copy(alpha = 0.45f * frac),
                            radius = size.minDimension * 0.49f * frac,
                            center = Offset(cx, cy),
                        )
                        drawCircle(
                            color = container.copy(alpha = 0.78f * frac),
                            radius = size.minDimension * 0.42f * frac,
                            center = Offset(cx, cy),
                        )
                    } else {
                        val strokePx = 2.dp.toPx()
                        val inset = strokePx * 2f
                        val diameter = size.minDimension - inset * 2f
                        // Outer hand-inked sweep ring
                        drawArc(
                            color = ink,
                            startAngle = -90f,
                            sweepAngle = ringSweep.value,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        // Inner subtle dotted-feel arc
                        val innerInset = inset + 7.dp.toPx()
                        val innerDiameter = size.minDimension - innerInset * 2f
                        drawArc(
                            color = ink.copy(alpha = 0.35f),
                            startAngle = 90f,
                            sweepAngle = ringSweep.value * 0.72f,
                            useCenter = false,
                            topLeft = Offset(innerInset, innerInset),
                            size = Size(innerDiameter, innerDiameter),
                            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                Image(
                    painter =
                        painterResource(
                            if (isDark) R.drawable.auxio_ink_icon_dark
                            else R.drawable.auxio_ink_icon_art_1798451257212,
                        ),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(132.dp)
                            .graphicsLayer {
                                scaleX = emblemScale.value
                                scaleY = emblemScale.value
                                rotationZ = if (isM3) 0f else emblemRotation.value
                                alpha = if (reduceMotion) 1f else (emblemScale.value - 0.3f).coerceIn(0f, 1f) / 0.7f
                            }
                            .clip(CircleShape),
                )
            }

            Spacer(modifier = Modifier.height(AuxioSpace.lg))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.alpha(textAlpha.value),
            )

            Spacer(modifier = Modifier.height(AuxioSpace.xs))

            Canvas(modifier = Modifier.fillMaxWidth(0.32f).height(if (isM3) 6.dp else 4.dp)) {
                val endX = size.width * lineProgress.value
                if (isM3) {
                    drawLine(
                        color = container,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawLine(
                    color = ink,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(endX, size.height / 2f),
                    strokeWidth = (if (isM3) 4.dp else 1.6.dp).toPx(),
                    cap = StrokeCap.Round,
                )
            }

            Spacer(modifier = Modifier.height(AuxioSpace.sm))

            Text(
                text = stringResource(R.string.info_app_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alpha(textAlpha.value),
            )
        }
    }
}
