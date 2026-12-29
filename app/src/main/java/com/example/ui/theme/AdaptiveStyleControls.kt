package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ggoggam.inklet.InkletDecoration
import dev.ggoggam.inklet.material3.InkletBadge as RawInkletBadge
import dev.ggoggam.inklet.material3.InkletButton as RawInkletButton
import dev.ggoggam.inklet.material3.InkletCard as RawInkletCard
import dev.ggoggam.inklet.material3.InkletCheckbox as RawInkletCheckbox
import dev.ggoggam.inklet.material3.InkletCircularProgressIndicator as RawInkletCircularProgressIndicator
import dev.ggoggam.inklet.material3.InkletDivider as RawInkletDivider
import dev.ggoggam.inklet.material3.InkletFilterChip as RawInkletFilterChip
import dev.ggoggam.inklet.material3.InkletIconButton as RawInkletIconButton
import dev.ggoggam.inklet.material3.InkletIconToggleButton as RawInkletIconToggleButton
import dev.ggoggam.inklet.material3.InkletLinearProgressIndicator as RawInkletLinearProgressIndicator
import dev.ggoggam.inklet.material3.InkletRadioButton as RawInkletRadioButton
import dev.ggoggam.inklet.material3.InkletSlider as RawInkletSlider
import dev.ggoggam.inklet.material3.InkletTextField as RawInkletTextField
import dev.ggoggam.inklet.material3.InkletToggle as RawInkletToggle
import dev.ggoggam.inklet.material3.InkletVariant
import dev.ggoggam.inklet.material3.inkletBorder as rawInkletBorder
import dev.ggoggam.inklet.material3.inkletDecoration as rawInkletDecoration
import dev.ggoggam.inklet.material3.inkletSurface as rawInkletSurface

/**
 * Adaptive Material 3 / Liquid Glass / Inklet controls.
 * Preserves strict independence across all three visual design systems.
 */

@Composable
fun Modifier.adaptiveSurface(
    containerColor: Color = MaterialTheme.colorScheme.surface,
    ink: Color = MaterialTheme.colorScheme.outline,
    cornerRadius: Dp = 12.dp,
    scribble: Boolean = false,
    seed: Int? = null,
): Modifier {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            this.nothingSurface(
                shape = RoundedCornerShape(cornerRadius),
                containerColor = containerColor,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                borderWidth = 1.dp,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            this.blurGlassSurface(
                shape = RoundedCornerShape(cornerRadius),
                tier = BlurSurfaceTier.CARD,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            this.liquidGlass(
                shape = RoundedCornerShape(cornerRadius),
                preset = LiquidGlassPreset.CARD,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            this
                .clip(RoundedCornerShape(cornerRadius))
                .background(containerColor)
        }
        AppVisualStyle.INKLET -> {
            this.rawInkletSurface(
                containerColor = containerColor,
                ink = ink,
                cornerRadius = cornerRadius,
                scribble = scribble,
                seed = seed,
            )
        }
    }
}

@Composable
fun Modifier.adaptiveBorder(
    color: Color = MaterialTheme.colorScheme.outline,
    cornerRadius: Dp = 12.dp,
    seed: Int? = null,
): Modifier {
    return when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            if (color == Color.Transparent) this
            else this.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(cornerRadius))
        }
        AppVisualStyle.BLUR_THEME -> {
            this.border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(cornerRadius))
        }
        AppVisualStyle.LIQUID_GLASS -> {
            this.border(0.8.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), RoundedCornerShape(cornerRadius))
        }
        AppVisualStyle.MATERIAL3 -> {
            if (color == Color.Transparent) this
            else this.border(1.dp, color, RoundedCornerShape(cornerRadius))
        }
        AppVisualStyle.INKLET -> {
            this.rawInkletBorder(color = color, cornerRadius = cornerRadius, seed = seed)
        }
    }
}

@Composable
fun Modifier.adaptiveDecoration(
    decoration: InkletDecoration,
    color: Color = MaterialTheme.colorScheme.primary,
    seed: Int? = null,
): Modifier {
    return if (LocalAppVisualStyle.current != AppVisualStyle.INKLET) {
        this
    } else {
        this.rawInkletDecoration(decoration = decoration, color = color, seed = seed)
    }
}

@Composable
fun AdaptiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: InkletVariant = InkletVariant.Solid,
    cornerRadius: Dp = 12.dp,
    colors: ButtonColors =
        if (variant == InkletVariant.Solid) ButtonDefaults.buttonColors()
        else ButtonDefaults.outlinedButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    seed: Int? = null,
    content: @Composable RowScope.() -> Unit,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                contentPadding = contentPadding,
                content = content,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                cornerRadius = cornerRadius,
                contentPadding = contentPadding,
                content = content,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                cornerRadius = cornerRadius,
                contentPadding = contentPadding,
                content = content,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            if (variant == InkletVariant.Solid) {
                Button(
                    onClick = onClick,
                    modifier = modifier.defaultMinSize(minHeight = 48.dp),
                    enabled = enabled,
                    colors = colors,
                    contentPadding = contentPadding,
                    content = content,
                )
            } else {
                OutlinedButton(
                    onClick = onClick,
                    modifier = modifier.defaultMinSize(minHeight = 48.dp),
                    enabled = enabled,
                    colors = colors,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = contentPadding,
                    content = content,
                )
            }
        }
        AppVisualStyle.INKLET -> {
            RawInkletButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                cornerRadius = cornerRadius,
                colors = colors,
                contentPadding = contentPadding,
                seed = seed,
                content = content,
            )
        }
    }
}

@Composable
fun AdaptiveCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    ink: Color = MaterialTheme.colorScheme.outlineVariant,
    cornerRadius: Dp = 12.dp,
    seed: Int? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingCard(
                modifier = modifier,
                containerColor = containerColor,
                contentColor = contentColor,
                borderColor = ink,
                cornerRadius = cornerRadius,
                onClick = onClick,
                enabled = enabled,
                content = content,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurCard(
                modifier = modifier,
                cornerRadius = cornerRadius,
                onClick = onClick,
                enabled = enabled,
                content = content,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassCard(
                modifier = modifier,
                cornerRadius = cornerRadius,
                onClick = onClick,
                enabled = enabled,
                content = content,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            val m3Container =
                if (containerColor == MaterialTheme.colorScheme.surface) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    containerColor
                }
            if (onClick != null) {
                Card(
                    onClick = onClick,
                    enabled = enabled,
                    modifier = modifier,
                    shape = RoundedCornerShape(cornerRadius),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = m3Container,
                            contentColor = contentColor,
                        ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    content = content,
                )
            } else {
                Card(
                    modifier = modifier,
                    shape = RoundedCornerShape(cornerRadius),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = m3Container,
                            contentColor = contentColor,
                        ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    content = content,
                )
            }
        }
        AppVisualStyle.INKLET -> {
            val clickableModifier =
                if (onClick != null) {
                    modifier
                        .clip(RoundedCornerShape(cornerRadius))
                        .clickable(enabled = enabled, onClick = onClick)
                } else {
                    modifier
                }
            RawInkletCard(
                modifier = clickableModifier,
                containerColor = containerColor,
                contentColor = contentColor,
                ink = ink,
                cornerRadius = cornerRadius,
                seed = seed,
                content = content,
            )
        }
    }
}

@Composable
fun AdaptiveBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    scribble: Boolean = false,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingBadge(
                text = text,
                modifier = modifier,
                showSignalDot = color == NothingRed,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurBadge(text = text, modifier = modifier, accentColor = color)
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassBadge(text = text, modifier = modifier)
        }
        AppVisualStyle.MATERIAL3 -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        AppVisualStyle.INKLET -> {
            RawInkletBadge(
                text = text,
                modifier = modifier,
                color = color,
                scribble = scribble,
                seed = seed,
            )
        }
    }
}

@Composable
fun AdaptiveCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingCheckbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurCheckbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.INKLET -> {
            RawInkletCheckbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                seed = seed,
            )
        }
        else -> {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
    }
}

@Composable
fun AdaptiveRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingRadioButton(
                selected = selected,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurRadioButton(
                selected = selected,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.INKLET -> {
            RawInkletRadioButton(
                selected = selected,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                seed = seed,
            )
        }
        else -> {
            RadioButton(
                selected = selected,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            )
        }
    }
}

@Composable
fun AdaptiveToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
            )
        }
        AppVisualStyle.INKLET -> {
            RawInkletToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                seed = seed,
            )
        }
    }
}

@Composable
fun AdaptiveDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> NothingDivider(modifier = modifier, color = color)
        AppVisualStyle.BLUR_THEME -> BlurDivider(modifier = modifier, color = color)
        AppVisualStyle.INKLET -> RawInkletDivider(modifier = modifier, color = color, seed = seed)
        else -> HorizontalDivider(modifier = modifier, color = color.copy(alpha = 0.45f))
    }
}

@Composable
fun AdaptiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: InkletVariant = InkletVariant.Outline,
    colors: IconButtonColors =
        if (variant == InkletVariant.Solid) IconButtonDefaults.filledIconButtonColors()
        else IconButtonDefaults.outlinedIconButtonColors(),
    seed: Int? = null,
    content: @Composable () -> Unit,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                content = content,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                content = content,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                content = content,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            if (variant == InkletVariant.Solid) {
                FilledIconButton(
                    onClick = onClick,
                    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    enabled = enabled,
                    shape = CircleShape,
                    colors = colors,
                    content = content,
                )
            } else {
                OutlinedIconButton(
                    onClick = onClick,
                    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    enabled = enabled,
                    shape = CircleShape,
                    colors = colors,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    content = content,
                )
            }
        }
        AppVisualStyle.INKLET -> {
            RawInkletIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                colors = colors,
                seed = seed,
                content = content,
            )
        }
    }
}

@Composable
fun AdaptiveIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: InkletVariant = InkletVariant.Outline,
    colors: IconToggleButtonColors =
        if (variant == InkletVariant.Solid) IconButtonDefaults.filledIconToggleButtonColors()
        else IconButtonDefaults.outlinedIconToggleButtonColors(),
    seed: Int? = null,
    content: @Composable () -> Unit,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingIconToggleButton(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                content = content,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurIconToggleButton(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                content = content,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassIconToggleButton(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                content = content,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            if (checked || variant == InkletVariant.Solid) {
                FilledIconToggleButton(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    enabled = enabled,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconToggleButtonColors(),
                    content = content,
                )
            } else {
                OutlinedIconToggleButton(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    enabled = enabled,
                    shape = CircleShape,
                    colors = colors,
                    content = content,
                )
            }
        }
        AppVisualStyle.INKLET -> {
            RawInkletIconToggleButton(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                variant = variant,
                colors = colors,
                seed = seed,
                content = content,
            )
        }
    }
}

@Composable
fun AdaptiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = 8.dp,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingFilterChip(
                selected = selected,
                onClick = onClick,
                label = label,
                modifier = modifier,
                enabled = enabled,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurFilterChip(
                selected = selected,
                onClick = onClick,
                label = label,
                modifier = modifier,
                enabled = enabled,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassFilterChip(
                selected = selected,
                onClick = onClick,
                label = label,
                modifier = modifier,
                enabled = enabled,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            val containerCol =
                animateColorAsState(
                    targetValue =
                        if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else Color.Transparent,
                    animationSpec = tween(240),
                    label = "m3_chip_bg",
                )
            val labelCol =
                animateColorAsState(
                    targetValue =
                        if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(240),
                    label = "m3_chip_fg",
                )
            FilterChip(
                selected = selected,
                onClick = onClick,
                label = label,
                modifier = modifier.defaultMinSize(minHeight = 48.dp),
                enabled = enabled,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                shape = RoundedCornerShape(cornerRadius),
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = containerCol.value,
                        selectedContainerColor = containerCol.value,
                        labelColor = labelCol.value,
                        selectedLabelColor = labelCol.value,
                    ),
            )
        }
        AppVisualStyle.INKLET -> {
            RawInkletFilterChip(
                selected = selected,
                onClick = onClick,
                label = label,
                modifier = modifier,
                enabled = enabled,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                cornerRadius = cornerRadius,
                seed = seed,
            )
        }
    }
}

@Composable
fun AdaptiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                valueRange = valueRange,
                onValueChangeFinished = onValueChangeFinished,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                valueRange = valueRange,
                onValueChangeFinished = onValueChangeFinished,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                valueRange = valueRange,
                onValueChangeFinished = onValueChangeFinished,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            Slider(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                valueRange = valueRange,
                onValueChangeFinished = onValueChangeFinished,
                colors = colors,
            )
        }
        AppVisualStyle.INKLET -> {
            RawInkletSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                valueRange = valueRange,
                onValueChangeFinished = onValueChangeFinished,
                colors = colors,
                seed = seed,
            )
        }
    }
}

@Composable
fun AdaptiveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    singleLine: Boolean = true,
    placeholder: (@Composable () -> Unit)? = null,
    seed: Int? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    cornerRadius: Dp = 12.dp,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                readOnly = readOnly,
                textStyle = textStyle,
                label = label,
                placeholder = placeholder,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                isError = isError,
                singleLine = singleLine,
                maxLines = maxLines,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                cornerRadius = cornerRadius,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                readOnly = readOnly,
                textStyle = textStyle,
                label = label,
                placeholder = placeholder,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                isError = isError,
                singleLine = singleLine,
                maxLines = maxLines,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                cornerRadius = cornerRadius,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            LiquidGlassTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                isError = isError,
                singleLine = singleLine,
                placeholder = placeholder,
                readOnly = readOnly,
                textStyle = textStyle,
                label = label,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                supportingText = supportingText,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                maxLines = maxLines,
                minLines = minLines,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                readOnly = readOnly,
                textStyle = textStyle,
                label = label,
                placeholder = placeholder,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                supportingText = supportingText,
                isError = isError,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                singleLine = singleLine,
                maxLines = maxLines,
                minLines = minLines,
                shape = RoundedCornerShape(cornerRadius),
                colors = colors,
            )
        }
        AppVisualStyle.INKLET -> {
            RawInkletTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                enabled = enabled,
                isError = isError,
                singleLine = singleLine,
                placeholder = placeholder,
                seed = seed,
                readOnly = readOnly,
                textStyle = textStyle,
                label = label,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                supportingText = supportingText,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                maxLines = maxLines,
                minLines = minLines,
                colors = colors,
                cornerRadius = cornerRadius,
            )
        }
    }
}

@Composable
fun AdaptiveLinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.linearColor,
    trackColor: Color = ProgressIndicatorDefaults.linearTrackColor,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.NOTHING_OS -> {
            NothingLinearProgressIndicator(
                progress = progress,
                modifier = modifier,
                color = color,
                trackColor = trackColor,
            )
        }
        AppVisualStyle.BLUR_THEME -> {
            BlurLinearProgressIndicator(
                progress = progress,
                modifier = modifier,
                color = color,
                trackColor = trackColor,
            )
        }
        AppVisualStyle.INKLET -> {
            RawInkletLinearProgressIndicator(
                progress = progress,
                modifier = modifier,
                color = color,
                trackColor = trackColor,
                seed = seed,
            )
        }
        else -> {
            Box(modifier = modifier) {
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth(),
                    color = color,
                    trackColor = trackColor,
                )
            }
        }
    }
}

@Composable
fun AdaptiveCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.circularColor,
    trackColor: Color = ProgressIndicatorDefaults.circularIndeterminateTrackColor,
    seed: Int? = null,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.INKLET -> {
            RawInkletCircularProgressIndicator(
                modifier = modifier,
                color = color,
                trackColor = trackColor,
                seed = seed,
            )
        }
        else -> {
            CircularProgressIndicator(
                modifier = modifier,
                color = color,
                trackColor = trackColor,
            )
        }
    }
}
