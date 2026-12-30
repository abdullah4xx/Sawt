package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.LocalAppVisualStyle
import dev.ggoggam.inklet.LocalInkletReduceMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unconventional hand-drawn chalk halo + rotating dashed rings + floating sketch ticks
 * wrapped around the Now Playing artwork. Switches to a sleek orbital progress halo + soft aura in Material 3 mode.
 */
@Composable
fun ChalkVinylStage(
    isPlaying: Boolean,
    seed: Int,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    content: @Composable () -> Unit,
) {
    val isM3 = LocalAppVisualStyle.current != AppVisualStyle.INKLET
    val reduceMotion = LocalInkletReduceMotion.current
    val active = isPlaying && !reduceMotion
    val ink = MaterialTheme.colorScheme.outline
    val softInk = MaterialTheme.colorScheme.outlineVariant

    val spin = remember { Animatable(0f) }
    val idleTransition = rememberInfiniteTransition(label = "chalk_stage")
    val pulseState =
        if (active) {
            idleTransition.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
                label = "pulse_phase",
            )
        } else {
            null
        }

    val driftState =
        if (active) {
            idleTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
                label = "drift_phase",
            )
        } else {
            null
        }

    LaunchedEffect(active) {
        if (active) {
            while (true) {
                val target = spin.value + 360f
                spin.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 16_000, easing = LinearEasing),
                )
            }
        }
    }

    val drawReveal = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(seed, reduceMotion) {
        if (reduceMotion) {
            drawReveal.snapTo(1f)
        } else {
            drawReveal.snapTo(0f)
            drawReveal.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val currentProgress by rememberUpdatedState(progress.coerceIn(0f, 1f))

    val chalkInk = MaterialTheme.colorScheme.onBackground
    val bgColor = MaterialTheme.colorScheme.background
    val tonearmSwingState =
        animateFloatAsState(
            targetValue = if (isPlaying) 1f else 0f,
            animationSpec =
                if (reduceMotion) tween(1)
                else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
            label = "chalk_tonearm_swing",
        )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isM3) {
            // Minimal, modern Material 3 orbital progress ring + soft radial aura glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val minDim = minOf(size.width, size.height)
                val reveal = drawReveal.value
                val pulse = pulseState?.value ?: 0f
                val auraR = minDim * (0.50f + if (active) sin(pulse) * 0.025f else 0f)

                // Soft feathered aura fading smoothly into background (no hard edges)
                drawCircle(
                    brush =
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors =
                                listOf(
                                    primaryContainer.copy(alpha = 0.34f * reveal),
                                    primaryContainer.copy(alpha = 0.12f * reveal),
                                    androidx.compose.ui.graphics.Color.Transparent,
                                ),
                            center = Offset(cx, cy),
                            radius = auraR,
                        ),
                    radius = auraR,
                    center = Offset(cx, cy),
                )

                // Thin minimal orbital track around artwork
                val trackR = minDim * 0.455f * (0.94f + 0.06f * reveal)
                val trackStroke = 2.dp.toPx()
                drawCircle(
                    color = outlineVariant.copy(alpha = 0.32f * reveal),
                    radius = trackR,
                    center = Offset(cx, cy),
                    style = Stroke(width = trackStroke),
                )

                // Active progress arc sweeping smoothly from 12 o'clock
                val sweep = 360f * currentProgress * reveal
                if (sweep > 0.5f) {
                    drawArc(
                        color = primary,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(cx - trackR, cy - trackR),
                        size = Size(trackR * 2f, trackR * 2f),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Minimal luminous dot riding the tip of the arc
                    val endRad = Math.toRadians((-90f + sweep).toDouble())
                    val dotX = cx + cos(endRad).toFloat() * trackR
                    val dotY = cy + sin(endRad).toFloat() * trackR
                    drawCircle(
                        color = primary.copy(alpha = 0.28f),
                        radius = 7.dp.toPx(),
                        center = Offset(dotX, dotY),
                    )
                    drawCircle(
                        color = primary,
                        radius = 3.8.dp.toPx(),
                        center = Offset(dotX, dotY),
                    )
                }

                // The same continuous motion the ink stage runs, at the same timings: a slow
                // orbiting halo, drifting dust and rising notes, so every theme moves alike.
                val drift = driftState?.value ?: 0f
                val orbitR = minDim * 0.50f
                for (a in 0 until 6) {
                    val start = (spin.value * 0.16f) + a * 60f + ((seed + a * 11) % 9)
                    drawArc(
                        color = primary.copy(alpha = (if (a % 2 == 0) 0.20f else 0.10f) * reveal),
                        startAngle = start,
                        sweepAngle = 30f * reveal,
                        useCenter = false,
                        topLeft = Offset(cx - orbitR, cy - orbitR),
                        size = Size(orbitR * 2f, orbitR * 2f),
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                for (i in 0 until 18) {
                    val angleDeg = (i * 20f) - spin.value * 0.14f + (seed % 13)
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    val radialOffset = minDim * (0.53f + ((i * 5 + seed) % 5) * 0.011f)
                    val px = cx + cos(angleRad).toFloat() * radialOffset
                    val py = cy + sin(angleRad).toFloat() * radialOffset
                    val speckAlpha = (0.10f + 0.22f * ((sin(pulse + i * 0.9f) + 1f) / 2f)) * reveal
                    drawCircle(
                        color = primary.copy(alpha = speckAlpha),
                        radius = (if (i % 4 == 0) 1.8.dp else 1.dp).toPx(),
                        center = Offset(px, py),
                    )
                }
                if (active || reveal < 1f) {
                    for (i in 0..3) {
                        val t = (drift + i * 0.25f) % 1f
                        val alpha = sin(t * PI).toFloat() * 0.34f * reveal
                        val side = if (i % 2 == 0) -1f else 1f
                        val startX = cx + side * minDim * 0.51f
                        val y = cy + minDim * 0.14f - t * minDim * 0.5f
                        drawLine(
                            color = primary.copy(alpha = alpha),
                            start = Offset(startX - 3.5.dp.toPx(), y + 2.dp.toPx()),
                            end = Offset(startX + 3.5.dp.toPx(), y - 2.5.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseR = minOf(size.width, size.height) * 0.405f
                val reveal = drawReveal.value
                val pulse = pulseState?.value ?: 0f
                val drift = driftState?.value ?: 0f

                // Delicate outer hand-drawn orbital chalk halo
                val outerR = baseR * 1.15f
                val arcCount = 6
                for (a in 0 until arcCount) {
                    val start = (spin.value * 0.16f) + a * (360f / arcCount) + ((seed + a * 11) % 9)
                    drawArc(
                        color = chalkInk.copy(alpha = (if (a % 2 == 0) 0.24f else 0.12f) * reveal),
                        startAngle = start,
                        sweepAngle = 32f * reveal,
                        useCenter = false,
                        topLeft = Offset(cx - outerR, cy - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Crisp circular chalk progress track hugging the vinyl perimeter
                val progR = baseR * 1.07f
                drawCircle(
                    color = chalkInk.copy(alpha = 0.15f * reveal),
                    radius = progR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1.dp.toPx()),
                )
                val sweep = 360f * currentProgress * reveal
                if (sweep > 0.5f) {
                    drawArc(
                        color = chalkInk.copy(alpha = 0.88f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(cx - progR, cy - progR),
                        size = Size(progR * 2f, progR * 2f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Chalk nib bead marking current progress angle
                    val endRad = Math.toRadians((-90f + sweep).toDouble())
                    val tipX = cx + cos(endRad).toFloat() * progR
                    val tipY = cy + sin(endRad).toFloat() * progR
                    drawCircle(color = bgColor, radius = 5.dp.toPx(), center = Offset(tipX, tipY))
                    drawCircle(color = chalkInk, radius = 3.2.dp.toPx(), center = Offset(tipX, tipY))
                }

                // Sparse chalk dust grain floating lightly around the record
                val speckCount = 18
                for (i in 0 until speckCount) {
                    val angleDeg = (i * (360f / speckCount)) - spin.value * 0.14f + (seed % 13)
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    val radialOffset = baseR * (1.13f + ((i * 5 + seed) % 5) * 0.022f)
                    val px = cx + cos(angleRad).toFloat() * radialOffset
                    val py = cy + sin(angleRad).toFloat() * radialOffset
                    val speckAlpha = (0.14f + 0.30f * ((sin(pulse + i * 0.9f) + 1f) / 2f)) * reveal
                    drawCircle(
                        color = chalkInk.copy(alpha = speckAlpha),
                        radius = (if (i % 4 == 0) 1.8.dp else 1.dp).toPx(),
                        center = Offset(px, py),
                    )
                }

                // Subtle rising hand-sketched note ticks while playing
                if (active || reveal < 1f) {
                    for (i in 0..3) {
                        val t = (drift + i * 0.25f) % 1f
                        val alpha = sin(t * PI).toFloat() * 0.42f * reveal
                        val side = if (i % 2 == 0) -1f else 1f
                        val startX = cx + side * baseR * (1.02f + (i % 2) * 0.12f)
                        val y = cy + baseR * 0.28f - t * baseR * 1.0f
                        drawLine(
                            color = chalkInk.copy(alpha = alpha),
                            start = Offset(startX - 3.5.dp.toPx(), y + 2.dp.toPx()),
                            end = Offset(startX + 3.5.dp.toPx(), y - 2.5.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize(if (isM3) 0.78f else 0.76f)
                    .graphicsLayer {
                        val pulse = pulseState?.value ?: 0f
                        val breathe = if (active) 1f + sin(pulse) * 0.012f else 1f
                        scaleX = breathe * (0.92f + 0.08f * drawReveal.value)
                        scaleY = breathe * (0.92f + 0.08f * drawReveal.value)
                        rotationZ = if (isM3) spin.value * 0.6f else spin.value * 0.45f
                    },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }

        // Hand-drawn animated chalk turntable tonearm (Chalk/Inklet mode only)
        if (!isM3) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val minDim = minOf(size.width, size.height)
                val cx = size.width / 2f
                val cy = size.height / 2f
                val reveal = drawReveal.value
                val engaged = tonearmSwingState.value

                // Pivot sits cleanly in the top-right margin outside the vinyl record
                val pivot = Offset(cx + minDim * 0.39f, cy - minDim * 0.37f)
                val restAngle = Math.toRadians(98.0)   // resting neatly down-right off the disc
                val playAngle = Math.toRadians(126.0)  // lowered gently across the vinyl grooves
                val armAngle = restAngle + (playAngle - restAngle) * engaged
                val armLen = minDim * 0.44f
                val backLen = minDim * 0.085f

                val dirX = cos(armAngle).toFloat()
                val dirY = sin(armAngle).toFloat()

                // Slight kink for authentic S/J turntable headshell silhouette
                val elbow = Offset(pivot.x + dirX * (armLen * 0.78f), pivot.y + dirY * (armLen * 0.78f))
                val headAngle = armAngle + Math.toRadians(18.0)
                val tip = Offset(
                    elbow.x + cos(headAngle).toFloat() * (armLen * 0.24f),
                    elbow.y + sin(headAngle).toFloat() * (armLen * 0.24f),
                )
                val rear = Offset(pivot.x - dirX * backLen, pivot.y - dirY * backLen)

                // Soft shadow offset under tonearm for subtle paper depth
                val shadowOffset = Offset(1.5.dp.toPx(), 2.dp.toPx())
                drawLine(
                    color = bgColor.copy(alpha = 0.75f * reveal),
                    start = rear + shadowOffset,
                    end = elbow + shadowOffset,
                    strokeWidth = 4.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Main tonearm tube
                drawLine(
                    color = chalkInk.copy(alpha = 0.92f * reveal),
                    start = rear,
                    end = elbow,
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Headshell & stylus cartridge
                drawLine(
                    color = chalkInk.copy(alpha = 0.95f * reveal),
                    start = elbow,
                    end = tip,
                    strokeWidth = 5.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = bgColor.copy(alpha = reveal),
                    radius = 2.dp.toPx(),
                    center = tip,
                )

                // Counterweight bar at the rear tail
                val perpX = -dirY
                val perpY = dirX
                drawLine(
                    color = chalkInk.copy(alpha = 0.85f * reveal),
                    start = Offset(rear.x - perpX * 5.5.dp.toPx(), rear.y - perpY * 5.5.dp.toPx()),
                    end = Offset(rear.x + perpX * 5.5.dp.toPx(), rear.y + perpY * 5.5.dp.toPx()),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Turntable pivot bearing ring & center pin
                drawCircle(
                    color = bgColor.copy(alpha = reveal),
                    radius = 12.dp.toPx(),
                    center = pivot,
                )
                drawCircle(
                    color = chalkInk.copy(alpha = 0.9f * reveal),
                    radius = 11.dp.toPx(),
                    center = pivot,
                    style = Stroke(width = 1.8.dp.toPx()),
                )
                drawCircle(
                    color = chalkInk.copy(alpha = 0.92f * reveal),
                    radius = 4.dp.toPx(),
                    center = pivot,
                )
            }
        }
    }
}

/**
 * Unified interactive waveform & seek progress bar:
 * - Material 3 mode: Expressive vertical rounded pill bars with clear primary/unplayed split and pill scrubber thumb.
 * - Chalk / Inklet mode: Double hand-drawn flowing chalk wave split into inked played path and muted unplayed sketch with chalk nib thumb.
 */
@Composable
fun ChalkWaveformRibbon(
    progress: Float,
    isPlaying: Boolean,
    seed: Int,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isM3 = LocalAppVisualStyle.current != AppVisualStyle.INKLET
    val reduceMotion = LocalInkletReduceMotion.current
    val active = isPlaying && !reduceMotion
    val playedColor = MaterialTheme.colorScheme.primary
    val unplayedColor =
        if (isM3) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.outlineVariant
    val thumbBg = MaterialTheme.colorScheme.background

    val phaseState =
        if (active) {
            val t = rememberInfiniteTransition(label = "chalk_wave")
            t.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
                label = "wave_phase",
            )
        } else {
            null
        }

    var isDragging by remember { mutableStateOf(false) }
    val thumbScaleState =
        animateFloatAsState(
            targetValue = if (isDragging) 1.24f else 1f,
            animationSpec =
                if (reduceMotion) tween(1)
                else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "wave_thumb_scale",
        )

    val currentProgress by rememberUpdatedState(progress.coerceIn(0f, 1f))
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnSeekFinished by rememberUpdatedState(onSeekFinished)

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(60.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        currentOnSeek(fraction)
                        currentOnSeekFinished()
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            currentOnSeek(fraction)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            currentOnSeek(fraction)
                        },
                        onDragEnd = {
                            isDragging = false
                            currentOnSeekFinished()
                        },
                        onDragCancel = {
                            isDragging = false
                            currentOnSeekFinished()
                        },
                    )
                },
    ) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val thumbPad = 8.dp.toPx()
        val usableW = (w - thumbPad * 2f).coerceAtLeast(1f)
        val frac = currentProgress
        val thumbX = thumbPad + frac * usableW
        val phase = phaseState?.value ?: 0.6f
        val tScale = thumbScaleState.value

        if (isM3) {
            // Expressive Google Material 3 unified vertical pill waveform scrubber
            val barCount = 34
            val spacing = usableW / (barCount - 1).coerceAtLeast(1)
            val barWidth = (spacing * 0.48f).coerceIn(3.dp.toPx(), 4.5.dp.toPx())
            for (i in 0 until barCount) {
                val x = thumbPad + i * spacing
                val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                val envelope = 0.28f + 0.72f * sin(norm * PI).toFloat()
                val pseudo = 0.55f + 0.45f * abs(sin(i * 1.73f + seed * 0.37f))
                val isPlayed = x <= thumbX
                val motion =
                    if (active && isPlayed) (0.72f + 0.28f * sin(phase * 1.9f + i * 0.58f + seed))
                    else 1f
                val baseHalf = (4.dp.toPx() + pseudo * h * 0.34f * envelope) * motion
                val halfLen = if (isPlayed) baseHalf else baseHalf * 0.78f
                drawLine(
                    color = if (isPlayed) playedColor else unplayedColor,
                    start = Offset(x, cy - halfLen),
                    end = Offset(x, cy + halfLen),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round,
                )
            }
            // Crisp M3 Expressive vertical pill scrubber thumb
            val pillW = 4.5.dp.toPx() * tScale
            val pillH = 30.dp.toPx() * tScale
            drawRoundRect(
                color = thumbBg,
                topLeft = Offset(thumbX - pillW / 2f - 2.dp.toPx(), cy - pillH / 2f - 1.dp.toPx()),
                size = Size(pillW + 4.dp.toPx(), pillH + 2.dp.toPx()),
                cornerRadius = CornerRadius(pillW, pillW),
            )
            drawRoundRect(
                color = playedColor,
                topLeft = Offset(thumbX - pillW / 2f, cy - pillH / 2f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillW / 2f, pillW / 2f),
            )
            return@Canvas
        }

        // Chalk / Inklet unified double flowing wave scrubber
        val primaryWave = Path()
        val echoWave = Path()
        val steps = 56
        val ampScale = if (active) 1f else 0.32f
        for (i in 0..steps) {
            val norm = i.toFloat() / steps
            val x = thumbPad + norm * usableW
            val envelope = 0.25f + 0.75f * sin(norm * PI).toFloat()
            val y1 =
                cy +
                    sin(norm * 11f + phase + seed * 0.1f) * (h * 0.22f) * envelope * ampScale +
                    sin(norm * 24f - phase * 1.3f) * (h * 0.06f) * envelope * ampScale
            val y2 =
                cy +
                    sin(norm * 8.5f - phase * 0.8f + 1.2f) * (h * 0.14f) * envelope * ampScale
            if (i == 0) {
                primaryWave.moveTo(x, y1)
                echoWave.moveTo(x, y2)
            } else {
                primaryWave.lineTo(x, y1)
                echoWave.lineTo(x, y2)
            }
        }

        // Subtle horizontal chalk baseline so progress always reads at a glance
        drawLine(
            color = unplayedColor.copy(alpha = 0.5f),
            start = Offset(thumbPad, cy),
            end = Offset(w - thumbPad, cy),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Unplayed right side: soft muted chalk sketch
        clipRect(left = thumbX) {
            drawPath(
                path = echoWave,
                color = unplayedColor.copy(alpha = 0.45f),
                style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = primaryWave,
                color = unplayedColor,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Played left side: bold inked chalk wave + lively vertical sketch ticks
        clipRect(right = thumbX) {
            drawPath(
                path = echoWave,
                color = playedColor.copy(alpha = 0.35f),
                style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = primaryWave,
                color = playedColor,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val barCount = 26
            val spacing = usableW / (barCount - 1).coerceAtLeast(1)
            for (i in 0 until barCount) {
                val x = thumbPad + i * spacing
                val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                val envelope = 0.2f + 0.8f * sin(norm * PI).toFloat()
                val energy = (sin(phase * 1.6f + i * 0.85f + seed) + 1f) * 0.5f
                val halfLen = (2.dp.toPx() + energy * h * 0.28f * envelope) * (if (active) 1f else 0.45f)
                val tilt = ((i % 3) - 1) * 1.1.dp.toPx()
                drawLine(
                    color = playedColor.copy(alpha = 0.28f + energy * 0.42f),
                    start = Offset(x - tilt, cy - halfLen),
                    end = Offset(x + tilt, cy + halfLen),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Sketched vertical chalk nib marker & dot thumb at current position
        val markerHalf = 14.dp.toPx() * tScale
        drawLine(
            color = playedColor,
            start = Offset(thumbX, cy - markerHalf),
            end = Offset(thumbX, cy + markerHalf),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = thumbBg,
            radius = 7.dp.toPx() * tScale,
            center = Offset(thumbX, cy),
        )
        drawCircle(
            color = playedColor,
            radius = 5.dp.toPx() * tScale,
            center = Offset(thumbX, cy),
        )
    }
}

/**
 * Compact 4-bar animated chalk equalizer used in MiniPlaybackBar and playing song rows.
 */
@Composable
fun ChalkMiniEqualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalInkletReduceMotion.current
    val active = isPlaying && !reduceMotion
    val ink = MaterialTheme.colorScheme.primary

    val phaseState =
        if (active) {
            val t = rememberInfiniteTransition(label = "chalk_eq")
            t.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                label = "eq_phase",
            )
        } else {
            null
        }

    Canvas(modifier = modifier.size(18.dp).padding(vertical = 2.dp)) {
        val phase = phaseState?.value ?: 0.4f
        val bars = 4
        val step = size.width / bars
        for (i in 0 until bars) {
            val x = step * i + step / 2f
            val norm =
                if (active) ((sin(phase * (1.2f + i * 0.35f) + i * 1.6f) + 1f) * 0.5f)
                else 0.25f + (i % 2) * 0.15f
            val topY = size.height * (1f - (0.22f + norm * 0.72f))
            drawLine(
                color = ink,
                start = Offset(x, size.height),
                end = Offset(x, topY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
