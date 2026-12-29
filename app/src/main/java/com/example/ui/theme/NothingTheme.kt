package com.example.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Nothing OS Design System tokens inspired by Nothing Phone hardware & dot-matrix OS.
 *
 * Strictly monochrome foundations (OLED #000000 / matte #F3F3F3) paired with crisp
 * 1dp structural hairlines, active-state monochrome inversions, dot-matrix typography,
 * and Nothing Red (#D71921) reserved purposefully as a live signal accent.
 */
val NothingRed = Color(0xFFD71921)
val NothingRedSoftDark = Color(0xFF33080A)
val NothingRedSoftLight = Color(0xFFFFE5E7)

val NothingDarkColors =
    darkColorScheme(
        primary = Color(0xFFFFFFFF),
        onPrimary = Color(0xFF000000),
        primaryContainer = Color(0xFFFFFFFF),
        onPrimaryContainer = Color(0xFF000000),
        secondary = Color(0xFFB8B8B8),
        onSecondary = Color(0xFF000000),
        secondaryContainer = Color(0xFF1F1F1F),
        onSecondaryContainer = Color(0xFFFFFFFF),
        tertiary = NothingRed,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = NothingRedSoftDark,
        onTertiaryContainer = Color(0xFFFFDADC),
        background = Color(0xFF000000),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF101010),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF1C1C1C),
        onSurfaceVariant = Color(0xFF9A9A9A),
        outline = Color(0xFF3B3B3B),
        outlineVariant = Color(0xFF262626),
        error = NothingRed,
        onError = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0E0E0E),
        surfaceContainer = Color(0xFF161616),
        surfaceContainerHigh = Color(0xFF1F1F1F),
        surfaceContainerHighest = Color(0xFF2A2A2A),
    )

val NothingLightColors =
    lightColorScheme(
        primary = Color(0xFF0A0A0A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF0A0A0A),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFF525252),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE3E3E3),
        onSecondaryContainer = Color(0xFF0A0A0A),
        tertiary = NothingRed,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = NothingRedSoftLight,
        onTertiaryContainer = Color(0xFF70080D),
        background = Color(0xFFF3F3F3),
        onBackground = Color(0xFF0A0A0A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0A0A0A),
        surfaceVariant = Color(0xFFE7E7E7),
        onSurfaceVariant = Color(0xFF626262),
        outline = Color(0xFFC4C4C4),
        outlineVariant = Color(0xFFDADADA),
        error = NothingRed,
        onError = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainer = Color(0xFFEEEEEE),
        surfaceContainerHigh = Color(0xFFE5E5E5),
        surfaceContainerHighest = Color(0xFFD9D9D9),
    )

val NothingDotFontFamily =
    FontFamily(
        Font(R.font.doto, FontWeight.Normal),
        Font(R.font.doto, FontWeight.Bold),
    )

val NothingGroteskFontFamily =
    FontFamily(
        Font(R.font.space_grotesk, FontWeight.Normal),
        Font(R.font.space_grotesk, FontWeight.Medium),
        Font(R.font.space_grotesk, FontWeight.SemiBold),
        Font(R.font.space_grotesk, FontWeight.Bold),
    )

val NothingMonoFontFamily =
    FontFamily(
        Font(R.font.space_mono, FontWeight.Normal),
        Font(R.font.space_mono, FontWeight.Bold),
    )

val NothingTypography =
    Typography(
        headlineMedium =
            TextStyle(
                fontFamily = NothingDotFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                letterSpacing = 0.6.sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = NothingDotFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 27.sp,
                letterSpacing = 0.4.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = NothingDotFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.3.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = NothingGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.1).sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = NothingGroteskFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = NothingGroteskFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.5.sp,
                lineHeight = 22.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = NothingGroteskFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = NothingGroteskFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = NothingMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.35.sp,
                fontFeatureSettings = "tnum",
            ),
        labelMedium =
            TextStyle(
                fontFamily = NothingMonoFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.45.sp,
                fontFeatureSettings = "tnum",
            ),
        labelSmall =
            TextStyle(
                fontFamily = NothingMonoFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.55.sp,
                fontFeatureSettings = "tnum",
            ),
    )

val NothingShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

object NothingMotion {
    fun crispSpring() = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)
    fun pillSpring() = spring<Float>(dampingRatio = 0.78f, stiffness = 380f)
    fun screenSpring() = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 360f)
    fun colorSpec(durationMs: Int = 220) = tween<Color>(durationMs, easing = FastOutSlowInEasing)
}

object NothingHaptics {
    fun click(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun toggle(view: View, checked: Boolean) {
        val code =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && checked) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        view.performHapticFeedback(code)
    }

    fun tick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}

/**
 * Full-screen OLED / Matte stone hardware backdrop with a subtle architectural dot-matrix grid.
 */
@Composable
fun NothingDotBackdrop(
    modifier: Modifier = Modifier,
    dotSpacing: Dp = 18.dp,
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    val dotColor =
        if (isDark) Color.White.copy(alpha = 0.055f)
        else Color.Black.copy(alpha = 0.065f)

    Canvas(modifier = modifier.background(bg)) {
        val step = dotSpacing.toPx().coerceAtLeast(10f)
        val radius = 0.9.dp.toPx()
        var y = step * 0.5f
        while (y < size.height) {
            var x = step * 0.5f
            while (x < size.width) {
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset(x, y),
                )
                x += step
            }
            y += step
        }
    }
}
