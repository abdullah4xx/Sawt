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
 * Nordic frosted-acrylic color system for Blur Theme (Dark):
 * deep obsidian charcoal canvas, crisp frost-white ink, and luminous ice-sapphire accent.
 */
val BlurDarkColors =
    darkColorScheme(
        primary = Color(0xFF7BB3FF),
        onPrimary = Color(0xFF07162C),
        primaryContainer = Color(0xFF1E3250),
        onPrimaryContainer = Color(0xFFE6F0FF),
        secondary = Color(0xFF9EC5FA),
        onSecondary = Color(0xFF0B1C34),
        secondaryContainer = Color(0xFF1C2738),
        onSecondaryContainer = Color(0xFFEAF2FF),
        tertiary = Color(0xFFB5C7E0),
        onTertiary = Color(0xFF0D1726),
        tertiaryContainer = Color(0xFF1A2230),
        onTertiaryContainer = Color(0xFFE6ECF7),
        background = Color(0xFF0A0C11),
        onBackground = Color(0xFFF4F6FA),
        surface = Color(0xFF13161E),
        onSurface = Color(0xFFF4F6FA),
        surfaceVariant = Color(0xFF1E232E),
        onSurfaceVariant = Color(0xBFE2E8F5),
        outline = Color(0x47FFFFFF),
        outlineVariant = Color(0x26FFFFFF),
        error = Color(0xFFFF8A8A),
        onError = Color(0xFF2B0707),
        surfaceContainerLowest = Color(0xFF07090D),
        surfaceContainerLow = Color(0xFF10131A),
        surfaceContainer = Color(0xFF161A24),
        surfaceContainerHigh = Color(0xFF1F2430),
        surfaceContainerHighest = Color(0xFF293040),
    )

/**
 * Nordic frosted-acrylic color system for Blur Theme (Light):
 * clean pearl-mist studio canvas, deep ink text, and crisp cobalt-sapphire accent.
 */
val BlurLightColors =
    lightColorScheme(
        primary = Color(0xFF1D64D8),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCE8FF),
        onPrimaryContainer = Color(0xFF0B244D),
        secondary = Color(0xFF3B629E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8EFFA),
        onSecondaryContainer = Color(0xFF12233E),
        tertiary = Color(0xFF536580),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFEDF1F7),
        onTertiaryContainer = Color(0xFF17202E),
        background = Color(0xFFF2F4F8),
        onBackground = Color(0xFF0E131D),
        surface = Color(0xFFF8FAFD),
        onSurface = Color(0xFF0E131D),
        surfaceVariant = Color(0xFFE8ECF3),
        onSurfaceVariant = Color(0xB3101828),
        outline = Color(0x330F172A),
        outlineVariant = Color(0x1F0F172A),
        error = Color(0xFFCC2E2E),
        onError = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F9FC),
        surfaceContainer = Color(0xFFEEF2F7),
        surfaceContainerHigh = Color(0xFFE5EAF2),
        surfaceContainerHighest = Color(0xFFDCE3EE),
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
                    blurRadius = 20.dp,
                    surfaceTint = Color(0x420A0C11),
                    fallbackTint = Color(0xB80E1118),
                    borderColor = Color.Transparent,
                    borderWidth = 0.dp,
                    noiseFactor = 0.030f,
                )
            BlurSurfaceTier.INPUT ->
                BlurSurfaceSpec(
                    blurRadius = 18.dp,
                    surfaceTint = Color(0x48151A24),
                    fallbackTint = Color(0xA8181C26),
                    borderColor = Color(0x2EFFFFFF),
                    borderWidth = 0.75.dp,
                    noiseFactor = 0.036f,
                )
            BlurSurfaceTier.PILL ->
                BlurSurfaceSpec(
                    blurRadius = 20.dp,
                    surfaceTint = Color(0x33FFFFFF),
                    fallbackTint = Color(0x4AFFFFFF),
                    borderColor = Color(0x4DFFFFFF),
                    borderWidth = 0.8.dp,
                    noiseFactor = 0.032f,
                )
            BlurSurfaceTier.CARD ->
                BlurSurfaceSpec(
                    blurRadius = 26.dp,
                    surfaceTint = Color(0x47151923),
                    fallbackTint = Color(0xBA161A24),
                    borderColor = Color(0x2CFFFFFF),
                    borderWidth = 0.7.dp,
                    noiseFactor = 0.040f,
                )
            BlurSurfaceTier.BUTTON ->
                BlurSurfaceSpec(
                    blurRadius = 22.dp,
                    surfaceTint = Color(0x42191E2A),
                    fallbackTint = Color(0xAD1D222E),
                    borderColor = Color(0x30FFFFFF),
                    borderWidth = 0.7.dp,
                    noiseFactor = 0.036f,
                )
            BlurSurfaceTier.BAR ->
                BlurSurfaceSpec(
                    blurRadius = 32.dp,
                    surfaceTint = Color(0x52121620),
                    fallbackTint = Color(0xCC151923),
                    borderColor = Color(0x34FFFFFF),
                    borderWidth = 0.75.dp,
                    noiseFactor = 0.044f,
                )
            BlurSurfaceTier.ELEVATED ->
                BlurSurfaceSpec(
                    blurRadius = 34.dp,
                    surfaceTint = Color(0x5C141822),
                    fallbackTint = Color(0xD8171B26),
                    borderColor = Color(0x3DFFFFFF),
                    borderWidth = 0.8.dp,
                    noiseFactor = 0.046f,
                )
            BlurSurfaceTier.SHEET ->
                BlurSurfaceSpec(
                    blurRadius = 38.dp,
                    surfaceTint = Color(0x78121620),
                    fallbackTint = Color(0xE6141822),
                    borderColor = Color(0x42FFFFFF),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.052f,
                )
        }
    } else {
        when (tier) {
            BlurSurfaceTier.BASE ->
                BlurSurfaceSpec(
                    blurRadius = 20.dp,
                    surfaceTint = Color(0x48F4F6FA),
                    fallbackTint = Color(0xB8F4F6FA),
                    borderColor = Color.Transparent,
                    borderWidth = 0.dp,
                    noiseFactor = 0.030f,
                )
            BlurSurfaceTier.INPUT ->
                BlurSurfaceSpec(
                    blurRadius = 18.dp,
                    surfaceTint = Color(0x66FFFFFF),
                    fallbackTint = Color(0xD6FFFFFF),
                    borderColor = Color(0x240F172A),
                    borderWidth = 0.75.dp,
                    noiseFactor = 0.036f,
                )
            BlurSurfaceTier.PILL ->
                BlurSurfaceSpec(
                    blurRadius = 20.dp,
                    surfaceTint = Color(0x88FFFFFF),
                    fallbackTint = Color(0xE6FFFFFF),
                    borderColor = Color(0x290F172A),
                    borderWidth = 0.8.dp,
                    noiseFactor = 0.032f,
                )
            BlurSurfaceTier.CARD ->
                BlurSurfaceSpec(
                    blurRadius = 26.dp,
                    surfaceTint = Color(0x54FFFFFF),
                    fallbackTint = Color(0xDDF9FBFE),
                    borderColor = Color(0x1F0F172A),
                    borderWidth = 0.7.dp,
                    noiseFactor = 0.040f,
                )
            BlurSurfaceTier.BUTTON ->
                BlurSurfaceSpec(
                    blurRadius = 22.dp,
                    surfaceTint = Color(0x52FFFFFF),
                    fallbackTint = Color(0xD6F6F8FC),
                    borderColor = Color(0x240F172A),
                    borderWidth = 0.7.dp,
                    noiseFactor = 0.036f,
                )
            BlurSurfaceTier.BAR ->
                BlurSurfaceSpec(
                    blurRadius = 32.dp,
                    surfaceTint = Color(0x68F8FAFD),
                    fallbackTint = Color(0xE6F8FAFD),
                    borderColor = Color(0x240F172A),
                    borderWidth = 0.75.dp,
                    noiseFactor = 0.044f,
                )
            BlurSurfaceTier.ELEVATED ->
                BlurSurfaceSpec(
                    blurRadius = 34.dp,
                    surfaceTint = Color(0x74FFFFFF),
                    fallbackTint = Color(0xEBFFFFFF),
                    borderColor = Color(0x290F172A),
                    borderWidth = 0.8.dp,
                    noiseFactor = 0.046f,
                )
            BlurSurfaceTier.SHEET ->
                BlurSurfaceSpec(
                    blurRadius = 38.dp,
                    surfaceTint = Color(0x8AF8FAFD),
                    fallbackTint = Color(0xF0F9FBFE),
                    borderColor = Color(0x2E0F172A),
                    borderWidth = 0.85.dp,
                    noiseFactor = 0.052f,
                )
        }
    }
}
