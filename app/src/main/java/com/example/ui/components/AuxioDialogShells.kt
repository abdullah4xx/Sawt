package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.SortField
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AdaptiveCheckbox
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioButtonInkScope
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.BlurHaptics
import com.example.ui.theme.BlurMotion
import com.example.ui.theme.BlurSurfaceTier
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LiquidGlassMotion
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalBlurHazeState
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.LocalLiquidState
import com.example.ui.theme.LocalOverlayBlurHazeState
import com.example.ui.theme.LocalOverlayLiquidState
import com.example.ui.theme.adaptiveSurface
import com.example.ui.theme.blurGlassSurface
import com.example.ui.theme.liquidGlass
import dev.ggoggam.inklet.material3.InkletVariant

@Composable
internal fun InkDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val style = LocalAppVisualStyle.current
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isBlur = style == AppVisualStyle.BLUR_THEME

    if (isBlur) {
        BackHandler(onBack = onDismiss)
        val overlayBlur = LocalOverlayBlurHazeState.current
        val bloom = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            bloom.animateTo(1f, BlurMotion.gentleSpring())
        }
        val shellShape = remember { RoundedCornerShape(28.dp) }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = bloom.value.coerceIn(0f, 1f) }
                        .blurGlassSurface(
                            shape = RectangleShape,
                            tier = BlurSurfaceTier.BASE,
                            hazeStateOverride = overlayBlur,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
            CompositionLocalProvider(LocalBlurHazeState provides null) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = AuxioSpace.lg)
                            .widthIn(max = 520.dp)
                            .graphicsLayer {
                                val t = bloom.value
                                val s = 0.94f + 0.06f * t
                                scaleX = s
                                scaleY = s
                                alpha = t.coerceIn(0f, 1f)
                            }
                            .blurGlassSurface(
                                shape = shellShape,
                                tier = BlurSurfaceTier.SHEET,
                                hazeStateOverride = overlayBlur,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(AuxioSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    content()
                }
            }
        }
        return
    }

    if (isLiquid) {
        BackHandler(onBack = onDismiss)
        val overlayLiquid = LocalOverlayLiquidState.current
        val bloom = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            bloom.animateTo(1f, LiquidGlassMotion.sheetBloomSpring())
        }
        val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
        val shellShape = remember { RoundedCornerShape(30.dp) }
        val scrimColor = lerp(Color(0x380E1424), Color(0x66040508), d)
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = bloom.value.coerceIn(0f, 1f) }
                        .background(scrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
            CompositionLocalProvider(LocalLiquidState provides null) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = AuxioSpace.lg)
                            .widthIn(max = 520.dp)
                            .graphicsLayer {
                                val t = bloom.value
                                val s = 0.90f + 0.10f * t
                                scaleX = s
                                scaleY = s
                                alpha = t.coerceIn(0f, 1f)
                            }
                            .liquidGlass(
                                shape = shellShape,
                                preset = LiquidGlassPreset.SHEET,
                                stateOverride = overlayLiquid,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(AuxioSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    content()
                }
            }
        }
        return
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .adaptiveSurface(
                        containerColor = MaterialTheme.colorScheme.background,
                        ink = MaterialTheme.colorScheme.outline,
                        cornerRadius = AuxioRadius.lg,
                        seed = title.hashCode(),
                    )
                    .padding(AuxioSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            content()
        }
    }
}

@Composable
internal fun SheetActionItem(
    label: String,
    onClick: () -> Unit,
) {
    val style = LocalAppVisualStyle.current
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    if (style == AppVisualStyle.BLUR_THEME || style == AppVisualStyle.LIQUID_GLASS) {
        val view = LocalView.current
        val itemShape = remember { RoundedCornerShape(16.dp) }
        val hasOuterBackdrop =
            if (style == AppVisualStyle.BLUR_THEME) LocalBlurHazeState.current != null
            else LocalLiquidState.current != null
        val fillColor = lerp(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.09f), d)
        val borderColor = lerp(Color.White.copy(alpha = 0.68f), Color.White.copy(alpha = 0.14f), d)
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (!hasOuterBackdrop) {
                            Modifier
                                .clip(itemShape)
                                .background(fillColor)
                                .border(0.8.dp, borderColor, itemShape)
                        } else if (style == AppVisualStyle.BLUR_THEME) {
                            Modifier.blurGlassSurface(shape = itemShape, tier = BlurSurfaceTier.CARD)
                        } else {
                            Modifier.liquidGlass(shape = itemShape, preset = LiquidGlassPreset.CARD)
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (style == AppVisualStyle.BLUR_THEME) BlurHaptics.tap(view)
                            else LiquidGlassHaptics.tap(view)
                            onClick()
                        },
                    ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.md),
            )
        }
        return
    }
    AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.sm,
        seed = label.hashCode(),
        onClick = onClick,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.md),
        )
    }
}

@Composable
internal fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SeparatorCheckRow(
    label: String,
    checked: Boolean,
    seed: Int,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AuxioRadius.sm))
                .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AdaptiveCheckbox(checked = checked, onCheckedChange = onCheckedChange, seed = seed)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun DialogButtons(
    cancelLabel: String,
    onCancel: () -> Unit,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    onConfirm: (() -> Unit)? = null,
) {
    AuxioButtonInkScope {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AuxioSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm, Alignment.End),
        ) {
            AdaptiveButton(
                onClick = onCancel,
                variant = InkletVariant.Outline,
                cornerRadius = AuxioRadius.md,
                seed = 3901,
            ) {
                Text(cancelLabel)
            }
            if (confirmLabel != null && onConfirm != null) {
                AdaptiveButton(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    variant = InkletVariant.Solid,
                    cornerRadius = AuxioRadius.md,
                    seed = 3902,
                ) {
                    Text(confirmLabel)
                }
            }
        }
    }
}

internal fun sortFieldLabel(field: SortField): Int =
    when (field) {
        SortField.NAME -> R.string.lbl_name
        SortField.ARTIST -> R.string.lbl_artist
        SortField.ALBUM -> R.string.lbl_album
        SortField.DATE -> R.string.lbl_date
        SortField.DURATION -> R.string.lbl_duration
        SortField.TRACK -> R.string.lbl_track
        SortField.SONG_COUNT -> R.string.lbl_song_count
        SortField.DATE_ADDED -> R.string.lbl_date_added
    }
