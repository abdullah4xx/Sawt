package com.example.audio.visual

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import dev.ggoggam.inklet.LocalInkletReduceMotion

/**
 * Public entrypoint for the Universal Audio Device Visual Library.
 * Renders any of the 14 original audio hardware models (plus generic fallback) with smooth
 * 60fps continuous state animations, theme-adaptive materials, and optional interactive 3D tilt.
 */
@Composable
fun AudioDeviceVisual(
    category: AudioDeviceVisualCategory,
    state: DeviceVisualState,
    modifier: Modifier = Modifier,
    interactiveTilt: Boolean = false,
) {
    val reduceMotion = LocalInkletReduceMotion.current
    val palette = rememberDeviceVisualPalette(finish = category.materialFinish)
    val anim = rememberDeviceAnimFrame(state = state, appearKey = category)
    val label = stringResource(category.labelRes)
    val density = LocalDensity.current.density

    var rawTiltX by remember { mutableFloatStateOf(0f) }
    var rawTiltY by remember { mutableFloatStateOf(0f) }
    val tiltX by animateFloatAsState(
        targetValue = rawTiltX,
        animationSpec = if (reduceMotion) tween(1) else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "dev_tilt_x",
    )
    val tiltY by animateFloatAsState(
        targetValue = rawTiltY,
        animationSpec = if (reduceMotion) tween(1) else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "dev_tilt_y",
    )

    val tiltModifier = if (interactiveTilt && !reduceMotion) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = {
                    rawTiltX = 0f
                    rawTiltY = 0f
                },
                onDragCancel = {
                    rawTiltX = 0f
                    rawTiltY = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    rawTiltY = (rawTiltY + dragAmount.x * 0.25f).coerceIn(-18f, 18f)
                    rawTiltX = (rawTiltX - dragAmount.y * 0.22f).coerceIn(-14f, 14f)
                },
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(tiltModifier)
            .semantics { contentDescription = label },
    ) {
        AnimatedContent(
            targetState = category,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                } else {
                    (fadeIn(tween(260)) + scaleIn(tween(280), initialScale = 0.88f)) togetherWith
                        (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.90f))
                }
            },
            label = "device_category_crossfade",
        ) { targetCategory ->
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pop = 0.90f + 0.10f * anim.appear + anim.interactionBounce * 0.06f
                        val connectScale = 0.95f + 0.05f * anim.connected
                        scaleX = pop * connectScale
                        scaleY = pop * connectScale
                        alpha = (0.48f + 0.52f * anim.connected) * anim.appear.coerceIn(0f, 1f)
                        rotationX = tiltX
                        rotationY = tiltY
                        cameraDistance = 12f * density
                    },
            ) {
                if (isEarbudVisualCategory(targetCategory)) {
                    drawEarbudCategory(targetCategory, palette, state, anim)
                } else {
                    drawHeadsetOrOtherCategory(targetCategory, palette, state, anim)
                }
            }
        }
    }
}

private fun isEarbudVisualCategory(category: AudioDeviceVisualCategory): Boolean =
    when (category) {
        AudioDeviceVisualCategory.TWS_OPEN,
        AudioDeviceVisualCategory.TWS_IN_EAR,
        AudioDeviceVisualCategory.STEMLESS,
        AudioDeviceVisualCategory.STEM_STYLE,
        AudioDeviceVisualCategory.OPEN_EAR,
        AudioDeviceVisualCategory.EAR_HOOK,
        AudioDeviceVisualCategory.BONE_CONDUCTION,
        -> true
        else -> false
    }
