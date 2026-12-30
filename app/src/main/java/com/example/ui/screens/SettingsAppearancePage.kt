package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AuxioSettings
import com.example.data.CustomWallpaperStore
import com.example.ui.AuxioViewModel
import com.example.ui.components.AuxioTopBar
import com.example.ui.components.creativeItemEntrance
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AdaptiveSlider
import com.example.ui.theme.AdaptiveToggle
import com.example.ui.theme.AppBackground
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurFloatingTopBarScaffold
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress
import dev.ggoggam.inklet.material3.InkletVariant

@Composable
internal fun UiSettingsPage(
    settings: AuxioSettings,
    viewModel: AuxioViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.set_ui), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val visualStyle = LocalAppVisualStyle.current
        val blurBottomPad =
            if (visualStyle == AppVisualStyle.BLUR_THEME || visualStyle == AppVisualStyle.LIQUID_GLASS) 128.dp
            else AuxioSpace.lg
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "sec_mode") {
                SettingSectionHeader(
                    title = stringResource(R.string.set_theme),
                    modifier = Modifier.creativeItemEntrance(0),
                )
            }
            item(key = "theme_selector") {
                Box(modifier = Modifier.creativeItemEntrance(1)) {
                    AppearanceModeSelector(
                        selectedMode = settings.themeMode,
                        onSelect = { chosen ->
                            viewModel.updateSettings { it.copy(themeMode = chosen) }
                        },
                    )
                }
            }
            item(key = "sec_visual_style") {
                Spacer(modifier = Modifier.height(4.dp))
                SettingSectionHeader(
                    title = stringResource(R.string.set_visual_style),
                    modifier = Modifier.creativeItemEntrance(2),
                )
            }
            item(key = "visual_style_grid") {
                Box(modifier = Modifier.creativeItemEntrance(3)) {
                    VisualStylePreviewGrid(
                        selectedStyle = settings.visualStyle,
                        onSelect = { chosen ->
                            viewModel.updateSettings { it.copy(visualStyle = chosen) }
                        },
                    )
                }
            }
            item(key = "sec_wallpaper") {
                Spacer(modifier = Modifier.height(4.dp))
                SettingSectionHeader(
                    title = stringResource(R.string.set_wallpaper_title),
                    modifier = Modifier.creativeItemEntrance(4),
                )
            }
            item(key = "custom_wallpaper_card") {
                WallpaperSettingsCard(
                    wallpaperPath = settings.customWallpaperPath,
                    wallpaperDim = settings.customWallpaperDim,
                    wallpaperEnabled = settings.customWallpaperEnabled,
                    onToggleEnabled = { enabled ->
                        viewModel.updateSettings { it.copy(customWallpaperEnabled = enabled) }
                    },
                    onPickWallpaper = { uri ->
                        val errMsg = context.getString(R.string.set_wallpaper_error)
                        AppBackground.remove(context)
                        viewModel.setCustomWallpaper(uri) { ok ->
                            if (!ok) {
                                Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onRemoveWallpaper = {
                        AppBackground.remove(context)
                        viewModel.clearCustomWallpaper()
                    },
                    onDimChange = { dim -> viewModel.setCustomWallpaperDim(dim) },
                    modifier = Modifier.creativeItemEntrance(5),
                )
            }
            item(key = "custom_wallpaper_all_themes") {
                SettingToggleRow(
                    title = stringResource(R.string.set_wallpaper_all_themes_title),
                    subtitle =
                        stringResource(
                            if (settings.customWallpaperAllThemes) R.string.set_wallpaper_all_themes_on
                            else R.string.set_wallpaper_all_themes_off,
                        ),
                    checked = settings.customWallpaperAllThemes,
                    onCheckedChange = { allThemes ->
                        viewModel.updateSettings { it.copy(customWallpaperAllThemes = allThemes) }
                    },
                    testTag = "setting_wallpaper_all_themes",
                    seed = 2051,
                    modifier = Modifier.creativeItemEntrance(6),
                )
            }
            item(key = "sec_display") {
                Spacer(modifier = Modifier.height(4.dp))
                SettingSectionHeader(
                    title = stringResource(R.string.set_sec_display),
                    modifier = Modifier.creativeItemEntrance(7),
                )
            }
            item(key = "round_covers") {
                SettingToggleRow(
                    title = stringResource(R.string.set_round_mode),
                    subtitle = stringResource(R.string.set_round_mode_desc),
                    checked = settings.roundCovers,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(roundCovers = checked) }
                    },
                    testTag = "setting_round_covers",
                    seed = 2002,
                    modifier = Modifier.creativeItemEntrance(7),
                )
            }
            item(key = "reduce_motion") {
                SettingToggleRow(
                    title = stringResource(R.string.set_reduce_motion),
                    subtitle = stringResource(R.string.set_reduce_motion_desc),
                    checked = settings.reduceMotion,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(reduceMotion = checked) }
                    },
                    testTag = "setting_reduce_motion",
                    seed = 2003,
                    modifier = Modifier.creativeItemEntrance(8),
                )
            }
        }
    }
}

@Composable
private fun WallpaperSettingsCard(
    wallpaperPath: String,
    wallpaperDim: Float,
    wallpaperEnabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onPickWallpaper: (Uri) -> Unit,
    onRemoveWallpaper: () -> Unit,
    onDimChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val photoPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                onPickWallpaper(uri)
            }
        }
    val wallpaperModel =
        remember(wallpaperPath) {
            CustomWallpaperStore.resolveModel(wallpaperPath)
        }
    var localDim by remember(wallpaperDim) { mutableFloatStateOf(wallpaperDim.coerceIn(0f, 0.78f)) }
    val thumbShape = remember { RoundedCornerShape(14.dp) }
    val pickPhoto = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    AdaptiveCard(
        modifier = modifier.fillMaxWidth().testTag("settings_wallpaper_card"),
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = 20.dp,
        seed = 2048,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(thumbShape)
                            .background(primary.copy(alpha = if (isDark) 0.16f else 0.10f))
                            .border(
                                0.75.dp,
                                if (wallpaperModel != null) primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant,
                                thumbShape,
                            )
                            .clickable(onClick = pickPhoto),
                    contentAlignment = Alignment.Center,
                ) {
                    if (wallpaperModel != null) {
                        AsyncImage(
                            model =
                                remember(wallpaperModel, context) {
                                    ImageRequest.Builder(context)
                                        .data(wallpaperModel)
                                        .crossfade(true)
                                        .build()
                                },
                            contentDescription = stringResource(R.string.cd_wallpaper_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().alpha(if (wallpaperEnabled) 1f else 0.45f),
                        )
                    } else {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Palette,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.set_wallpaper_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            stringResource(
                                when {
                                    !wallpaperEnabled -> R.string.set_wallpaper_disabled_all
                                    wallpaperModel != null -> R.string.set_wallpaper_custom_active
                                    else -> R.string.set_wallpaper_default
                                },
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                AdaptiveToggle(
                    checked = wallpaperEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("wallpaper_enabled_toggle"),
                    seed = 2047,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdaptiveButton(
                    onClick = pickPhoto,
                    variant = InkletVariant.Outline,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wallpaper_pick_button"),
                    seed = 2049,
                ) {
                    Text(
                        text =
                            stringResource(
                                if (wallpaperModel != null) R.string.set_wallpaper_change
                                else R.string.set_wallpaper_pick,
                            ),
                        maxLines = 1,
                    )
                }
                if (wallpaperModel != null) {
                    AdaptiveButton(
                        onClick = onRemoveWallpaper,
                        variant = InkletVariant.Outline,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wallpaper_remove_button"),
                        seed = 2050,
                    ) {
                        Text(stringResource(R.string.set_wallpaper_remove), maxLines = 1)
                    }
                }
            }

            AnimatedVisibility(
                visible = wallpaperEnabled && wallpaperModel != null,
                enter = expandVertically() + fadeIn(tween(200)),
                exit = shrinkVertically() + fadeOut(tween(140)),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.05f)
                                else Color.Black.copy(alpha = 0.035f),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.set_wallpaper_dim),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${(localDim * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = primary,
                        )
                    }
                    AdaptiveSlider(
                        value = localDim,
                        onValueChange = { localDim = it.coerceIn(0f, 0.78f) },
                        onValueChangeFinished = { onDimChange(localDim) },
                        valueRange = 0f..0.78f,
                        modifier = Modifier.fillMaxWidth().testTag("wallpaper_dim_slider"),
                    )
                }
            }
        }
    }
}
