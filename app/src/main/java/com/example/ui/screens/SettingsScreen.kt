package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AuxioSettings
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.SettingsCategory
import com.example.ui.components.AuxioTopBar
import com.example.ui.components.creativeItemEntrance
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AdaptiveToggle
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguageManager
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioMotion
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurFloatingTopBarScaffold
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress
import java.util.Locale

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
    val styleBadge =
        when (settings.visualStyle) {
            AppVisualStyle.LIQUID_GLASS -> stringResource(R.string.set_style_liquid)
            AppVisualStyle.BLUR_THEME -> stringResource(R.string.set_style_blur)
            AppVisualStyle.MATERIAL3 -> stringResource(R.string.set_style_m3)
            AppVisualStyle.INKLET -> stringResource(R.string.set_style_inklet)
        }
    val audioBadge =
        if (sleepTimerRemainingSec > 0L) {
            formatDuration(sleepTimerRemainingSec * 1000L)
        } else {
            String.format(Locale.getDefault(), "%.2gx", playbackSpeed)
        }

    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.lbl_settings), blurHazeStateOverride = haze)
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
            item(key = "sec_customize") {
                SettingSectionHeader(
                    title = stringResource(R.string.set_sec_customize),
                    modifier = Modifier.creativeItemEntrance(0),
                )
            }
            item(key = "cat_ui") {
                CategoryHubCard(
                    title = stringResource(R.string.set_ui),
                    subtitle = stringResource(R.string.set_ui_desc),
                    badge = styleBadge,
                    icon = AuxioIcon.Palette,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectCategory(SettingsCategory.UI) },
                    testTag = "settings_cat_ui",
                    seed = 2101,
                    modifier = Modifier.creativeItemEntrance(1),
                )
            }
            item(key = "cat_audio") {
                CategoryHubCard(
                    title = stringResource(R.string.set_audio),
                    subtitle = stringResource(R.string.set_audio_desc),
                    badge = audioBadge,
                    icon = AuxioIcon.Equalizer,
                    accent = MaterialTheme.colorScheme.tertiary,
                    onClick = { onSelectCategory(SettingsCategory.AUDIO) },
                    testTag = "settings_cat_audio",
                    seed = 2103,
                    modifier = Modifier.creativeItemEntrance(2),
                )
            }
            item(key = "cat_music") {
                CategoryHubCard(
                    title = stringResource(R.string.set_music),
                    subtitle = stringResource(R.string.set_content_desc),
                    badge = stringResource(R.string.fmt_tabs_count, settings.visibleTabs.size),
                    icon = AuxioIcon.LibraryMusic,
                    accent = MaterialTheme.colorScheme.secondary,
                    onClick = { onSelectCategory(SettingsCategory.MUSIC) },
                    testTag = "settings_cat_music",
                    seed = 2104,
                    modifier = Modifier.creativeItemEntrance(3),
                )
            }
            item(key = "sec_app") {
                Spacer(modifier = Modifier.height(4.dp))
                SettingSectionHeader(
                    title = stringResource(R.string.set_sec_app),
                    modifier = Modifier.creativeItemEntrance(4),
                )
            }
            item(key = "cat_language") {
                val primary = MaterialTheme.colorScheme.primary
                CategoryHubCard(
                    title = stringResource(R.string.set_language),
                    subtitle = stringResource(R.string.set_language_desc),
                    badge = languageBadge,
                    icon = AuxioIcon.Info,
                    accent = primary,
                    onClick = onOpenLanguage,
                    testTag = "settings_language_button",
                    seed = 2106,
                    modifier = Modifier.creativeItemEntrance(5),
                    customIcon = {
                        LanguageGlobeIcon(
                            tint = primary,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                )
            }
            item(key = "cat_about") {
                CategoryHubCard(
                    title = stringResource(R.string.lbl_about),
                    subtitle = stringResource(R.string.about_hub_subtitle),
                    badge = null,
                    icon = AuxioIcon.Info,
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { onSelectCategory(SettingsCategory.ABOUT) },
                    testTag = "settings_cat_about",
                    seed = 2105,
                    modifier = Modifier.creativeItemEntrance(6),
                )
            }
        }
    }
}

@Composable
internal fun SettingSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = AuxioSpace.xs, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryHubCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: AuxioIcon,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    seed: Int,
    modifier: Modifier = Modifier,
    customIcon: (@Composable () -> Unit)? = null,
) {
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    val iconWellShape = remember { RoundedCornerShape(16.dp) }
    AdaptiveCard(
        modifier = modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = 22.dp,
        seed = seed,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(46.dp)
                        .clip(iconWellShape)
                        .background(accent.copy(alpha = if (isDark) 0.20f else 0.12f))
                        .border(0.75.dp, accent.copy(alpha = if (isDark) 0.34f else 0.22f), iconWellShape),
                contentAlignment = Alignment.Center,
            ) {
                if (customIcon != null) {
                    customIcon()
                } else {
                    AuxioThemedIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!badge.isNullOrBlank()) {
                Box(
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f))
                            .border(0.75.dp, accent.copy(alpha = 0.26f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = accent,
                        maxLines = 1,
                    )
                }
            }
            AuxioThemedIcon(
                icon = AuxioIcon.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp),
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
internal fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    seed: Int,
    modifier: Modifier = Modifier,
) {
    AdaptiveCard(
        modifier = modifier.fillMaxWidth().testTag(testTag),
        onClick = { onCheckedChange(!checked) },
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = 20.dp,
        seed = seed,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AdaptiveToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                seed = seed + 100,
            )
        }
    }
}

@Composable
internal fun SettingActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    seed: Int,
    modifier: Modifier = Modifier,
) {
    AdaptiveCard(
        modifier = modifier.fillMaxWidth().testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = 20.dp,
        seed = seed,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
