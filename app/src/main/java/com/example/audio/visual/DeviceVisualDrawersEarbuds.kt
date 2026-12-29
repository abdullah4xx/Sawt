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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Original, brand-free multi-layer vector renderers for earbud hardware categories (1–7):
 * TWS_OPEN, TWS_IN_EAR, STEMLESS, STEM_STYLE, OPEN_EAR, EAR_HOOK, BONE_CONDUCTION.
 */
internal fun DrawScope.drawEarbudCategory(
    category: AudioDeviceVisualCategory,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
) {
    val u = size.minDimension / 120f
    val outlineStroke = Stroke(width = 1.6f * p.strokeWidthScale * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val liftY = -anim.budsLift * 4.5f * u + anim.breathingPhase * 1.4f * u

    when (category) {
        AudioDeviceVisualCategory.TWS_OPEN -> drawTwsOpenPair(u, p, state, anim, outlineStroke, liftY)
        AudioDeviceVisualCategory.TWS_IN_EAR -> drawTwsInEarPair(u, p, state, anim, outlineStroke, liftY)
        AudioDeviceVisualCategory.STEMLESS -> drawStemlessPair(u, p, state, anim, outlineStroke, liftY)
        AudioDeviceVisualCategory.STEM_STYLE -> drawStemStylePair(u, p, state, anim, outlineStroke, liftY)
        AudioDeviceVisualCategory.OPEN_EAR -> drawOpenEarPair(u, p, state, anim, outlineStroke, liftY)
        AudioDeviceVisualCategory.EAR_HOOK -> drawEarHookPair(u, p, state, anim, outlineStroke, liftY)
        AudioDeviceVisualCategory.BONE_CONDUCTION -> drawBoneConduction(u, p, anim, outlineStroke)
        else -> Unit
    }
}

private fun DrawScope.drawFloorShadow(u: Float, p: DeviceVisualPalette, centerY: Float, width: Float, alphaMul: Float = 1f) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(p.shellShadow.copy(alpha = p.shellShadow.alpha * alphaMul), Color.Transparent),
            center = Offset(60f * u, centerY * u),
            radius = width * u * 0.55f,
        ),
        topLeft = Offset((60f - width * 0.5f) * u, (centerY - 7f) * u),
        size = Size(width * u, 14f * u),
    )
}

private fun DrawScope.drawStatusDot(u: Float, center: Offset, active: Boolean, charging: Boolean, low: Boolean, p: DeviceVisualPalette, pulse: Float) {
    val color = when {
        charging -> p.chargingGreen
        low -> p.lowBatteryRed
        active -> p.accent
        else -> p.outline.copy(alpha = 0.35f)
    }
    if (charging || low) {
        drawCircle(
            color = color.copy(alpha = 0.22f + pulse * 0.35f),
            radius = (4.8f + pulse * 2.2f) * u,
            center = center,
        )
    }
    drawCircle(color = color, radius = 2.4f * u, center = center)
}

/** 1. Classic open-fit TWS earbuds with rounded acoustic shell & short tapered stem */
private fun DrawScope.drawTwsOpenPair(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    liftY: Float,
) {
    drawFloorShadow(u, p, 99f, 68f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    fun drawBud(mirror: Boolean) {
        val mx: (Float) -> Float = { x -> if (mirror) 120f - x else x }
        val angle = if (mirror) -6f else 6f
        val pivot = Offset(mx(38f) * u, 60f * u + liftY)
        withTransform({
            translate(top = liftY)
            rotate(degrees = angle, pivot = pivot)
        }) {
            val path = Path().apply {
                moveTo(mx(42f) * u, 88f * u)
                lineTo(mx(42f) * u, 54f * u)
                cubicTo(mx(34f) * u, 55f * u, mx(22f) * u, 51f * u, mx(21f) * u, 39f * u)
                cubicTo(mx(20f) * u, 26f * u, mx(34f) * u, 20f * u, mx(46f) * u, 24f * u)
                cubicTo(mx(53f) * u, 27f * u, mx(54f) * u, 36f * u, mx(53f) * u, 46f * u)
                lineTo(mx(53f) * u, 88f * u)
                cubicTo(mx(53f) * u, 95f * u, mx(42f) * u, 95f * u, mx(42f) * u, 88f * u)
                close()
            }
            drawPath(path, brush = shellBrush)
            drawPath(path, color = p.outline, style = stroke)

            // Front acoustic speaker mesh & pressure vent
            val grilleX = if (mirror) 86f else 25.5f
            drawOval(
                color = p.mesh,
                topLeft = Offset(grilleX * u, 31f * u),
                size = Size(8.5f * u, 13.5f * u),
            )
            val ventX = if (mirror) 71f else 44f
            drawRoundRect(
                color = p.innerCavity,
                topLeft = Offset(ventX * u, 34f * u),
                size = Size(5f * u, 2.4f * u),
                cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
            )
            // Metallic charging contact tip at stem bottom
            drawRoundRect(
                color = p.metalTrim,
                topLeft = Offset((if (mirror) 67f else 42f) * u, 86f * u),
                size = Size(11f * u, 4.2f * u),
                cornerRadius = CornerRadius(2.1f * u, 2.1f * u),
            )
            if (p.allowSpecularSheen) {
                drawLine(
                    color = p.highlight,
                    start = Offset(mx(49f) * u, 50f * u),
                    end = Offset(mx(49f) * u, 80f * u),
                    strokeWidth = 1.6f * u,
                    cap = StrokeCap.Round,
                )
            }
            val bat = if (mirror) state.rightBattery else state.leftBattery
            val chg = if (mirror) state.isRightCharging else state.isLeftCharging
            if (chg || (bat != null && bat <= state.lowBatteryThreshold)) {
                drawStatusDot(u, Offset(mx(47.5f) * u, 70f * u), state.connected, chg, bat != null && bat <= state.lowBatteryThreshold, p, anim.chargePulse + anim.lowBatteryPulse)
            }
        }
    }
    drawBud(false)
    drawBud(true)
}

/** 2. Sealed In-Ear TWS with silicone ear-tips, optical sensor window & compact stems */
private fun DrawScope.drawTwsInEarPair(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    liftY: Float,
) {
    drawFloorShadow(u, p, 98f, 74f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    fun drawBud(mirror: Boolean) {
        val mx: (Float) -> Float = { x -> if (mirror) 120f - x else x }
        val angle = if (mirror) -8f else 8f
        withTransform({
            translate(top = liftY)
            rotate(degrees = angle, pivot = Offset(mx(40f) * u, 58f * u))
        }) {
            // Silicone sealed ear-tip protruding outward
            val tipPath = Path().apply {
                moveTo(mx(26f) * u, 30f * u)
                cubicTo(mx(16f) * u, 28f * u, mx(11f) * u, 36f * u, mx(12f) * u, 43f * u)
                cubicTo(mx(13f) * u, 50f * u, mx(20f) * u, 55f * u, mx(28f) * u, 51f * u)
                close()
            }
            drawPath(tipPath, color = p.cushion)
            drawPath(tipPath, color = p.outline.copy(alpha = 0.7f), style = Stroke(width = 1.2f * u))
            // Inner acoustic nozzle bore
            drawOval(
                color = p.innerCavity,
                topLeft = Offset((if (mirror) 101f else 14f) * u, 35.5f * u),
                size = Size(5f * u, 9.5f * u),
            )

            // Main sculpted ergonomic chamber + angled short stem
            val body = Path().apply {
                moveTo(mx(42f) * u, 84f * u)
                lineTo(mx(42f) * u, 56f * u)
                cubicTo(mx(33f) * u, 58f * u, mx(25f) * u, 52f * u, mx(25f) * u, 41f * u)
                cubicTo(mx(25f) * u, 28f * u, mx(36f) * u, 22f * u, mx(48f) * u, 27f * u)
                cubicTo(mx(55f) * u, 30f * u, mx(56f) * u, 40f * u, mx(54f) * u, 52f * u)
                lineTo(mx(54f) * u, 84f * u)
                cubicTo(mx(54f) * u, 90.5f * u, mx(42f) * u, 90.5f * u, mx(42f) * u, 84f * u)
                close()
            }
            drawPath(body, brush = shellBrush)
            drawPath(body, color = p.outline, style = stroke)

            // Recessed optical wear-sensor & ANC mic mesh
            val sensorX = if (mirror) 69f else 42f
            drawRoundRect(
                color = p.innerCavity,
                topLeft = Offset(sensorX * u, 32f * u),
                size = Size(9f * u, 13f * u),
                cornerRadius = CornerRadius(4.5f * u, 4.5f * u),
            )
            // Metallic trim groove down stem (force-touch zone)
            drawLine(
                color = p.metalTrim,
                start = Offset(mx(48f) * u, 57f * u),
                end = Offset(mx(48f) * u, 79f * u),
                strokeWidth = 2.0f * u,
                cap = StrokeCap.Round,
            )
            val bat = if (mirror) state.rightBattery else state.leftBattery
            val chg = if (mirror) state.isRightCharging else state.isLeftCharging
            if (chg || (bat != null && bat <= state.lowBatteryThreshold)) {
                drawStatusDot(u, Offset(mx(48f) * u, 84f * u), state.connected, chg, bat != null && bat <= state.lowBatteryThreshold, p, anim.chargePulse + anim.lowBatteryPulse)
            }
        }
    }
    drawBud(false)
    drawBud(true)
}

/** 3. Compact pebble / stemless TWS earbuds with acoustic bezel & wing seam */
private fun DrawScope.drawStemlessPair(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    liftY: Float,
) {
    drawFloorShadow(u, p, 92f, 76f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    fun drawPebble(cx: Float, mirror: Boolean) {
        withTransform({
            translate(top = liftY)
            rotate(degrees = if (mirror) 16f else -16f, pivot = Offset(cx * u, 58f * u))
        }) {
            val w = 34f * u
            val h = 42f * u
            val top = 37f * u
            val left = cx * u - w / 2f
            drawOval(brush = shellBrush, topLeft = Offset(left, top), size = Size(w, h))
            drawOval(color = p.outline, topLeft = Offset(left, top), size = Size(w, h), style = stroke)

            // Outer touch plate ring
            val padW = 20f * u
            val padH = 26f * u
            drawOval(
                color = p.metalTrim.copy(alpha = 0.55f),
                topLeft = Offset(cx * u - padW / 2f, top + 8f * u),
                size = Size(padW, padH),
                style = Stroke(width = 1.4f * u),
            )
            // Acoustic mic vent & tiny status LED
            drawRoundRect(
                color = p.innerCavity,
                topLeft = Offset((cx - 3.5f) * u, (top / u + 26f) * u),
                size = Size(7f * u, 3f * u),
                cornerRadius = CornerRadius(1.5f * u, 1.5f * u),
            )
            if (p.allowSpecularSheen) {
                drawArc(
                    color = p.highlight,
                    startAngle = 210f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(left + 4f * u, top + 4f * u),
                    size = Size(w - 8f * u, h - 8f * u),
                    style = Stroke(width = 1.8f * u, cap = StrokeCap.Round),
                )
            }
            val bat = if (mirror) state.rightBattery else state.leftBattery
            val chg = if (mirror) state.isRightCharging else state.isLeftCharging
            drawStatusDot(u, Offset(cx * u, 54f * u), state.connected, chg, bat != null && bat <= state.lowBatteryThreshold, p, anim.chargePulse + anim.lowBatteryPulse)
        }
    }
    drawPebble(38f, false)
    drawPebble(82f, true)
}

/** 4. Sleek slender stem-style wireless earbuds (sculpted acoustic head + long slim stem) */
private fun DrawScope.drawStemStylePair(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    liftY: Float,
) {
    drawFloorShadow(u, p, 102f, 66f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    fun drawPod(mirror: Boolean) {
        val mx: (Float) -> Float = { x -> if (mirror) 120f - x else x }
        withTransform({
            translate(top = liftY)
            rotate(degrees = if (mirror) -4f else 4f, pivot = Offset(mx(42f) * u, 58f * u))
        }) {
            val path = Path().apply {
                moveTo(mx(45f) * u, 95f * u)
                lineTo(mx(45f) * u, 49f * u)
                cubicTo(mx(36f) * u, 49f * u, mx(24f) * u, 46f * u, mx(24f) * u, 34f * u)
                cubicTo(mx(24f) * u, 21f * u, mx(39f) * u, 18f * u, mx(50f) * u, 25f * u)
                cubicTo(mx(55f) * u, 29f * u, mx(54.5f) * u, 39f * u, mx(54f) * u, 49f * u)
                lineTo(mx(54f) * u, 95f * u)
                cubicTo(mx(54f) * u, 100.5f * u, mx(45f) * u, 100.5f * u, mx(45f) * u, 95f * u)
                close()
            }
            drawPath(path, brush = shellBrush)
            drawPath(path, color = p.outline, style = stroke)

            // Side acoustic slit + optical dot
            drawRoundRect(
                color = p.mesh,
                topLeft = Offset((if (mirror) 86f else 28f) * u, 29f * u),
                size = Size(6f * u, 10.5f * u),
                cornerRadius = CornerRadius(3f * u, 3f * u),
            )
            drawCircle(color = p.innerCavity, radius = 2.1f * u, center = Offset(mx(45f) * u, 34f * u))
            // Chrome-like charging ring at base of stem
            drawLine(
                color = p.metalTrim,
                start = Offset(mx(46f) * u, 92.5f * u),
                end = Offset(mx(53f) * u, 92.5f * u),
                strokeWidth = 2.4f * u,
                cap = StrokeCap.Round,
            )
            val bat = if (mirror) state.rightBattery else state.leftBattery
            val chg = if (mirror) state.isRightCharging else state.isLeftCharging
            if (chg || (bat != null && bat <= state.lowBatteryThreshold)) {
                drawStatusDot(u, Offset(mx(49.5f) * u, 74f * u), state.connected, chg, bat != null && bat <= state.lowBatteryThreshold, p, anim.chargePulse + anim.lowBatteryPulse)
            }
        }
    }
    drawPod(false)
    drawPod(true)
}

/** 5. Open-ear clip / C-bridge acoustic ear-cuff earbuds */
private fun DrawScope.drawOpenEarPair(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    liftY: Float,
) {
    drawFloorShadow(u, p, 94f, 78f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    fun drawClip(mirror: Boolean) {
        val mx: (Float) -> Float = { x -> if (mirror) 120f - x else x }
        withTransform({
            translate(top = liftY)
        }) {
            // Elastic C-bridge curve
            val bridge = Path().apply {
                moveTo(mx(43f) * u, 42f * u)
                cubicTo(mx(22f) * u, 32f * u, mx(20f) * u, 82f * u, mx(43f) * u, 76f * u)
            }
            drawPath(bridge, color = p.metalTrim, style = Stroke(width = 7.2f * u, cap = StrokeCap.Round))
            drawPath(bridge, color = p.outline, style = Stroke(width = 1.4f * u, cap = StrokeCap.Round))

            // Rear counter-weight battery pod
            drawOval(
                brush = shellBrush,
                topLeft = Offset((if (mirror) 69f else 33f) * u, 61f * u),
                size = Size(18f * u, 24f * u),
            )
            drawOval(
                color = p.outline,
                topLeft = Offset((if (mirror) 69f else 33f) * u, 61f * u),
                size = Size(18f * u, 24f * u),
                style = stroke,
            )

            // Front spherical acoustic ball resting at ear canal entrance
            val ballCenter = Offset(mx(44f) * u, 41f * u)
            drawCircle(brush = shellBrush, radius = 11.5f * u, center = ballCenter)
            drawCircle(color = p.outline, radius = 11.5f * u, center = ballCenter, style = stroke)
            drawCircle(color = p.mesh, radius = 4.2f * u, center = Offset(mx(46f) * u, 42f * u))

            val bat = if (mirror) state.rightBattery else state.leftBattery
            val chg = if (mirror) state.isRightCharging else state.isLeftCharging
            if (chg || (bat != null && bat <= state.lowBatteryThreshold)) {
                drawStatusDot(u, Offset(mx(42f) * u, 73f * u), state.connected, chg, bat != null && bat <= state.lowBatteryThreshold, p, anim.chargePulse + anim.lowBatteryPulse)
            }
        }
    }
    drawClip(false)
    drawClip(true)
}

/** 6. Sporty wrap-around ear-hook TWS earbuds */
private fun DrawScope.drawEarHookPair(
    u: Float,
    p: DeviceVisualPalette,
    state: DeviceVisualState,
    anim: DeviceAnimFrame,
    stroke: Stroke,
    liftY: Float,
) {
    drawFloorShadow(u, p, 96f, 84f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    fun drawHook(mirror: Boolean) {
        val mx: (Float) -> Float = { x -> if (mirror) 120f - x else x }
        withTransform({ translate(top = liftY) }) {
            // Flexible sport ear-hook arc
            val hookPath = Path().apply {
                moveTo(mx(36f) * u, 48f * u)
                cubicTo(mx(22f) * u, 26f * u, mx(48f) * u, 16f * u, mx(52f) * u, 42f * u)
                cubicTo(mx(54f) * u, 60f * u, mx(46f) * u, 74f * u, mx(37f) * u, 76f * u)
            }
            drawPath(hookPath, color = p.cushion, style = Stroke(width = 7.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(hookPath, color = p.outline, style = Stroke(width = 1.4f * u, cap = StrokeCap.Round))

            // Main driver housing with angled wing
            drawRoundRect(
                brush = shellBrush,
                topLeft = Offset((if (mirror) 69f else 22f) * u, 44f * u),
                size = Size(29f * u, 22f * u),
                cornerRadius = CornerRadius(11f * u, 11f * u),
            )
            drawRoundRect(
                color = p.outline,
                topLeft = Offset((if (mirror) 69f else 22f) * u, 44f * u),
                size = Size(29f * u, 22f * u),
                cornerRadius = CornerRadius(11f * u, 11f * u),
                style = stroke,
            )
            // Accent tactile control ridge
            drawLine(
                color = p.accent.copy(alpha = 0.85f),
                start = Offset(mx(29f) * u, 51f * u),
                end = Offset(mx(43f) * u, 51f * u),
                strokeWidth = 2.2f * u,
                cap = StrokeCap.Round,
            )
            // Silicone nozzle
            drawOval(
                color = p.cushion,
                topLeft = Offset((if (mirror) 92f else 17f) * u, 50f * u),
                size = Size(11f * u, 13f * u),
            )
            val bat = if (mirror) state.rightBattery else state.leftBattery
            val chg = if (mirror) state.isRightCharging else state.isLeftCharging
            if (chg || (bat != null && bat <= state.lowBatteryThreshold)) {
                drawStatusDot(u, Offset(mx(36.5f) * u, 59f * u), state.connected, chg, bat != null && bat <= state.lowBatteryThreshold, p, anim.chargePulse + anim.lowBatteryPulse)
            }
        }
    }
    drawHook(false)
    drawHook(true)
}

/** 7. Open-fit titanium wrap-behind bone conduction headset */
private fun DrawScope.drawBoneConduction(
    u: Float,
    p: DeviceVisualPalette,
    anim: DeviceAnimFrame,
    stroke: Stroke,
) {
    val floatY = anim.breathingPhase * 1.4f * u
    drawFloorShadow(u, p, 92f, 88f)
    val shellBrush = Brush.verticalGradient(listOf(p.shellTop, p.shellBottom))

    withTransform({ translate(top = floatY) }) {
        // Rear wrap-around titanium band
        val band = Path().apply {
            moveTo(22f * u, 60f * u)
            cubicTo(14f * u, 30f * u, 106f * u, 30f * u, 98f * u, 60f * u)
        }
        drawPath(band, color = p.cushion, style = Stroke(width = 6.2f * u, cap = StrokeCap.Round))
        drawPath(band, color = p.outline.copy(alpha = 0.7f), style = Stroke(width = 1.4f * u, cap = StrokeCap.Round))

        // Side ear hooks leading to front temple transducers
        fun drawSide(mirror: Boolean) {
            val mx: (Float) -> Float = { x -> if (mirror) 120f - x else x }
            // Battery module behind ear
            drawRoundRect(
                brush = shellBrush,
                topLeft = Offset((if (mirror) 86f else 18f) * u, 52f * u),
                size = Size(16f * u, 28f * u),
                cornerRadius = CornerRadius(7f * u, 7f * u),
            )
            drawRoundRect(
                color = p.outline,
                topLeft = Offset((if (mirror) 86f else 18f) * u, 52f * u),
                size = Size(16f * u, 28f * u),
                cornerRadius = CornerRadius(7f * u, 7f * u),
                style = stroke,
            )
            // Forward temple arm
            val arm = Path().apply {
                moveTo(mx(26f) * u, 54f * u)
                cubicTo(mx(24f) * u, 42f * u, mx(42f) * u, 44f * u, mx(45f) * u, 68f * u)
            }
            drawPath(arm, color = p.metalTrim, style = Stroke(width = 4.6f * u, cap = StrokeCap.Round))

            // Flat oval bone-conduction transducer pad
            drawOval(
                color = p.cushion,
                topLeft = Offset((if (mirror) 67f else 33f) * u, 63f * u),
                size = Size(20f * u, 16f * u),
            )
            drawOval(
                color = p.outline,
                topLeft = Offset((if (mirror) 67f else 33f) * u, 63f * u),
                size = Size(20f * u, 16f * u),
                style = stroke,
            )
            drawOval(
                color = p.accent.copy(alpha = 0.7f),
                topLeft = Offset((if (mirror) 73f else 39f) * u, 67f * u),
                size = Size(8f * u, 8f * u),
                style = Stroke(width = 1.3f * u),
            )
        }
        drawSide(false)
        drawSide(true)
    }
}
