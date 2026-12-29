package com.example.audio.visual

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Original, brand-free multi-layer vector renderers for headphones, speakers, charging cases,
 * specialty audio hardware, and generic fallback (categories 8–14 + fallback).
 */
internal fun DrawScope.drawHeadsetOrOtherCategory(
    category: AudioDeviceVisualCategory,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
) {
    val u = size.minDimension / 120f
    val outlineStroke = Stroke(width = 1.6f * p.strokeWidthScale * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val floatY = anim.breathingPhase * 1.4f * u

    when (category) {
        AudioDeviceVisualCategory.OVER_EAR -> drawOverEar(u, p, state, anim, outlineStroke, floatY)
        AudioDeviceVisualCategory.ON_EAR -> drawOnEar(u, p, outlineStroke, floatY)
        AudioDeviceVisualCategory.NECKBAND -> drawNeckband(u, p, outlineStroke, floatY)
        AudioDeviceVisualCategory.SPEAKER -> drawBluetoothSpeaker(u, p, state, anim, outlineStroke, floatY)
        AudioDeviceVisualCategory.CHARGING_CASE -> drawChargingCase(u, p, state, anim, outlineStroke, showDisplay = false)
        AudioDeviceVisualCategory.SMART_DISPLAY_CASE -> drawChargingCase(u, p, state, anim, outlineStroke, showDisplay = true)
        AudioDeviceVisualCategory.SPECIALTY -> drawSpecialtyHybrid(u, p, state, anim, outlineStroke, floatY)
        AudioDeviceVisualCategory.FALLBACK_GENERIC -> drawGenericAudioDevice(u, p, state, anim, outlineStroke, floatY)
        else -> Unit
    }
}

private fun DrawScope.drawGroundShadow(u: Float, p: DeviceVisualPalette, cy: Float, width: Float) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(p.shellShadow, Color.Transparent),
            center = Offset(60f * u, cy * u),
            radius = width * u * 0.52f,
        ),
        topLeft = Offset((60f - width * 0.5f) * u, (cy - 7f) * u),
        size = Size(width * u, 14f * u),
    )
}

/** 8. Full-size plush circumaural over-ear headphones with anodized yokes & earpad stitching */
private fun DrawScope.drawOverEar(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    floatY: Float,
) {
    drawGroundShadow(u, p, 102f, 82f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    withTransform({ translate(top = floatY) }) {
        // Outer structural headband arch
        val arch = Path().apply {
            moveTo(22f * u, 60f * u)
            cubicTo(20f * u, 12f * u, 100f * u, 12f * u, 98f * u, 60f * u)
        }
        drawPath(arch, color = p.metalTrim, style = Stroke(width = 11f * u, cap = StrokeCap.Round))
        drawPath(arch, color = p.outline, style = Stroke(width = 1.5f * u, cap = StrokeCap.Round))

        // Inner padded headband cushion
        val padArch = Path().apply {
            moveTo(31f * u, 33f * u)
            cubicTo(42f * u, 21f * u, 78f * u, 21f * u, 89f * u, 33f * u)
        }
        drawPath(padArch, color = p.cushion, style = Stroke(width = 6.2f * u, cap = StrokeCap.Round))

        // Left & right sliding metal yokes
        drawLine(p.metalTrim, Offset(22f * u, 50f * u), Offset(22f * u, 66f * u), strokeWidth = 4.6f * u, cap = StrokeCap.Round)
        drawLine(p.metalTrim, Offset(98f * u, 50f * u), Offset(98f * u, 66f * u), strokeWidth = 4.6f * u, cap = StrokeCap.Round)

        // Left & right plush ear cushions (inner) + anodized outer cups
        fun drawCup(mirror: Boolean) {
            val cushionX = if (mirror) 79f else 25f
            val shellX = if (mirror) 90f else 13f
            drawRoundRect(
                color = p.cushion,
                topLeft = Offset(cushionX * u, 52f * u),
                size = Size(16f * u, 42f * u),
                cornerRadius = CornerRadius(8f * u, 8f * u),
            )
            drawRoundRect(
                brush = shellBrush,
                topLeft = Offset(shellX * u, 54f * u),
                size = Size(17f * u, 38f * u),
                cornerRadius = CornerRadius(8.5f * u, 8.5f * u),
            )
            drawRoundRect(
                color = p.outline,
                topLeft = Offset(shellX * u, 54f * u),
                size = Size(17f * u, 38f * u),
                cornerRadius = CornerRadius(8.5f * u, 8.5f * u),
                style = stroke,
            )
            if (p.allowSpecularSheen) {
                drawLine(
                    color = p.highlight,
                    start = Offset((shellX + 5f) * u, 60f * u),
                    end = Offset((shellX + 5f) * u, 84f * u),
                    strokeWidth = 1.6f * u,
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCup(false)
        drawCup(true)

        // Subtle charging/low-battery LED on right earcup bottom
        val ledColor = when {
            state.isMainCharging -> p.chargingGreen
            state.mainBattery != null && state.mainBattery <= state.lowBatteryThreshold -> p.lowBatteryRed
            state.connected -> p.accent
            else -> p.outline.copy(alpha = 0.4f)
        }
        drawCircle(
            color = ledColor.copy(alpha = 0.25f + anim.chargePulse * 0.35f),
            radius = 4.2f * u,
            center = Offset(98.5f * u, 85f * u),
        )
        drawCircle(color = ledColor, radius = 2.0f * u, center = Offset(98.5f * u, 85f * u))
    }
}

/** 9. Compact retro-modern on-ear headphones with slim steel band & circular pads */
private fun DrawScope.drawOnEar(
    u: Float,
    p: DeviceVisualPalette,
    stroke: Stroke,
    floatY: Float,
) {
    drawGroundShadow(u, p, 96f, 70f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    withTransform({ translate(top = floatY) }) {
        val slimBand = Path().apply {
            moveTo(28f * u, 62f * u)
            cubicTo(26f * u, 16f * u, 94f * u, 16f * u, 92f * u, 62f * u)
        }
        drawPath(slimBand, color = p.metalTrim, style = Stroke(width = 4.2f * u, cap = StrokeCap.Round))
        drawPath(slimBand, color = p.outline.copy(alpha = 0.65f), style = Stroke(width = 1.2f * u))

        // Compact circular on-ear cups
        fun drawPad(cx: Float, offsetSign: Float) {
            drawOval(
                color = p.cushion,
                topLeft = Offset((cx - 8f * offsetSign) * u - 8f * u, 54f * u),
                size = Size(16f * u, 30f * u),
            )
            drawCircle(brush = shellBrush, radius = 14f * u, center = Offset(cx * u, 69f * u))
            drawCircle(color = p.outline, radius = 14f * u, center = Offset(cx * u, 69f * u), style = stroke)
            drawCircle(color = p.metalTrim.copy(alpha = 0.65f), radius = 6.5f * u, center = Offset(cx * u, 69f * u), style = Stroke(width = 1.4f * u))
        }
        drawPad(27f, -1f)
        drawPad(93f, 1f)
    }
}

/** 10. Ergonomic collar neckband with dangling magnetic earbuds */
private fun DrawScope.drawNeckband(
    u: Float,
    p: DeviceVisualPalette,
    stroke: Stroke,
    floatY: Float,
) {
    drawGroundShadow(u, p, 102f, 76f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    withTransform({ translate(top = floatY) }) {
        // U-shaped sculpted collar
        val collar = Path().apply {
            moveTo(30f * u, 64f * u)
            cubicTo(14f * u, 28f * u, 106f * u, 28f * u, 90f * u, 64f * u)
        }
        drawPath(collar, color = p.cushion, style = Stroke(width = 10.2f * u, cap = StrokeCap.Round))
        drawPath(collar, color = p.outline, style = Stroke(width = 1.5f * u, cap = StrokeCap.Round))

        // Metallic control pods on collar tips
        drawRoundRect(brush = shellBrush, topLeft = Offset(22f * u, 52f * u), size = Size(13f * u, 22f * u), cornerRadius = CornerRadius(6f * u, 6f * u))
        drawRoundRect(color = p.outline, topLeft = Offset(22f * u, 52f * u), size = Size(13f * u, 22f * u), cornerRadius = CornerRadius(6f * u, 6f * u), style = stroke)
        drawRoundRect(brush = shellBrush, topLeft = Offset(85f * u, 52f * u), size = Size(13f * u, 22f * u), cornerRadius = CornerRadius(6f * u, 6f * u))
        drawRoundRect(color = p.outline, topLeft = Offset(85f * u, 52f * u), size = Size(13f * u, 22f * u), cornerRadius = CornerRadius(6f * u, 6f * u), style = stroke)

        // Wire leads curving inward to magnetic earbuds
        drawPath(
            Path().apply {
                moveTo(29f * u, 74f * u)
                cubicTo(30f * u, 88f * u, 42f * u, 92f * u, 50f * u, 86f * u)
            },
            color = p.outline.copy(alpha = 0.75f),
            style = Stroke(width = 2.0f * u, cap = StrokeCap.Round),
        )
        drawPath(
            Path().apply {
                moveTo(91f * u, 74f * u)
                cubicTo(90f * u, 88f * u, 78f * u, 92f * u, 70f * u, 86f * u)
            },
            color = p.outline.copy(alpha = 0.75f),
            style = Stroke(width = 2.0f * u, cap = StrokeCap.Round),
        )

        // Dangling magnetic earbuds snapping together near center
        drawOval(brush = shellBrush, topLeft = Offset(44f * u, 78f * u), size = Size(14f * u, 13f * u))
        drawOval(color = p.outline, topLeft = Offset(44f * u, 78f * u), size = Size(14f * u, 13f * u), style = stroke)
        drawOval(brush = shellBrush, topLeft = Offset(62f * u, 78f * u), size = Size(14f * u, 13f * u))
        drawOval(color = p.outline, topLeft = Offset(62f * u, 78f * u), size = Size(14f * u, 13f * u), style = stroke)
    }
}

/** 11. Portable cylindrical Bluetooth speaker with woven acoustic grille & tactile top buttons */
private fun DrawScope.drawBluetoothSpeaker(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    floatY: Float,
) {
    drawGroundShadow(u, p, 94f, 92f)
    val bodyBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    withTransform({ translate(top = floatY) }) {
        // Carry strap loop on right
        drawArc(
            color = p.cushion,
            startAngle = -55f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(94f * u, 44f * u),
            size = Size(14f * u, 30f * u),
            style = Stroke(width = 3.2f * u, cap = StrokeCap.Round),
        )

        // Main pill body
        val rectTop = 36f * u
        val rectLeft = 14f * u
        val rectW = 86f * u
        val rectH = 48f * u
        drawRoundRect(brush = bodyBrush, topLeft = Offset(rectLeft, rectTop), size = Size(rectW, rectH), cornerRadius = CornerRadius(24f * u, 24f * u))
        drawRoundRect(color = p.outline, topLeft = Offset(rectLeft, rectTop), size = Size(rectW, rectH), cornerRadius = CornerRadius(24f * u, 24f * u), style = stroke)

        // Acoustic woven cross-hatch dot grille
        val dotColor = p.mesh.copy(alpha = 0.40f)
        for (row in 0..4) {
            for (col in 0..8) {
                val dx = (27f + col * 7.5f + if (row % 2 == 0) 0f else 3.2f) * u
                val dy = (46f + row * 6.8f) * u
                if (dx in (24f * u)..(90f * u)) {
                    drawCircle(color = dotColor, radius = 1.45f * u, center = Offset(dx, dy))
                }
            }
        }

        // Tactile raised buttons across the center
        drawRoundRect(color = p.accent.copy(alpha = 0.8f), topLeft = Offset(42f * u, 40f * u), size = Size(30f * u, 3.2f * u), cornerRadius = CornerRadius(1.6f * u, 1.6f * u))
        // Passive radiator end rings
        drawOval(color = p.metalTrim.copy(alpha = 0.6f), topLeft = Offset(16f * u, 42f * u), size = Size(7f * u, 36f * u), style = Stroke(width = 1.6f * u))
        drawOval(color = p.metalTrim.copy(alpha = 0.6f), topLeft = Offset(91f * u, 42f * u), size = Size(7f * u, 36f * u), style = Stroke(width = 1.6f * u))

        // Live bass-pulse indicator LED bar
        val ledColor = when {
            state.isMainCharging -> p.chargingGreen
            state.mainBattery != null && state.mainBattery <= state.lowBatteryThreshold -> p.lowBatteryRed
            else -> p.accent
        }
        drawCircle(
            color = ledColor.copy(alpha = 0.25f + anim.chargePulse * 0.35f),
            radius = 4.0f * u,
            center = Offset(57f * u, 77f * u),
        )
        drawCircle(color = ledColor, radius = 1.9f * u, center = Offset(57f * u, 77f * u))
    }
}

/** 12 & 13. Pebble Charging Case & Smart OLED Display Charging Case with animated hinged lid */
private fun DrawScope.drawChargingCase(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    showDisplay: Boolean,
) {
    drawGroundShadow(u, p, 102f, 84f)
    val caseBrush = Brush.verticalGradient(listOf(p.shellTop, p.caseOuter))
    val open = anim.lidOpen.coerceIn(0f, 1f)

    // Back cavity visible when lid swings open
    if (open > 0.04f) {
        drawRoundRect(
            color = p.caseInner,
            topLeft = Offset(25f * u, (42f - open * 10f) * u),
            size = Size(70f * u, (26f + open * 10f) * u),
            cornerRadius = CornerRadius(18f * u, 18f * u),
        )
        // Subtle earbud tops peeking out as the lid opens
        val budLift = (1f - (1f - open) * (1f - open)) * 12f * u
        drawOval(color = p.shellTop, topLeft = Offset(34f * u, (44f * u - budLift)), size = Size(18f * u, 18f * u))
        drawOval(color = p.outline, topLeft = Offset(34f * u, (44f * u - budLift)), size = Size(18f * u, 18f * u), style = Stroke(width = 1.3f * u))
        drawOval(color = p.shellTop, topLeft = Offset(68f * u, (44f * u - budLift)), size = Size(18f * u, 18f * u))
        drawOval(color = p.outline, topLeft = Offset(68f * u, (44f * u - budLift)), size = Size(18f * u, 18f * u), style = Stroke(width = 1.3f * u))
    }

    // Animated hinged top lid swinging smoothly upward
    val lidTop = (28f - open * 17f) * u
    val lidHeight = (29f - open * 6f) * u
    drawRoundRect(
        brush = caseBrush,
        topLeft = Offset(22f * u, lidTop),
        size = Size(76f * u, lidHeight),
        cornerRadius = CornerRadius(20f * u, 20f * u),
    )
    drawRoundRect(
        color = p.outline,
        topLeft = Offset(22f * u, lidTop),
        size = Size(76f * u, lidHeight),
        cornerRadius = CornerRadius(20f * u, 20f * u),
        style = stroke,
    )

    // Lower main body
    drawRoundRect(
        brush = caseBrush,
        topLeft = Offset(22f * u, 49f * u),
        size = Size(76f * u, 46f * u),
        cornerRadius = CornerRadius(22f * u, 22f * u),
    )
    drawRoundRect(
        color = p.outline,
        topLeft = Offset(22f * u, 49f * u),
        size = Size(76f * u, 46f * u),
        cornerRadius = CornerRadius(22f * u, 22f * u),
        style = stroke,
    )
    // Metallic hinge lip groove
    drawLine(
        color = p.metalTrim,
        start = Offset(48f * u, 50f * u),
        end = Offset(72f * u, 50f * u),
        strokeWidth = 2.6f * u,
        cap = StrokeCap.Round,
    )

    if (showDisplay) {
        // Embedded crisp OLED status screen on smart display case
        drawRoundRect(
            color = p.screenBg,
            topLeft = Offset(34f * u, 56f * u),
            size = Size(52f * u, 31f * u),
            cornerRadius = CornerRadius(9f * u, 9f * u),
        )
        drawRoundRect(
            color = p.accent.copy(alpha = 0.55f),
            topLeft = Offset(34f * u, 56f * u),
            size = Size(52f * u, 31f * u),
            cornerRadius = CornerRadius(9f * u, 9f * u),
            style = Stroke(width = 1.2f * u),
        )
        // Minimal waveform / status bars on the OLED screen
        val bars = listOf(0.42f, 0.72f, 0.56f, 0.88f, 0.62f, 0.36f)
        bars.forEachIndexed { idx, h ->
            val bx = (42f + idx * 6.5f) * u
            val bh = (12f * h + anim.breathingPhase * 2f) * u
            drawLine(
                color = if (state.connected) p.accent else Color.White.copy(alpha = 0.45f),
                start = Offset(bx, 76f * u - bh / 2f),
                end = Offset(bx, 76f * u + bh / 2f),
                strokeWidth = 2.8f * u,
                cap = StrokeCap.Round,
            )
        }
        // Tiny battery level strip across top of OLED screen
        val frac = ((state.caseBattery ?: state.mainBattery ?: 0) / 100f).coerceIn(0f, 1f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(44f * u, 61.5f * u),
            size = Size(32f * u, 2.8f * u),
            cornerRadius = CornerRadius(1.4f * u, 1.4f * u),
        )
        if (frac > 0f) {
            drawRoundRect(
                color = if (state.isCaseCharging) p.chargingGreen else if (frac <= 0.2f) p.lowBatteryRed else p.chargingGreen,
                topLeft = Offset(44f * u, 61.5f * u),
                size = Size(32f * frac * u, 2.8f * u),
                cornerRadius = CornerRadius(1.4f * u, 1.4f * u),
            )
        }
    } else {
        // Subtle front LED indicator pinhole
        val ledColor = when {
            state.isCaseCharging -> p.chargingGreen
            state.caseBattery != null && state.caseBattery <= state.lowBatteryThreshold -> p.lowBatteryRed
            state.connected -> p.accent
            else -> p.outline.copy(alpha = 0.45f)
        }
        drawCircle(
            color = ledColor.copy(alpha = 0.22f + anim.chargePulse * 0.4f),
            radius = 5f * u,
            center = Offset(60f * u, 70f * u),
        )
        drawCircle(color = ledColor, radius = 2.3f * u, center = Offset(60f * u, 70f * u))
    }

    // Bottom USB-C port recess
    drawRoundRect(
        color = p.innerCavity,
        topLeft = Offset(54f * u, 92.6f * u),
        size = Size(12f * u, 2.4f * u),
        cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
    )
}

/** 14. Specialty futuristic dual-driver / hybrid monitor geometry */
private fun DrawScope.drawSpecialtyHybrid(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    floatY: Float,
) {
    drawGroundShadow(u, p, 96f, 80f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    fun drawUnit(mirror: Boolean) {
        val mx: (Float) -> Float = { x -> if (mirror) 120f - x else x }
        withTransform({ translate(top = floatY) }) {
            // Sculpted polygonal acoustic shell
            val hex = Path().apply {
                moveTo(mx(22f) * u, 50f * u)
                lineTo(mx(34f) * u, 30f * u)
                lineTo(mx(52f) * u, 34f * u)
                lineTo(mx(55f) * u, 60f * u)
                lineTo(mx(42f) * u, 82f * u)
                lineTo(mx(25f) * u, 72f * u)
                close()
            }
            drawPath(hex, brush = shellBrush)
            drawPath(hex, color = p.outline, style = stroke)

            // Visible transparent-inspired dual acoustic chambers
            drawCircle(color = p.innerCavity, radius = 8.2f * u, center = Offset(mx(39f) * u, 51f * u))
            drawCircle(color = p.accent.copy(alpha = 0.72f), radius = 4.6f * u, center = Offset(mx(39f) * u, 51f * u), style = Stroke(width = 1.6f * u))
            drawCircle(color = p.metalTrim, radius = 3.8f * u, center = Offset(mx(39f) * u, 67f * u))

            // Detachable loop connector stem
            drawLine(
                color = p.metalTrim,
                start = Offset(mx(38f) * u, 31f * u),
                end = Offset(mx(44f) * u, 21f * u),
                strokeWidth = 3.0f * u,
                cap = StrokeCap.Round,
            )
            if (state.isAnyCharging) {
                drawCircle(color = p.chargingGreen.copy(alpha = 0.45f + anim.chargePulse * 0.4f), radius = 2.4f * u, center = Offset(mx(39f) * u, 51f * u))
            }
        }
    }
    drawUnit(false)
    drawUnit(true)
}

/** Clean geometric fallback for unknown or unclassified audio devices */
private fun DrawScope.drawGenericAudioDevice(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    floatY: Float,
) {
    drawGroundShadow(u, p, 94f, 64f)
    withTransform({ translate(top = floatY) }) {
        val center = Offset(60f * u, 56f * u)
        drawCircle(
            brush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom)),
            radius = 28f * u,
            center = center,
        )
        drawCircle(color = p.outline, radius = 28f * u, center = center, style = stroke)
        // Acoustic wave rings
        val waveAlpha = if (state.connected) 0.55f + anim.breathingPhase * 0.2f else 0.25f
        drawCircle(color = p.accent.copy(alpha = waveAlpha), radius = 16f * u, center = center, style = Stroke(width = 2.2f * u))
        drawCircle(color = p.accent.copy(alpha = waveAlpha * 0.65f), radius = 8f * u, center = center)
    }
}
