package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurHaptics
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppReduceMotion
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.liquidGlass
import com.example.update.Updater
import dev.ggoggam.inklet.material3.InkletVariant
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val UpdateEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Unconventional kinetic update center card featuring:
 * - State-reactive orbital mesh backdrop with floating aurora accents
 * - Live `Canvas` reactor orb (sonar radar, liquid meniscus fill, self-drawing checkmark, spark burst)
 * - Distinctive `LiquidAcousticProgressBar` (comet radar indeterminate + harmonic liquid wave fill)
 * - Compact 3-stage pipeline stepper (Check -> Download -> Verify)
 * - Rolling tabular odometer percentage & live MB progress readout
 * - Inline failure details, notification-permission warning, and tactile morphing action buttons
 */
@Composable
fun UpdateExperienceCard(
    updateState: Updater.State,
    currentVersion: String,
    notificationsBlocked: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onCheck: () -> Unit,
    onInstall: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppVisualStyle.current
    val reduceMotion = LocalAppReduceMotion.current
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val isDark = d >= 0.5f
    val view = LocalView.current

    val isBlur = style == AppVisualStyle.BLUR_THEME
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isInk = style == AppVisualStyle.INKLET

    val busy = updateState is Updater.State.Checking || updateState is Updater.State.Downloading
    val readyState = updateState as? Updater.State.Ready
    val canInstall = readyState != null
    val hasFailure = updateState is Updater.State.Failed

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val emerald = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val coral = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)

    val stateAccent by
        animateColorAsState(
            targetValue =
                when (updateState) {
                    is Updater.State.UpToDate,
                    is Updater.State.Ready,
                    -> emerald
                    is Updater.State.Downloading -> lerp(primary, tertiary, 0.35f)
                    is Updater.State.Checking -> if (isDark) Color(0xFF7BE3F6) else Color(0xFF0284C7)
                    is Updater.State.Failed -> coral
                    Updater.State.Idle -> primary
                },
            animationSpec = tween(420, easing = FastOutSlowInEasing),
            label = "update_state_accent",
        )

    val latestLabel =
        when (updateState) {
            is Updater.State.Downloading -> "v${updateState.version}"
            is Updater.State.Ready -> "v${updateState.version}"
            is Updater.State.UpToDate -> currentVersion
            else -> stringResource(R.string.lbl_version_unknown)
        }
    val statusBadgeLabel =
        when (updateState) {
            is Updater.State.UpToDate -> stringResource(R.string.lbl_update_up_to_date_badge)
            is Updater.State.Ready -> stringResource(R.string.lbl_update_ready_badge)
            is Updater.State.Checking -> stringResource(R.string.updater_checking_short)
            is Updater.State.Downloading -> updateState.percent?.let { "$it%" } ?: "…"
            is Updater.State.Failed -> stringResource(R.string.lbl_update_retry)
            Updater.State.Idle -> currentVersion
        }
    val statusMessage =
        when (updateState) {
            is Updater.State.UpToDate -> stringResource(R.string.updater_uptodate)
            is Updater.State.Downloading -> {
                val pct = updateState.percent
                if (pct != null) {
                    stringResource(R.string.updater_downloading_pct, updateState.version, pct)
                } else {
                    stringResource(R.string.updater_downloading, updateState.version)
                }
            }
            is Updater.State.Ready -> stringResource(R.string.updater_ready, updateState.version)
            is Updater.State.Failed ->
                when (updateState.kind) {
                    Updater.State.Failed.Kind.NO_NETWORK -> stringResource(R.string.updater_fail_no_network)
                    Updater.State.Failed.Kind.UNREACHABLE -> stringResource(R.string.updater_fail_unreachable)
                    Updater.State.Failed.Kind.DOWNLOAD -> stringResource(R.string.updater_fail_download)
                    Updater.State.Failed.Kind.SIGNATURE -> stringResource(R.string.updater_fail_signature)
                    Updater.State.Failed.Kind.OTHER -> stringResource(R.string.updater_fail_other)
                }
            is Updater.State.Checking -> stringResource(R.string.updater_checking)
            Updater.State.Idle -> stringResource(R.string.updater_idle)
        }

    val showPipeline =
        updateState is Updater.State.Checking ||
            updateState is Updater.State.Downloading ||
            updateState is Updater.State.Ready

    val cardShape =
        when {
            isLiquid -> RoundedCornerShape(30.dp)
            isBlur -> RoundedCornerShape(28.dp)
            isInk -> RoundedCornerShape(22.dp)
            else -> RoundedCornerShape(26.dp)
        }

    // Continuous smooth phase ONLY when card is actively alive (paused if reduceMotion is enabled)
    val infPhase =
        if (!reduceMotion) {
            val inf = rememberInfiniteTransition(label = "update_card_phase")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec =
                    infiniteRepeatable(
                        tween(if (busy) 1900 else 5600, easing = LinearEasing),
                        RepeatMode.Restart,
                    ),
                label = "update_orb_phase",
            )
        } else {
            null
        }
    val shimmerPhase =
        if (!reduceMotion) {
            val inf = rememberInfiniteTransition(label = "update_shimmer")
            inf.animateFloat(
                initialValue = -0.35f,
                targetValue = 1.35f,
                animationSpec =
                    infiniteRepeatable(
                        tween(if (busy) 1500 else 3400, easing = FastOutSlowInEasing),
                        RepeatMode.Restart,
                    ),
                label = "update_shimmer_pos",
            )
        } else {
            null
        }

    // Calm shake kick when a check/download fails
    val failKickX = remember { Animatable(0f) }
    LaunchedEffect(updateState) {
        if (updateState is Updater.State.Failed && !reduceMotion) {
            for (target in listOf(-8f, 8f, -5f, 4f, -2f, 0f)) {
                failKickX.animateTo(target, tween(48, easing = FastOutSlowInEasing))
            }
        }
    }

    val surfaceFill =
        when {
            isBlur -> if (isDark) Color(0x9611172A) else Color(0xC8FFFFFF)
            isLiquid -> if (isDark) Color(0x8E101624) else Color(0xC2F4F7FC)
            isInk -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        }
    val rimBrush =
        when {
            isBlur || isLiquid ->
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.34f else 0.90f),
                        stateAccent.copy(alpha = if (isDark) 0.28f else 0.24f),
                    ),
                )
            else ->
                Brush.verticalGradient(
                    listOf(
                        stateAccent.copy(alpha = 0.42f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                    ),
                )
        }

    val targetProgress =
        when (updateState) {
            is Updater.State.Downloading -> ((updateState.percent ?: 0) / 100f).coerceIn(0f, 1f)
            is Updater.State.Ready -> 1f
            else -> 0f
        }
    val smoothProgress by
        animateFloatAsState(
            targetValue = targetProgress,
            animationSpec =
                if (reduceMotion) tween(1)
                else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
            label = "update_smooth_progress",
        )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = failKickX.value.dp.toPx() }
                .then(
                    if (isLiquid) {
                        Modifier.liquidGlass(shape = cardShape, preset = LiquidGlassPreset.CARD)
                    } else {
                        Modifier
                            .clip(cardShape)
                            .background(surfaceFill)
                            .border(1.dp, rimBrush, cardShape)
                    },
                )
                .clip(cardShape)
                .animateContentSize(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
                .testTag("about_updates_card"),
    ) {
        // Chromatic drifting aurora mesh behind card content (GPU Canvas)
        Canvas(modifier = Modifier.matchParentSize()) {
            val ph = infPhase?.value ?: 0.7f
            val w = size.width
            val h = size.height
            val orb1 = Offset(w * (0.14f + sin(ph) * 0.06f), h * (0.18f + cos(ph * 0.8f) * 0.05f))
            val orb2 = Offset(w * (0.88f + cos(ph * 0.9f) * 0.05f), h * (0.76f + sin(ph) * 0.06f))
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(stateAccent.copy(alpha = if (isDark) 0.22f else 0.14f), Color.Transparent),
                        center = orb1,
                        radius = w * 0.62f,
                    ),
                radius = w * 0.62f,
                center = orb1,
            )
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                tertiary.copy(alpha = if (isDark) 0.16f else 0.10f),
                                Color.Transparent,
                            ),
                        center = orb2,
                        radius = w * 0.56f,
                    ),
                radius = w * 0.56f,
                center = orb2,
            )
            // Soft top specular highlight ribbon
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = if (isDark) 0.08f else 0.42f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.30f,
                    ),
                size = Size(w, h * 0.30f),
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Asymmetric Hero Header: Kinetic Orb + Title + Status Pill + Version Jump
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                UpdateKineticOrb(
                    state = updateState,
                    accent = stateAccent,
                    progress = smoothProgress,
                    phase = infPhase?.value ?: 0.5f,
                    isDark = isDark,
                    reduceMotion = reduceMotion,
                    modifier = Modifier.size(64.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.lbl_updates),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        // Morphing state pill
                        AnimatedContent(
                            targetState = statusBadgeLabel,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically { it / 2 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                            },
                            label = "update_status_badge",
                        ) { pill ->
                            Box(
                                modifier =
                                    Modifier
                                        .clip(CircleShape)
                                        .background(stateAccent.copy(alpha = if (isDark) 0.22f else 0.14f))
                                        .border(0.75.dp, stateAccent.copy(alpha = 0.38f), CircleShape)
                                        .padding(horizontal = 9.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = pill,
                                    style =
                                        MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                    color = stateAccent,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Version comparison chip line
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = currentVersion,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.testTag("about_current_version"),
                        )
                        Text(
                            text = "→",
                            style = MaterialTheme.typography.labelMedium,
                            color = stateAccent.copy(alpha = 0.72f),
                        )
                        Text(
                            text = latestLabel,
                            style =
                                MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                            color =
                                if (updateState is Updater.State.Ready || updateState is Updater.State.Downloading) {
                                    stateAccent
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            maxLines = 1,
                            modifier = Modifier.testTag("about_latest_version"),
                        )
                    }

                    AnimatedContent(
                        targetState = statusMessage,
                        transitionSpec = {
                            fadeIn(tween(220, easing = UpdateEaseOut)) togetherWith fadeOut(tween(140))
                        },
                        label = "update_status_msg",
                    ) { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (hasFailure) coral
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("about_update_status"),
                        )
                    }
                }
            }

            // 2. Signature Liquid Acoustic Progress Bar + Pipeline Stepper (visible when active or ready)
            AnimatedVisibility(
                visible = showPipeline,
                enter =
                    expandVertically(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) +
                        fadeIn(tween(260)),
                exit = shrinkVertically(tween(220)) + fadeOut(tween(160)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val activeStage =
                        when (updateState) {
                            is Updater.State.Checking -> 0
                            is Updater.State.Downloading -> 1
                            is Updater.State.Ready -> 2
                            else -> -1
                        }
                    UpdatePipelineStepper(
                        activeStage = activeStage,
                        accent = stateAccent,
                        isDark = isDark,
                    )

                    LiquidAcousticProgressBar(
                        progress = smoothProgress,
                        indeterminate =
                            updateState is Updater.State.Checking ||
                                (updateState is Updater.State.Downloading && updateState.percent == null),
                        phase = infPhase?.value ?: 0.5f,
                        shimmer = shimmerPhase?.value ?: 0.5f,
                        primaryColor = stateAccent,
                        secondaryColor = if (updateState is Updater.State.Ready) Color(0xFF86EFAC) else tertiary,
                        isDark = isDark,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.testTag("about_update_progress"),
                    )

                    // Live Rolling Percentage & Downloaded Byte Readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val sizeText =
                            when (updateState) {
                                is Updater.State.Downloading ->
                                    if (updateState.totalBytes > 0L) {
                                        stringResource(
                                            R.string.updater_bytes,
                                            formatBytesMb(updateState.doneBytes),
                                            formatBytesMb(updateState.totalBytes),
                                        )
                                    } else {
                                        stringResource(R.string.updater_size_unknown)
                                    }
                                is Updater.State.Ready ->
                                    stringResource(R.string.lbl_update_ready_badge)
                                else -> stringResource(R.string.updater_checking)
                            }
                        Text(
                            text = sizeText,
                            style =
                                MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Medium,
                                ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        val displayPct =
                            when (updateState) {
                                is Updater.State.Ready -> 100
                                is Updater.State.Downloading -> updateState.percent
                                else -> null
                            }
                        if (displayPct != null) {
                            AnimatedContent(
                                targetState = displayPct,
                                transitionSpec = {
                                    (fadeIn(tween(120)) + slideInVertically { it / 2 }) togetherWith
                                        (fadeOut(tween(90)) + slideOutVertically { -it / 2 })
                                },
                                label = "update_pct_odometer",
                            ) { num ->
                                Text(
                                    text = "$num%",
                                    style =
                                        MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                    color = stateAccent,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Failure details & Notifications-off warning banner
            if (updateState is Updater.State.Failed && updateState.detail.isNotBlank()) {
                Text(
                    text = stringResource(R.string.updater_fail_details, updateState.detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = coral.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (notificationsBlocked) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(coral.copy(alpha = if (isDark) 0.14f else 0.08f))
                            .border(0.75.dp, coral.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenNotificationSettings)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.Info,
                        contentDescription = null,
                        tint = coral,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.updater_notif_blocked),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.updater_notif_fix),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = primary,
                        )
                    }
                }
            }

            // 4. Action Controls Row (morphing Check / Install / Retry)
            val checkInteraction = remember { MutableInteractionSource() }
            val installInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
            ) {
                AdaptiveButton(
                    onClick = {
                        when (style) {
                            AppVisualStyle.BLUR_THEME -> BlurHaptics.tap(view)
                            AppVisualStyle.LIQUID_GLASS -> LiquidGlassHaptics.tap(view)
                            else -> Unit
                        }
                        onCheck()
                    },
                    enabled = !busy,
                    variant = if (canInstall) InkletVariant.Outline else InkletVariant.Solid,
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier =
                        Modifier
                            .weight(1f)
                            .then(if (isLiquid) Modifier else Modifier.creativePressBounce(checkInteraction))
                            .testTag("about_check_update_button"),
                    seed = 2207,
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.Refresh,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    if (updateState is Updater.State.Checking && !reduceMotion) {
                                        rotationZ = ((infPhase?.value ?: 0f) / (2f * PI.toFloat())) * 360f
                                    }
                                },
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text =
                            when {
                                busy -> stringResource(R.string.updater_checking_short)
                                hasFailure -> stringResource(R.string.lbl_update_retry)
                                else -> stringResource(R.string.updater_check_now)
                            },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                AnimatedVisibility(
                    visible = canInstall,
                    modifier = Modifier.weight(1f),
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically(),
                ) {
                    AdaptiveButton(
                        onClick = {
                            when (style) {
                                AppVisualStyle.BLUR_THEME -> BlurHaptics.tap(view)
                                AppVisualStyle.LIQUID_GLASS -> LiquidGlassHaptics.tap(view)
                                else -> Unit
                            }
                            readyState?.let { onInstall(it.version) }
                        },
                        variant = InkletVariant.Solid,
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .then(if (isLiquid) Modifier else Modifier.creativePressBounce(installInteraction))
                                .testTag("about_install_update_button"),
                        seed = 2208,
                    ) {
                        Text(
                            text =
                                if (readyState != null) {
                                    stringResource(R.string.updater_install, readyState.version)
                                } else {
                                    stringResource(R.string.lbl_install_update)
                                },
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
private fun UpdateKineticOrb(
    state: Updater.State,
    accent: Color,
    progress: Float,
    phase: Float,
    isDark: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val checkDraw = remember { Animatable(0f) }
    LaunchedEffect(state is Updater.State.UpToDate || state is Updater.State.Ready) {
        if (state is Updater.State.UpToDate || state is Updater.State.Ready) {
            checkDraw.snapTo(0f)
            checkDraw.animateTo(
                targetValue = 1f,
                animationSpec = if (reduceMotion) tween(1) else tween(520, easing = UpdateEaseOut),
            )
        }
    }

    val beaconPulse = if (reduceMotion) 0.5f else (sin(phase * 1.4f) + 1f) * 0.5f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val baseR = size.minDimension * 0.42f

            // Outer ambient halo ring
            val auraExtra =
                when (state) {
                    is Updater.State.Ready -> 5.dp.toPx() * beaconPulse
                    is Updater.State.Checking -> 4.dp.toPx() * beaconPulse
                    else -> 2.dp.toPx() * beaconPulse
                }
            drawCircle(
                color = accent.copy(alpha = (if (isDark) 0.22f else 0.14f) * (1f - beaconPulse * 0.45f)),
                radius = baseR + auraExtra,
                center = Offset(cx, cy),
            )

            // Frosted core sphere
            val corePath =
                Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cx - baseR,
                            top = cy - baseR,
                            right = cx + baseR,
                            bottom = cy + baseR,
                        ),
                    )
                }
            drawCircle(
                color = accent.copy(alpha = if (isDark) 0.16f else 0.10f),
                radius = baseR,
                center = Offset(cx, cy),
            )

            when (state) {
                is Updater.State.Checking -> {
                    val deg = (phase / (2f * PI.toFloat())) * 360f
                    drawArc(
                        color = accent,
                        startAngle = deg,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(cx - baseR, cy - baseR),
                        size = Size(baseR * 2f, baseR * 2f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.45f),
                        startAngle = deg + 180f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(cx - baseR + 4.dp.toPx(), cy - baseR + 4.dp.toPx()),
                        size = Size((baseR - 4.dp.toPx()) * 2f, (baseR - 4.dp.toPx()) * 2f),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Sonar center dot
                    drawCircle(
                        color = accent,
                        radius = (3.5.dp.toPx() + 2.dp.toPx() * beaconPulse),
                        center = Offset(cx, cy),
                    )
                }

                is Updater.State.Downloading -> {
                    // Rising liquid meniscus fill inside the circular orb
                    val waterTop = (cy + baseR) - (baseR * 2f * progress.coerceIn(0.06f, 1f))
                    clipPath(corePath) {
                        val liquid = Path()
                        val amp = if (reduceMotion) 0f else 2.8.dp.toPx()
                        liquid.moveTo(cx - baseR, cy + baseR)
                        liquid.lineTo(cx - baseR, waterTop)
                        var x = cx - baseR
                        val step = 3.dp.toPx()
                        while (x <= cx + baseR + step) {
                            val norm = (x - (cx - baseR)) / (baseR * 2f)
                            val y = waterTop + sin(norm * 2f * PI.toFloat() + phase * 2.1f) * amp
                            liquid.lineTo(x, y)
                            x += step
                        }
                        liquid.lineTo(cx + baseR, cy + baseR)
                        liquid.close()
                        drawPath(
                            path = liquid,
                            brush =
                                Brush.verticalGradient(
                                    colors = listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.45f)),
                                    startY = waterTop,
                                    endY = cy + baseR,
                                ),
                        )
                    }
                    // Progress ring around orb
                    drawCircle(
                        color = accent.copy(alpha = 0.24f),
                        radius = baseR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2.dp.toPx()),
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = progress.coerceIn(0f, 1f) * 360f,
                        useCenter = false,
                        topLeft = Offset(cx - baseR, cy - baseR),
                        size = Size(baseR * 2f, baseR * 2f),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                is Updater.State.UpToDate, is Updater.State.Ready -> {
                    val t = checkDraw.value
                    drawCircle(
                        color = accent.copy(alpha = 0.35f),
                        radius = baseR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    val p =
                        Path().apply {
                            val sX = cx - baseR * 0.36f
                            val sY = cy + baseR * 0.02f
                            val mX = cx - baseR * 0.08f
                            val mY = cy + baseR * 0.30f
                            val eX = cx + baseR * 0.40f
                            val eY = cy - baseR * 0.26f
                            moveTo(sX, sY)
                            if (t <= 0.45f) {
                                val f = (t / 0.45f).coerceIn(0f, 1f)
                                lineTo(sX + (mX - sX) * f, sY + (mY - sY) * f)
                            } else {
                                lineTo(mX, mY)
                                val f = ((t - 0.45f) / 0.55f).coerceIn(0f, 1f)
                                lineTo(mX + (eX - mX) * f, mY + (eY - mY) * f)
                            }
                        }
                    drawPath(
                        path = p,
                        color = accent,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    // Small celebratory orbiting sparks
                    if (state is Updater.State.Ready) {
                        for (i in 0..2) {
                            val a = phase * 0.9f + i * (2f * PI.toFloat() / 3f)
                            drawCircle(
                                color = accent.copy(alpha = 0.72f),
                                radius = 2.dp.toPx(),
                                center = Offset(cx + cos(a) * (baseR + 4.dp.toPx()), cy + sin(a) * (baseR + 4.dp.toPx())),
                            )
                        }
                    }
                }

                is Updater.State.Failed -> {
                    drawCircle(
                        color = accent.copy(alpha = 0.42f),
                        radius = baseR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawLine(
                        color = accent,
                        start = Offset(cx, cy - baseR * 0.34f),
                        end = Offset(cx, cy + baseR * 0.08f),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = accent,
                        radius = 2.dp.toPx(),
                        center = Offset(cx, cy + baseR * 0.30f),
                    )
                }

                Updater.State.Idle -> {
                    val r1 = baseR * (0.72f + 0.06f * beaconPulse)
                    drawCircle(
                        color = accent.copy(alpha = 0.32f),
                        radius = baseR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), phase * 10f)),
                    )
                    drawArc(
                        color = accent,
                        startAngle = -60f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(cx - r1 * 0.56f, cy - r1 * 0.56f),
                        size = Size(r1 * 1.12f, r1 * 1.12f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawCircle(
                        color = accent,
                        radius = 3.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                }
            }
        }
    }
}

/**
 * Unconventional studio-grade liquid wave download bar with:
 * - Acoustic scale tick grid
 * - Comet radar dual sweep during indeterminate check/unknown size
 * - Multi-stop gradient liquid body with harmonic wave crest + diagonal specular sheen
 * - Glowing droplet leading head crest
 */
@Composable
private fun LiquidAcousticProgressBar(
    progress: Float,
    indeterminate: Boolean,
    phase: Float,
    shimmer: Float,
    primaryColor: Color,
    secondaryColor: Color,
    isDark: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxWidth().height(20.dp)) {
        val w = size.width
        val h = size.height
        val radius = h / 2f
        val capsulePath =
            Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 0f,
                        top = 0f,
                        right = w,
                        bottom = h,
                        cornerRadius = CornerRadius(radius, radius),
                    ),
                )
            }

        // Frosted track interior
        drawPath(
            path = capsulePath,
            color =
                if (isDark) Color.White.copy(alpha = 0.09f)
                else Color.Black.copy(alpha = 0.06f),
        )

        // Etched acoustic calibration ticks inside the track
        val tickCount = 24
        val tickStep = w / (tickCount + 1)
        for (i in 1..tickCount) {
            val tx = i * tickStep
            val tall = i % 4 == 0
            val halfH = if (tall) h * 0.22f else h * 0.12f
            drawLine(
                color = (if (isDark) Color.White else Color.Black).copy(alpha = if (tall) 0.16f else 0.08f),
                start = Offset(tx, h / 2f - halfH),
                end = Offset(tx, h / 2f + halfH),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        clipPath(capsulePath) {
            if (indeterminate) {
                // Dual glowing radar comet streaks sweeping smoothly across
                val t1 = ((phase / (2f * PI.toFloat())) % 1f)
                val segW = w * 0.36f
                val startX1 = (w + segW) * t1 - segW
                drawRoundRect(
                    brush =
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, primaryColor, secondaryColor, Color.Transparent),
                            startX = startX1,
                            endX = startX1 + segW,
                        ),
                    topLeft = Offset(startX1, 2.dp.toPx()),
                    size = Size(segW, h - 4.dp.toPx()),
                    cornerRadius = CornerRadius(radius, radius),
                )
            } else {
                val fillW = (w * progress.coerceIn(0f, 1f)).coerceAtLeast(if (progress > 0f) h * 0.9f else 0f)
                if (fillW > 1f) {
                    val liquidPath = Path()
                    val waveAmp = if (reduceMotion || progress >= 0.995f) 0f else 2.dp.toPx()
                    liquidPath.moveTo(0f, 0f)
                    liquidPath.lineTo(fillW, 0f)
                    // Rippling leading meniscus wave along the vertical head edge
                    val steps = 8
                    for (s in 0..steps) {
                        val fy = (s.toFloat() / steps) * h
                        val fx = fillW + sin(fy * 0.36f - phase * 2.6f) * waveAmp
                        liquidPath.lineTo(fx, fy)
                    }
                    liquidPath.lineTo(0f, h)
                    liquidPath.close()

                    drawPath(
                        path = liquidPath,
                        brush =
                            Brush.horizontalGradient(
                                colors = listOf(primaryColor.copy(alpha = 0.88f), primaryColor, secondaryColor),
                                startX = 0f,
                                endX = fillW.coerceAtLeast(1f),
                            ),
                    )

                    // Diagonal glossy shimmer sweeping through the liquid fill
                    if (!reduceMotion) {
                        val beamCenter = fillW * shimmer
                        val beamW = (fillW * 0.34f).coerceAtLeast(28.dp.toPx())
                        drawRect(
                            brush =
                                Brush.linearGradient(
                                    colors =
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.42f),
                                            Color.Transparent,
                                        ),
                                    start = Offset(beamCenter - beamW / 2f, 0f),
                                    end = Offset(beamCenter + beamW / 2f, h),
                                ),
                            topLeft = Offset(0f, 0f),
                            size = Size(fillW, h),
                        )
                    }

                    // Glowing droplet head crest at leading edge
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = (h * 0.24f),
                        center = Offset((fillW - h * 0.36f).coerceAtLeast(h * 0.36f), h / 2f),
                    )
                }
            }
        }

        // Crisp translucent outer rim
        drawRoundRect(
            color = primaryColor.copy(alpha = if (isDark) 0.32f else 0.24f),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 0.9.dp.toPx()),
        )
    }
}

@Composable
private fun UpdatePipelineStepper(
    activeStage: Int,
    accent: Color,
    isDark: Boolean,
) {
    val stages =
        listOf(
            stringResource(R.string.lbl_update_stage_check),
            stringResource(R.string.lbl_update_stage_download),
            stringResource(R.string.lbl_update_stage_verify),
        )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stages.forEachIndexed { index, label ->
            val reached = index <= activeStage
            val current = index == activeStage
            val dotColor by
                animateColorAsState(
                    targetValue =
                        if (reached) accent
                        else (if (isDark) Color.White else Color.Black).copy(alpha = 0.22f),
                    animationSpec = tween(260),
                    label = "stage_dot_$index",
                )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(if (current) 10.dp else 7.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                )
                Text(
                    text = label,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                        ),
                    color =
                        if (reached) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    maxLines = 1,
                )
            }
            if (index < stages.lastIndex) {
                val beamColor by
                    animateColorAsState(
                        targetValue =
                            if (index < activeStage) accent
                            else (if (isDark) Color.White else Color.Black).copy(alpha = 0.14f),
                        animationSpec = tween(280),
                        label = "stage_beam_$index",
                    )
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(beamColor),
                )
            }
        }
    }
}

private fun formatBytesMb(bytes: Long): String {
    if (bytes <= 0L) return "0.0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
