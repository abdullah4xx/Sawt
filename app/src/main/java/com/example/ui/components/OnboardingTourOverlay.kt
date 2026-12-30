package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.visual.AudioDeviceVisual
import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.audio.visual.DeviceVisualState
import com.example.data.AuxioSettings
import com.example.ui.screens.AppearanceModeSelector
import com.example.ui.screens.VisualStylePreviewGrid
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.ThemeMode
import dev.ggoggam.inklet.material3.InkletVariant
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TOUR_PAGE_COUNT = 4

/**
 * Clean, comprehensive first-install onboarding flow shown strictly once after initial install.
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
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    val reduceMotion = settings.reduceMotion

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val slideAccent by animateColorAsState(
        targetValue =
            when (pagerState.currentPage) {
                0 -> primary
                1 -> if (isDark) Color(0xFF7BE3F6) else Color(0xFF0284C7)
                2 -> if (isDark) Color(0xFF4ADE80) else Color(0xFF0D9488)
                else -> tertiary
            },
        animationSpec = tween(if (reduceMotion) 1 else 360, easing = FastOutSlowInEasing),
        label = "tour_slide_accent",
    )

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish()
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("onboarding_tour_root"),
    ) {
        // Calm, restrained radial aura matched to the active stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topGlow = Offset(size.width * 0.5f, size.height * 0.16f)
            val bottomGlow = Offset(size.width * 0.85f, size.height * 0.88f)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(slideAccent.copy(alpha = if (isDark) 0.18f else 0.11f), Color.Transparent),
                        center = topGlow,
                        radius = size.width * 0.82f,
                    ),
                radius = size.width * 0.82f,
                center = topGlow,
            )
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(tertiary.copy(alpha = if (isDark) 0.12f else 0.08f), Color.Transparent),
                        center = bottomGlow,
                        radius = size.width * 0.65f,
                    ),
                radius = size.width * 0.65f,
                center = bottomGlow,
            )
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = AuxioSpace.lg, vertical = AuxioSpace.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TourTopBar(
                    currentStep = pagerState.currentPage + 1,
                    totalSteps = TOUR_PAGE_COUNT,
                    accent = slideAccent,
                    isDark = isDark,
                    reduceMotion = reduceMotion,
                    onSkip = onFinish,
                )

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { page ->
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (!reduceMotion) {
                                        alpha = 1f - absOffset * 0.35f
                                        val s = 0.96f + (1f - absOffset) * 0.04f
                                        scaleX = s
                                        scaleY = s
                                    }
                                }
                                .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (page) {
                            0 ->
                                WelcomeStage(
                                    isDark = isDark,
                                    accent = slideAccent,
                                    selectedLanguage = settings.appLanguage,
                                    onSelectLanguage = onSelectLanguage,
                                )
                            1 -> LibraryPlaybackStage(isDark = isDark, accent = slideAccent)
                            2 -> SmartAudioStage(isDark = isDark, accent = slideAccent)
                            else ->
                                AppearanceSetupStage(
                                    selectedStyle = settings.visualStyle,
                                    selectedThemeMode = settings.themeMode,
                                    onSelectStyle = onSelectStyle,
                                    onSelectThemeMode = onSelectThemeMode,
                                )
                        }
                    }
                }

                TourStepDots(
                    currentPage = pagerState.currentPage,
                    pageCount = TOUR_PAGE_COUNT,
                    accent = slideAccent,
                )

                TourNavigationFooter(
                    currentPage = pagerState.currentPage,
                    pageCount = TOUR_PAGE_COUNT,
                    onBack = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    },
                    onNext = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    onFinish = onFinish,
                )
            }
        }
    }
}

@Composable
private fun TourTopBar(
    currentStep: Int,
    totalSteps: Int,
    accent: Color,
    isDark: Boolean,
    reduceMotion: Boolean,
    onSkip: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDark) 0.16f else 0.10f))
                    .border(0.75.dp, accent.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        (fadeIn(tween(180)) + slideInVertically { it / 2 }) togetherWith
                            (fadeOut(tween(120)) + slideOutVertically { -it / 2 })
                    }
                },
                label = "tour_step_counter",
            ) { step ->
                Text(
                    text = stringResource(R.string.tour_step_fmt, step, totalSteps),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = accent,
                )
            }
        }

        Box(
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("tour_skip_button"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.tour_skip),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TourStepDots(
    currentPage: Int,
    pageCount: Int,
    accent: Color,
) {
    Row(
        modifier = Modifier.padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { idx ->
            val active = currentPage == idx
            val width by animateDpAsState(
                targetValue = if (active) 28.dp else 8.dp,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "tour_dot_w",
            )
            val dotColor by animateColorAsState(
                targetValue = if (active) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                animationSpec = tween(200),
                label = "tour_dot_c",
            )
            Box(
                modifier =
                    Modifier
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(dotColor),
            )
        }
    }
}

@Composable
private fun TourNavigationFooter(
    currentPage: Int,
    pageCount: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
) {
    val isLast = currentPage == pageCount - 1
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (currentPage > 0) {
            AdaptiveButton(
                onClick = onBack,
                variant = InkletVariant.Outline,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier.weight(1f).testTag("tour_back_button"),
                seed = 3101,
            ) {
                Text(
                    text = stringResource(R.string.tour_back),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AdaptiveButton(
            onClick = if (isLast) onFinish else onNext,
            variant = InkletVariant.Solid,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            modifier =
                Modifier
                    .weight(if (currentPage > 0) 1.55f else 1f)
                    .testTag(if (isLast) "tour_start_button" else "tour_next_button"),
            seed = 3102,
        ) {
            Text(
                text = stringResource(if (isLast) R.string.tour_start else R.string.tour_next),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeStage(
    isDark: Boolean,
    accent: Color,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AuxioSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = accent.copy(alpha = if (isDark) 0.22f else 0.16f),
                    radius = size.minDimension * 0.48f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = accent.copy(alpha = if (isDark) 0.34f else 0.24f),
                    radius = size.minDimension * 0.40f,
                    center = c,
                    style = Stroke(width = 1.25.dp.toPx()),
                )
            }
            Image(
                painter =
                    painterResource(
                        if (isDark) R.drawable.auxio_ink_icon_dark
                        else R.drawable.auxio_ink_icon_art_1798451257212,
                    ),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, accent.copy(alpha = 0.40f), CircleShape),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.tour_welcome_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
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
        }

        val options =
            listOf(
                AppLanguage.ARABIC to stringResource(R.string.set_lang_ar),
                AppLanguage.ENGLISH to stringResource(R.string.set_lang_en),
                AppLanguage.SYSTEM to stringResource(R.string.set_lang_system),
            )
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
            ink = MaterialTheme.colorScheme.outlineVariant,
            cornerRadius = 22.dp,
            seed = 3110,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                options.forEach { (lang, label) ->
                    TourLanguagePill(
                        label = label,
                        selected = selectedLanguage == lang,
                        accent = accent,
                        isDark = isDark,
                        onClick = { onSelectLanguage(lang) },
                        modifier = Modifier.weight(1f).testTag("tour_lang_${lang.name.lowercase()}"),
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TourBadgePill(stringResource(R.string.tour_pill_offline), accent, isDark)
            TourBadgePill(stringResource(R.string.tour_pill_private), accent, isDark)
            TourBadgePill(stringResource(R.string.tour_pill_widget), accent, isDark)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryPlaybackStage(
    isDark: Boolean,
    accent: Color,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AuxioSpace.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.tour_library_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.tour_library_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
            ink = MaterialTheme.colorScheme.outlineVariant,
            cornerRadius = 24.dp,
            seed = 3120,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TourIconFrame(AuxioIcon.LibraryMusic, accent, isDark)
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TourBadgePill(stringResource(R.string.lbl_songs), accent, isDark)
                        TourBadgePill(stringResource(R.string.lbl_albums), accent, isDark)
                        TourBadgePill(stringResource(R.string.lbl_artists), accent, isDark)
                        TourBadgePill(stringResource(R.string.lbl_genres), accent, isDark)
                        TourBadgePill(stringResource(R.string.lbl_playlists), accent, isDark)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TourFeatureTile(
                            icon = AuxioIcon.Equalizer,
                            label = stringResource(R.string.tour_feat_eq),
                            accent = accent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                        )
                        TourFeatureTile(
                            icon = AuxioIcon.Tune,
                            label = stringResource(R.string.tour_feat_playback),
                            accent = accent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TourFeatureTile(
                            icon = AuxioIcon.Timer,
                            label = stringResource(R.string.tour_feat_queue),
                            accent = accent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                        )
                        TourFeatureTile(
                            icon = AuxioIcon.MusicNote,
                            label = stringResource(R.string.tour_feat_widget),
                            accent = accent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartAudioStage(
    isDark: Boolean,
    accent: Color,
) {
    val demoCategories =
        remember {
            listOf(
                AudioDeviceVisualCategory.TWS_IN_EAR,
                AudioDeviceVisualCategory.OVER_EAR,
                AudioDeviceVisualCategory.SMART_DISPLAY_CASE,
                AudioDeviceVisualCategory.SPEAKER,
            )
        }
    var categoryIdx by remember { mutableIntStateOf(0) }
    var caseOpen by remember { mutableStateOf(true) }
    val currentCategory = demoCategories[categoryIdx % demoCategories.size]
    val view = LocalView.current

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AuxioSpace.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.tour_audio_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.tour_audio_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        // Card 1: AirPods & Bluetooth battery telemetry + interactive device preview
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
            ink = MaterialTheme.colorScheme.outlineVariant,
            cornerRadius = 24.dp,
            seed = 3130,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(accent.copy(alpha = if (isDark) 0.14f else 0.09f))
                            .border(0.75.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                LiquidGlassHaptics.tap(view)
                                caseOpen = !caseOpen
                                categoryIdx = (categoryIdx + 1) % demoCategories.size
                            }
                            .testTag("tour_bt_visual_preview"),
                    contentAlignment = Alignment.Center,
                ) {
                    AudioDeviceVisual(
                        category = currentCategory,
                        state =
                            DeviceVisualState(
                                connected = true,
                                isCaseOpen = caseOpen,
                                earbudsOut = true,
                            ),
                        interactiveTilt = true,
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tour_bt_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.tour_bt_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TourBadgePill(
                        label = stringResource(R.string.tour_bt_sample_battery),
                        accent = accent,
                        isDark = isDark,
                    )
                    Text(
                        text = stringResource(R.string.tour_bt_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
            }
        }

        // Card 2: Protected Recitation & 300% Stepped Headroom
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
            ink = MaterialTheme.colorScheme.outlineVariant,
            cornerRadius = 24.dp,
            seed = 3131,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    TourIconFrame(AuxioIcon.GraphicEq, accent, isDark)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tour_quran_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.tour_quran_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    TourIconFrame(AuxioIcon.VolumeUp, accent, isDark)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tour_boost_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.tour_boost_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            listOf("100%", "150%", "200%", "300%", "400%").forEachIndexed { idx, pct ->
                                val isUltra = idx == 4
                                val stepColor = if (isUltra) Color(0xFF00C8FF) else accent
                                val stepAlpha = 0.08f + idx * 0.045f
                                Box(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(stepColor.copy(alpha = if (isDark) stepAlpha + 0.05f else stepAlpha))
                                            .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = pct,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (isUltra) Color(0xFF00B894) else accent,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceSetupStage(
    selectedStyle: AppVisualStyle,
    selectedThemeMode: ThemeMode,
    onSelectStyle: (AppVisualStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AuxioSpace.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.tour_style_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.tour_style_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        AppearanceModeSelector(
            selectedMode = selectedThemeMode,
            onSelect = onSelectThemeMode,
        )
        VisualStylePreviewGrid(
            selectedStyle = selectedStyle,
            onSelect = onSelectStyle,
        )
    }
}

@Composable
private fun TourIconFrame(
    icon: AuxioIcon,
    accent: Color,
    isDark: Boolean,
) {
    Box(
        modifier =
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = if (isDark) 0.18f else 0.11f)),
        contentAlignment = Alignment.Center,
    ) {
        AuxioThemedIcon(
            icon = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun TourFeatureTile(
    icon: AuxioIcon,
    label: String,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isDark) Color.White.copy(alpha = 0.05f)
                    else Color.Black.copy(alpha = 0.035f),
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AuxioThemedIcon(
            icon = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TourBadgePill(
    label: String,
    accent: Color,
    isDark: Boolean,
) {
    Box(
        modifier =
            Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = if (isDark) 0.16f else 0.10f))
                .border(0.75.dp, accent.copy(alpha = 0.24f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TourLanguagePill(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = if (isDark) 0.24f else 0.14f) else Color.Transparent,
        animationSpec = tween(180),
        label = "tour_pill_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "tour_pill_fg",
    )
    val shape = remember { RoundedCornerShape(16.dp) }

    Box(
        modifier =
            modifier
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(bg)
                .then(
                    if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.45f), shape)
                    else Modifier,
                )
                .clickable(
                    role = Role.RadioButton,
                    onClick = {
                        LiquidGlassHaptics.tap(view)
                        onClick()
                    },
                )
                .semantics { this.selected = selected }
                .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
