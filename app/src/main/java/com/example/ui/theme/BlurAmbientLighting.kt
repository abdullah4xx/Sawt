package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CustomWallpaperStore
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight ambient phase state for Blur Theme's gently breathing mist blooms.
 */
@Stable
class BlurAmbientState(
    val phaseA: State<Float>,
    val phaseB: State<Float>,
    val phaseC: State<Float>,
    val phaseD: State<Float>,
    val colorShift: State<Float>,
)

@Composable
fun rememberBlurAmbientState(active: Boolean): BlurAmbientState {
    if (!active) {
        return remember {
            val zero = mutableFloatStateOf(0f)
            BlurAmbientState(zero, zero, zero, zero, zero)
        }
    }
    val transition = rememberInfiniteTransition(label = "blur_ambient")
    val phaseA =
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
            label = "blur_phase_a",
        )
    val phaseB =
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(21000, easing = LinearEasing), RepeatMode.Restart),
            label = "blur_phase_b",
        )
    val phaseC =
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(17500, easing = LinearEasing), RepeatMode.Restart),
            label = "blur_phase_c",
        )
    return remember(phaseA, phaseB, phaseC) {
        val zero = mutableFloatStateOf(0f)
        BlurAmbientState(phaseA, phaseB, phaseC, zero, zero)
    }
}

/**
 * Dreamy Aurora Frosted Acrylic backdrop for Blur Theme across Light and Dark modes.
 * Renders the user's custom wallpaper when configured (with an adaptive readability veil),
 * otherwise renders 4 softly breathing chromatic mesh orbs so frosted acrylic cards visibly
 * glow and diffuse color underneath.
 */
@Composable
fun BlurAmbientBackdrop(
    ambientState: BlurAmbientState?,
    modifier: Modifier = Modifier,
) {
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val wallpaperPath = LocalCustomWallpaperPath.current
    val hasCustomWallpaper = remember(wallpaperPath) { CustomWallpaperStore.resolveModel(wallpaperPath) != null }
    val topTone = lerp(Color(0xFFEEF2FC), Color(0xFF070912), d)
    val midTone = lerp(Color(0xFFF3F0FC), Color(0xFF0B0E1D), d)
    val bottomTone = lerp(Color(0xFFEAF1FA), Color(0xFF060811), d)

    // Luminous chromatic aurora orbs tuned for crisp frost diffusion
    val orbBlue = lerp(Color(0xFF7CB8FF), Color(0xFF3149D4), d)
    val orbViolet = lerp(Color(0xFFB596FF), Color(0xFF6D28D9), d)
    val orbCyan = lerp(Color(0xFF7EE4F7), Color(0xFF0891B2), d)
    val orbPeach = lerp(Color(0xFFFFC9AD), Color(0xFFBE346E), d)

    Box(
        modifier =
            modifier.background(
                Brush.verticalGradient(
                    0f to topTone,
                    0.5f to midTone,
                    1f to bottomTone,
                ),
            ),
    ) {
        if (!hasCustomWallpaper) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pA = ambientState?.phaseA?.value ?: 0f
                val pB = ambientState?.phaseB?.value ?: 0f
                val pC = ambientState?.phaseC?.value ?: 0f
                val maxDim = size.maxDimension

                // Orb 1: Glacier Blue / Electric Indigo (upper-left drift)
                val c1 =
                    Offset(
                        x = size.width * (0.16f + sin(pA) * 0.14f),
                        y = size.height * (0.14f + cos(pA * 0.9f) * 0.08f),
                    )
                val r1 = maxDim * 0.62f
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(orbBlue.copy(alpha = lerp(0.56f, 0.42f, d)), Color.Transparent),
                            center = c1,
                            radius = r1,
                        ),
                    radius = r1,
                    center = c1,
                )

                // Orb 2: Lavender Mist / Velvet Plum (upper-right drift)
                val c2 =
                    Offset(
                        x = size.width * (0.86f + cos(pB) * 0.12f),
                        y = size.height * (0.28f + sin(pB * 1.1f) * 0.10f),
                    )
                val r2 = maxDim * 0.56f
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(orbViolet.copy(alpha = lerp(0.46f, 0.36f, d)), Color.Transparent),
                            center = c2,
                            radius = r2,
                        ),
                    radius = r2,
                    center = c2,
                )

                // Orb 3: Soft Cyan Aurora (mid-left drift)
                val c3 =
                    Offset(
                        x = size.width * (0.22f + cos(pC) * 0.16f),
                        y = size.height * (0.64f + sin(pC * 0.85f) * 0.10f),
                    )
                val r3 = maxDim * 0.50f
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(orbCyan.copy(alpha = lerp(0.38f, 0.28f, d)), Color.Transparent),
                            center = c3,
                            radius = r3,
                        ),
                    radius = r3,
                    center = c3,
                )

                // Orb 4: Warm Peach Silk / Velvet Rose accent (lower-right drift)
                val c4 =
                    Offset(
                        x = size.width * (0.82f + sin(pC * 0.9f) * 0.14f),
                        y = size.height * (0.86f + cos(pA * 1.1f) * 0.08f),
                    )
                val r4 = maxDim * 0.54f
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(orbPeach.copy(alpha = lerp(0.42f, 0.26f, d)), Color.Transparent),
                            center = c4,
                            radius = r4,
                        ),
                    radius = r4,
                    center = c4,
                )
            }
        } else {
            CustomWallpaperBackdrop(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Renders either a bundled preset drawable or a user-selected wallpaper file with an
 * adaptive frosted readability veil tuned for both Light and Dark themes.
 */
@Composable
fun CustomWallpaperBackdrop(
    modifier: Modifier = Modifier,
    edgeVignetteScale: Float = 1f,
) {
    val wallpaperPath = LocalCustomWallpaperPath.current
    val wallpaperModel = remember(wallpaperPath) { CustomWallpaperStore.resolveModel(wallpaperPath) } ?: return
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val wallpaperDim = LocalCustomWallpaperDim.current.coerceIn(0f, 0.78f)
    val veilAlpha = CustomWallpaperStore.effectiveVeilAlpha(dim = wallpaperDim, darkProgress = d)
    val context = LocalContext.current
    val veilBase = lerp(Color(0xFFF3F5F9), Color(0xFF07090F), d)
    val topVignette = (0.14f + wallpaperDim * 0.28f * edgeVignetteScale).coerceIn(0f, 0.42f)
    val bottomVignette = (0.18f + wallpaperDim * 0.34f * edgeVignetteScale).coerceIn(0f, 0.48f)

    Box(modifier = modifier) {
        AsyncImage(
            model =
                remember(wallpaperModel, context) {
                    ImageRequest.Builder(context)
                        .data(wallpaperModel)
                        .crossfade(true)
                        .build()
                },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(veilBase.copy(alpha = veilAlpha))
                    .background(
                        Brush.verticalGradient(
                            0f to veilBase.copy(alpha = topVignette),
                            0.48f to Color.Transparent,
                            1f to veilBase.copy(alpha = bottomVignette),
                        ),
                    ),
        )
    }
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
