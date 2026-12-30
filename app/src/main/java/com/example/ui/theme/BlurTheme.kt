package com.example.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState

/**
 * Layer-0 [HazeState] capturing the plain monochrome backdrop when [AppVisualStyle.BLUR_THEME] is active.
 */
val LocalBlurHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Layer-1 [HazeState] capturing scrolling screen content so floating frosted chrome
 * (Top Bar, Tab Bar, Mini Player, Corner Dock, In-Window Modal Sheets) genuinely blurs live items underneath.
 */
val LocalOverlayBlurHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Backdrop state slot kept for Blur Theme composition consistency.
 */
val LocalBlurAmbientState = compositionLocalOf<BlurAmbientState?> { null }

/**
 * Flat-frosted surface hierarchy for Blur Theme (strictly zero 3D outward shadows or bevels).
 */
enum class BlurSurfaceTier {
    /** Full-screen modal blur scrim / backing layer. */
    BASE,

    /** Flat crisp monochrome cards and list rows. */
    CARD,

    /** Floating frosted mini player, corner dock, and overlapping media decks blurring live content. */
    ELEVATED,

    /** Flat crisp translucent buttons and icon controls. */
    BUTTON,

    /** Floating top app bar & segmented tab bar blurring scrolled list items directly underneath. */
    BAR,

    /** Selected pill/chip highlight layer. */
    PILL,

    /** Modal dialog & sheet frosted panel blurring the entire live screen underneath. */
    SHEET,

    /** Flat frosted search/text input field. */
    INPUT,
}

/**
 * Strict monochrome White & Black backdrop palette (zero colored waves or hues).
 */
@Immutable
data class BlurAmbientPalette(
    val baseTop: Color,
    val baseMid: Color,
    val baseBottom: Color,
    val accentSuccess: Color,
    val accentWarning: Color,
    val accentError: Color,
)

val BlurDarkAmbientPalette =
    BlurAmbientPalette(
        baseTop = Color(0xFF0B0B0B),
        baseMid = Color(0xFF080808),
        baseBottom = Color(0xFF050505),
        accentSuccess = Color(0xFFE8E8E8),
        accentWarning = Color(0xFFC8C8C8),
        accentError = Color(0xFFFFFFFF),
    )

val BlurLightAmbientPalette =
    BlurAmbientPalette(
        baseTop = Color(0xFFFFFFFF),
        baseMid = Color(0xFFFAFAFA),
        baseBottom = Color(0xFFF3F3F3),
        accentSuccess = Color(0xFF1A1A1A),
        accentWarning = Color(0xFF404040),
        accentError = Color(0xFF000000),
    )

/**
 * Aurora Frosted Acrylic color system for Blur Theme (Dark):
 * deep midnight velvet canvas, crisp frost-white ink, and luminous periwinkle-indigo accent.
 */
val BlurDarkColors =
    darkColorScheme(
        primary = Color(0xFF9BB6FF),
        onPrimary = Color(0xFF0A1638),
        primaryContainer = Color(0xFF233262),
        onPrimaryContainer = Color(0xFFE9EEFF),
        secondary = Color(0xFF7BE3F6),
        onSecondary = Color(0xFF042630),
        secondaryContainer = Color(0xFF183044),
        onSecondaryContainer = Color(0xFFDCF8FF),
        tertiary = Color(0xFFD0B2FF),
        onTertiary = Color(0xFF241142),
        tertiaryContainer = Color(0xFF2C1F4A),
        onTertiaryContainer = Color(0xFFF2E8FF),
        background = Color(0xFF070912),
        onBackground = Color(0xFFF5F7FF),
        surface = Color(0xFF111524),
        onSurface = Color(0xFFF5F7FF),
        surfaceVariant = Color(0xFF1D2236),
        onSurfaceVariant = Color(0xC9E3E9FF),
        outline = Color(0x52FFFFFF),
        outlineVariant = Color(0x2BFFFFFF),
        error = Color(0xFFFF8F9B),
        onError = Color(0xFF33060C),
        surfaceContainerLowest = Color(0xFF05070E),
        surfaceContainerLow = Color(0xFF0E1220),
        surfaceContainer = Color(0xFF151B2E),
        surfaceContainerHigh = Color(0xFF1F263D),
        surfaceContainerHighest = Color(0xFF2A334F),
    )

/**
 * Aurora Frosted Acrylic color system for Blur Theme (Light):
 * luminous pearl-mist canvas, deep sapphire-ink text, and refined royal-indigo accent.
 */
val BlurLightColors =
    lightColorScheme(
        primary = Color(0xFF4F46E5),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE0E2FF),
        onPrimaryContainer = Color(0xFF16115E),
        secondary = Color(0xFF0284C7),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDF3FF),
        onSecondaryContainer = Color(0xFF062C42),
        tertiary = Color(0xFF8B5CF6),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF0E7FF),
        onTertiaryContainer = Color(0xFF261057),
        background = Color(0xFFEEF2FB),
        onBackground = Color(0xFF111626),
        surface = Color(0xFFF9FBFF),
        onSurface = Color(0xFF111626),
        surfaceVariant = Color(0xFFE4EAF7),
        onSurfaceVariant = Color(0xBD18223D),
        outline = Color(0x361E293B),
        outlineVariant = Color(0x221E293B),
        error = Color(0xFFD12C43),
        onError = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6F8FE),
        surfaceContainer = Color(0xFFECEFFA),
        surfaceContainerHigh = Color(0xFFE2E7F5),
        surfaceContainerHighest = Color(0xFFD8DFEF),
    )

/** Clean continuous-curve shapes for Blur Theme. */
val BlurShapes =
    Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

/** Dedicated typography scale tuned for crisp monochrome legibility. */
val BlurTypography =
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = (-0.3).sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = (-0.2).sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.1).sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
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

/** Smooth, continuous motion physics for Blur Theme. */
object BlurMotion {
    fun gentleSpring() = spring<Float>(dampingRatio = 0.84f, stiffness = 290f)
    fun pillSpring() = spring<Float>(dampingRatio = 0.80f, stiffness = 320f)
    fun screenSpring() = spring<IntOffset>(dampingRatio = 0.88f, stiffness = 280f)
    fun fadeSpec(durationMs: Int = 340) = tween<Float>(durationMs, easing = FastOutSlowInEasing)
    fun colorSpec(durationMs: Int = 380) = tween<Color>(durationMs, easing = FastOutSlowInEasing)
}

/** Tactile haptic feedback vocabulary scoped to Blur Theme interactions. */
object BlurHaptics {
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
}

/** Flat, zero-extrusion optical spec for a single [BlurSurfaceTier]. */
@Stable
data class BlurSurfaceSpec(
    val blurRadius: Dp,
    val surfaceTint: Color,
    val fallbackTint: Color,
    val borderColor: Color,
    val borderWidth: Dp,
    val noiseFactor: Float,
)

/**
 * Resolves satin frosted acrylic blur specs with genuine backdrop diffusion, micro-grain film,
 * and crisp border contrast calibrated for both Light and Dark surfaces.
 */
fun resolveBlurSurfaceSpec(
    tier: BlurSurfaceTier,
    isDark: Boolean,
): BlurSurfaceSpec {
    return if (isDark) {
        when (tier) {
            BlurSurfaceTier.BASE ->
                BlurSurfaceSpec(
                    blurRadius = 24.dp,
                    surfaceTint = Color(0x46070A14),
                    fallbackTint = Color(0xBE0A0E1B),
                    borderColor = Color.Transparent,
                    borderWidth = 0.dp,
                    noiseFactor = 0.032f,
                )
            BlurSurfaceTier.INPUT ->
                BlurSurfaceSpec(
                    blurRadius = 22.dp,
                    surfaceTint = Color(0x441A2138),
                    fallbackTint = Color(0xAE171D32),
                    borderColor = Color(0x38FFFFFF),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.038f,
                )
            BlurSurfaceTier.PILL ->
                BlurSurfaceSpec(
                    blurRadius = 24.dp,
                    surfaceTint = Color(0x38FFFFFF),
                    fallbackTint = Color(0x52FFFFFF),
                    borderColor = Color(0x5CFFFFFF),
                    borderWidth = 0.9.dp,
                    noiseFactor = 0.032f,
                )
            BlurSurfaceTier.CARD ->
                BlurSurfaceSpec(
                    blurRadius = 30.dp,
                    surfaceTint = Color(0x40182038),
                    fallbackTint = Color(0xB8151B30),
                    borderColor = Color(0x36FFFFFF),
                    borderWidth = 0.8.dp,
                    noiseFactor = 0.042f,
                )
            BlurSurfaceTier.BUTTON ->
                BlurSurfaceSpec(
                    blurRadius = 26.dp,
                    surfaceTint = Color(0x46202A47),
                    fallbackTint = Color(0xB01D2640),
                    borderColor = Color(0x3EFFFFFF),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.038f,
                )
            BlurSurfaceTier.BAR ->
                BlurSurfaceSpec(
                    blurRadius = 36.dp,
                    surfaceTint = Color(0x4E12192E),
                    fallbackTint = Color(0xCE12182C),
                    borderColor = Color(0x40FFFFFF),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.046f,
                )
            BlurSurfaceTier.ELEVATED ->
                BlurSurfaceSpec(
                    blurRadius = 40.dp,
                    surfaceTint = Color(0x58161F38),
                    fallbackTint = Color(0xDA151C32),
                    borderColor = Color(0x4AFFFFFF),
                    borderWidth = 0.9.dp,
                    noiseFactor = 0.048f,
                )
            BlurSurfaceTier.SHEET ->
                BlurSurfaceSpec(
                    blurRadius = 42.dp,
                    surfaceTint = Color(0x7012182C),
                    fallbackTint = Color(0xE8131A2E),
                    borderColor = Color(0x52FFFFFF),
                    borderWidth = 1.0.dp,
                    noiseFactor = 0.052f,
                )
        }
    } else {
        when (tier) {
            BlurSurfaceTier.BASE ->
                BlurSurfaceSpec(
                    blurRadius = 24.dp,
                    surfaceTint = Color(0x4CEFF3FC),
                    fallbackTint = Color(0xBEEFF3FC),
                    borderColor = Color.Transparent,
                    borderWidth = 0.dp,
                    noiseFactor = 0.030f,
                )
            BlurSurfaceTier.INPUT ->
                BlurSurfaceSpec(
                    blurRadius = 22.dp,
                    surfaceTint = Color(0x6EFFFFFF),
                    fallbackTint = Color(0xDCFFFFFF),
                    borderColor = Color(0x301E293B),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.036f,
                )
            BlurSurfaceTier.PILL ->
                BlurSurfaceSpec(
                    blurRadius = 24.dp,
                    surfaceTint = Color(0x96FFFFFF),
                    fallbackTint = Color(0xEBFFFFFF),
                    borderColor = Color(0x331E293B),
                    borderWidth = 0.9.dp,
                    noiseFactor = 0.032f,
                )
            BlurSurfaceTier.CARD ->
                BlurSurfaceSpec(
                    blurRadius = 30.dp,
                    surfaceTint = Color(0x58FFFFFF),
                    fallbackTint = Color(0xD6F8FAFF),
                    borderColor = Color(0x28FFFFFF),
                    borderWidth = 0.9.dp,
                    noiseFactor = 0.040f,
                )
            BlurSurfaceTier.BUTTON ->
                BlurSurfaceSpec(
                    blurRadius = 26.dp,
                    surfaceTint = Color(0x62FFFFFF),
                    fallbackTint = Color(0xDAF4F7FF),
                    borderColor = Color(0x2C1E293B),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.036f,
                )
            BlurSurfaceTier.BAR ->
                BlurSurfaceSpec(
                    blurRadius = 36.dp,
                    surfaceTint = Color(0x68F7F9FF),
                    fallbackTint = Color(0xE8F7F9FF),
                    borderColor = Color(0x2B1E293B),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.044f,
                )
            BlurSurfaceTier.ELEVATED ->
                BlurSurfaceSpec(
                    blurRadius = 40.dp,
                    surfaceTint = Color(0x78FFFFFF),
                    fallbackTint = Color(0xEEFFFFFF),
                    borderColor = Color(0x321E293B),
                    borderWidth = 0.9.dp,
                    noiseFactor = 0.046f,
                )
            BlurSurfaceTier.SHEET ->
                BlurSurfaceSpec(
                    blurRadius = 42.dp,
                    surfaceTint = Color(0x88F7F9FF),
                    fallbackTint = Color(0xF2F7F9FF),
                    borderColor = Color(0x361E293B),
                    borderWidth = 1.0.dp,
                    noiseFactor = 0.050f,
                )
        }
    }
}
