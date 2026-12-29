package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.ggoggam.inklet.material3.InkletVariant
import kotlin.math.roundToInt

/**
 * Complete independent UI component suite for [AppVisualStyle.NOTHING_OS].
 * Designed around Nothing OS principles: flat monochrome contrast, 1dp hairline borders,
 * active-state inversion, dot-matrix accents, and Nothing Red (#D71921) live signals.
 */

@Composable
fun Modifier.nothingSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderWidth: Dp = 1.dp,
): Modifier {
    val clipped = this.clip(shape).background(containerColor)
    return if (borderColor == Color.Transparent || borderWidth <= 0.dp) {
        clipped
    } else {
        clipped.border(borderWidth, borderColor, shape)
    }
}

@Composable
fun NothingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: InkletVariant = InkletVariant.Solid,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = NothingMotion.crispSpring(),
        label = "nothing_btn_press",
    )
    val isSolid = variant == InkletVariant.Solid
    val bgColor =
        if (isSolid) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surface
    val fgColor =
        if (isSolid) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface
    val borderColor =
        if (isSolid) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.03f
                    scaleX = s
                    scaleY = s
                }
                .nothingSurface(
                    shape = CircleShape,
                    containerColor = bgColor,
                    borderColor = borderColor,
                    borderWidth = 1.dp,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        NothingHaptics.click(view)
                        onClick()
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fgColor) {
            ProvideTextStyle(value = MaterialTheme.typography.labelLarge) {
                Row(
                    modifier = Modifier.padding(contentPadding),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val view = LocalView.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 1f else 0f,
        animationSpec = NothingMotion.crispSpring(),
        label = "nothing_card_press",
    )

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier =
                modifier
                    .graphicsLayer {
                        if (onClick != null) {
                            val s = 1f - pressAnim * 0.015f
                            scaleX = s
                            scaleY = s
                        }
                    }
                    .nothingSurface(
                        shape = shape,
                        containerColor = containerColor,
                        borderColor = if (pressed && onClick != null) MaterialTheme.colorScheme.outline else borderColor,
                        borderWidth = 1.dp,
                    )
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                enabled = enabled,
                                role = Role.Button,
                                onClick = {
                                    NothingHaptics.click(view)
                                    onClick()
                                },
                            )
                        } else {
                            Modifier
                        },
                    ),
            content = content,
        )
    }
}

@Composable
fun NothingBadge(
    text: String,
    modifier: Modifier = Modifier,
    showSignalDot: Boolean = false,
    signalColor: Color = NothingRed,
    inverted: Boolean = false,
) {
    val bg =
        if (inverted) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant
    val fg =
        if (inverted) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface
    val borderCol =
        if (inverted) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline

    Row(
        modifier =
            modifier
                .nothingSurface(
                    shape = CircleShape,
                    containerColor = bg,
                    borderColor = borderCol,
                    borderWidth = 1.dp,
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showSignalDot) {
            Box(
                modifier =
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(signalColor),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun NothingIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: InkletVariant = InkletVariant.Outline,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = NothingMotion.crispSpring(),
        label = "nothing_icon_btn_press",
    )
    val isSolid = variant == InkletVariant.Solid
    val bgColor =
        if (isSolid) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surface
    val fgColor =
        if (isSolid) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface
    val borderColor =
        if (isSolid) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.06f
                    scaleX = s
                    scaleY = s
                }
                .nothingSurface(
                    shape = CircleShape,
                    containerColor = bgColor,
                    borderColor = borderColor,
                    borderWidth = 1.dp,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        NothingHaptics.click(view)
                        onClick()
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fgColor) {
            content()
        }
    }
}

@Composable
fun NothingIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = NothingMotion.crispSpring(),
        label = "nothing_icon_toggle_press",
    )
    val bg by animateColorAsState(
        targetValue =
            if (checked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface,
        animationSpec = NothingMotion.colorSpec(180),
        label = "nothing_toggle_bg",
    )
    val fg by animateColorAsState(
        targetValue =
            if (checked) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = NothingMotion.colorSpec(180),
        label = "nothing_toggle_fg",
    )
    val borderCol =
        if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.06f
                    scaleX = s
                    scaleY = s
                }
                .nothingSurface(
                    shape = CircleShape,
                    containerColor = bg,
                    borderColor = borderCol,
                    borderWidth = 1.dp,
                )
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    interactionSource = interactionSource,
                    indication = null,
                    onValueChange = { next ->
                        NothingHaptics.toggle(view, next)
                        onCheckedChange(next)
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            content()
        }
    }
}

@Composable
fun NothingFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = NothingMotion.crispSpring(),
        label = "nothing_chip_press",
    )
    val bg by animateColorAsState(
        targetValue =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface,
        animationSpec = NothingMotion.colorSpec(180),
        label = "nothing_chip_bg",
    )
    val fg by animateColorAsState(
        targetValue =
            if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = NothingMotion.colorSpec(180),
        label = "nothing_chip_fg",
    )
    val borderCol =
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline

    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.04f
                    scaleX = s
                    scaleY = s
                }
                .nothingSurface(
                    shape = CircleShape,
                    containerColor = bg,
                    borderColor = borderCol,
                    borderWidth = 1.dp,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        NothingHaptics.click(view)
                        onClick()
                    },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            ProvideTextStyle(
                value =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected && leadingIcon == null) {
                        Box(
                            modifier =
                                Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(NothingRed),
                        )
                    } else if (leadingIcon != null) {
                        leadingIcon()
                    }
                    label()
                    if (trailingIcon != null) trailingIcon()
                }
            }
        }
    }
}

@Composable
fun NothingSegmentedTabBar(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    if (items.isEmpty()) return
    val view = LocalView.current
    val density = LocalDensity.current
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val itemWidths = remember { mutableStateMapOf<Int, Float>() }
    val itemOffsets = remember { mutableStateMapOf<Int, Float>() }
    val currentOnSelect by rememberUpdatedState(onSelect)
    var lastHoveredIdx by remember { mutableIntStateOf(safeIndex) }
    val scrollState = rememberScrollState()

    val targetOffset = itemOffsets[safeIndex] ?: 0f
    val targetWidth = itemWidths[safeIndex] ?: 0f
    val animatedOffset by animateFloatAsState(
        targetValue = targetOffset,
        animationSpec = NothingMotion.pillSpring(),
        label = "nothing_tab_offset",
    )
    val animatedWidth by animateFloatAsState(
        targetValue = targetWidth,
        animationSpec = NothingMotion.pillSpring(),
        label = "nothing_tab_width",
    )
    val padPx = with(density) { 4.dp.toPx() }

    Box(
        modifier = modifier.height(54.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Monochrome hardware pill rail with crisp 1dp border
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.Center)
                    .nothingSurface(
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        borderWidth = 1.dp,
                    ),
        )

        // Active monochrome inverted capsule
        if (animatedWidth > 1f) {
            val visualX = animatedOffset - scrollState.value + padPx
            Box(
                modifier =
                    Modifier
                        .offset { IntOffset(visualX.roundToInt(), 0) }
                        .width(with(density) { animatedWidth.toDp() })
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
            )
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .pointerInput(items.size) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val dragX = change.position.x + scrollState.value - padPx
                            var closestIdx = lastHoveredIdx
                            var minDist = Float.MAX_VALUE
                            items.indices.forEach { idx ->
                                val x = itemOffsets[idx] ?: return@forEach
                                val w = itemWidths[idx] ?: return@forEach
                                val dist = kotlin.math.abs(dragX - (x + w * 0.5f))
                                if (dist < minDist) {
                                    minDist = dist
                                    closestIdx = idx
                                }
                            }
                            if (closestIdx != lastHoveredIdx && closestIdx in items.indices) {
                                lastHoveredIdx = closestIdx
                                NothingHaptics.tick(view)
                                currentOnSelect(closestIdx)
                            }
                        }
                    },
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier =
                    Modifier
                        .then(if (scrollable) Modifier.horizontalScroll(scrollState) else Modifier.fillMaxWidth())
                        .padding(horizontal = 4.dp),
            ) {
                items.forEachIndexed { index, label ->
                    val isSelected = index == safeIndex
                    val fg by animateColorAsState(
                        targetValue =
                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = NothingMotion.colorSpec(180),
                        label = "nothing_tab_fg_$index",
                    )
                    Row(
                        modifier =
                            Modifier
                                .then(if (scrollable) Modifier else Modifier.weight(1f))
                                .height(48.dp)
                                .onGloballyPositioned { coords ->
                                    itemOffsets[index] = coords.positionInParent().x
                                    itemWidths[index] = coords.size.width.toFloat()
                                }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        lastHoveredIdx = index
                                        NothingHaptics.click(view)
                                        onSelect(index)
                                    },
                                )
                                .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isSelected) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(NothingRed),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = label,
                            style =
                                MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                ),
                            color = fg,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NothingSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "nothing_switch_thumb",
    )
    val trackFill by animateColorAsState(
        targetValue =
            if (checked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface,
        animationSpec = NothingMotion.colorSpec(180),
        label = "nothing_switch_track",
    )
    val borderCol by animateColorAsState(
        targetValue =
            if (checked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline,
        animationSpec = NothingMotion.colorSpec(180),
        label = "nothing_switch_border",
    )
    val thumbColor by animateColorAsState(
        targetValue =
            if (checked) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = NothingMotion.colorSpec(180),
        label = "nothing_switch_fg",
    )

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onValueChange = { next ->
                        NothingHaptics.toggle(view, next)
                        onCheckedChange(next)
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .width(50.dp)
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(trackFill)
                    .border(1.2.dp, borderCol, CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .offset(x = thumbOffset)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(thumbColor),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Box(
                        modifier =
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(NothingRed),
                    )
                }
            }
        }
    }
}

@Composable
fun NothingCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val fill by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = NothingMotion.colorSpec(160),
        label = "nothing_checkbox_bg",
    )
    val borderCol =
        if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline

    Box(
        modifier =
            modifier
                .size(48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onValueChange = { next ->
                        NothingHaptics.toggle(view, next)
                        onCheckedChange(next)
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(21.dp)
                    .nothingSurface(
                        shape = RoundedCornerShape(5.dp),
                        containerColor = fill,
                        borderColor = borderCol,
                        borderWidth = 1.3.dp,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                AuxioThemedIcon(
                    icon = AuxioIcon.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
fun NothingRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = NothingMotion.crispSpring(),
        label = "nothing_radio_dot",
    )
    val borderCol =
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline

    Box(
        modifier =
            modifier
                .size(48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .clickable(
                    enabled = enabled,
                    role = Role.RadioButton,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        NothingHaptics.click(view)
                        onClick()
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(21.dp)
                    .clip(CircleShape)
                    .border(1.4.dp, borderCol, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(CircleShape)
                        .background(NothingRed),
            )
        }
    }
}

/**
 * Nothing OS dotted matrix scrubber / slider:
 * inactive dots across the full rail, solid high-contrast progress bar or dense lit dots,
 * and a signature Nothing Red (#D71921) hardware knob.
 */
@Composable
fun NothingSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinish by rememberUpdatedState(onValueChangeFinished)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val primary = MaterialTheme.colorScheme.primary
    val inactiveDot = MaterialTheme.colorScheme.outline

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestOnChange(valueRange.start + next * span)
                        latestOnFinish?.invoke()
                        NothingHaptics.tick(view)
                    }
                }
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val next = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestOnChange(valueRange.start + next * span)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestOnChange(valueRange.start + next * span)
                        },
                        onDragEnd = {
                            latestOnFinish?.invoke()
                        },
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
            val cy = size.height / 2f
            val dotRadius = 1.65.dp.toPx()
            val dotStep = 7.dp.toPx()
            val activeX = (size.width * fraction).coerceIn(0f, size.width)
            val barH = 3.2.dp.toPx()

            // Dot-matrix rail behind inactive section
            var x = dotRadius
            while (x <= size.width - dotRadius) {
                if (x > activeX) {
                    drawCircle(
                        color = inactiveDot,
                        radius = dotRadius,
                        center = Offset(x, cy),
                    )
                }
                x += dotStep
            }

            // Active crisp monochrome bar
            if (activeX > 1f) {
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(0f, cy - barH * 0.5f),
                    size = Size(activeX, barH),
                    cornerRadius = CornerRadius(barH * 0.5f, barH * 0.5f),
                )
            }

            // Signature Nothing Red hardware cursor ring + dot
            val thumbR = 8.dp.toPx()
            val cx = activeX.coerceIn(thumbR, size.width - thumbR)
            drawCircle(
                color = primary,
                radius = thumbR,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = NothingRed,
                radius = thumbR * 0.58f,
                center = Offset(cx, cy),
            )
        }
    }
}

@Composable
fun NothingLinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Canvas(modifier = modifier.height(5.dp)) {
        val p = progress().coerceIn(0f, 1f)
        val cy = size.height / 2f
        val dotR = (size.height * 0.34f).coerceAtLeast(1.3.dp.toPx())
        val step = (dotR * 3.8f).coerceAtLeast(5.5.dp.toPx())
        val activeX = size.width * p
        var x = dotR
        var lastLitX = -1f
        while (x <= size.width - dotR) {
            val isLit = x <= activeX
            if (isLit) lastLitX = x
            drawCircle(
                color = if (isLit) color else trackColor,
                radius = if (isLit) dotR * 1.15f else dotR * 0.85f,
                center = Offset(x, cy),
            )
            x += step
        }
        if (lastLitX >= 0f && p in 0.01f..0.999f) {
            drawCircle(
                color = NothingRed,
                radius = dotR * 1.3f,
                center = Offset(lastLitX, cy),
            )
        }
    }
}

@Composable
fun NothingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cornerRadius: Dp = 24.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val borderCol =
        when {
            isError -> NothingRed
            focused -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outline
        }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier =
            modifier.nothingSurface(
                shape = shape,
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = borderCol,
                borderWidth = if (focused) 1.4.dp else 1.dp,
            ),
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
        interactionSource = interactionSource,
        shape = shape,
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = NothingRed,
            ),
    )
}

@Composable
fun NothingDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Canvas(modifier = modifier.fillMaxWidth().height(2.dp)) {
        val cy = size.height / 2f
        val dotR = 0.75.dp.toPx()
        val step = 5.dp.toPx()
        var x = dotR
        while (x <= size.width - dotR) {
            drawCircle(
                color = color,
                radius = dotR,
                center = Offset(x, cy),
            )
            x += step
        }
    }
}
