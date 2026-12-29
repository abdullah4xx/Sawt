package com.example.ui.screens

import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.ui.theme.LiquidGlassMotion
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AuxioSettings
import com.example.data.formatDuration
import com.example.update.Updater
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.SettingsCategory
import com.example.ui.components.AuxioTopBar
import com.example.ui.theme.AdaptiveBadge as InkletBadge
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AdaptiveCard as InkletCard
import com.example.ui.theme.AdaptiveDivider as InkletDivider
import com.example.ui.theme.AdaptiveToggle as InkletToggle
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguageManager
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioMotion
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurFloatingTopBarScaffold
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.adaptiveSurface as inkletSurface
import dev.ggoggam.inklet.material3.InkletVariant

@Composable
fun SettingsScreen(
    settings: AuxioSettings,
    category: SettingsCategory,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = category != SettingsCategory.HUB) {
        viewModel.openSettingsCategory(SettingsCategory.HUB)
    }

    val visualStyle = LocalAppVisualStyle.current
    val reduceMotion = settings.reduceMotion
    AnimatedContent(
        targetState = category,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
            } else {
                val enteringSub = targetState != SettingsCategory.HUB && initialState == SettingsCategory.HUB
                val dir = if (enteringSub) 1 else -1
                val slideSpec = AuxioMotion.screenSlideSpring(visualStyle)
                (fadeIn(AuxioMotion.enterTween(300)) +
                    slideInHorizontally(slideSpec) { (it * 0.34f).toInt() * dir } +
                    scaleIn(AuxioMotion.enterTween(300), initialScale = 0.95f)) togetherWith
                    (fadeOut(AuxioMotion.exitTween(190)) +
                        slideOutHorizontally(AuxioMotion.exitTween(210)) { -(it * 0.16f).toInt() * dir } +
                        scaleOut(AuxioMotion.exitTween(190), targetScale = 0.96f))
            }
        },
        label = "settings_category",
        modifier = modifier.fillMaxSize(),
    ) { active ->
        when (active) {
            SettingsCategory.HUB ->
                SettingsHub(
                    settings = settings,
                    playbackSpeed = playbackSpeed,
                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                    onSelectCategory = { viewModel.openSettingsCategory(it) },
                    onOpenLanguage = { viewModel.openSheet(ActiveSheet.LanguagePicker) },
                )

            SettingsCategory.UI ->
                UiSettingsPage(
                    settings = settings,
                    viewModel = viewModel,
                    onBack = { viewModel.openSettingsCategory(SettingsCategory.HUB) },
                )

            SettingsCategory.PERSONALIZE,
            SettingsCategory.MUSIC ->
                MusicSettingsPage(
                    settings = settings,
                    viewModel = viewModel,
                    onBack = { viewModel.openSettingsCategory(SettingsCategory.HUB) },
                )

            SettingsCategory.AUDIO ->
                AudioSettingsPage(
                    settings = settings,
                    playbackSpeed = playbackSpeed,
                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                    viewModel = viewModel,
                    onBack = { viewModel.openSettingsCategory(SettingsCategory.HUB) },
                )

            SettingsCategory.ABOUT ->
                AboutSettingsPage(
                    onReplayTour = { viewModel.openOnboardingTour() },
                    onBack = { viewModel.openSettingsCategory(SettingsCategory.HUB) },
                )
        }
    }
}

@Composable
private fun SettingsHub(
    settings: AuxioSettings,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Long,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenLanguage: () -> Unit,
) {
    val context = LocalContext.current
    val activeLanguage = remember(settings.appLanguage) { AppLanguageManager.getSavedLanguage(context) }
    val languageBadge =
        when (activeLanguage) {
            AppLanguage.ARABIC -> stringResource(R.string.set_lang_ar)
            AppLanguage.ENGLISH -> stringResource(R.string.set_lang_en)
            AppLanguage.SYSTEM -> stringResource(R.string.set_lang_system)
        }
    val themeName =
        when (settings.themeMode) {
            ThemeMode.LIGHT -> stringResource(R.string.set_theme_light)
            ThemeMode.DARK -> stringResource(R.string.set_theme_dark)
            ThemeMode.SYSTEM -> stringResource(R.string.set_theme_auto)
        }
    val audioBadge =
        if (sleepTimerRemainingSec > 0L) {
            formatDuration(sleepTimerRemainingSec * 1000L)
        } else {
            String.format(java.util.Locale.getDefault(), "%.2gx", playbackSpeed)
        }

    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.lbl_settings), blurHazeStateOverride = haze)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_customize") {
                SettingSectionHeader(title = stringResource(R.string.set_sec_customize))
            }
            item(key = "cat_ui") {
                CategoryHubCard(
                    title = stringResource(R.string.set_ui),
                    subtitle = stringResource(R.string.set_ui_desc),
                    badge = themeName,
                    icon = AuxioIcon.Palette,
                    onClick = { onSelectCategory(SettingsCategory.UI) },
                    testTag = "settings_cat_ui",
                    seed = 2101,
                )
            }
            item(key = "cat_audio") {
                CategoryHubCard(
                    title = stringResource(R.string.set_audio),
                    subtitle = stringResource(R.string.set_audio_desc),
                    badge = audioBadge,
                    icon = AuxioIcon.Equalizer,
                    onClick = { onSelectCategory(SettingsCategory.AUDIO) },
                    testTag = "settings_cat_audio",
                    seed = 2103,
                )
            }
            item(key = "cat_music") {
                CategoryHubCard(
                    title = stringResource(R.string.set_music),
                    subtitle = stringResource(R.string.set_content_desc),
                    badge = stringResource(R.string.fmt_tabs_count, settings.visibleTabs.size),
                    icon = AuxioIcon.LibraryMusic,
                    onClick = { onSelectCategory(SettingsCategory.MUSIC) },
                    testTag = "settings_cat_music",
                    seed = 2104,
                )
            }
            item(key = "sec_app") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_app))
            }
            item(key = "cat_language") {
                LanguageHubCard(
                    title = stringResource(R.string.set_language),
                    subtitle = stringResource(R.string.set_language_desc),
                    badge = languageBadge,
                    onClick = onOpenLanguage,
                    testTag = "settings_language_button",
                    seed = 2106,
                )
            }
            item(key = "cat_about") {
                CategoryHubCard(
                    title = stringResource(R.string.lbl_about),
                    subtitle = stringResource(R.string.info_app_desc),
                    badge = null,
                    icon = AuxioIcon.Info,
                    onClick = { onSelectCategory(SettingsCategory.ABOUT) },
                    testTag = "settings_cat_about",
                    seed = 2105,
                )
            }
        }
    }
}

@Composable
private fun SettingSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = AuxioSpace.xs, end = AuxioSpace.xs, top = AuxioSpace.sm, bottom = AuxioSpace.xs),
    )
}

@Composable
private fun CategoryHubCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: AuxioIcon,
    onClick: () -> Unit,
    testTag: String,
    seed: Int,
) {
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outline,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .inkletSurface(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ink = MaterialTheme.colorScheme.outline,
                            cornerRadius = AuxioRadius.lg,
                            seed = seed + 50,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                AuxioThemedIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!badge.isNullOrBlank()) {
                InkletBadge(
                    text = badge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    seed = seed + 80,
                )
            }
            AuxioThemedIcon(
                icon = AuxioIcon.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LanguageHubCard(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String,
    seed: Int,
) {
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outline,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .inkletSurface(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ink = MaterialTheme.colorScheme.outline,
                            cornerRadius = AuxioRadius.lg,
                            seed = seed + 50,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                LanguageGlobeIcon(
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            InkletBadge(
                text = badge,
                color = MaterialTheme.colorScheme.primary,
                seed = seed + 80,
            )
            AuxioThemedIcon(
                icon = AuxioIcon.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LanguageGlobeIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx())
        val r = minOf(w, h) * 0.44f
        val cx = w / 2f
        val cy = h / 2f
        drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = stroke)
        drawOval(
            color = tint,
            topLeft = Offset(cx - r * 0.48f, cy - r),
            size = Size(r * 0.96f, r * 2f),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(cx - r, cy),
            end = Offset(cx + r, cy),
            strokeWidth = 1.5.dp.toPx(),
        )
    }
}

@Composable
private fun LanguageSelectorCard(
    selectedLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
) {
    val options =
        listOf(
            AppLanguage.SYSTEM to stringResource(R.string.set_lang_system),
            AppLanguage.ARABIC to stringResource(R.string.set_lang_ar),
            AppLanguage.ENGLISH to stringResource(R.string.set_lang_en),
        )
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag("ui_language_selector"),
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = 2499,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            options.forEach { (language, label) ->
                val isSelected = selectedLanguage == language
                val bgColor =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                val fgColor =
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                val borderColor =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                val shape = RoundedCornerShape(AuxioRadius.md)
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(shape)
                            .background(bgColor)
                            .border(1.dp, borderColor, shape)
                            .clickable { onSelect(language) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .testTag("ui_lang_chip_${language.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun UiSettingsPage(
    settings: AuxioSettings,
    viewModel: AuxioViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activeLanguage = remember(settings.appLanguage) { AppLanguageManager.getSavedLanguage(context) }
    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.set_ui), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.lg
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_mode") {
                SettingSectionHeader(title = stringResource(R.string.set_theme))
            }
            item(key = "theme_selector") {
                AppearanceModeSelector(
                    selectedMode = settings.themeMode,
                    onSelect = { chosen ->
                        viewModel.updateSettings { it.copy(themeMode = chosen) }
                    },
                )
            }
            item(key = "sec_language") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_language))
            }
            item(key = "language_selector") {
                LanguageSelectorCard(
                    selectedLanguage = activeLanguage,
                    onSelect = { chosen ->
                        viewModel.updateSettings { it.copy(appLanguage = chosen) }
                        AppLanguageManager.applyLanguage(context, chosen)
                    },
                )
            }
            item(key = "sec_visual_style") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_visual_style))
            }
            item(key = "visual_style_grid") {
                VisualStylePreviewGrid(
                    selectedStyle = settings.visualStyle,
                    onSelect = { chosen ->
                        viewModel.updateSettings { it.copy(visualStyle = chosen) }
                    },
                )
            }
            item(key = "sec_display") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_display))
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
                )
            }
        }
    }
}

@Composable
private fun AudioSettingsPage(
    settings: AuxioSettings,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val eqUnavailableMsg = stringResource(R.string.msg_equalizer_unavailable)
    val volumeState by viewModel.volumeState.collectAsStateWithLifecycle()
    val timerText =
        if (sleepTimerRemainingSec > 0L) {
            formatDuration(sleepTimerRemainingSec * 1000L)
        } else {
            stringResource(R.string.lbl_timer_off)
        }

    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.set_audio), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_volume_eq") {
                SettingSectionHeader(title = stringResource(R.string.set_sec_volume_eq))
            }
            item(key = "audio_devices_entry") {
                SettingActionRow(
                    title = stringResource(R.string.audio_dev_settings_entry),
                    subtitle = stringResource(R.string.audio_dev_settings_entry_desc),
                    onClick = { viewModel.openSheet(ActiveSheet.AudioDevices) },
                    testTag = "setting_audio_devices",
                    seed = 2014,
                )
            }
            item(key = "open_volume_bar") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_open_volume_bar),
                    subtitle = stringResource(R.string.fmt_volume_bar_desc, volumeState.effectivePercent),
                    onClick = { viewModel.showVolumeHud() },
                    testTag = "setting_open_volume_bar",
                    seed = 2015,
                )
            }
            item(key = "volume_boost_toggle") {
                SettingToggleRow(
                    title = stringResource(R.string.lbl_volume_boost),
                    subtitle = stringResource(R.string.set_volume_boost_desc),
                    checked = settings.volumeBoostEnabled,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(volumeBoostEnabled = checked) }
                    },
                    testTag = "setting_volume_boost",
                    seed = 2016,
                )
            }
            item(key = "equalizer") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_equalizer),
                    subtitle = stringResource(R.string.set_equalizer_desc),
                    onClick = {
                        val intent =
                            Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                            }
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, eqUnavailableMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    testTag = "setting_equalizer",
                    seed = 2017,
                )
            }
            item(key = "pre_amp") {
                SettingActionRow(
                    title = stringResource(R.string.set_replay_gain),
                    subtitle = stringResource(R.string.fmt_pre_amp_db, settings.preAmpDb),
                    onClick = { viewModel.openSheet(ActiveSheet.PreAmp) },
                    testTag = "setting_pre_amp",
                    seed = 2020,
                )
            }
            item(key = "sec_playback_tools") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_playback_tools))
            }
            item(key = "playback_speed") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_playback_speed),
                    subtitle = String.format(java.util.Locale.getDefault(), "%.2gx", playbackSpeed),
                    onClick = { viewModel.openSheet(ActiveSheet.PlaybackSpeed) },
                    testTag = "setting_playback_speed",
                    seed = 2019,
                )
            }
            item(key = "crossfade") {
                val crossfadeSubtitle =
                    if (settings.crossfadeSec <= 0) {
                        stringResource(R.string.lbl_crossfade_desc_off)
                    } else {
                        stringResource(R.string.fmt_crossfade_desc_on, settings.crossfadeSec)
                    }
                SettingActionRow(
                    title = stringResource(R.string.lbl_crossfade),
                    subtitle = crossfadeSubtitle,
                    onClick = { viewModel.openSheet(ActiveSheet.Crossfade) },
                    testTag = "setting_crossfade",
                    seed = 2025,
                )
            }
            item(key = "sleep_timer") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_sleep_timer),
                    subtitle = timerText,
                    onClick = { viewModel.openSheet(ActiveSheet.SleepTimer) },
                    testTag = "setting_sleep_timer",
                    seed = 2018,
                )
            }
            item(key = "sec_playback_behavior") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_playback_behavior))
            }
            item(key = "keep_shuffle") {
                SettingToggleRow(
                    title = stringResource(R.string.set_keep_shuffle),
                    subtitle = stringResource(R.string.set_keep_shuffle_desc),
                    checked = settings.keepShuffle,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(keepShuffle = checked) }
                    },
                    testTag = "setting_keep_shuffle",
                    seed = 2021,
                )
            }
            item(key = "remember_pause") {
                SettingToggleRow(
                    title = stringResource(R.string.set_remember_pause),
                    subtitle = stringResource(R.string.set_remember_pause_desc),
                    checked = settings.rememberPause,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(rememberPause = checked) }
                    },
                    testTag = "setting_remember_pause",
                    seed = 2022,
                )
            }
            item(key = "rewind_prev") {
                SettingToggleRow(
                    title = stringResource(R.string.set_rewind_prev),
                    subtitle = stringResource(R.string.set_rewind_prev_desc),
                    checked = settings.rewindBeforePrev,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(rewindBeforePrev = checked) }
                    },
                    testTag = "setting_rewind_prev",
                    seed = 2023,
                )
            }
            item(key = "repeat_pause") {
                SettingToggleRow(
                    title = stringResource(R.string.set_repeat_pause),
                    subtitle = stringResource(R.string.set_repeat_pause_desc),
                    checked = settings.repeatPause,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(repeatPause = checked) }
                    },
                    testTag = "setting_repeat_pause",
                    seed = 2024,
                )
            }
        }
    }
}

@Composable
private fun MusicSettingsPage(
    settings: AuxioSettings,
    viewModel: AuxioViewModel,
    onBack: () -> Unit,
) {
    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.set_music), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_layout_sorting") {
                SettingSectionHeader(title = stringResource(R.string.set_sec_layout_sorting))
            }
            item(key = "lib_tabs") {
                SettingActionRow(
                    title = stringResource(R.string.set_lib_tabs),
                    subtitle = stringResource(R.string.set_lib_tabs_desc),
                    onClick = { viewModel.openSheet(ActiveSheet.CustomizeTabs) },
                    testTag = "setting_lib_tabs",
                    seed = 2010,
                )
            }
            item(key = "intelligent_sorting") {
                SettingToggleRow(
                    title = stringResource(R.string.set_intelligent_sorting),
                    subtitle = stringResource(R.string.set_intelligent_sorting_desc),
                    checked = settings.intelligentSorting,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(intelligentSorting = checked) }
                    },
                    testTag = "setting_intelligent_sorting",
                    seed = 2011,
                )
            }
            item(key = "sec_files_artists") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_files_artists))
            }
            item(key = "exclude_non_music") {
                SettingToggleRow(
                    title = stringResource(R.string.set_exclude_non_music),
                    subtitle = stringResource(R.string.set_exclude_non_music_desc),
                    checked = settings.excludeNonMusic,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(excludeNonMusic = checked) }
                    },
                    testTag = "setting_exclude_non_music",
                    seed = 2030,
                )
            }
            item(key = "hide_collaborators") {
                SettingToggleRow(
                    title = stringResource(R.string.set_hide_collaborators),
                    subtitle = stringResource(R.string.set_hide_collaborators_desc),
                    checked = settings.hideCollaborators,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(hideCollaborators = checked) }
                    },
                    testTag = "setting_hide_collaborators",
                    seed = 2031,
                )
            }
            item(key = "separators") {
                SettingActionRow(
                    title = stringResource(R.string.set_separators),
                    subtitle = stringResource(R.string.set_separators_desc),
                    onClick = { viewModel.openSheet(ActiveSheet.Separators) },
                    testTag = "setting_separators",
                    seed = 2032,
                )
            }
            item(key = "sec_refresh") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_refresh))
            }
            item(key = "rescan") {
                SettingActionRow(
                    title = stringResource(R.string.set_rescan),
                    subtitle = stringResource(R.string.set_rescan_desc),
                    onClick = { viewModel.scanLibrary() },
                    testTag = "setting_rescan",
                    seed = 2033,
                )
            }
        }
    }
}

@Composable
private fun AboutSettingsPage(
    onReplayTour: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val currentVersion =
        remember(context) {
            runCatching {
                val info = context.packageManager.getPackageInfo(context.packageName, 0)
                val code =
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        info.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        info.versionCode.toLong()
                    }
                "v${info.versionName ?: "1.0"} ($code)"
            }.getOrDefault("v1.0")
        }
    val updateState = Updater.state
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    val busy = updateState is Updater.State.Checking || updateState is Updater.State.Downloading
    val latestLabel =
        when (val current = updateState) {
            is Updater.State.Downloading -> "v${current.version}"
            is Updater.State.Ready -> "v${current.version}"
            else -> stringResource(R.string.lbl_version_unknown)
        }
    val checkLabel =
        if (busy) stringResource(R.string.updater_checking_short) else stringResource(R.string.updater_check_now)
    val statusText =
        when (val current = updateState) {
            is Updater.State.UpToDate -> stringResource(R.string.updater_uptodate)
            is Updater.State.Downloading -> {
                val pct = current.percent
                if (pct != null) {
                    stringResource(R.string.updater_downloading_pct, current.version, pct)
                } else {
                    stringResource(R.string.updater_downloading, current.version)
                }
            }
            is Updater.State.Ready -> stringResource(R.string.updater_ready, current.version)
            is Updater.State.Failed ->
                when (current.kind) {
                    Updater.State.Failed.Kind.NO_NETWORK -> stringResource(R.string.updater_fail_no_network)
                    Updater.State.Failed.Kind.UNREACHABLE -> stringResource(R.string.updater_fail_unreachable)
                    Updater.State.Failed.Kind.DOWNLOAD -> stringResource(R.string.updater_fail_download)
                    Updater.State.Failed.Kind.SIGNATURE -> stringResource(R.string.updater_fail_signature)
                    Updater.State.Failed.Kind.OTHER -> stringResource(R.string.updater_fail_other)
                }
            is Updater.State.Checking -> stringResource(R.string.updater_checking)
            Updater.State.Idle -> stringResource(R.string.updater_idle)
        }
    LaunchedEffect(Unit) { Updater.adoptDownloaded(context.applicationContext) }

    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.lbl_settings), blurHazeStateOverride = haze)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_customize") {
                SettingSectionHeader(title = stringResource(R.string.set_sec_customize))
            }
            item(key = "cat_ui") {
                CategoryHubCard(
                    title = stringResource(R.string.set_ui),
                    subtitle = stringResource(R.string.set_ui_desc),
                    badge = themeName,
                    icon = AuxioIcon.Palette,
                    onClick = { onSelectCategory(SettingsCategory.UI) },
                    testTag = "settings_cat_ui",
                    seed = 2101,
                )
            }
            item(key = "cat_audio") {
                CategoryHubCard(
                    title = stringResource(R.string.set_audio),
                    subtitle = stringResource(R.string.set_audio_desc),
                    badge = audioBadge,
                    icon = AuxioIcon.Equalizer,
                    onClick = { onSelectCategory(SettingsCategory.AUDIO) },
                    testTag = "settings_cat_audio",
                    seed = 2103,
                )
            }
            item(key = "cat_music") {
                CategoryHubCard(
                    title = stringResource(R.string.set_music),
                    subtitle = stringResource(R.string.set_content_desc),
                    badge = stringResource(R.string.fmt_tabs_count, settings.visibleTabs.size),
                    icon = AuxioIcon.LibraryMusic,
                    onClick = { onSelectCategory(SettingsCategory.MUSIC) },
                    testTag = "settings_cat_music",
                    seed = 2104,
                )
            }
            item(key = "sec_app") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_app))
            }
            item(key = "cat_language") {
                LanguageHubCard(
                    title = stringResource(R.string.set_language),
                    subtitle = stringResource(R.string.set_language_desc),
                    badge = languageBadge,
                    onClick = onOpenLanguage,
                    testTag = "settings_language_button",
                    seed = 2106,
                )
            }
            item(key = "cat_about") {
                CategoryHubCard(
                    title = stringResource(R.string.lbl_about),
                    subtitle = stringResource(R.string.info_app_desc),
                    badge = null,
                    icon = AuxioIcon.Info,
                    onClick = { onSelectCategory(SettingsCategory.ABOUT) },
                    testTag = "settings_cat_about",
                    seed = 2105,
                )
            }
        }
    }
}

@Composable
private fun SettingSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = AuxioSpace.xs, end = AuxioSpace.xs, top = AuxioSpace.sm, bottom = AuxioSpace.xs),
    )
}

@Composable
private fun CategoryHubCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: AuxioIcon,
    onClick: () -> Unit,
    testTag: String,
    seed: Int,
) {
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outline,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .inkletSurface(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ink = MaterialTheme.colorScheme.outline,
                            cornerRadius = AuxioRadius.lg,
                            seed = seed + 50,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                AuxioThemedIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!badge.isNullOrBlank()) {
                InkletBadge(
                    text = badge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    seed = seed + 80,
                )
            }
            AuxioThemedIcon(
                icon = AuxioIcon.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LanguageHubCard(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String,
    seed: Int,
) {
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outline,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .inkletSurface(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ink = MaterialTheme.colorScheme.outline,
                            cornerRadius = AuxioRadius.lg,
                            seed = seed + 50,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                LanguageGlobeIcon(
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            InkletBadge(
                text = badge,
                color = MaterialTheme.colorScheme.primary,
                seed = seed + 80,
            )
            AuxioThemedIcon(
                icon = AuxioIcon.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LanguageGlobeIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx())
        val r = minOf(w, h) * 0.44f
        val cx = w / 2f
        val cy = h / 2f
        drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = stroke)
        drawOval(
            color = tint,
            topLeft = Offset(cx - r * 0.48f, cy - r),
            size = Size(r * 0.96f, r * 2f),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(cx - r, cy),
            end = Offset(cx + r, cy),
            strokeWidth = 1.5.dp.toPx(),
        )
    }
}

@Composable
private fun LanguageSelectorCard(
    selectedLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
) {
    val options =
        listOf(
            AppLanguage.SYSTEM to stringResource(R.string.set_lang_system),
            AppLanguage.ARABIC to stringResource(R.string.set_lang_ar),
            AppLanguage.ENGLISH to stringResource(R.string.set_lang_en),
        )
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag("ui_language_selector"),
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = 2499,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            options.forEach { (language, label) ->
                val isSelected = selectedLanguage == language
                val bgColor =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                val fgColor =
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                val borderColor =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                val shape = RoundedCornerShape(AuxioRadius.md)
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(shape)
                            .background(bgColor)
                            .border(1.dp, borderColor, shape)
                            .clickable { onSelect(language) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .testTag("ui_lang_chip_${language.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun UiSettingsPage(
    settings: AuxioSettings,
    viewModel: AuxioViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activeLanguage = remember(settings.appLanguage) { AppLanguageManager.getSavedLanguage(context) }
    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.set_ui), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.lg
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_mode") {
                SettingSectionHeader(title = stringResource(R.string.set_theme))
            }
            item(key = "theme_selector") {
                AppearanceModeSelector(
                    selectedMode = settings.themeMode,
                    onSelect = { chosen ->
                        viewModel.updateSettings { it.copy(themeMode = chosen) }
                    },
                )
            }
            item(key = "sec_language") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_language))
            }
            item(key = "language_selector") {
                LanguageSelectorCard(
                    selectedLanguage = activeLanguage,
                    onSelect = { chosen ->
                        viewModel.updateSettings { it.copy(appLanguage = chosen) }
                        AppLanguageManager.applyLanguage(context, chosen)
                    },
                )
            }
            item(key = "sec_visual_style") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_visual_style))
            }
            item(key = "visual_style_grid") {
                VisualStylePreviewGrid(
                    selectedStyle = settings.visualStyle,
                    onSelect = { chosen ->
                        viewModel.updateSettings { it.copy(visualStyle = chosen) }
                    },
                )
            }
            item(key = "sec_display") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_display))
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
                )
            }
        }
    }
}

@Composable
private fun AudioSettingsPage(
    settings: AuxioSettings,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val eqUnavailableMsg = stringResource(R.string.msg_equalizer_unavailable)
    val volumeState by viewModel.volumeState.collectAsStateWithLifecycle()
    val timerText =
        if (sleepTimerRemainingSec > 0L) {
            formatDuration(sleepTimerRemainingSec * 1000L)
        } else {
            stringResource(R.string.lbl_timer_off)
        }

    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.set_audio), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_volume_eq") {
                SettingSectionHeader(title = stringResource(R.string.set_sec_volume_eq))
            }
            item(key = "audio_devices_entry") {
                SettingActionRow(
                    title = stringResource(R.string.audio_dev_settings_entry),
                    subtitle = stringResource(R.string.audio_dev_settings_entry_desc),
                    onClick = { viewModel.openSheet(ActiveSheet.AudioDevices) },
                    testTag = "setting_audio_devices",
                    seed = 2014,
                )
            }
            item(key = "open_volume_bar") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_open_volume_bar),
                    subtitle = stringResource(R.string.fmt_volume_bar_desc, volumeState.effectivePercent),
                    onClick = { viewModel.showVolumeHud() },
                    testTag = "setting_open_volume_bar",
                    seed = 2015,
                )
            }
            item(key = "volume_boost_toggle") {
                SettingToggleRow(
                    title = stringResource(R.string.lbl_volume_boost),
                    subtitle = stringResource(R.string.set_volume_boost_desc),
                    checked = settings.volumeBoostEnabled,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(volumeBoostEnabled = checked) }
                    },
                    testTag = "setting_volume_boost",
                    seed = 2016,
                )
            }
            item(key = "equalizer") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_equalizer),
                    subtitle = stringResource(R.string.set_equalizer_desc),
                    onClick = {
                        val intent =
                            Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                            }
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, eqUnavailableMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    testTag = "setting_equalizer",
                    seed = 2017,
                )
            }
            item(key = "pre_amp") {
                SettingActionRow(
                    title = stringResource(R.string.set_replay_gain),
                    subtitle = stringResource(R.string.fmt_pre_amp_db, settings.preAmpDb),
                    onClick = { viewModel.openSheet(ActiveSheet.PreAmp) },
                    testTag = "setting_pre_amp",
                    seed = 2020,
                )
            }
            item(key = "sec_playback_tools") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_playback_tools))
            }
            item(key = "playback_speed") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_playback_speed),
                    subtitle = String.format(java.util.Locale.getDefault(), "%.2gx", playbackSpeed),
                    onClick = { viewModel.openSheet(ActiveSheet.PlaybackSpeed) },
                    testTag = "setting_playback_speed",
                    seed = 2019,
                )
            }
            item(key = "crossfade") {
                val crossfadeSubtitle =
                    if (settings.crossfadeSec <= 0) {
                        stringResource(R.string.lbl_crossfade_desc_off)
                    } else {
                        stringResource(R.string.fmt_crossfade_desc_on, settings.crossfadeSec)
                    }
                SettingActionRow(
                    title = stringResource(R.string.lbl_crossfade),
                    subtitle = crossfadeSubtitle,
                    onClick = { viewModel.openSheet(ActiveSheet.Crossfade) },
                    testTag = "setting_crossfade",
                    seed = 2025,
                )
            }
            item(key = "sleep_timer") {
                SettingActionRow(
                    title = stringResource(R.string.lbl_sleep_timer),
                    subtitle = timerText,
                    onClick = { viewModel.openSheet(ActiveSheet.SleepTimer) },
                    testTag = "setting_sleep_timer",
                    seed = 2018,
                )
            }
            item(key = "sec_playback_behavior") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_playback_behavior))
            }
            item(key = "keep_shuffle") {
                SettingToggleRow(
                    title = stringResource(R.string.set_keep_shuffle),
                    subtitle = stringResource(R.string.set_keep_shuffle_desc),
                    checked = settings.keepShuffle,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(keepShuffle = checked) }
                    },
                    testTag = "setting_keep_shuffle",
                    seed = 2021,
                )
            }
            item(key = "remember_pause") {
                SettingToggleRow(
                    title = stringResource(R.string.set_remember_pause),
                    subtitle = stringResource(R.string.set_remember_pause_desc),
                    checked = settings.rememberPause,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(rememberPause = checked) }
                    },
                    testTag = "setting_remember_pause",
                    seed = 2022,
                )
            }
            item(key = "rewind_prev") {
                SettingToggleRow(
                    title = stringResource(R.string.set_rewind_prev),
                    subtitle = stringResource(R.string.set_rewind_prev_desc),
                    checked = settings.rewindBeforePrev,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(rewindBeforePrev = checked) }
                    },
                    testTag = "setting_rewind_prev",
                    seed = 2023,
                )
            }
            item(key = "repeat_pause") {
                SettingToggleRow(
                    title = stringResource(R.string.set_repeat_pause),
                    subtitle = stringResource(R.string.set_repeat_pause_desc),
                    checked = settings.repeatPause,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(repeatPause = checked) }
                    },
                    testTag = "setting_repeat_pause",
                    seed = 2024,
                )
            }
        }
    }
}

@Composable
private fun MusicSettingsPage(
    settings: AuxioSettings,
    viewModel: AuxioViewModel,
    onBack: () -> Unit,
) {
    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.set_music), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.md
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.md + topPad, bottom = blurBottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sec_layout_sorting") {
                SettingSectionHeader(title = stringResource(R.string.set_sec_layout_sorting))
            }
            item(key = "lib_tabs") {
                SettingActionRow(
                    title = stringResource(R.string.set_lib_tabs),
                    subtitle = stringResource(R.string.set_lib_tabs_desc),
                    onClick = { viewModel.openSheet(ActiveSheet.CustomizeTabs) },
                    testTag = "setting_lib_tabs",
                    seed = 2010,
                )
            }
            item(key = "intelligent_sorting") {
                SettingToggleRow(
                    title = stringResource(R.string.set_intelligent_sorting),
                    subtitle = stringResource(R.string.set_intelligent_sorting_desc),
                    checked = settings.intelligentSorting,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(intelligentSorting = checked) }
                    },
                    testTag = "setting_intelligent_sorting",
                    seed = 2011,
                )
            }
            item(key = "sec_files_artists") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_files_artists))
            }
            item(key = "exclude_non_music") {
                SettingToggleRow(
                    title = stringResource(R.string.set_exclude_non_music),
                    subtitle = stringResource(R.string.set_exclude_non_music_desc),
                    checked = settings.excludeNonMusic,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(excludeNonMusic = checked) }
                    },
                    testTag = "setting_exclude_non_music",
                    seed = 2030,
                )
            }
            item(key = "hide_collaborators") {
                SettingToggleRow(
                    title = stringResource(R.string.set_hide_collaborators),
                    subtitle = stringResource(R.string.set_hide_collaborators_desc),
                    checked = settings.hideCollaborators,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(hideCollaborators = checked) }
                    },
                    testTag = "setting_hide_collaborators",
                    seed = 2031,
                )
            }
            item(key = "separators") {
                SettingActionRow(
                    title = stringResource(R.string.set_separators),
                    subtitle = stringResource(R.string.set_separators_desc),
                    onClick = { viewModel.openSheet(ActiveSheet.Separators) },
                    testTag = "setting_separators",
                    seed = 2032,
                )
            }
            item(key = "sec_refresh") {
                Spacer(modifier = Modifier.height(AuxioSpace.xs))
                SettingSectionHeader(title = stringResource(R.string.set_sec_refresh))
            }
            item(key = "rescan") {
                SettingActionRow(
                    title = stringResource(R.string.set_rescan),
                    subtitle = stringResource(R.string.set_rescan_desc),
                    onClick = { viewModel.scanLibrary() },
                    testTag = "setting_rescan",
                    seed = 2033,
                )
            }
        }
    }
}

@Composable
private fun AboutSettingsPage(
    onReplayTour: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val currentVersion =
        remember(context) {
            runCatching {
                val info = context.packageManager.getPackageInfo(context.packageName, 0)
                val code =
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        info.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        info.versionCode.toLong()
                    }
                "v${info.versionName ?: "1.0"} ($code)"
            }.getOrDefault("v1.0")
        }
    val updateState by UpdateCenter.state.collectAsStateWithLifecycle()
    var autoCheckEnabled by remember { mutableStateOf(UpdateCenter.autoCheckEnabled(context)) }
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    val busy = updateState is UpdateState.Checking || updateState is UpdateState.Downloading
    val canInstall = updateState is UpdateState.Available || updateState is UpdateState.Ready
    val latestLabel =
        when (val current = updateState) {
            is UpdateState.Available -> "v${current.release.versionName}"
            is UpdateState.Downloading -> "v${current.release.versionName}"
            is UpdateState.Ready -> "v${current.release.versionName}"
            is UpdateState.UpToDate -> "v${current.installedVersionName}"
            else -> stringResource(R.string.lbl_version_unknown)
        }
    val checkLabel =
        if (busy) stringResource(R.string.msg_update_checking) else stringResource(R.string.lbl_check_for_updates)
    val installLabel =
        when (val current = updateState) {
            is UpdateState.Downloading -> stringResource(R.string.msg_update_downloading, current.progress)
            else -> stringResource(R.string.lbl_install_update)
        }
    val statusText =
        when (val current = updateState) {
            is UpdateState.UpToDate -> stringResource(R.string.msg_update_uptodate)
            is UpdateState.Available -> stringResource(R.string.msg_update_available, current.release.versionName)
            is UpdateState.Downloading -> stringResource(R.string.msg_update_downloading, current.progress)
            is UpdateState.Ready -> stringResource(R.string.msg_update_ready)
            is UpdateState.Failed -> current.message
            is UpdateState.Checking -> stringResource(R.string.msg_update_checking)
            UpdateState.Idle -> null
        }
    val notesText =
        (
            when (val current = updateState) {
                is UpdateState.Available -> current.release.notes
                is UpdateState.Downloading -> current.release.notes
                is UpdateState.Ready -> current.release.notes
                else -> ""
            }
        ).ifBlank { stringResource(R.string.msg_release_notes_placeholder) }

    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.lbl_about), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val blurBottomPad = if (LocalAppVisualStyle.current == AppVisualStyle.BLUR_THEME || LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) 128.dp else AuxioSpace.lg
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.lg + topPad, bottom = blurBottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            item(key = "about_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                ) {
                    Spacer(modifier = Modifier.height(AuxioSpace.xs))
                    Image(
                        painter =
                            painterResource(
                                if (isDark) R.drawable.auxio_ink_icon_dark
                                else R.drawable.auxio_ink_icon_art_1798451257212,
                            ),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(112.dp).clip(CircleShape),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = stringResource(R.string.info_app_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            item(key = "about_divider") {
                InkletDivider(seed = 2201)
            }

            item(key = "about_updates") {
                InkletCard(
                    modifier = Modifier.fillMaxWidth().testTag("about_updates_card"),
                    containerColor = MaterialTheme.colorScheme.surface,
                    ink = MaterialTheme.colorScheme.outlineVariant,
                    cornerRadius = AuxioRadius.md,
                    seed = 2203,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
                        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.lbl_updates),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            InkletBadge(
                                text = currentVersion,
                                color = MaterialTheme.colorScheme.primary,
                                seed = 2204,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.lbl_current_version),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = currentVersion,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("about_current_version"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.lbl_latest_version),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = latestLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("about_latest_version"),
                            )
                        }

                        InkletDivider(seed = 2205)

                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("about_update_status"),
                        )

                        if (updateState is Updater.State.Failed && updateState.detail.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.updater_fail_details, updateState.detail),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }

                        // The download is what this card is about, so the bar shows real bytes
                        if (updateState is Updater.State.Downloading) {
                            val download = updateState as Updater.State.Downloading
                            val fraction = download.percent
                            if (fraction != null) {
                                LinearProgressIndicator(
                                    progress = { fraction / 100f },
                                    modifier = Modifier.fillMaxWidth().testTag("about_update_progress"),
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Text(
                                text =
                                    if (download.totalBytes > 0L) {
                                        stringResource(R.string.updater_bytes, mb(download.doneBytes), mb(download.totalBytes))
                                    } else {
                                        stringResource(R.string.updater_size_unknown)
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Notifications off means no update notice will ever arrive: say it here
                        if (Updater.notificationsBlocked(context.applicationContext)) {
                            Text(
                                text = stringResource(R.string.updater_notif_blocked),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = stringResource(R.string.updater_notif_fix),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier =
                                    Modifier.clickable {
                                        Updater.openNotificationSettings(context.applicationContext)
                                    },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            AdaptiveButton(
                                onClick = { Updater.checkNow(context.applicationContext) },
                                enabled = !busy,
                                variant = InkletVariant.Outline,
                                modifier = Modifier.weight(1f).testTag("about_check_update_button"),
                                seed = 2207,
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(AuxioSpace.xs))
                                Text(text = checkLabel, maxLines = 1)
                            }
                            AdaptiveButton(
                                onClick = {
                                    val ready = updateState
                                    if (ready is Updater.State.Ready) {
                                        Updater.install(context.applicationContext, ready.version)
                                    }
                                },
                                enabled = updateState is Updater.State.Ready,
                                variant = InkletVariant.Solid,
                                modifier = Modifier.weight(1f).testTag("about_install_update_button"),
                                seed = 2208,
                            ) {
                                val ready = updateState
                                Text(
                                    text =
                                        if (ready is Updater.State.Ready) {
                                            stringResource(R.string.updater_install, ready.version)
                                        } else {
                                            stringResource(R.string.lbl_install_update)
                                        },
                                    maxLines = 1,
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.updater_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }

            item(key = "about_highlights") {
                InkletCard(
                    modifier = Modifier.fillMaxWidth().testTag("about_highlights_card"),
                    containerColor = MaterialTheme.colorScheme.surface,
                    ink = MaterialTheme.colorScheme.outlineVariant,
                    cornerRadius = AuxioRadius.md,
                    seed = 2210,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
                        verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                    ) {
                        Text(
                            text = stringResource(R.string.about_highlights_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        listOf(
                            R.string.about_highlight_bt,
                            R.string.about_highlight_quran,
                            R.string.about_highlight_themes,
                            R.string.about_highlight_privacy,
                        ).forEach { resId ->
                            Text(
                                text = "• ${stringResource(resId)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "about_links") {
                val openUrl: (String) -> Unit = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
                InkletCard(
                    modifier = Modifier.fillMaxWidth().testTag("about_links_card"),
                    containerColor = MaterialTheme.colorScheme.surface,
                    ink = MaterialTheme.colorScheme.outlineVariant,
                    cornerRadius = AuxioRadius.md,
                    seed = 2211,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
                        verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.about_links_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            AdaptiveButton(
                                onClick = { openUrl("https://abdullah4xx.github.io/Sawt/") },
                                variant = InkletVariant.Solid,
                                modifier = Modifier.weight(1f).testTag("about_website_button"),
                                seed = 2212,
                            ) {
                                Text(stringResource(R.string.about_link_website), maxLines = 1)
                            }
                            AdaptiveButton(
                                onClick = { openUrl("https://github.com/abdullah4xx/Sawt") },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.weight(1f).testTag("about_github_button"),
                                seed = 2213,
                            ) {
                                Text(stringResource(R.string.about_link_github), maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            AdaptiveButton(
                                onClick = { openUrl("https://github.com/abdullah4xx/Sawt/releases/latest") },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.weight(1f).testTag("about_releases_button"),
                                seed = 2214,
                            ) {
                                Text(stringResource(R.string.about_link_releases), maxLines = 1)
                            }
                            AdaptiveButton(
                                onClick = { openUrl("https://github.com/abdullah4xx/Sawt/issues") },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.weight(1f).testTag("about_issues_button"),
                                seed = 2215,
                            ) {
                                Text(stringResource(R.string.about_link_issues), maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            AdaptiveButton(
                                onClick = { openUrl("https://github.com/abdullah4xx/Sawt/blob/main/LICENSE") },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.weight(1f).testTag("about_license_button"),
                                seed = 2216,
                            ) {
                                Text(stringResource(R.string.about_link_license), maxLines = 1)
                            }
                            AdaptiveButton(
                                onClick = { openUrl("https://github.com/OxygenCobalt/Auxio") },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.weight(1f).testTag("about_auxio_button"),
                                seed = 2217,
                            ) {
                                Text(stringResource(R.string.about_link_auxio), maxLines = 1)
                            }
                            AdaptiveButton(
                                onClick = { openUrl("https://github.com/ggoggam/inklet") },
                                variant = InkletVariant.Outline,
                                modifier = Modifier.weight(1f).testTag("about_inklet_button"),
                                seed = 2218,
                            ) {
                                Text(stringResource(R.string.about_link_inklet), maxLines = 1)
                            }
                        }
                        AdaptiveButton(
                            onClick = onReplayTour,
                            variant = InkletVariant.Outline,
                            modifier = Modifier.fillMaxWidth().testTag("about_replay_tour_button"),
                            seed = 2216,
                        ) {
                            Text(stringResource(R.string.tour_replay), maxLines = 1)
                        }
                    }
                }
            }

            item(key = "about_credits") {
                InkletCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    ink = MaterialTheme.colorScheme.outlineVariant,
                    cornerRadius = AuxioRadius.md,
                    seed = 2202,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
                        verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                    ) {
                        Text(
                            text = stringResource(R.string.info_version_line),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.info_credits_line),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.about_license_line),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    seed: Int,
) {
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        onClick = { onCheckedChange(!checked) },
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuxioSpace.lg, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            InkletToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                seed = seed + 100,
            )
        }
    }
}

@Composable
private fun SettingActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    seed: Int,
) {
    InkletCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AuxioThemedIcon(
                icon = AuxioIcon.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Readable size: 4.2 MB. */
private fun mb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val megabytes = bytes / (1024.0 * 1024.0)
    return if (megabytes >= 10) "%.0f MB".format(megabytes) else "%.1f MB".format(megabytes)
}
