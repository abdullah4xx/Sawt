package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.visual.AudioDeviceVisual
import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.audio.visual.DeviceVisualState
import com.example.data.AuxioSettings
import com.example.ui.theme.AdaptiveBadge
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.ThemeMode
import dev.ggoggam.inklet.material3.InkletVariant
import kotlinx.coroutines.launch

private const val TOUR_PAGE_COUNT = 5

/**
 * Interactive first-launch onboarding tour for Sawt.
 * Adapts smoothly to RTL/LTR, all five visual styles, light/dark modes, and tablet screen widths.
 */
@Composable
fun OnboardingTourOverlay(
    settings: AuxioSettings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectStyle: (AppVisualStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { TOUR_PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_tour_root"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = AuxioSpace.lg, vertical = AuxioSpace.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top step counter + Skip button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AdaptiveBadge(
                        text = stringResource(
                            R.string.tour_step_fmt,
                            pagerState.currentPage + 1,
                            TOUR_PAGE_COUNT,
                        ),
                    )
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tour_skip_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.tour_skip),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Swipeable tour slides
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (page) {
                            0 -> WelcomeLanguageSlide(
                                isDark = isDark,
                                reduceMotion = settings.reduceMotion,
                                selectedLanguage = settings.appLanguage,
                                onSelectLanguage = onSelectLanguage,
                            )
                            1 -> LibraryPlaybackSlide()
                            2 -> BluetoothIntelligenceSlide()
                            3 -> RecitationAndBoostSlide()
                            else -> StylePickerSlide(
                                selectedStyle = settings.visualStyle,
                                selectedThemeMode = settings.themeMode,
                                onSelectStyle = onSelectStyle,
                                onSelectThemeMode = onSelectThemeMode,
                            )
                        }
                    }
                }

                // Animated page indicators
                Row(
                    modifier = Modifier.padding(vertical = AuxioSpace.md),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(TOUR_PAGE_COUNT) { idx ->
                        val active = pagerState.currentPage == idx
                        val width by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "tour_dot_w",
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            animationSpec = tween(220),
                            label = "tour_dot_c",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }

                // Bottom navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (pagerState.currentPage > 0) {
                        AdaptiveButton(
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                            variant = InkletVariant.Outline,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tour_back_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.tour_back),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val isLast = pagerState.currentPage == TOUR_PAGE_COUNT - 1
                    AdaptiveButton(
                        onClick = {
                            if (isLast) {
                                onFinish()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        variant = InkletVariant.Solid,
                        modifier = Modifier
                            .weight(if (pagerState.currentPage > 0) 1.6f else 1f)
                            .testTag(if (isLast) "tour_start_button" else "tour_next_button"),
                    ) {
                        Text(
                            text = stringResource(if (isLast) R.string.tour_start else R.string.tour_next),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeLanguageSlide(
    isDark: Boolean,
    reduceMotion: Boolean,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val ringColor = MaterialTheme.colorScheme.primary
    val pulse by if (reduceMotion) {
        remember { mutableFloatStateOf(0.5f) }
    } else {
        rememberInfiniteTransition(label = "welcome_pulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "welcome_ring",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AuxioSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        Box(
            modifier = Modifier.size(184.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension * 0.49f
                val baseR = size.minDimension * 0.30f
                val r1 = baseR + (maxR - baseR) * pulse
                val r2 = baseR + (maxR - baseR) * ((pulse + 0.5f) % 1f)
                drawCircle(
                    color = ringColor.copy(alpha = (1f - pulse) * 0.32f),
                    radius = r1,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = ringColor.copy(alpha = (1f - ((pulse + 0.5f) % 1f)) * 0.25f),
                    radius = r2,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            Image(
                painter = painterResource(
                    if (isDark) R.drawable.auxio_ink_icon_dark
                    else R.drawable.auxio_ink_icon_art_1798451257212,
                ),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
        }

        Text(
            text = stringResource(R.string.tour_welcome_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.tour_welcome_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = AuxioSpace.sm),
        )

        Spacer(modifier = Modifier.height(AuxioSpace.xs))
        val options = listOf(
            AppLanguage.ARABIC to stringResource(R.string.set_lang_ar),
            AppLanguage.ENGLISH to stringResource(R.string.set_lang_en),
            AppLanguage.SYSTEM to stringResource(R.string.set_lang_system),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            options.forEach { (lang, label) ->
                TourSelectablePill(
                    label = label,
                    selected = selectedLanguage == lang,
                    onClick = { onSelectLanguage(lang) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tour_lang_${lang.name.lowercase()}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryPlaybackSlide() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AuxioSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AuxioSpace.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TourIconBubble(AuxioIcon.LibraryMusic)
                    TourIconBubble(AuxioIcon.Search)
                    TourIconBubble(AuxioIcon.QueueMusic)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdaptiveBadge(stringResource(R.string.lbl_songs))
                    AdaptiveBadge(stringResource(R.string.lbl_albums))
                    AdaptiveBadge(stringResource(R.string.lbl_artists))
                    AdaptiveBadge(stringResource(R.string.lbl_playlists))
                }
            }
        }

        Text(
            text = stringResource(R.string.tour_library_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.tour_library_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdaptiveBadge(stringResource(R.string.tour_chip_offline))
            AdaptiveBadge(stringResource(R.string.tour_chip_media3))
            AdaptiveBadge(stringResource(R.string.tour_chip_widget))
        }
    }
}

@Composable
private fun BluetoothIntelligenceSlide() {
    val demoCategories = remember {
        listOf(
            AudioDeviceVisualCategory.TWS_IN_EAR,
            AudioDeviceVisualCategory.OVER_EAR,
            AudioDeviceVisualCategory.SMART_DISPLAY_CASE,
            AudioDeviceVisualCategory.SPEAKER,
        )
    }
    var categoryIdx by remember { mutableStateOf(0) }
    var caseOpen by remember { mutableStateOf(true) }
    val currentCategory = demoCategories[categoryIdx % demoCategories.size]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AuxioSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        Box(
            modifier = Modifier
                .size(196.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
                .clickable {
                    caseOpen = !caseOpen
                    categoryIdx = (categoryIdx + 1) % demoCategories.size
                }
                .testTag("tour_bt_visual_preview"),
            contentAlignment = Alignment.Center,
        ) {
            AudioDeviceVisual(
                category = currentCategory,
                state = DeviceVisualState(
                    connected = true,
                    isCaseOpen = caseOpen,
                    earbudsOut = true,
                ),
                interactiveTilt = true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            )
        }
        Text(
            text = stringResource(R.string.tour_bt_hint),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.tour_bt_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.tour_bt_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RecitationAndBoostSlide() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AuxioSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AuxioSpace.lg),
                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TourIconBubble(AuxioIcon.GraphicEq)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tour_quran_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.tour_quran_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AuxioSpace.lg),
                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TourIconBubble(AuxioIcon.VolumeUp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "100% → 150% → 200% → 300%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.tour_boost_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StylePickerSlide(
    selectedStyle: AppVisualStyle,
    selectedThemeMode: ThemeMode,
    onSelectStyle: (AppVisualStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
) {
    val styles = listOf(
        AppVisualStyle.INKLET to stringResource(R.string.set_style_inklet),
        AppVisualStyle.MATERIAL3 to stringResource(R.string.set_style_m3),
        AppVisualStyle.LIQUID_GLASS to stringResource(R.string.set_style_liquid),
        AppVisualStyle.BLUR_THEME to stringResource(R.string.set_style_blur),
        AppVisualStyle.NOTHING_OS to stringResource(R.string.set_style_nothing),
    )
    val themes = listOf(
        ThemeMode.LIGHT to stringResource(R.string.set_theme_light),
        ThemeMode.DARK to stringResource(R.string.set_theme_dark),
        ThemeMode.SYSTEM to stringResource(R.string.set_theme_auto),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AuxioSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        TourIconBubble(AuxioIcon.Palette, sizeDp = 64)
        Text(
            text = stringResource(R.string.tour_style_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.tour_style_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            styles.forEach { (style, label) ->
                TourSelectablePill(
                    label = label,
                    selected = selectedStyle == style,
                    onClick = { onSelectStyle(style) },
                    modifier = Modifier.testTag("tour_style_${style.name.lowercase()}"),
                )
            }
        }

        Spacer(modifier = Modifier.height(AuxioSpace.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            themes.forEach { (mode, label) ->
                TourSelectablePill(
                    label = label,
                    selected = selectedThemeMode == mode,
                    onClick = { onSelectThemeMode(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tour_theme_${mode.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun TourIconBubble(
    icon: AuxioIcon,
    sizeDp: Int = 52,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        AuxioThemedIcon(
            icon = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size((sizeDp * 0.48f).dp),
        )
    }
}

@Composable
private fun TourSelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AuxioRadius.md)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
            )
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
