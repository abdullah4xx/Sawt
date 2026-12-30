package com.example.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.data.AuxioSettings
import java.io.File
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Provides the background Layer-0 [LayerBackdrop] for in-screen Liquid Glass surfaces
 * exclusively when [AppVisualStyle.LIQUID_GLASS] is active.
 */
val LocalLiquidState = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Provides the foreground Layer-1 [LayerBackdrop] (capturing scrolled screen content)
 * so floating overlay chrome ([MiniPlaybackBar], [CornerDockMenu], modal dialogs)
 * refracts live items underneath.
 */
val LocalOverlayLiquidState = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Smoothly animated dark-mode blend factor (0f = light optical pearl, 1f = dark obsidian glass)
 * so toggling Light/Dark crossfades Liquid Glass surfaces and backdrop with zero cut.
 */
val LocalLiquidDarkProgress = compositionLocalOf { 0f }

/**
 * Optical glass material presets for [AppVisualStyle.LIQUID_GLASS], powered by
 * Kyant0/AndroidLiquidGlass (`io.github.kyant0:backdrop:2.0.2`).
 */
enum class LiquidGlassPreset {
    /** Sheer optical glass for grouped sections, cards, and interactive rows. */
    CARD,

    /** Crystal-clear curved optical capsule for mini player, dock pills, top bars, and search pills. */
    BAR,

    /** Ultra-clear spherical magnifying droplet lens for circular controls, knobs, and sliding tab lenses. */
    DROPLENS,

    /** Lightweight frosted navigation chrome. */
    CHROME,

    /** Elevated modal/dialog optical glass sheet refracting the live screen underneath. */
    SHEET,
}

/**
 * Refined obsidian optical dark color system for Liquid Glass (Dark).
 */
val LiquidGlassDarkColors =
    darkColorScheme(
        primary = Color(0xFFFFFFFF),
        onPrimary = Color(0xFF0A0B0E),
        primaryContainer = Color(0xFF282B34),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFFE6E9F2),
        onSecondary = Color(0xFF0B0C10),
        secondaryContainer = Color(0xFF303440),
        onSecondaryContainer = Color(0xFFFFFFFF),
        tertiary = Color(0xFFC8D2E8),
        onTertiary = Color(0xFF0B0D14),
        tertiaryContainer = Color(0xFF202533),
        onTertiaryContainer = Color(0xFFF2F5FF),
        background = Color(0xFF0A0C12),
        onBackground = Color(0xFFF7F8FC),
        surface = Color(0xFF141720),
        onSurface = Color(0xFFF7F8FC),
        surfaceVariant = Color(0xFF202430),
        onSurfaceVariant = Color(0xCCEEF1F8),
        outline = Color(0xFF6B7285),
        outlineVariant = Color(0xFF333948),
        surfaceContainerLowest = Color(0xFF07080D),
        surfaceContainerLow = Color(0xFF11141C),
        surfaceContainer = Color(0xFF181C26),
        surfaceContainerHigh = Color(0xFF222735),
        surfaceContainerHighest = Color(0xFF2C3242),
    )

/**
 * Crisp luminous pearl optical light color system for Liquid Glass (Light).
 * Cool silver-ice canvas gives real glass translucency, depth, and bright white specular edges.
 */
val LiquidGlassLightColors =
    lightColorScheme(
        primary = Color(0xFF0E1118),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE3E7F0),
        onPrimaryContainer = Color(0xFF0E1118),
        secondary = Color(0xFF282E3A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDE2EC),
        onSecondaryContainer = Color(0xFF0E1118),
        tertiary = Color(0xFF444F66),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE9EDF6),
        onTertiaryContainer = Color(0xFF151923),
        background = Color(0xFFECEFF6),
        onBackground = Color(0xFF0E1118),
        surface = Color(0xFFF5F7FB),
        onSurface = Color(0xFF0E1118),
        surfaceVariant = Color(0xFFE2E6F0),
        onSurfaceVariant = Color(0xC2121722),
        outline = Color(0xFF7D8699),
        outlineVariant = Color(0xFFC5CBD8),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F6FB),
        surfaceContainer = Color(0xFFECEFF6),
        surfaceContainerHigh = Color(0xFFE3E7F0),
        surfaceContainerHighest = Color(0xFFD9DEE9),
    )

/** Dedicated continuous-curve shape hierarchy for Liquid Glass. */
val LiquidGlassShapes =
    Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(34.dp),
    )

/** Dedicated typography scale for Liquid Glass (crisp SF-like weights, tight display tracking, tabular numerals). */
val LiquidGlassTypography =
    Typography(
        headlineMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                lineHeight = 34.sp,
                letterSpacing = (-0.4).sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 29.sp,
                letterSpacing = (-0.3).sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = (-0.25).sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.15).sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                letterSpacing = (-0.1).sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 15.5.sp,
                lineHeight = 22.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.1.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontFeatureSettings = "tnum",
            ),
        labelSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontFeatureSettings = "tnum",
            ),
    )

/** Elastic spring physics calibrated specifically for silky Liquid Glass droplets and fluid lenses. */
object LiquidGlassMotion {
    fun dropletSpring() = spring<Float>(dampingRatio = 0.56f, stiffness = 420f)
    fun pillSpring() = spring<Float>(dampingRatio = 0.62f, stiffness = 360f)
    fun lensSlideSpring() = spring<Float>(dampingRatio = 0.68f, stiffness = 360f)
    fun snapReboundSpring() = spring<Float>(dampingRatio = 0.52f, stiffness = 320f)
    fun sheetBloomSpring() = spring<Float>(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow)
    fun screenSpring() = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.84f, stiffness = 360f)
}

/** Tactile haptic vocabulary scoped strictly to Liquid Glass interactions. */
object LiquidGlassHaptics {
    fun tap(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun toggle(view: View, checked: Boolean) {
        val code =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && checked) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
        view.performHapticFeedback(code)
    }

    fun tick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun snapThreshold(view: View) {
        val code =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.GESTURE_END
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
        view.performHapticFeedback(code)
    }
}

@Stable
data class LiquidGlassMaterialSpec(
    val frostRadius: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val depthEffect: Boolean,
    val chromaticAberration: Boolean,
    val baseTint: Color,
    val highlightAlpha: Float,
    val highlightWidth: Dp,
    val highlightBlur: Dp,
    val innerShadowRadius: Dp,
    val innerShadowAlpha: Float,
    val sheenAlpha: Float,
    val shadowElevation: Dp,
    val shadowAlpha: Float,
    val contrast: Float,
    val saturation: Float,
    val brightness: Float,
)

fun resolveLiquidGlassMaterial(
    preset: LiquidGlassPreset,
    isDark: Boolean,
    tintOverride: Color? = null,
): LiquidGlassMaterialSpec {
    // Crisp Apple crystal Liquid Glass:
    // - Low optical frost (1.5-3.dp on BAR/CARD, 0.dp on DROPLENS) so surfaces look like liquid crystal,
    //   distinctly clearer and sharper than matte Blur Theme.
    // - Genuine edge lens refraction (`refractionHeight` / `refractionAmount` + `depthEffect`) with a calm
    //   sheer tint and a single delicate specular rim so text stays effortless to read without milky haze.
    val frostRadius =
        when (preset) {
            LiquidGlassPreset.CARD -> if (isDark) 3.dp else 2.5.dp
            LiquidGlassPreset.BAR -> if (isDark) 2.dp else 1.5.dp
            LiquidGlassPreset.DROPLENS -> 0.dp
            LiquidGlassPreset.CHROME -> if (isDark) 3.dp else 2.5.dp
            LiquidGlassPreset.SHEET -> if (isDark) 14.dp else 12.dp
        }
    val refractionHeight =
        when (preset) {
            LiquidGlassPreset.CARD -> 14.dp
            LiquidGlassPreset.BAR -> 16.dp
            LiquidGlassPreset.DROPLENS -> 20.dp
            LiquidGlassPreset.CHROME -> 14.dp
            LiquidGlassPreset.SHEET -> 18.dp
        }
    val refractionAmount =
        when (preset) {
            LiquidGlassPreset.CARD -> 18.dp
            LiquidGlassPreset.BAR -> 24.dp
            LiquidGlassPreset.DROPLENS -> 32.dp
            LiquidGlassPreset.CHROME -> 20.dp
            LiquidGlassPreset.SHEET -> 24.dp
        }
    val baseTint =
        tintOverride
            ?: if (isDark) {
                when (preset) {
                    LiquidGlassPreset.CARD -> Color(0x30121620)
                    LiquidGlassPreset.BAR -> Color(0x2B121620)
                    LiquidGlassPreset.DROPLENS -> Color(0x16151A26)
                    LiquidGlassPreset.CHROME -> Color(0x34121620)
                    LiquidGlassPreset.SHEET -> Color(0x7610141E)
                }
            } else {
                when (preset) {
                    LiquidGlassPreset.CARD -> Color(0x26F7FAFC)
                    LiquidGlassPreset.BAR -> Color(0x22F7FAFC)
                    LiquidGlassPreset.DROPLENS -> Color(0x12FFFFFF)
                    LiquidGlassPreset.CHROME -> Color(0x2AF7FAFC)
                    LiquidGlassPreset.SHEET -> Color(0x6AF5F8FC)
                }
            }
    val shadowElevation =
        when (preset) {
            LiquidGlassPreset.CARD -> 6.dp
            LiquidGlassPreset.BAR -> if (isDark) 12.dp else 10.dp
            LiquidGlassPreset.DROPLENS -> if (isDark) 14.dp else 12.dp
            LiquidGlassPreset.CHROME -> 8.dp
            LiquidGlassPreset.SHEET -> if (isDark) 24.dp else 22.dp
        }
    return LiquidGlassMaterialSpec(
        frostRadius = frostRadius,
        refractionHeight = refractionHeight,
        refractionAmount = refractionAmount,
        depthEffect = true,
        chromaticAberration = preset == LiquidGlassPreset.DROPLENS || preset == LiquidGlassPreset.BAR,
        baseTint = baseTint,
        highlightAlpha =
            when (preset) {
                LiquidGlassPreset.DROPLENS -> if (isDark) 0.56f else 0.66f
                LiquidGlassPreset.BAR -> if (isDark) 0.42f else 0.50f
                LiquidGlassPreset.SHEET -> if (isDark) 0.36f else 0.46f
                else -> if (isDark) 0.30f else 0.38f
            },
        highlightWidth =
            when (preset) {
                LiquidGlassPreset.DROPLENS -> 0.95.dp
                LiquidGlassPreset.BAR -> 0.85.dp
                else -> 0.70.dp
            },
        highlightBlur =
            when (preset) {
                LiquidGlassPreset.DROPLENS -> 0.8.dp
                else -> 0.65.dp
            },
        innerShadowRadius =
            when (preset) {
                LiquidGlassPreset.DROPLENS -> 6.dp
                LiquidGlassPreset.BAR -> 6.dp
                LiquidGlassPreset.SHEET -> 10.dp
                else -> 4.dp
            },
        innerShadowAlpha =
            when (preset) {
                LiquidGlassPreset.DROPLENS -> if (isDark) 0.24f else 0.08f
                LiquidGlassPreset.BAR -> if (isDark) 0.16f else 0.06f
                LiquidGlassPreset.SHEET -> if (isDark) 0.22f else 0.08f
                else -> if (isDark) 0.13f else 0.045f
            },
        sheenAlpha =
            when (preset) {
                LiquidGlassPreset.DROPLENS -> if (isDark) 0.10f else 0.12f
                LiquidGlassPreset.BAR -> if (isDark) 0.05f else 0.07f
                else -> if (isDark) 0.03f else 0.045f
            },
        shadowElevation = shadowElevation,
        shadowAlpha =
            when (preset) {
                LiquidGlassPreset.CARD -> if (isDark) 0.18f else 0.07f
                LiquidGlassPreset.SHEET -> if (isDark) 0.40f else 0.18f
                else -> if (isDark) 0.26f else 0.11f
            },
        contrast = 1.0f,
        saturation = if (isDark) 1.12f else 1.10f,
        brightness = if (isDark) -0.02f else 0.02f,
    )
}

/**
 * Tracks both bouncy press depth (0..1.4) AND the normalized touch point `(0..1, 0..1)`
 * so specular highlights and 3D lens tilt react naturally to where the user presses.
 */
@Stable
class LiquidTouchState(
    val pressState: State<Float>,
    val focalXState: State<Float>,
    val focalYState: State<Float>,
    val onSizeUpdate: (Int, Int) -> Unit,
) {
    val press: Float get() = pressState.value
    val focalX: Float get() = focalXState.value
    val focalY: Float get() = focalYState.value
}

@Composable
fun rememberLiquidTouchState(interactionSource: InteractionSource): LiquidTouchState {
    val pressState = rememberLiquidPressProgress(interactionSource)
    val reduceMotion = LocalAppReduceMotion.current
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.5f) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    var heightPx by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collectLatest { interaction ->
            if (interaction is PressInteraction.Press) {
                val p = interaction.pressPosition
                if (widthPx > 1f) targetX = (p.x / widthPx).coerceIn(0.05f, 0.95f)
                if (heightPx > 1f) targetY = (p.y / heightPx).coerceIn(0.05f, 0.95f)
            }
        }
    }
    val fx =
        animateFloatAsState(
            targetValue = targetX,
            animationSpec = if (reduceMotion) tween(1) else spring(dampingRatio = 0.65f, stiffness = 360f),
            label = "liquid_focal_x",
        )
    val fy =
        animateFloatAsState(
            targetValue = targetY,
            animationSpec = if (reduceMotion) tween(1) else spring(dampingRatio = 0.65f, stiffness = 360f),
            label = "liquid_focal_y",
        )
    return remember(pressState, fx, fy) {
        LiquidTouchState(
            pressState = pressState,
            focalXState = fx,
            focalYState = fy,
            onSizeUpdate = { w, h ->
                widthPx = w.coerceAtLeast(1).toFloat()
                heightPx = h.coerceAtLeast(1).toFloat()
            },
        )
    }
}

fun Modifier.bindLiquidTouchSize(state: LiquidTouchState): Modifier =
    this.onSizeChanged { sz -> state.onSizeUpdate(sz.width, sz.height) }

/**
 * Returns an animated 0f..1f State tracking press squish & liquid refraction surge
 * driven by a bouncy water-droplet spring.
 */
@Composable
fun rememberLiquidPressProgress(interactionSource: InteractionSource): State<Float> {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalAppReduceMotion.current
    return animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec =
            if (reduceMotion) tween(1)
            else LiquidGlassMotion.dropletSpring(),
        label = "liquid_press_progress",
    )
}

/**
 * Shared fluid surface-tension phase (0..2π) read strictly inside draw/layer blocks
 * for silky 60–120fps liquid motion without recomposition.
 */
@Composable
fun rememberLiquidSurfacePhase(
    active: Boolean = true,
    periodMillis: Int = 5200,
): State<Float>? {
    val reduceMotion = LocalAppReduceMotion.current
    if (!active || reduceMotion) return null
    val transition = rememberInfiniteTransition(label = "liquid_surface_tension")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "liquid_phase",
    )
}

/**
 * Water-drop jelly squish & rebound scale animation read strictly inside `graphicsLayer`.
 */
fun Modifier.liquidSquish(
    pressProgress: () -> Float,
    amplitude: Float = 0.08f,
    breathPhase: (() -> Float)? = null,
    breathAmplitude: Float = 0f,
    tiltFocal: (() -> Offset)? = null,
    tiltDegrees: Float = 0f,
): Modifier =
    this.graphicsLayer {
        val p = pressProgress().coerceIn(0f, 1.4f)
        val breath =
            if (breathPhase != null && breathAmplitude != 0f) sin(breathPhase()) * breathAmplitude
            else 0f
        scaleX = 1f + p * (amplitude * 0.6f) + breath
        scaleY = 1f - p * amplitude - breath * 0.85f
        if (tiltFocal != null && tiltDegrees > 0f && p > 0.005f) {
            val focal = tiltFocal()
            rotationY = ((focal.x - 0.5f) * 2f) * tiltDegrees * p
            rotationX = -((focal.y - 0.5f) * 2f) * tiltDegrees * p
            cameraDistance = 12f * density
        }
    }

/**
 * Pointer-tracking normalized touch offset `(0..1, 0..1)` that observes touches without
 * consuming click/scroll events, feeding real-time specular light flares and 3D lens tilt.
 */
fun Modifier.liquidTouchPointTracker(
    onPointUpdate: (Offset) -> Unit,
): Modifier =
    this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val first = event.changes.firstOrNull()
                if (first != null && first.pressed && size.width > 0 && size.height > 0) {
                    onPointUpdate(
                        Offset(
                            (first.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                            (first.position.y / size.height.toFloat()).coerceIn(0f, 1f),
                        ),
                    )
                }
            }
        }
    }

/**
 * Authentic multi-layer Apple Liquid Glass optical pipeline powered by
 * **Kyant0/AndroidLiquidGlass** (`io.github.kyant0:backdrop:2.0.2`):
 * 1. Live GPU backdrop capture via [LayerBackdrop]
 * 2. Sequential optical effects: `vibrancy()` → `blur()` → `colorControls()` → `lens(refractionHeight, refractionAmount, depthEffect, chromaticAberration)`
 * 3. Physical specular edge [Highlight], floating drop [Shadow], and recessed [InnerShadow]
 * 4. Sheer optical tint, meniscus sheen, and touch-reactive focal glow rendered inside `onDrawSurface`
 *    strictly **UNDER** child content so typography and icons stay razor-sharp.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    preset: LiquidGlassPreset = LiquidGlassPreset.CARD,
    tintOverride: Color? = null,
    frostOverride: Dp? = null,
    stateOverride: Backdrop? = null,
    pressProgress: (() -> Float)? = null,
    fluidPhase: (() -> Float)? = null,
    focalPoint: (() -> Offset)? = null,
): Modifier {
    val backdropState = stateOverride ?: LocalLiquidState.current ?: return this
    val darkProgress = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val lightSpec = remember(preset, tintOverride) {
        resolveLiquidGlassMaterial(preset = preset, isDark = false, tintOverride = tintOverride)
    }
    val darkSpec = remember(preset, tintOverride) {
        resolveLiquidGlassMaterial(preset = preset, isDark = true, tintOverride = tintOverride)
    }

    val animatedFrost = frostOverride ?: lerp(lightSpec.frostRadius.value, darkSpec.frostRadius.value, darkProgress).dp
    val animatedRefractionHeight = lerp(lightSpec.refractionHeight.value, darkSpec.refractionHeight.value, darkProgress).dp
    val animatedRefractionAmount = lerp(lightSpec.refractionAmount.value, darkSpec.refractionAmount.value, darkProgress).dp
    val animatedTint = lerp(lightSpec.baseTint, darkSpec.baseTint, darkProgress)
    val animatedContrast = lerp(lightSpec.contrast, darkSpec.contrast, darkProgress)
    val animatedSaturation = lerp(lightSpec.saturation, darkSpec.saturation, darkProgress)
    val animatedBrightness = lerp(lightSpec.brightness, darkSpec.brightness, darkProgress)
    val animatedHighlightAlpha = lerp(lightSpec.highlightAlpha, darkSpec.highlightAlpha, darkProgress)
    val animatedInnerShadowAlpha = lerp(lightSpec.innerShadowAlpha, darkSpec.innerShadowAlpha, darkProgress)
    val animatedSheenAlpha = lerp(lightSpec.sheenAlpha, darkSpec.sheenAlpha, darkProgress)
    val animatedElevation = lerp(lightSpec.shadowElevation.value, darkSpec.shadowElevation.value, darkProgress).dp
    val animatedShadowAlpha = lerp(lightSpec.shadowAlpha, darkSpec.shadowAlpha, darkProgress)
    val shadowColor = lerp(Color(0xFF0E1424), Color.Black, darkProgress)
    val innerShadowColor = lerp(Color(0xFF182238), Color.Black, darkProgress)

    return this.drawBackdrop(
        backdrop = backdropState,
        shape = { shape },
        effects = {
            val press = pressProgress?.invoke()?.coerceIn(0f, 1.4f) ?: 0f
            val ripple = if (fluidPhase != null) sin(fluidPhase()) else 0f
            vibrancy()
            blur(animatedFrost.toPx())
            colorControls(
                brightness = animatedBrightness + press * 0.02f,
                contrast = (animatedContrast + press * 0.03f).coerceIn(0.95f, 1.20f),
                saturation = (animatedSaturation + press * 0.08f).coerceIn(1f, 1.50f),
            )
            lens(
                refractionHeight = (animatedRefractionHeight.toPx() + press * 6.dp.toPx() + ripple * 1.2.dp.toPx()).coerceAtLeast(1f),
                refractionAmount = (animatedRefractionAmount.toPx() + press * 10.dp.toPx() + ripple * 2.dp.toPx()).coerceAtLeast(1f),
                depthEffect = lightSpec.depthEffect,
                chromaticAberration = lightSpec.chromaticAberration,
            )
        },
        highlight = {
            val p = pressProgress?.invoke()?.coerceIn(0f, 1.4f) ?: 0f
            Highlight(
                width = lightSpec.highlightWidth,
                blurRadius = lightSpec.highlightBlur,
                alpha = (animatedHighlightAlpha + p * 0.08f).coerceIn(0f, 1f),
                style =
                    HighlightStyle.Default(
                        angle = 45f,
                        falloff = 1f,
                    ),
            )
        },
        shadow = {
            if (animatedElevation > 0.dp) {
                Shadow(
                    radius = animatedElevation,
                    offset = DpOffset(0.dp, animatedElevation * 0.30f),
                    color = shadowColor,
                    alpha = animatedShadowAlpha,
                )
            } else {
                null
            }
        },
        innerShadow = {
            if (lightSpec.innerShadowRadius > 0.dp && animatedInnerShadowAlpha > 0.005f) {
                val p = pressProgress?.invoke()?.coerceIn(0f, 1.4f) ?: 0f
                InnerShadow(
                    radius = lightSpec.innerShadowRadius + (p * 3f).dp,
                    offset = DpOffset(0.dp, 1.5.dp),
                    color = innerShadowColor,
                    alpha = (animatedInnerShadowAlpha + p * 0.05f).coerceIn(0f, 0.65f),
                )
            } else {
                null
            }
        },
        onDrawSurface = {
            val p = pressProgress?.invoke()?.coerceIn(0f, 1.4f) ?: 0f
            val phase = fluidPhase?.invoke() ?: 0.6f
            val shimmerShift = cos(phase) * size.width * 0.05f
            val outline = shape.createOutline(size, layoutDirection, this)

            // Whisper-sheer optical glass tint so the lens distortion stays crystal clear
            drawRect(color = animatedTint)

            // Ultra-delicate top meniscus catchlight only (no milky white wash across cards!)
            drawRect(
                brush =
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = animatedSheenAlpha),
                        0.16f to Color.White.copy(alpha = animatedSheenAlpha * 0.18f),
                        0.32f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
            )

            // Dynamic touch-reactive optical press ripple glow (only visible when interacting)
            if (p > 0.01f) {
                val focus = focalPoint?.invoke()
                val flareX = if (focus != null) focus.x * size.width else size.width * 0.5f + shimmerShift
                val flareY = if (focus != null) focus.y * size.height else size.height * 0.38f
                val radius = (size.maxDimension * (0.44f + p * 0.20f)).coerceAtLeast(24f)
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    Color.White.copy(alpha = (0.28f * (1f - darkProgress) + 0.18f * darkProgress) * p.coerceIn(0f, 1f)),
                                    Color.Transparent,
                                ),
                            center = Offset(flareX, flareY),
                            radius = radius,
                        ),
                    radius = radius,
                    center = Offset(flareX, flareY),
                )
            }

            // Subtle single hairline Fresnel rim (avoids harsh double-white outlines across cards)
            val rimAlphaTop =
                when (preset) {
                    LiquidGlassPreset.DROPLENS -> lerp(0.46f, 0.28f, darkProgress)
                    LiquidGlassPreset.BAR -> lerp(0.32f, 0.20f, darkProgress)
                    else -> lerp(0.24f, 0.14f, darkProgress)
                }
            val rimAlphaBottom = rimAlphaTop * 0.52f
            val fresnelBrush =
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = rimAlphaTop),
                    0.38f to Color.White.copy(alpha = rimAlphaTop * 0.18f),
                    0.70f to Color.Transparent,
                    1f to Color.White.copy(alpha = rimAlphaBottom),
                    start = Offset(shimmerShift * 0.25f, 0f),
                    end = Offset(size.width + shimmerShift * 0.25f, size.height),
                )
            drawOutline(
                outline = outline,
                brush = fresnelBrush,
                style = Stroke(width = if (preset == LiquidGlassPreset.DROPLENS) 0.85.dp.toPx() else 0.65.dp.toPx()),
            )
        },
    )
}

/**
 * Living optical Liquid Glass studio backdrop rendered inside `.layerBackdrop()`.
 * Provides soft, sculptural light contours & subtle pearl-periwinkle/silver-mist caustics
 * (or deep obsidian-indigo lunar caustics in Dark mode) so real AGSL refraction, curvature,
 * and chromatic dispersion are unmistakably visible through every glass surface.
 */
@Composable
fun LiquidGlassBackdropCanvas(
    isDark: Boolean,
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    // Apple-style clean Light/Dark tonal backdrop:
    // Soft chalk-pearl (#F2F2F7 -> #E7E8EE) in Light and deep obsidian (#090A0E -> #14161D) in Dark
    // so Liquid Glass specular rims, shadows, and scrolled-row refraction pop cleanly.
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val wallpaperPath = LocalCustomWallpaperPath.current
    val wallpaperDim = LocalCustomWallpaperDim.current.coerceIn(0f, 0.78f)
    val wallpaperFile =
        remember(wallpaperPath) {
            if (wallpaperPath.isBlank()) null
            else File(wallpaperPath).takeIf { it.exists() && it.length() > 0L }
        }
    val topTone = lerp(Color(0xFFF2F2F7), Color(0xFF090A0E), d)
    val bottomTone = lerp(Color(0xFFE7E8EE), Color(0xFF14161D), d)
    val bloomTint = lerp(Color(0xFFFFFFFF), Color(0xFF202534), d)
    Box(
        modifier =
            modifier
                .background(Brush.verticalGradient(listOf(topTone, bottomTone)))
                .background(
                    Brush.radialGradient(
                        colors = listOf(bloomTint.copy(alpha = if (d < 0.5f) 0.55f else 0.35f), Color.Transparent),
                        center = Offset(180f, 220f),
                        radius = 900f,
                    ),
                ),
    ) {
        if (wallpaperFile != null) {
            val context = LocalContext.current
            AsyncImage(
                model =
                    remember(wallpaperFile, context) {
                        ImageRequest.Builder(context)
                            .data(wallpaperFile)
                            .crossfade(true)
                            .build()
                    },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Sheer optical veil preserves real lens refraction while ensuring text contrast
            val veilBase = lerp(Color(0xFFF2F4F8), Color(0xFF090A0F), d)
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(veilBase.copy(alpha = wallpaperDim))
                        .background(
                            Brush.verticalGradient(
                                0f to veilBase.copy(alpha = (wallpaperDim * 0.40f).coerceIn(0f, 0.36f)),
                                0.5f to Color.Transparent,
                                1f to veilBase.copy(alpha = (wallpaperDim * 0.48f).coerceIn(0f, 0.40f)),
                            ),
                        ),
            )
        }
    }
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
