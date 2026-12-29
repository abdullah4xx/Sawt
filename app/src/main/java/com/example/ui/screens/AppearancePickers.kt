package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.NothingRed
import com.example.ui.theme.ThemeMode

/**
 * Visual style preview grid for switching interface design systems.
 * Each card displays a miniature representation of the style adapting to the active light/dark mode.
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
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            StylePreviewTile(
                style = AppVisualStyle.LIQUID_GLASS,
                title = stringResource(R.string.set_style_liquid),
                selected = selectedStyle == AppVisualStyle.LIQUID_GLASS,
                isDark = isDark,
                onClick = { onSelect(AppVisualStyle.LIQUID_GLASS) },
                modifier = Modifier.weight(1f),
                seed = 2401,
            )
            StylePreviewTile(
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
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            StylePreviewTile(
                style = AppVisualStyle.MATERIAL3,
                title = stringResource(R.string.set_style_m3),
                selected = selectedStyle == AppVisualStyle.MATERIAL3,
                isDark = isDark,
                onClick = { onSelect(AppVisualStyle.MATERIAL3) },
                modifier = Modifier.weight(1f),
                seed = 2403,
            )
            StylePreviewTile(
                style = AppVisualStyle.INKLET,
                title = stringResource(R.string.set_style_inklet),
                selected = selectedStyle == AppVisualStyle.INKLET,
                isDark = isDark,
                onClick = { onSelect(AppVisualStyle.INKLET) },
                modifier = Modifier.weight(1f),
                seed = 2404,
            )
        }
        StylePreviewTile(
            style = AppVisualStyle.NOTHING_OS,
            title = stringResource(R.string.set_style_nothing),
            selected = selectedStyle == AppVisualStyle.NOTHING_OS,
            isDark = isDark,
            onClick = { onSelect(AppVisualStyle.NOTHING_OS) },
            modifier = Modifier.fillMaxWidth(),
            seed = 2405,
        )
    }
}

@Composable
private fun StylePreviewTile(
    style: AppVisualStyle,
    title: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seed: Int,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "style_tile_scale",
    )
    val ringWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 0.75.dp,
        animationSpec = tween(220),
        label = "style_tile_ring_w",
    )
    val ringColor by animateColorAsState(
        targetValue =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "style_tile_ring_c",
    )
    val previewShape = remember { RoundedCornerShape(14.dp) }

    AdaptiveCard(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .semantics { this.selected = selected }
                .testTag("style_option_${style.name.lowercase()}"),
        onClick = {
            LiquidGlassHaptics.tap(view)
            onClick()
        },
        containerColor = MaterialTheme.colorScheme.surface,
        ink = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.lg,
        seed = seed,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(previewShape)
                        .border(ringWidth, ringColor, previewShape),
            ) {
                StyleMiniPreviewCanvas(
                    style = style,
                    isDark = isDark,
                    modifier = Modifier.fillMaxSize(),
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = selected,
                    enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.65f, stiffness = 500f)),
                    exit = fadeOut(tween(140)) + scaleOut(tween(140)),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
            Text(
                text = title,
                style =
                    MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                color =
                    if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun StyleMiniPreviewCanvas(
    style: AppVisualStyle,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val m3Surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val m3Primary = MaterialTheme.colorScheme.primary
    val m3PrimaryCont = MaterialTheme.colorScheme.primaryContainer
    val m3Bg = MaterialTheme.colorScheme.background

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.10f
        when (style) {
            AppVisualStyle.LIQUID_GLASS -> {
                val bgTop = if (isDark) Color(0xFF0E292B) else Color(0xFF7BB3B0)
                val bgBot = if (isDark) Color(0xFF071316) else Color(0xFFCDE6E2)
                drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgBot)))
                // Subtle diagonal ambient glow
                drawCircle(
                    color = (if (isDark) Color(0xFF2EA39D) else Color(0xFFFFFFFF)).copy(alpha = if (isDark) 0.28f else 0.45f),
                    radius = w * 0.48f,
                    center = Offset(w * 0.80f, h * 0.25f),
                )
                // Miniature translucent glass card
                val cardTop = h * 0.16f
                val cardH = h * 0.30f
                val cardColor = if (isDark) Color(0x4D131824) else Color(0x5CF6FAFC)
                val rimColor = Color.White.copy(alpha = if (isDark) 0.36f else 0.72f)
                drawRoundRect(
                    color = cardColor,
                    topLeft = Offset(pad, cardTop),
                    size = Size(w - pad * 2f, cardH),
                    cornerRadius = CornerRadius(cardH * 0.48f),
                )
                drawRoundRect(
                    color = rimColor,
                    topLeft = Offset(pad, cardTop),
                    size = Size(w - pad * 2f, cardH),
                    cornerRadius = CornerRadius(cardH * 0.48f),
                    style = Stroke(width = 1.dp.toPx()),
                )
                // Floating crystal droplet bar
                val pillTop = h * 0.56f
                val pillH = h * 0.26f
                drawRoundRect(
                    color = if (isDark) Color(0x44141822) else Color(0x52FFFFFF),
                    topLeft = Offset(pad, pillTop),
                    size = Size(w - pad * 2f, pillH),
                    cornerRadius = CornerRadius(pillH * 0.5f),
                )
                drawRoundRect(
                    color = if (isDark) Color(0x4AFFFFFF) else Color(0x78FFFFFF),
                    topLeft = Offset(pad + 3.dp.toPx(), pillTop + 3.dp.toPx()),
                    size = Size((w - pad * 2f) * 0.44f, pillH - 6.dp.toPx()),
                    cornerRadius = CornerRadius(pillH * 0.46f),
                )
                drawRoundRect(
                    color = rimColor,
                    topLeft = Offset(pad + 3.dp.toPx(), pillTop + 3.dp.toPx()),
                    size = Size((w - pad * 2f) * 0.44f, pillH - 6.dp.toPx()),
                    cornerRadius = CornerRadius(pillH * 0.46f),
                    style = Stroke(width = 0.8.dp.toPx()),
                )
            }
            AppVisualStyle.BLUR_THEME -> {
                val bgTop = if (isDark) Color(0xFF0E131D) else Color(0xFFE6ECF5)
                val bgBot = if (isDark) Color(0xFF080A0F) else Color(0xFFF6F8FC)
                drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgBot)))
                drawCircle(
                    color = (if (isDark) Color(0xFF28559A) else Color(0xFF93B8F5)).copy(alpha = 0.42f),
                    radius = w * 0.52f,
                    center = Offset(w * 0.24f, h * 0.30f),
                )
                drawCircle(
                    color = (if (isDark) Color(0xFF1D3557) else Color(0xFFBED3F8)).copy(alpha = 0.40f),
                    radius = w * 0.44f,
                    center = Offset(w * 0.82f, h * 0.78f),
                )
                val cardH = h * 0.44f
                val cardTop = h * 0.16f
                drawRoundRect(
                    color = if (isDark) Color(0x88141822) else Color(0xBDFFFFFF),
                    topLeft = Offset(pad, cardTop),
                    size = Size(w - pad * 2f, cardH),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = if (isDark) Color(0x47FFFFFF) else Color(0x2B0F172A),
                    topLeft = Offset(pad, cardTop),
                    size = Size(w - pad * 2f, cardH),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 0.75.dp.toPx()),
                )
                val accentColor = if (isDark) Color(0xFF7BB3FF) else Color(0xFF1D64D8)
                val lineColor = (if (isDark) Color.White else Color(0xFF0E131D)).copy(alpha = 0.58f)
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(pad + 8.dp.toPx(), cardTop + cardH * 0.28f),
                    size = Size((w - pad * 2f) * 0.46f, 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                drawRoundRect(
                    color = lineColor.copy(alpha = 0.30f),
                    topLeft = Offset(pad + 8.dp.toPx(), cardTop + cardH * 0.58f),
                    size = Size((w - pad * 2f) * 0.34f, 3.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                // Soft bottom frosted bar
                drawRoundRect(
                    color = if (isDark) Color(0x9C121620) else Color(0xD8FFFFFF),
                    topLeft = Offset(pad, h * 0.69f),
                    size = Size(w - pad * 2f, h * 0.16f),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )
            }
            AppVisualStyle.MATERIAL3 -> {
                drawRect(color = m3Bg)
                drawRoundRect(
                    color = m3Surface,
                    topLeft = Offset(pad, h * 0.15f),
                    size = Size(w - pad * 2f, h * 0.34f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = m3PrimaryCont,
                    topLeft = Offset(pad + 7.dp.toPx(), h * 0.23f),
                    size = Size(w * 0.24f, h * 0.18f),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                drawRoundRect(
                    color = m3Primary.copy(alpha = 0.7f),
                    topLeft = Offset(pad + w * 0.34f, h * 0.27f),
                    size = Size(w * 0.34f, 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                // Classic M3 tonal pill bar at bottom
                drawRoundRect(
                    color = m3Surface,
                    topLeft = Offset(pad, h * 0.60f),
                    size = Size(w - pad * 2f, h * 0.24f),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                )
                drawRoundRect(
                    color = m3Primary,
                    topLeft = Offset(pad + 6.dp.toPx(), h * 0.66f),
                    size = Size(w * 0.26f, h * 0.12f),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )
            }
            AppVisualStyle.INKLET -> {
                val paper = if (isDark) Color(0xFF181715) else Color(0xFFF6F1E6)
                val ink = if (isDark) Color(0xFFE9E2D4) else Color(0xFF1F1D19)
                drawRect(color = paper)
                // Hand-inked card frame
                val strokeW = 1.4.dp.toPx()
                val rectPath =
                    Path().apply {
                        moveTo(pad, h * 0.20f)
                        lineTo(w - pad, h * 0.17f)
                        lineTo(w - pad * 0.94f, h * 0.56f)
                        lineTo(pad * 1.05f, h * 0.58f)
                        close()
                    }
                drawPath(path = rectPath, color = ink, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                drawLine(
                    color = ink.copy(alpha = 0.75f),
                    start = Offset(pad + 9.dp.toPx(), h * 0.33f),
                    end = Offset(w * 0.66f, h * 0.31f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = ink.copy(alpha = 0.40f),
                    start = Offset(pad + 9.dp.toPx(), h * 0.45f),
                    end = Offset(w * 0.52f, h * 0.44f),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Scribbled underline pill
                drawLine(
                    color = ink.copy(alpha = 0.85f),
                    start = Offset(pad, h * 0.74f),
                    end = Offset(w - pad, h * 0.72f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = ink,
                    radius = 4.dp.toPx(),
                    center = Offset(w * 0.26f, h * 0.735f),
                )
            }
            AppVisualStyle.NOTHING_OS -> {
                val bg = if (isDark) Color(0xFF000000) else Color(0xFFF3F3F3)
                val surface = if (isDark) Color(0xFF101010) else Color(0xFFFFFFFF)
                val border = if (isDark) Color(0xFF3B3B3B) else Color(0xFFC4C4C4)
                val monoPrimary = if (isDark) Color(0xFFFFFFFF) else Color(0xFF0A0A0A)
                val dotGrid = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f)

                drawRect(color = bg)
                // Signature dot-matrix field
                val step = 7.dp.toPx()
                val gridDotR = 0.75.dp.toPx()
                var gy = step * 0.5f
                while (gy < h) {
                    var gx = step * 0.5f
                    while (gx < w) {
                        drawCircle(color = dotGrid, radius = gridDotR, center = Offset(gx, gy))
                        gx += step
                    }
                    gy += step
                }

                // Hairline bordered hardware card
                val cardTop = h * 0.14f
                val cardH = h * 0.42f
                drawRoundRect(
                    color = surface,
                    topLeft = Offset(pad, cardTop),
                    size = Size(w - pad * 2f, cardH),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = border,
                    topLeft = Offset(pad, cardTop),
                    size = Size(w - pad * 2f, cardH),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
                // Nothing Red live signal indicator dot
                drawCircle(
                    color = NothingRed,
                    radius = 2.6.dp.toPx(),
                    center = Offset(pad + 9.dp.toPx(), cardTop + cardH * 0.36f),
                )
                // Doto-like segmented headline dots
                for (i in 0 until 6) {
                    drawCircle(
                        color = monoPrimary,
                        radius = 1.6.dp.toPx(),
                        center = Offset(pad + 19.dp.toPx() + i * 5.2.dp.toPx(), cardTop + cardH * 0.36f),
                    )
                }
                // Dotted progress line inside card
                for (i in 0 until 8) {
                    val lit = i < 5
                    drawCircle(
                        color = if (lit) monoPrimary else border,
                        radius = 1.4.dp.toPx(),
                        center = Offset(pad + 9.dp.toPx() + i * 5.5.dp.toPx(), cardTop + cardH * 0.70f),
                    )
                }

                // Inverted monochrome bottom control pill
                val pillTop = h * 0.66f
                val pillH = h * 0.21f
                drawRoundRect(
                    color = monoPrimary,
                    topLeft = Offset(pad, pillTop),
                    size = Size((w - pad * 2f) * 0.54f, pillH),
                    cornerRadius = CornerRadius(pillH * 0.5f),
                )
                drawCircle(
                    color = NothingRed,
                    radius = 2.4.dp.toPx(),
                    center = Offset(w - pad - 10.dp.toPx(), pillTop + pillH * 0.5f),
                )
            }
        }
    }
}

/**
 * Apple iOS Display & Brightness inspired 3-column selector for Light, Dark, and System modes.
 * Eliminates redundant subtitle + chevron chrome in favor of unmistakable visual thumbnails.
 */
@Composable
fun AppearanceModeSelector(
    selectedMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    AdaptiveCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.lg,
        seed = 2420,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.lg),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
            verticalAlignment = Alignment.Top,
        ) {
            ThemeModeTile(
                mode = ThemeMode.LIGHT,
                label = stringResource(R.string.set_theme_light),
                selected = selectedMode == ThemeMode.LIGHT,
                onClick = { onSelect(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            )
            ThemeModeTile(
                mode = ThemeMode.DARK,
                label = stringResource(R.string.set_theme_dark),
                selected = selectedMode == ThemeMode.DARK,
                onClick = { onSelect(ThemeMode.DARK) },
                modifier = Modifier.weight(1f),
            )
            ThemeModeTile(
                mode = ThemeMode.SYSTEM,
                label = stringResource(R.string.set_theme_auto),
                selected = selectedMode == ThemeMode.SYSTEM,
                onClick = { onSelect(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemeModeTile(
    mode: ThemeMode,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "mode_tile_scale",
    )
    val ringWidth by animateDpAsState(
        targetValue = if (selected) 2.2.dp else 0.8.dp,
        animationSpec = tween(220),
        label = "mode_ring_w",
    )
    val ringColor by animateColorAsState(
        targetValue =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        animationSpec = tween(220),
        label = "mode_ring_c",
    )
    val labelColor by animateColorAsState(
        targetValue =
            if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "mode_label_c",
    )
    val shape = remember { RoundedCornerShape(14.dp) }

    Column(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = {
                        LiquidGlassHaptics.tap(view)
                        onClick()
                    },
                )
                .semantics { this.selected = selected }
                .padding(vertical = 2.dp)
                .testTag("theme_mode_${mode.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(shape)
                    .border(ringWidth, ringColor, shape),
        ) {
            ThemeModePreviewCanvas(mode = mode, modifier = Modifier.fillMaxSize())
        }
        Text(
            text = label,
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        // iOS-style circular selection indicator
        Box(
            modifier =
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .then(
                        if (selected) {
                            Modifier.background(MaterialTheme.colorScheme.primary)
                        } else {
                            Modifier.border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                            )
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = selected,
                enter = scaleIn(spring(dampingRatio = 0.6f, stiffness = 520f)) + fadeIn(tween(140)),
                exit = scaleOut(tween(120)) + fadeOut(tween(120)),
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeModePreviewCanvas(
    mode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        fun drawMiniPhone(isDarkHalf: Boolean) {
            val bg = if (isDarkHalf) Color(0xFF0E1219) else Color(0xFFF3F6F9)
            val card = if (isDarkHalf) Color(0xFF1D2330) else Color(0xFFFFFFFF)
            val accent = if (isDarkHalf) Color(0xFF64B5AC) else Color(0xFF2B6F6A)
            val muted = if (isDarkHalf) Color(0x47FFFFFF) else Color(0x2E0F172A)

            drawRect(color = bg)
            val pad = w * 0.14f
            // Top mini card
            drawRoundRect(
                color = card,
                topLeft = Offset(pad, h * 0.16f),
                size = Size(w - pad * 2f, h * 0.34f),
                cornerRadius = CornerRadius(7.dp.toPx()),
            )
            // Accent pill line
            drawRoundRect(
                color = accent,
                topLeft = Offset(pad + 6.dp.toPx(), h * 0.25f),
                size = Size((w - pad * 2f) * 0.42f, 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
            drawRoundRect(
                color = muted,
                topLeft = Offset(pad + 6.dp.toPx(), h * 0.37f),
                size = Size((w - pad * 2f) * 0.65f, 3.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
            // Bottom mini row
            drawRoundRect(
                color = card,
                topLeft = Offset(pad, h * 0.59f),
                size = Size(w - pad * 2f, h * 0.24f),
                cornerRadius = CornerRadius(6.dp.toPx()),
            )
            drawCircle(
                color = accent,
                radius = 4.dp.toPx(),
                center = Offset(pad + 10.dp.toPx(), h * 0.71f),
            )
            drawRoundRect(
                color = muted,
                topLeft = Offset(pad + 18.dp.toPx(), h * 0.685f),
                size = Size((w - pad * 2f) * 0.46f, 3.5.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }

        when (mode) {
            ThemeMode.LIGHT -> drawMiniPhone(isDarkHalf = false)
            ThemeMode.DARK -> drawMiniPhone(isDarkHalf = true)
            ThemeMode.SYSTEM -> {
                // Top-left Light, bottom-right Dark diagonal split
                drawMiniPhone(isDarkHalf = false)
                val darkTriangle =
                    Path().apply {
                        moveTo(w, 0f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                clipPath(darkTriangle) {
                    drawMiniPhone(isDarkHalf = true)
                }
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(w, 0f),
                    end = Offset(0f, h),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
    }
}
