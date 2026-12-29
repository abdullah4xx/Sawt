package com.example.audio.visual

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.LocalAppVisualStyle

@Immutable
data class DeviceVisualPalette(
    val shellTop: Color,
    val shellBottom: Color,
    val shellShadow: Color,
    val innerCavity: Color,
    val outline: Color,
    val metalTrim: Color,
    val cushion: Color,
    val mesh: Color,
    val highlight: Color,
    val caseOuter: Color,
    val caseInner: Color,
    val screenBg: Color,
    val accent: Color,
    val chargingGreen: Color,
    val lowBatteryRed: Color,
    val isDark: Boolean,
    val style: AppVisualStyle,
    val strokeWidthScale: Float,
    val allowSpecularSheen: Boolean,
)

/**
 * Computes harmonious, material-aware colors for any audio device illustration so every
 * visual looks native inside Inklet, Material 3, Liquid Glass, Blur, and Nothing OS.
 */
@Composable
fun rememberDeviceVisualPalette(
    finish: DeviceMaterialFinish,
): DeviceVisualPalette {
    val style = LocalAppVisualStyle.current
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.45f

    return remember(style, isDark, finish, cs.primary, cs.surface, cs.onSurface, cs.outline) {
        val baseSurface = when (style) {
            AppVisualStyle.NOTHING_OS -> if (isDark) Color(0xFF1D1D1F) else Color(0xFFF3F3F1)
            AppVisualStyle.INKLET -> if (isDark) Color(0xFF282522) else Color(0xFFF5F1E8)
            AppVisualStyle.LIQUID_GLASS -> if (isDark) Color(0xFF252A36) else Color(0xFFF1F5FB)
            AppVisualStyle.BLUR_THEME -> if (isDark) Color(0xFF242833) else Color(0xFFEEF2F8)
            AppVisualStyle.MATERIAL3 -> lerp(cs.surface, cs.surfaceVariant, 0.35f)
        }

        val shellShiftTop = when (finish) {
            DeviceMaterialFinish.CERAMIC_SATIN -> if (isDark) 0.22f else 0.72f
            DeviceMaterialFinish.MATTE_SOFT -> if (isDark) 0.14f else 0.35f
            DeviceMaterialFinish.PEBBLE_SATIN -> if (isDark) 0.18f else 0.50f
            DeviceMaterialFinish.SPORT_POLYMER -> if (isDark) 0.10f else 0.20f
            DeviceMaterialFinish.ANODIZED_METAL -> if (isDark) 0.28f else 0.55f
            DeviceMaterialFinish.ACOUSTIC_FABRIC -> if (isDark) 0.12f else 0.24f
        }

        val shellTop = lerp(baseSurface, if (isDark) Color(0xFFE6EBF2) else Color.White, shellShiftTop)
        val shellBottom = lerp(
            baseSurface,
            if (isDark) Color(0xFF0A0D12) else Color(0xFF475569),
            when (finish) {
                DeviceMaterialFinish.ACOUSTIC_FABRIC -> 0.42f
                DeviceMaterialFinish.SPORT_POLYMER -> 0.36f
                else -> 0.24f
            },
        )
        val outline = when (style) {
            AppVisualStyle.INKLET -> cs.onSurface.copy(alpha = if (isDark) 0.78f else 0.82f)
            AppVisualStyle.NOTHING_OS -> cs.onSurface.copy(alpha = if (isDark) 0.65f else 0.78f)
            else -> cs.outline.copy(alpha = if (isDark) 0.55f else 0.45f)
        }
        val metalTrim = lerp(
            cs.onSurface,
            baseSurface,
            if (finish == DeviceMaterialFinish.ANODIZED_METAL) 0.38f else 0.58f,
        )
        val cushion = lerp(
            baseSurface,
            if (isDark) Color(0xFF090B0E) else Color(0xFF1F2937),
            if (isDark) 0.65f else 0.70f,
        )
        val mesh = cs.onSurface.copy(alpha = if (isDark) 0.62f else 0.70f)
        val highlight = Color.White.copy(
            alpha = when {
                style == AppVisualStyle.INKLET -> if (isDark) 0.10f else 0.24f
                finish == DeviceMaterialFinish.MATTE_SOFT || finish == DeviceMaterialFinish.ACOUSTIC_FABRIC -> 0.14f
                finish == DeviceMaterialFinish.SPORT_POLYMER -> 0.18f
                finish == DeviceMaterialFinish.ANODIZED_METAL -> 0.38f
                else -> 0.30f
            },
        )
        val allowSheen =
            style != AppVisualStyle.INKLET &&
                finish != DeviceMaterialFinish.MATTE_SOFT &&
                finish != DeviceMaterialFinish.ACOUSTIC_FABRIC

        DeviceVisualPalette(
            shellTop = shellTop,
            shellBottom = shellBottom,
            shellShadow = Color.Black.copy(alpha = if (isDark) 0.48f else 0.16f),
            innerCavity = lerp(baseSurface, Color.Black, if (isDark) 0.58f else 0.22f),
            outline = outline,
            metalTrim = metalTrim,
            cushion = cushion,
            mesh = mesh,
            highlight = highlight,
            caseOuter = lerp(shellTop, shellBottom, 0.28f),
            caseInner = lerp(baseSurface, Color.Black, if (isDark) 0.44f else 0.16f),
            screenBg = if (isDark) Color(0xFF090C11) else Color(0xFF111827),
            accent = cs.primary,
            chargingGreen = Color(0xFF22C55E),
            lowBatteryRed = Color(0xFFEF4444),
            isDark = isDark,
            style = style,
            strokeWidthScale = when (style) {
                AppVisualStyle.INKLET -> 1.32f
                AppVisualStyle.NOTHING_OS -> 1.05f
                else -> 0.90f
            },
            allowSpecularSheen = allowSheen,
        )
    }
}
