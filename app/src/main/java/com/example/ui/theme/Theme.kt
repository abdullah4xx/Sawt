package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.chrisbanes.haze.rememberHazeState
import dev.ggoggam.inklet.InkletMotion
import dev.ggoggam.inklet.InkletStyle
import dev.ggoggam.inklet.InkletTheme
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.thelacspace.lucide.LocalLucideIconConfig
import io.github.thelacspace.lucide.LucideIconConfig

// Single source of truth for spacing on a clean 4.dp grid.
object AuxioSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

// Single source of truth for corner radii: strictly 4 / 12 / 20 dp.
object AuxioRadius {
    val sm = 4.dp
    val md = 12.dp
    val lg = 20.dp
}

// Single stroke width for cards and one for buttons.
object AuxioStroke {
    val card = 1.2.dp
    val button = 1.6.dp
}

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
}

enum class AppVisualStyle {
    INKLET,
    MATERIAL3,
    LIQUID_GLASS,
    BLUR_THEME,
}

val LocalAppVisualStyle = compositionLocalOf { AppVisualStyle.INKLET }
val LocalAppReduceMotion = compositionLocalOf { false }
val LocalCustomWallpaperPath = compositionLocalOf { "" }
val LocalCustomWallpaperDim = compositionLocalOf { 0.25f }

private val AuxioShapes =
    Shapes(
        small = RoundedCornerShape(AuxioRadius.sm),
        medium = RoundedCornerShape(AuxioRadius.md),
        large = RoundedCornerShape(AuxioRadius.lg),
    )

private val Material3Shapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

private val LightColors =
    lightColorScheme(
        primary = InkPrimary,
        onPrimary = PaperBackground,
        primaryContainer = InkHighlight,
        onPrimaryContainer = InkPrimary,
        secondary = InkSecondary,
        onSecondary = PaperBackground,
        secondaryContainer = InkHighlight,
        onSecondaryContainer = InkPrimary,
        background = PaperBackground,
        onBackground = InkPrimary,
        surface = PaperSurface,
        onSurface = InkPrimary,
        surfaceVariant = PaperSurfaceMuted,
        onSurfaceVariant = InkSecondary,
        outline = InkOutline,
        outlineVariant = InkOutlineMuted,
        error = InkPrimary,
        onError = PaperBackground,
        surfaceContainerLowest = PaperBackground,
        surfaceContainerLow = PaperBackground,
        surfaceContainer = PaperSurfaceMuted,
        surfaceContainerHigh = PaperSurfaceMuted,
        surfaceContainerHighest = InkHighlight,
    )

private val DarkColors =
    darkColorScheme(
        primary = DarkInkPrimary,
        onPrimary = DarkPaperBackground,
        primaryContainer = DarkInkHighlight,
        onPrimaryContainer = DarkInkPrimary,
        secondary = DarkInkSecondary,
        onSecondary = DarkPaperBackground,
        secondaryContainer = DarkInkHighlight,
        onSecondaryContainer = DarkInkPrimary,
        background = DarkPaperBackground,
        onBackground = DarkInkPrimary,
        surface = DarkPaperSurface,
        onSurface = DarkInkPrimary,
        surfaceVariant = DarkPaperSurfaceMuted,
        onSurfaceVariant = DarkInkSecondary,
        outline = DarkInkOutline,
        outlineVariant = DarkInkOutlineMuted,
        error = DarkInkPrimary,
        onError = DarkPaperBackground,
        surfaceContainerLowest = DarkPaperBackground,
        surfaceContainerLow = DarkPaperSurface,
        surfaceContainer = DarkPaperSurfaceMuted,
        surfaceContainerHigh = DarkPaperSurfaceMuted,
        surfaceContainerHighest = DarkInkHighlight,
    )

// Official Google Material 3 baseline tonal fallback (used on pre-Android 12 devices).
private val M3FallbackLightColors =
    lightColorScheme(
        primary = Color(0xFF6750A4),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEADDFF),
        onPrimaryContainer = Color(0xFF21005D),
        secondary = Color(0xFF625B71),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8DEF8),
        onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF7D5260),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD8E4),
        onTertiaryContainer = Color(0xFF31111D),
        background = Color(0xFFFEF7FF),
        onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFEF7FF),
        onSurface = Color(0xFF1D1B20),
        surfaceVariant = Color(0xFFE7E0EC),
        onSurfaceVariant = Color(0xFF49454F),
        outline = Color(0xFF79747E),
        outlineVariant = Color(0xFFCAC4D0),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F2FA),
        surfaceContainer = Color(0xFFF3EDF7),
        surfaceContainerHigh = Color(0xFFECE6F0),
        surfaceContainerHighest = Color(0xFFE6E0E9),
    )

private val M3FallbackDarkColors =
    darkColorScheme(
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF4F378B),
        onPrimaryContainer = Color(0xFFEADDFF),
        secondary = Color(0xFFCCC2DC),
        onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458),
        onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFEFB8C8),
        onTertiary = Color(0xFF492532),
        tertiaryContainer = Color(0xFF633B48),
        onTertiaryContainer = Color(0xFFFFD8E4),
        background = Color(0xFF141218),
        onBackground = Color(0xFFE6E0E9),
        surface = Color(0xFF141218),
        onSurface = Color(0xFFE6E0E9),
        surfaceVariant = Color(0xFF49454F),
        onSurfaceVariant = Color(0xFFCAC4D0),
        outline = Color(0xFF938F99),
        outlineVariant = Color(0xFF49454F),
        surfaceContainerLowest = Color(0xFF0F0D13),
        surfaceContainerLow = Color(0xFF1D1B20),
        surfaceContainer = Color(0xFF211F26),
        surfaceContainerHigh = Color(0xFF2B2930),
        surfaceContainerHighest = Color(0xFF36343B),
    )

@Composable
fun AuxioInkTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    visualStyle: AppVisualStyle = AppVisualStyle.INKLET,
    reduceMotion: Boolean = false,
    animateThemeChanges: Boolean = true,
    customWallpaperPath: String = "",
    customWallpaperDim: Float = 0.25f,
    customWallpaperEnabled: Boolean = true,
    customWallpaperAllThemes: Boolean = true,
    holdBoil: () -> Boolean = { false },
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark =
        when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
    val isM3 = visualStyle == AppVisualStyle.MATERIAL3
    val isLiquid = visualStyle == AppVisualStyle.LIQUID_GLASS
    val isBlur = visualStyle == AppVisualStyle.BLUR_THEME
    val isCleanStyle = isM3 || isLiquid || isBlur
    val colors =
        when (visualStyle) {
            AppVisualStyle.BLUR_THEME -> {
                if (isDark) BlurDarkColors else BlurLightColors
            }
            AppVisualStyle.LIQUID_GLASS -> {
                if (isDark) LiquidGlassDarkColors else LiquidGlassLightColors
            }
            AppVisualStyle.MATERIAL3 -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else {
                    if (isDark) M3FallbackDarkColors else M3FallbackLightColors
                }
            }
            AppVisualStyle.INKLET -> {
                if (isDark) DarkColors else LightColors
            }
        }
    val typography =
        when (visualStyle) {
            AppVisualStyle.BLUR_THEME -> BlurTypography
            AppVisualStyle.LIQUID_GLASS -> LiquidGlassTypography
            AppVisualStyle.MATERIAL3 -> Typography()
            AppVisualStyle.INKLET -> AuxioTypography
        }
    val shapes =
        when (visualStyle) {
            AppVisualStyle.BLUR_THEME -> BlurShapes
            AppVisualStyle.LIQUID_GLASS -> LiquidGlassShapes
            AppVisualStyle.MATERIAL3 -> Material3Shapes
            AppVisualStyle.INKLET -> AuxioShapes
        }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    val liquidState = if (isLiquid) rememberLayerBackdrop() else null
    val overlayLiquidState = if (isLiquid) rememberLayerBackdrop() else null
    val blurHazeState = if (isBlur) rememberHazeState() else null
    val overlayBlurHazeState = if (isBlur) rememberHazeState() else null
    val blurAmbientState = rememberBlurAmbientState(active = isBlur && !reduceMotion)
    val lucideConfig = remember { LucideIconConfig(strokeWidth = 1.75f) }
    val shouldAnimateTheme = !reduceMotion && animateThemeChanges
    val animatedColors = animateAuxioColorScheme(target = colors, animate = shouldAnimateTheme)
    val liquidDarkProgress by
        animateFloatAsState(
            targetValue = if (isDark) 1f else 0f,
            animationSpec = if (shouldAnimateTheme) tween(420, easing = FastOutSlowInEasing) else snap(),
            label = "liquid_dark_progress",
        )

    val cardInkStyle =
        remember(reduceMotion, isDark, isCleanStyle) {
            InkletStyle(
                roughness = if (isCleanStyle) 0.0 else if (isDark) 0.24 else 0.28,
                boil = if (isCleanStyle || reduceMotion) 0.0 else if (isDark) 0.10 else 0.14,
                strokeWidth = AuxioStroke.card,
                animate = !isCleanStyle && !reduceMotion,
            )
        }
    val calmMotion = remember { InkletMotion(boilFrameMillis = 600) }
    val effectiveWallpaperPath =
        resolveEffectiveWallpaperPath(
            wallpaperPath = customWallpaperPath,
            visualStyle = visualStyle,
            enabled = customWallpaperEnabled,
            allThemes = customWallpaperAllThemes,
        )
    CompositionLocalProvider(
        LocalAppVisualStyle provides visualStyle,
        LocalAppReduceMotion provides reduceMotion,
        LocalCustomWallpaperPath provides effectiveWallpaperPath,
        LocalCustomWallpaperDim provides customWallpaperDim.coerceIn(0f, 0.78f),
        LocalLiquidState provides liquidState,
        LocalOverlayLiquidState provides overlayLiquidState,
        LocalBlurHazeState provides blurHazeState,
        LocalOverlayBlurHazeState provides overlayBlurHazeState,
        LocalBlurAmbientState provides if (isBlur) blurAmbientState else null,
        LocalLiquidDarkProgress provides liquidDarkProgress,
        LocalLucideIconConfig provides lucideConfig,
    ) {
        MaterialTheme(
            colorScheme = animatedColors,
            typography = typography,
            shapes = shapes,
        ) {
            InkletTheme(
                style = cardInkStyle,
                motion = calmMotion,
                reduceMotion = reduceMotion || isCleanStyle,
                holdBoil = holdBoil,
                content = content,
            )
        }
    }
}

@Composable
private fun animateAuxioColorScheme(target: ColorScheme, animate: Boolean): ColorScheme {
    if (!animate) return target
    val spec = tween<Color>(durationMillis = 420, easing = FastOutSlowInEasing)
    val primary by animateColorAsState(target.primary, spec, label = "cs_primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "cs_on_primary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "cs_primary_c")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "cs_on_primary_c")
    val secondary by animateColorAsState(target.secondary, spec, label = "cs_secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "cs_on_secondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "cs_secondary_c")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "cs_on_secondary_c")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "cs_tertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "cs_on_tertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "cs_tertiary_c")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "cs_on_tertiary_c")
    val background by animateColorAsState(target.background, spec, label = "cs_bg")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "cs_on_bg")
    val surface by animateColorAsState(target.surface, spec, label = "cs_surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "cs_on_surface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "cs_surface_v")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "cs_on_surface_v")
    val outline by animateColorAsState(target.outline, spec, label = "cs_outline")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "cs_outline_v")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "cs_sc_lowest")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "cs_sc_low")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "cs_sc")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "cs_sc_high")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "cs_sc_highest")
    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
    )
}

@Composable
fun AuxioButtonInkScope(content: @Composable () -> Unit) {
    if (LocalAppVisualStyle.current != AppVisualStyle.INKLET) {
        content()
        return
    }
    val buttonStyle =
        remember {
            InkletStyle(
                roughness = 0.3,
                boil = 0.12,
                strokeWidth = AuxioStroke.button,
                animate = true,
            )
        }
    InkletTheme(style = buttonStyle, content = content)
}

internal fun resolveEffectiveWallpaperPath(
    wallpaperPath: String,
    visualStyle: AppVisualStyle,
    enabled: Boolean,
    allThemes: Boolean,
): String {
    if (!enabled || wallpaperPath.isBlank()) return ""
    val isGlassOrBlur =
        visualStyle == AppVisualStyle.BLUR_THEME || visualStyle == AppVisualStyle.LIQUID_GLASS
    return if (allThemes || isGlassOrBlur) wallpaperPath else ""
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
