package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.ThemeMode

/**
 * Minimal 2x2 selector for interface design styles without nested wireframe previews.
 */
@Composable
fun VisualStylePreviewGrid(
    selectedStyle: AppVisualStyle,
    onSelect: (AppVisualStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            StyleOptionCard(
                style = AppVisualStyle.LIQUID_GLASS,
                title = stringResource(R.string.set_style_liquid),
                selected = selectedStyle == AppVisualStyle.LIQUID_GLASS,
                isDark = isDark,
                onClick = { onSelect(AppVisualStyle.LIQUID_GLASS) },
                modifier = Modifier.weight(1f),
                seed = 2401,
            )
            StyleOptionCard(
                style = AppVisualStyle.BLUR_THEME,
                title = stringResource(R.string.set_style_blur),
                selected = selectedStyle == AppVisualStyle.BLUR_THEME,
                isDark = isDark,
                onClick = { onSelect(AppVisualStyle.BLUR_THEME) },
                modifier = Modifier.weight(1f),
                seed = 2402,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            StyleOptionCard(
                style = AppVisualStyle.MATERIAL3,
                title = stringResource(R.string.set_style_m3),
                selected = selectedStyle == AppVisualStyle.MATERIAL3,
                isDark = isDark,
                onClick = { onSelect(AppVisualStyle.MATERIAL3) },
                modifier = Modifier.weight(1f),
                seed = 2403,
            )
            StyleOptionCard(
                style = AppVisualStyle.INKLET,
                title = stringResource(R.string.set_style_inklet),
                selected = selectedStyle == AppVisualStyle.INKLET,
                isDark = isDark,
                onClick = { onSelect(AppVisualStyle.INKLET) },
                modifier = Modifier.weight(1f),
                seed = 2404,
            )
        }
    }
}

@Composable
private fun StyleOptionCard(
    style: AppVisualStyle,
    title: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seed: Int,
) {
    val view = LocalView.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val fill by animateColorAsState(
        targetValue =
            if (selected) primary.copy(alpha = if (isDark) 0.16f else 0.10f)
            else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "style_fill",
    )

    AdaptiveCard(
        modifier =
            modifier
                .semantics { this.selected = selected }
                .testTag("style_option_${style.name.lowercase()}"),
        onClick = {
            LiquidGlassHaptics.tap(view)
            onClick()
        },
        containerColor = fill,
        ink = if (selected) primary else MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = 18.dp,
        seed = seed,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StyleSwatchDot(style = style, isDark = isDark, primary = primary, secondary = secondary)
            Text(
                text = title,
                style =
                    MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                AuxioThemedIcon(
                    icon = AuxioIcon.Check,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun StyleSwatchDot(
    style: AppVisualStyle,
    isDark: Boolean,
    primary: Color,
    secondary: Color,
) {
    val brush =
        remember(style, isDark, primary, secondary) {
            when (style) {
                AppVisualStyle.LIQUID_GLASS ->
                    Brush.linearGradient(
                        if (isDark) listOf(Color(0xFF2EA39D), Color(0xFF0E292B))
                        else listOf(Color(0xFF9DD5D1), Color(0xFF5FA6A2)),
                    )
                AppVisualStyle.BLUR_THEME ->
                    Brush.linearGradient(
                        if (isDark) listOf(Color(0xFF6366F1), Color(0xFF0891B2))
                        else listOf(Color(0xFF818CF8), Color(0xFF38BDF8)),
                    )
                AppVisualStyle.MATERIAL3 ->
                    Brush.linearGradient(listOf(primary, secondary))
                AppVisualStyle.INKLET ->
                    Brush.linearGradient(
                        if (isDark) listOf(Color(0xFFE9E2D4), Color(0xFF423F38))
                        else listOf(Color(0xFFF6F1E6), Color(0xFFD7CEBC)),
                    )
            }
        }
    val borderColor =
        if (style == AppVisualStyle.INKLET) {
            if (isDark) Color(0xFFE9E2D4).copy(alpha = 0.7f) else Color(0xFF1F1D19).copy(alpha = 0.7f)
        } else {
            Color.White.copy(alpha = if (isDark) 0.28f else 0.65f)
        }
    Box(
        modifier =
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(brush)
                .border(1.dp, borderColor, CircleShape),
    )
}

/**
 * Clean segmented pill bar for switching between Light, Dark, and System theme modes.
 */
@Composable
fun AppearanceModeSelector(
    selectedMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    AdaptiveCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = 20.dp,
        seed = 2420,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeModePill(
                mode = ThemeMode.LIGHT,
                label = stringResource(R.string.set_theme_light),
                icon = AuxioIcon.LightMode,
                selected = selectedMode == ThemeMode.LIGHT,
                isDark = isDark,
                onClick = { onSelect(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            )
            ThemeModePill(
                mode = ThemeMode.DARK,
                label = stringResource(R.string.set_theme_dark),
                icon = AuxioIcon.DarkMode,
                selected = selectedMode == ThemeMode.DARK,
                isDark = isDark,
                onClick = { onSelect(ThemeMode.DARK) },
                modifier = Modifier.weight(1f),
            )
            ThemeModePill(
                mode = ThemeMode.SYSTEM,
                label = stringResource(R.string.set_theme_auto),
                icon = AuxioIcon.Tune,
                selected = selectedMode == ThemeMode.SYSTEM,
                isDark = isDark,
                onClick = { onSelect(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemeModePill(
    mode: ThemeMode,
    label: String,
    icon: AuxioIcon,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val primary = MaterialTheme.colorScheme.primary
    val bg by animateColorAsState(
        targetValue =
            if (selected) primary.copy(alpha = if (isDark) 0.22f else 0.13f)
            else Color.Transparent,
        animationSpec = tween(180),
        label = "mode_pill_bg",
    )
    val contentColor by animateColorAsState(
        targetValue =
            if (selected) primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "mode_pill_fg",
    )
    val shape = remember { RoundedCornerShape(14.dp) }

    Row(
        modifier =
            modifier
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(bg)
                .then(
                    if (selected) Modifier.border(1.dp, primary.copy(alpha = 0.42f), shape)
                    else Modifier,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.RadioButton,
                    onClick = {
                        LiquidGlassHaptics.tap(view)
                        onClick()
                    },
                )
                .semantics { this.selected = selected }
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .testTag("theme_mode_${mode.name.lowercase()}"),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AuxioThemedIcon(
            icon = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
