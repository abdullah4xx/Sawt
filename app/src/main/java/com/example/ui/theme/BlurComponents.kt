package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.ggoggam.inklet.material3.InkletVariant
import kotlin.math.roundToInt

/**
 * Complete independent frosted-glass UI component suite for [AppVisualStyle.BLUR_THEME].
 * Every component uses authentic Haze Gaussian blur, subtle grain, multi-layer gradient edge
 * highlights, ambient color bleeding, and smooth spring/color motion.
 */

@Composable
fun BlurButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: InkletVariant = InkletVariant.Solid,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = BlurMotion.gentleSpring(),
        label = "blur_btn_press",
    )
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius.coerceAtLeast(16.dp)) }
    val primaryCol = MaterialTheme.colorScheme.primary
    val isSolid = variant == InkletVariant.Solid
    val solidTint = if (isSolid) primaryCol.copy(alpha = 0.90f) else null
    val fgColor =
        if (isSolid) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.03f
                    scaleX = s
                    scaleY = s
                }
                .blurGlassSurface(
                    shape = shape,
                    tier = if (isSolid) BlurSurfaceTier.ELEVATED else BlurSurfaceTier.BUTTON,
                    tintOverride = solidTint,
                    interactivePress = pressAnim,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        BlurHaptics.tap(view)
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
fun BlurCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tier: BlurSurfaceTier = BlurSurfaceTier.CARD,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val view = LocalView.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius.coerceAtLeast(16.dp)) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 1f else 0f,
        animationSpec = BlurMotion.gentleSpring(),
        label = "blur_card_press",
    )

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
                .blurGlassSurface(
                    shape = shape,
                    tier = tier,
                    interactivePress = pressAnim,
                )
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = enabled,
                            role = Role.Button,
                            onClick = {
                                BlurHaptics.tap(view)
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

@Composable
fun BlurBadge(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val shape = remember { RoundedCornerShape(12.dp) }
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val badgeTint = lerp(accentColor.copy(alpha = 0.14f), accentColor.copy(alpha = 0.22f), d)
    Box(
        modifier =
            modifier.blurGlassSurface(
                shape = shape,
                tier = BlurSurfaceTier.PILL,
                tintOverride = badgeTint,
            ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun BlurIconButton(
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
        animationSpec = BlurMotion.gentleSpring(),
        label = "blur_icon_btn_press",
    )
    val primaryCol = MaterialTheme.colorScheme.primary
    val isSolid = variant == InkletVariant.Solid
    val solidTint = if (isSolid) primaryCol.copy(alpha = 0.90f) else null
    val fgColor =
        if (isSolid) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.06f
                    scaleX = s
                    scaleY = s
                }
                .blurGlassSurface(
                    shape = CircleShape,
                    tier = if (isSolid) BlurSurfaceTier.ELEVATED else BlurSurfaceTier.BUTTON,
                    tintOverride = solidTint,
                    interactivePress = pressAnim,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        BlurHaptics.tap(view)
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
fun BlurIconToggleButton(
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
        animationSpec = BlurMotion.gentleSpring(),
        label = "blur_toggle_press",
    )
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val activeTint =
        lerp(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
            d,
        )
    val tint by animateColorAsState(
        targetValue = if (checked) activeTint else Color.Transparent,
        animationSpec = BlurMotion.colorSpec(260),
        label = "blur_icon_toggle_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = BlurMotion.colorSpec(260),
        label = "blur_icon_toggle_fg",
    )

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.06f
                    scaleX = s
                    scaleY = s
                }
                .blurGlassSurface(
                    shape = CircleShape,
                    tier = if (checked) BlurSurfaceTier.PILL else BlurSurfaceTier.BUTTON,
                    tintOverride = if (checked) tint else null,
                    interactivePress = pressAnim,
                )
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    interactionSource = interactionSource,
                    indication = null,
                    onValueChange = { next ->
                        BlurHaptics.toggle(view, next)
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
fun BlurFilterChip(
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
        animationSpec = BlurMotion.gentleSpring(),
        label = "blur_chip_press",
    )
    val primaryCol = MaterialTheme.colorScheme.primary
    val selectedTint = primaryCol.copy(alpha = 0.18f)
    val bgTint by animateColorAsState(
        targetValue = if (selected) selectedTint else Color.Transparent,
        animationSpec = BlurMotion.colorSpec(220),
        label = "blur_chip_bg",
    )
    val fgColor by animateColorAsState(
        targetValue =
            if (selected) primaryCol
            else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = BlurMotion.colorSpec(220),
        label = "blur_chip_fg",
    )
    val shape = remember { RoundedCornerShape(18.dp) }

    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .graphicsLayer {
                    val s = 1f - pressAnim * 0.04f
                    scaleX = s
                    scaleY = s
                }
                .blurGlassSurface(
                    shape = shape,
                    tier = if (selected) BlurSurfaceTier.PILL else BlurSurfaceTier.BUTTON,
                    tintOverride = if (selected) bgTint else null,
                    interactivePress = pressAnim,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        BlurHaptics.tap(view)
                        onClick()
                    },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fgColor) {
            ProvideTextStyle(
                value =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) leadingIcon()
                    label()
                    if (trailingIcon != null) trailingIcon()
                }
            }
        }
    }
}

@Composable
fun BlurSegmentedTabBar(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    hazeStateOverride: HazeState? = null,
) {
    if (items.isEmpty()) return
    val view = LocalView.current
    val density = LocalDensity.current
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val itemWidths = remember { mutableStateMapOf<Int, Float>() }
    val itemOffsets = remember { mutableStateMapOf<Int, Float>() }
    val currentOnSelect by rememberUpdatedState(onSelect)

    var isDragging by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragCenterX by remember { mutableFloatStateOf(0f) }
    var lastHoveredIdx by remember { mutableIntStateOf(safeIndex) }
    val scrollState = rememberScrollState()

    val targetOffset =
        if (isDragging && (itemWidths[safeIndex] ?: 0f) > 1f) {
            val w = itemWidths[safeIndex] ?: 0f
            (dragCenterX - w * 0.5f).coerceAtLeast(0f)
        } else {
            itemOffsets[safeIndex] ?: 0f
        }
    val targetWidth = itemWidths[safeIndex] ?: 0f
    val animatedOffset by animateFloatAsState(
        targetValue = targetOffset,
        animationSpec = if (isDragging) spring(dampingRatio = 0.85f, stiffness = 860f) else BlurMotion.pillSpring(),
        label = "blur_tab_offset",
    )
    val animatedWidth by animateFloatAsState(
        targetValue = targetWidth,
        animationSpec = BlurMotion.pillSpring(),
        label = "blur_tab_width",
    )
    val dragLift by animateFloatAsState(
        targetValue = if (isDragging || kotlin.math.abs(targetOffset - animatedOffset) > 6f) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "blur_tab_lift",
    )
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val trackShape = remember { RoundedCornerShape(26.dp) }
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val padPx = with(density) { 4.dp.toPx() }

    Box(
        modifier = modifier.height(58.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Frosted capsule rail
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.Center)
                    .blurGlassSurface(
                        shape = trackShape,
                        tier = BlurSurfaceTier.BAR,
                        hazeStateOverride = hazeStateOverride,
                    ),
        )

        // Luminous frosted active pill inside the capsule rail
        if (animatedWidth > 1f) {
            val extraW = (dragLift * 6f).dp
            val extraWPx = with(density) { extraW.toPx() }
            val visualX = animatedOffset - scrollState.value + padPx - extraWPx * 0.5f
            val pillH = (40f + dragLift * 8f).dp
            val pillFill = lerp(Color(0xEBFFFFFF), Color(0x36FFFFFF), d)
            val pillEdge = lerp(Color(0x220F172A), Color(0x5CEBF3FF), d)
            Box(
                modifier =
                    Modifier
                        .offset { IntOffset(visualX.roundToInt(), 0) }
                        .width(with(density) { animatedWidth.toDp() } + extraW)
                        .height(pillH)
                        .clip(pillShape)
                        .background(pillFill)
                        .border(0.85.dp, pillEdge, pillShape),
            )
        }

        // Interactive scrollable labels
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.Center)
                    .clip(trackShape)
                    .pointerInput(items.size) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                dragCenterX = offset.x + scrollState.value - padPx
                                BlurHaptics.tap(view)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragCenterX = change.position.x + scrollState.value - padPx
                                var closestIdx = lastHoveredIdx
                                var minDist = Float.MAX_VALUE
                                items.indices.forEach { idx ->
                                    val x = itemOffsets[idx] ?: return@forEach
                                    val w = itemWidths[idx] ?: return@forEach
                                    val dist = kotlin.math.abs(dragCenterX - (x + w * 0.5f))
                                    if (dist < minDist) {
                                        minDist = dist
                                        closestIdx = idx
                                    }
                                }
                                if (closestIdx != lastHoveredIdx && closestIdx in items.indices) {
                                    lastHoveredIdx = closestIdx
                                    BlurHaptics.tick(view)
                                    currentOnSelect(closestIdx)
                                }
                            },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false },
                        )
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
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = BlurMotion.colorSpec(240),
                        label = "blur_tab_fg_$index",
                    )
                    Box(
                        modifier =
                            Modifier
                                .then(if (scrollable) Modifier else Modifier.weight(1f))
                                .height(48.dp)
                                .onGloballyPositioned { coords ->
                                    itemOffsets[index] = coords.positionInParent().x
                                    itemWidths[index] = coords.size.width.toFloat()
                                }
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        lastHoveredIdx = index
                                        BlurHaptics.tap(view)
                                        onSelect(index)
                                    },
                                )
                                .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style =
                                MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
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
fun BlurSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val primaryCol = MaterialTheme.colorScheme.primary
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "blur_switch_thumb",
    )
    val trackTint by animateColorAsState(
        targetValue =
            if (checked) primaryCol
            else lerp(Color(0x240F172A), Color(0x29FFFFFF), d),
        animationSpec = BlurMotion.colorSpec(240),
        label = "blur_switch_track",
    )
    val trackBorder by animateColorAsState(
        targetValue =
            if (checked) primaryCol.copy(alpha = 0.85f)
            else lerp(Color(0x260F172A), Color(0x36FFFFFF), d),
        animationSpec = BlurMotion.colorSpec(240),
        label = "blur_switch_border",
    )
    val thumbColor = if (checked && d >= 0.5f) Color(0xFFF6FAFF) else Color.White

    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onValueChange = { next ->
                        BlurHaptics.toggle(view, next)
                        onCheckedChange(next)
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .width(52.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(trackTint)
                    .border(0.75.dp, trackBorder, RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .offset(x = thumbOffset)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(thumbColor)
                        .border(0.6.dp, lerp(Color(0x1F0F172A), Color(0x4DFFFFFF), d), CircleShape),
            )
        }
    }
}

@Composable
fun BlurCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val fillTint by animateColorAsState(
        targetValue =
            if (checked) MaterialTheme.colorScheme.primary
            else Color.Transparent,
        animationSpec = BlurMotion.colorSpec(200),
        label = "blur_checkbox_bg",
    )
    Box(
        modifier =
            modifier
                .size(48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onValueChange = { next ->
                        BlurHaptics.toggle(view, next)
                        onCheckedChange(next)
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(22.dp)
                    .blurGlassSurface(
                        shape = RoundedCornerShape(7.dp),
                        tier = if (checked) BlurSurfaceTier.PILL else BlurSurfaceTier.INPUT,
                        tintOverride = fillTint,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                AuxioThemedIcon(
                    icon = AuxioIcon.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
fun BlurRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = BlurMotion.gentleSpring(),
        label = "blur_radio_dot",
    )
    Box(
        modifier =
            modifier
                .size(48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .clickable(
                    enabled = enabled,
                    role = Role.RadioButton,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        BlurHaptics.tap(view)
                        onClick()
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(22.dp)
                    .blurGlassSurface(
                        shape = CircleShape,
                        tier = if (selected) BlurSurfaceTier.PILL else BlurSurfaceTier.INPUT,
                        tintOverride = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else null,
                    ),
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
                        .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
fun BlurSlider(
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
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val primary = MaterialTheme.colorScheme.primary
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val trackBg = lerp(Color(0x21000000), Color(0x2EFFFFFF), d)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        dragFraction = next
                        latestOnChange(valueRange.start + next * span)
                        latestOnFinish?.invoke()
                        BlurHaptics.tick(view)
                    }
                }
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val next = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            dragFraction = next
                            latestOnChange(valueRange.start + next * span)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            dragFraction = next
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
            val trackH = 5.dp.toPx()
            val y = (size.height - trackH) / 2f
            val thumbR = 8.5.dp.toPx()
            val activeW = (size.width * fraction).coerceIn(0f, size.width)
            drawRoundRect(
                color = trackBg,
                topLeft = Offset(0f, y),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawRoundRect(
                color = primary,
                topLeft = Offset(0f, y),
                size = Size(activeW, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawCircle(
                color = primary.copy(alpha = 0.22f),
                radius = thumbR + 3.dp.toPx(),
                center = Offset(activeW.coerceIn(thumbR, size.width - thumbR), size.height / 2f),
            )
            drawCircle(
                color = Color.White,
                radius = thumbR,
                center = Offset(activeW.coerceIn(thumbR, size.width - thumbR), size.height / 2f),
            )
        }
    }
}

@Composable
fun BlurLinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Canvas(modifier = modifier.height(4.dp)) {
        val p = progress().coerceIn(0f, 1f)
        val r = CornerRadius(size.height / 2f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = r)
        if (p > 0.001f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.75f))),
                size = Size(size.width * p, size.height),
                cornerRadius = r,
            )
        }
    }
}

@Composable
fun BlurTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalContentColor.current.let { MaterialTheme.typography.bodyLarge },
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
    cornerRadius: Dp = 18.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val tintOverride =
        if (focused) {
            lerp(Color(0xD9FFFFFF), Color(0xBD1A1A1A), d)
        } else {
            null
        }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.blurGlassSurface(shape = shape, tier = BlurSurfaceTier.INPUT, tintOverride = tintOverride),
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
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
    )
}

@Composable
fun BlurDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            color.copy(alpha = 0.7f),
                            color.copy(alpha = 0.7f),
                            Color.Transparent,
                        ),
                    ),
                ),
    )
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * Floats [topBar] above scrollable [content] in [AppVisualStyle.BLUR_THEME] so items scroll directly
 * behind the frosted header and are Gaussian-blurred via Haze; preserves standard Column flow for all other styles.
 */
@Composable
fun BlurFloatingTopBarScaffold(
    topBar: @Composable (HazeState?) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (topContentPadding: Dp) -> Unit,
) {
    val style = LocalAppVisualStyle.current
    if (style == AppVisualStyle.LIQUID_GLASS) {
        LiquidFloatingTopBarScaffold(
            topBar = { topBar(null) },
            modifier = modifier,
            content = content,
        )
        return
    }
    if (style != AppVisualStyle.BLUR_THEME) {
        Column(modifier = modifier.fillMaxSize()) {
            topBar(null)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                content(0.dp)
            }
        }
        return
    }
    val contentHazeState = rememberHazeState()
    val blurAmbientState = LocalBlurAmbientState.current
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(contentHazeState),
        ) {
            BlurAmbientBackdrop(
                ambientState = blurAmbientState,
                modifier = Modifier.fillMaxSize(),
            )
            content(headerHeightDp)
        }
        CompositionLocalProvider(LocalBlurHazeState provides contentHazeState) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onGloballyPositioned { headerHeightPx = it.size.height },
            ) {
                topBar(contentHazeState)
            }
        }
    }
}
