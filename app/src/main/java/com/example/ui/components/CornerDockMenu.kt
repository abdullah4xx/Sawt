package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.RootDestination
import com.example.ui.SettingsCategory
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurHaptics
import com.example.ui.theme.BlurMotion
import com.example.ui.theme.BlurSurfaceTier
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LiquidGlassMotion
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.ui.theme.LocalOverlayBlurHazeState
import com.example.ui.theme.LocalOverlayLiquidState
import com.example.ui.theme.NothingHaptics
import com.example.ui.theme.NothingMotion
import com.example.ui.theme.NothingRed
import com.example.ui.theme.adaptiveSurface
import com.example.ui.theme.blurGlassSurface
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidTouchPointTracker
import com.example.ui.theme.nothingSurface
import com.example.ui.theme.rememberLiquidPressProgress
import com.example.ui.theme.rememberLiquidSurfacePhase
import dev.ggoggam.inklet.LocalInkletReduceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Compact JellyFAB Spring Arc corner menu:
 * - Main `+` FAB fans out 3 closely hugging circular buttons (Library, Search, Settings Gear).
 * - Tapping the Settings Gear springs open 3 stacked quick actions right above it:
 *   Appearance (`المظهر`), Dark/Light toggle (`الداكن` / `الفاتح`), and Rest of Settings (`باقي الإعدادات`).
 */
@Composable
fun CornerDockMenu(
    selected: RootDestination,
    selectedSettingsCategory: SettingsCategory,
    isDark: Boolean,
    isPlaying: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectDestination: (RootDestination) -> Unit,
    onOpenSettingsCategory: (SettingsCategory) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAudioDevices: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalInkletReduceMotion.current
    val view = LocalView.current
    val style = LocalAppVisualStyle.current
    val overlayLiquidState = LocalOverlayLiquidState.current
    val isM3 = style == AppVisualStyle.MATERIAL3
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isBlur = style == AppVisualStyle.BLUR_THEME
    val isNothing = style == AppVisualStyle.NOTHING_OS
    val isClean = isM3 || isLiquid || isBlur || isNothing
    var gearExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (!expanded) {
            gearExpanded = false
        }
    }

    BackHandler(enabled = expanded) {
        if (gearExpanded) {
            gearExpanded = false
        } else {
            onExpandedChange(false)
        }
    }

    val ringProgressState =
        animateFloatAsState(
            targetValue = if (expanded) 1f else 0f,
            animationSpec =
                if (reduceMotion) tween(1)
                else spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
            label = "dock_ring_progress",
        )

    // Jelly squash-and-stretch impulse on the main FAB when toggled
    val bounceScaleX = remember { Animatable(1f) }
    val bounceScaleY = remember { Animatable(1f) }
    val rippleBurst = remember { Animatable(0f) }
    val spinBurst = remember { Animatable(0f) }
    val hasToggledOnce = remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (!hasToggledOnce.value) {
            hasToggledOnce.value = true
            return@LaunchedEffect
        }
        if (reduceMotion) return@LaunchedEffect
        launch {
            bounceScaleX.animateTo(1.16f, tween(75, easing = FastOutSlowInEasing))
            bounceScaleX.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 380f))
        }
        launch {
            bounceScaleY.animateTo(0.84f, tween(75, easing = FastOutSlowInEasing))
            bounceScaleY.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 380f))
        }
        if (!isClean) {
            launch {
                spinBurst.animateTo(
                    targetValue = if (expanded) 360f else 0f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                )
            }
        }
        launch {
            rippleBurst.snapTo(0f)
            rippleBurst.animateTo(1f, tween(durationMillis = 500, easing = FastOutSlowInEasing))
        }
    }

    val idleTransition = rememberInfiniteTransition(label = "dock_idle")
    val idleSpinState =
        if (!reduceMotion && isPlaying) {
            idleTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
                label = "vinyl_angle",
            )
        } else {
            null
        }
    val idlePulseState =
        if (!reduceMotion && (isPlaying || expanded)) {
            idleTransition.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
                label = "pulse_angle",
            )
        } else {
            null
        }

    val gearRotation by
        animateFloatAsState(
            targetValue = if (gearExpanded) 60f else 0f,
            animationSpec =
                if (reduceMotion) tween(1)
                else spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
            label = "gear_sub_rot",
        )

    // Tight quarter-arc hugging the 56.dp FAB:
    // Library (-68,0), Search (-48,-48), Settings Gear (0,-68) with 18.dp FAB gap & 8.1.dp pair gaps.
    val arcItems =
        listOf(
            ArcDockItem(
                label = stringResource(R.string.nav_library),
                icon = AuxioIcon.LibraryMusic,
                angleDeg = 180f,
                radius = 68.dp,
                delayMs = 0,
                selected = selected == RootDestination.LIBRARY,
                testTag = "dock_library",
                seed = 8101,
                onClick = {
                    onSelectDestination(RootDestination.LIBRARY)
                    onExpandedChange(false)
                },
            ),
            ArcDockItem(
                label = stringResource(R.string.lbl_search),
                icon = AuxioIcon.Search,
                angleDeg = 135f,
                radius = 68.dp,
                delayMs = 36,
                selected = selected == RootDestination.SEARCH,
                testTag = "dock_search",
                seed = 8102,
                onClick = {
                    onSelectDestination(RootDestination.SEARCH)
                    onExpandedChange(false)
                },
            ),
            ArcDockItem(
                label = stringResource(R.string.lbl_settings),
                icon = AuxioIcon.Settings,
                angleDeg = 90f,
                radius = 68.dp,
                delayMs = 72,
                selected = gearExpanded || selected == RootDestination.SETTINGS,
                testTag = "dock_settings",
                seed = 8104,
                iconRotationDeg = gearRotation,
                onClick = {
                    gearExpanded = !gearExpanded
                },
            ),
        )

    // Sub-menu anchored straight above the Settings Gear center (0, -68.dp) with clean 10.dp gaps
    val gearSubItems =
        listOf(
            GearSubDockItem(
                label = stringResource(R.string.set_ui),
                icon = AuxioIcon.Palette,
                targetY = (-122).dp,
                delayMs = 0,
                selected = selected == RootDestination.SETTINGS && selectedSettingsCategory == SettingsCategory.UI,
                testTag = "dock_settings_appearance",
                seed = 8105,
                onClick = {
                    onOpenSettingsCategory(SettingsCategory.UI)
                    onExpandedChange(false)
                },
            ),
            GearSubDockItem(
                label = stringResource(if (isDark) R.string.set_theme_light else R.string.set_theme_dark),
                icon = if (isDark) AuxioIcon.LightMode else AuxioIcon.DarkMode,
                targetY = (-176).dp,
                delayMs = 34,
                selected = false,
                testTag = "dock_toggle_theme",
                seed = 8103,
                onClick = {
                    onToggleTheme()
                },
            ),
            GearSubDockItem(
                label = stringResource(R.string.set_rest_settings),
                icon = AuxioIcon.Tune,
                targetY = (-230).dp,
                delayMs = 68,
                selected = selected == RootDestination.SETTINGS && selectedSettingsCategory == SettingsCategory.HUB,
                testTag = "dock_settings_all",
                seed = 8106,
                onClick = {
                    onOpenSettingsCategory(SettingsCategory.HUB)
                    onExpandedChange(false)
                },
            ),
            GearSubDockItem(
                label = stringResource(R.string.cd_earbuds),
                icon = null,
                customIcon = { tint ->
                    AirPodsPairIcon(
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
                targetY = (-284).dp,
                delayMs = 102,
                selected = false,
                testTag = "dock_settings_earbuds",
                seed = 8107,
                onClick = {
                    onOpenAudioDevices()
                    onExpandedChange(false)
                },
            ),
        )

    Box(modifier = modifier.fillMaxSize()) {
        // Soft backdrop scrim dismissing the arc on tap
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(if (reduceMotion) tween(1) else tween(200, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))),
            exit = fadeOut(if (reduceMotion) tween(1) else tween(140, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))),
        ) {
            val overlayBlur = LocalOverlayBlurHazeState.current
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (isBlur) {
                                Modifier.blurGlassSurface(
                                    shape = androidx.compose.ui.graphics.RectangleShape,
                                    tier = BlurSurfaceTier.BASE,
                                    hazeStateOverride = overlayBlur,
                                )
                            } else {
                                Modifier.background(
                                    MaterialTheme.colorScheme.background.copy(
                                        alpha = if (isLiquid) 0.24f else 0.60f,
                                    ),
                                )
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (isLiquid) LiquidGlassHaptics.tap(view)
                                else if (isBlur) BlurHaptics.tap(view)
                                else if (isNothing) NothingHaptics.tick(view)
                                onExpandedChange(false)
                            },
                        ),
            )
        }

        // Gear sub-menu circles springing upward straight out of the Settings Gear
        gearSubItems.forEach { subItem ->
            GearSubButtonNode(
                item = subItem,
                visible = expanded && gearExpanded,
                style = style,
                reduceMotion = reduceMotion,
                modifier =
                    Modifier
                        .align(AbsoluteAlignment.BottomRight)
                        .navigationBarsPadding()
                        .absolutePadding(right = AuxioSpace.lg)
                        .padding(bottom = AuxioSpace.md),
            )
        }

        // Single clean hugging quarter-circle arc (Library, Search, Settings Gear)
        arcItems.forEach { item ->
            JellyArcButtonNode(
                item = item,
                visible = expanded,
                style = style,
                reduceMotion = reduceMotion,
                modifier =
                    Modifier
                        .align(AbsoluteAlignment.BottomRight)
                        .navigationBarsPadding()
                        .absolutePadding(right = AuxioSpace.lg)
                        .padding(bottom = AuxioSpace.md),
            )
        }

        // Main corner FAB anchor
        Box(
            modifier =
                Modifier
                    .align(AbsoluteAlignment.BottomRight)
                    .navigationBarsPadding()
                    .absolutePadding(right = AuxioSpace.lg)
                    .padding(bottom = AuxioSpace.md)
                    .size(68.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!isClean) {
                val ringColor = MaterialTheme.colorScheme.outline
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseR = size.minDimension * 0.42f
                    val ringProgress = ringProgressState.value
                    val idleSpin = idleSpinState?.value ?: 0f
                    val idlePulse = idlePulseState?.value ?: 0f

                    if (rippleBurst.value in 0.01f..0.99f) {
                        val waveR = baseR + rippleBurst.value * 18.dp.toPx()
                        val waveAlpha = (1f - rippleBurst.value) * 0.50f
                        drawCircle(
                            color = ringColor.copy(alpha = waveAlpha),
                            radius = waveR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                    }

                    val breath = sin(idlePulse) * 1.4.dp.toPx()
                    val r = baseR + breath + (ringProgress * 3.dp.toPx())
                    val sweep1 = 100f + (ringProgress * 60f)
                    val rot = idleSpin + (ringProgress * 180f) + sin(idlePulse) * 8f
                    for (i in 0..2) {
                        drawArc(
                            color = ringColor.copy(alpha = 0.45f + ringProgress * 0.4f),
                            startAngle = rot + i * 120f,
                            sweepAngle = sweep1 * 0.65f,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            val emblemRes =
                if (isDark) R.drawable.auxio_ink_icon_dark
                else R.drawable.auxio_ink_icon_art_1798451257212

            when (style) {
                AppVisualStyle.BLUR_THEME -> {
                    val overlayBlur = LocalOverlayBlurHazeState.current
                    val plusRotation by
                        animateFloatAsState(
                            targetValue = if (expanded) 45f else 0f,
                            animationSpec = BlurMotion.gentleSpring(),
                            label = "blur_dock_rot",
                        )
                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .graphicsLayer {
                                    // The same idle breathing the ink dock runs, so the blur theme
                                    // is not the still one.
                                    val breath =
                                        if (reduceMotion || !isPlaying) 1f
                                        else 1f + sin(idlePulseState?.value ?: 0f) * 0.025f
                                    scaleX = bounceScaleX.value * breath
                                    scaleY = bounceScaleY.value * breath
                                }
                                .blurGlassSurface(
                                    shape = CircleShape,
                                    tier = BlurSurfaceTier.ELEVATED,
                                    hazeStateOverride = overlayBlur,
                                    tintOverride =
                                        if (expanded) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                        } else {
                                            null
                                        },
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        BlurHaptics.tap(view)
                                        onExpandedChange(!expanded)
                                    },
                                )
                                .testTag("dock_menu_fab"),
                        contentAlignment = Alignment.Center,
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Add,
                            contentDescription = stringResource(if (expanded) R.string.cd_close_menu else R.string.cd_open_menu),
                            tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = plusRotation },
                        )
                    }
                }

                AppVisualStyle.LIQUID_GLASS -> {
                    val plusRotationState =
                        animateFloatAsState(
                            targetValue = if (expanded) 45f else 0f,
                            animationSpec =
                                if (reduceMotion) tween(1)
                                else spring(dampingRatio = 0.46f, stiffness = Spring.StiffnessMediumLow),
                            label = "liquid_fab_plus_rot",
                        )
                    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
                    val expandedTint =
                        lerp(
                            Color.Black.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.28f),
                            d,
                        )
                    val waterPhase = rememberLiquidSurfacePhase(active = isPlaying || expanded, periodMillis = 2800)
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressProgress = rememberLiquidPressProgress(interactionSource)
                    var sphereFocal by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
                    val scope = rememberCoroutineScope()
                    val dragX = remember { Animatable(0f) }
                    val dragY = remember { Animatable(0f) }
                    var isDraggingSphere by remember { mutableStateOf(false) }

                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .absoluteOffset { IntOffset(dragX.value.roundToInt(), dragY.value.roundToInt()) }
                                .liquidTouchPointTracker { sphereFocal = it }
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = {
                                            isDraggingSphere = true
                                            LiquidGlassHaptics.tap(view)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            scope.launch {
                                                val maxPx = 42.dp.toPx()
                                                dragX.snapTo((dragX.value + dragAmount.x * 0.72f).coerceIn(-maxPx, maxPx))
                                                dragY.snapTo((dragY.value + dragAmount.y * 0.72f).coerceIn(-maxPx, maxPx))
                                            }
                                        },
                                        onDragEnd = {
                                            if (hypot(dragX.value, dragY.value) > 20f) {
                                                LiquidGlassHaptics.snapThreshold(view)
                                            }
                                            isDraggingSphere = false
                                            scope.launch { dragX.animateTo(0f, LiquidGlassMotion.snapReboundSpring()) }
                                            scope.launch { dragY.animateTo(0f, LiquidGlassMotion.snapReboundSpring()) }
                                        },
                                        onDragCancel = {
                                            isDraggingSphere = false
                                            scope.launch { dragX.animateTo(0f, LiquidGlassMotion.snapReboundSpring()) }
                                            scope.launch { dragY.animateTo(0f, LiquidGlassMotion.snapReboundSpring()) }
                                        },
                                    )
                                }
                                .graphicsLayer {
                                    val wp = waterPhase?.value ?: 0f
                                    val wobble = if (waterPhase != null) sin(wp) * (if (isPlaying) 0.032f else 0.018f) else 0f
                                    val p = pressProgress.value
                                    val pullDist = hypot(dragX.value, dragY.value)
                                    val stretch = (pullDist / 90f).coerceIn(0f, 0.24f)
                                    scaleX = bounceScaleX.value * (1f + wobble + p * 0.09f + stretch * 0.55f)
                                    scaleY = bounceScaleY.value * (1f - wobble * 0.85f - p * 0.13f - stretch * 0.25f)
                                    val dragTiltX = (dragX.value / 10f).coerceIn(-8f, 8f)
                                    val dragTiltY = (-dragY.value / 10f).coerceIn(-8f, 8f)
                                    rotationY = dragTiltX + ((sphereFocal.x - 0.5f) * 2f) * 7f * p
                                    rotationX = dragTiltY - ((sphereFocal.y - 0.5f) * 2f) * 7f * p
                                    cameraDistance = 12f * density
                                }
                                .liquidGlass(
                                    shape = CircleShape,
                                    preset = LiquidGlassPreset.DROPLENS,
                                    tintOverride = if (expanded) expandedTint else null,
                                    stateOverride = overlayLiquidState,
                                    pressProgress = {
                                        val pull = (hypot(dragX.value, dragY.value) / 80f).coerceIn(0f, 1.2f)
                                        maxOf(pressProgress.value, if (isDraggingSphere) 0.6f + pull * 0.5f else pull)
                                    },
                                    fluidPhase = waterPhase?.let { state -> { state.value } },
                                    focalPoint = { sphereFocal },
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        LiquidGlassHaptics.toggle(view, !expanded)
                                        onExpandedChange(!expanded)
                                    },
                                )
                                .testTag("corner_dock_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Add,
                            contentDescription =
                                stringResource(
                                    if (expanded) R.string.cd_close_menu else R.string.cd_open_menu,
                                ),
                            tint =
                                if (expanded) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                            modifier =
                                Modifier
                                    .size(26.dp)
                                    .graphicsLayer { rotationZ = plusRotationState.value },
                        )
                    }
                }

                AppVisualStyle.MATERIAL3 -> {
                    val m3HaloColor = MaterialTheme.colorScheme.primaryContainer
                    val fabCorner by
                        animateDpAsState(
                            targetValue = if (expanded) 28.dp else 18.dp,
                            animationSpec =
                                if (reduceMotion) tween(1)
                                else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                            label = "m3_fab_corner",
                        )
                    val fabContainerColor by
                        animateColorAsState(
                            targetValue =
                                if (expanded) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer,
                            animationSpec = if (reduceMotion) tween(1) else tween(220, easing = FastOutSlowInEasing),
                            label = "m3_fab_container",
                        )
                    val fabContentColor by
                        animateColorAsState(
                            targetValue =
                                if (expanded) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                            animationSpec = if (reduceMotion) tween(1) else tween(220, easing = FastOutSlowInEasing),
                            label = "m3_fab_content",
                        )
                    val plusRotationState =
                        animateFloatAsState(
                            targetValue = if (expanded) 45f else 0f,
                            animationSpec =
                                if (reduceMotion) tween(1)
                                else spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMediumLow),
                            label = "m3_fab_plus_rot",
                        )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val idlePulse = idlePulseState?.value ?: 0f
                        if (rippleBurst.value in 0.01f..0.99f) {
                            drawCircle(
                                color = m3HaloColor.copy(alpha = (1f - rippleBurst.value) * 0.60f),
                                radius = size.minDimension * 0.41f + rippleBurst.value * 16.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        }
                        if (isPlaying && !reduceMotion) {
                            val haloScale = 1f + sin(idlePulse) * 0.06f
                            drawCircle(
                                color = m3HaloColor.copy(alpha = 0.28f),
                                radius = size.minDimension * 0.43f * haloScale,
                                center = Offset(cx, cy),
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = { onExpandedChange(!expanded) },
                        shape = RoundedCornerShape(fabCorner),
                        containerColor = fabContainerColor,
                        contentColor = fabContentColor,
                        modifier =
                            Modifier
                                .size(56.dp)
                                .graphicsLayer {
                                    scaleX = bounceScaleX.value
                                    scaleY = bounceScaleY.value
                                }
                                .testTag("corner_dock_button"),
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Add,
                            contentDescription =
                                stringResource(
                                    if (expanded) R.string.cd_close_menu else R.string.cd_open_menu,
                                ),
                            modifier =
                                Modifier
                                    .size(26.dp)
                                    .graphicsLayer { rotationZ = plusRotationState.value },
                        )
                    }
                }

                AppVisualStyle.INKLET -> {
                    Box(
                        modifier =
                            Modifier
                                .minimumInteractiveComponentSize()
                                .size(56.dp)
                                .graphicsLayer {
                                    val breath = if (reduceMotion) 1f else 1f + sin(idlePulseState?.value ?: 0f) * 0.025f
                                    scaleX = bounceScaleX.value * breath
                                    scaleY = bounceScaleY.value * breath
                                }
                                .adaptiveSurface(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    ink = MaterialTheme.colorScheme.outline,
                                    cornerRadius = AuxioRadius.lg,
                                    seed = 8200,
                                )
                                .clip(CircleShape)
                                .clickable(onClick = { onExpandedChange(!expanded) })
                                .testTag("corner_dock_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(emblemRes),
                            contentDescription =
                                stringResource(
                                    if (expanded) R.string.cd_close_menu else R.string.cd_open_menu,
                                ),
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .graphicsLayer {
                                        rotationZ = (idleSpinState?.value ?: 0f) + spinBurst.value
                                    },
                        )
                        if (expanded) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.52f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Close,
                                    contentDescription = stringResource(R.string.cd_close_menu),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }

                AppVisualStyle.NOTHING_OS -> {
                    val plusRotation by
                        animateFloatAsState(
                            targetValue = if (expanded) 45f else 0f,
                            animationSpec =
                                if (reduceMotion) tween(1)
                                else NothingMotion.crispSpring(),
                            label = "nothing_fab_rot",
                        )
                    val container by
                        animateColorAsState(
                            targetValue =
                                if (expanded) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                            animationSpec = NothingMotion.colorSpec(180),
                            label = "nothing_fab_container",
                        )
                    val contentColor by
                        animateColorAsState(
                            targetValue =
                                if (expanded) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                            animationSpec = NothingMotion.colorSpec(180),
                            label = "nothing_fab_content",
                        )
                    val borderColor by
                        animateColorAsState(
                            targetValue =
                                if (expanded) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                            animationSpec = NothingMotion.colorSpec(180),
                            label = "nothing_fab_border",
                        )
                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .graphicsLayer {
                                    scaleX = bounceScaleX.value
                                    scaleY = bounceScaleY.value
                                }
                                .nothingSurface(
                                    shape = CircleShape,
                                    containerColor = container,
                                    borderColor = borderColor,
                                    borderWidth = 1.dp,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        NothingHaptics.click(view)
                                        onExpandedChange(!expanded)
                                    },
                                )
                                .testTag("corner_dock_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Add,
                            contentDescription =
                                stringResource(
                                    if (expanded) R.string.cd_close_menu else R.string.cd_open_menu,
                                ),
                            tint = contentColor,
                            modifier =
                                Modifier
                                    .size(24.dp)
                                    .graphicsLayer { rotationZ = plusRotation },
                        )
                        if (isPlaying && !expanded) {
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 11.dp, end = 11.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(NothingRed),
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ArcDockItem(
    val label: String,
    val icon: AuxioIcon,
    val angleDeg: Float,
    val radius: Dp,
    val delayMs: Int,
    val selected: Boolean,
    val testTag: String,
    val seed: Int,
    val iconRotationDeg: Float = 0f,
    val onClick: () -> Unit,
)

private data class GearSubDockItem(
    val label: String,
    val icon: AuxioIcon? = null,
    val customIcon: (@Composable (tint: Color) -> Unit)? = null,
    val targetY: Dp,
    val delayMs: Int,
    val selected: Boolean,
    val testTag: String,
    val seed: Int,
    val onClick: () -> Unit,
)

/**
 * Single circular action button that swings tightly outward along a curved spring arc
 * with elastic jelly overshoot and retracts cleanly into the FAB center on dismiss.
 */
@Composable
private fun JellyArcButtonNode(
    item: ArcDockItem,
    visible: Boolean,
    style: AppVisualStyle,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val radial = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (reduceMotion) {
            radial.snapTo(if (visible) 1f else 0f)
            alpha.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        if (visible) {
            delay(item.delayMs.toLong())
            launch {
                alpha.animateTo(1f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
            }
            radial.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.44f, stiffness = 380f),
            )
        } else {
            launch {
                alpha.animateTo(0f, tween(durationMillis = 120, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
            }
            radial.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 165, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)),
            )
        }
    }

    if (!visible && alpha.value <= 0.01f && radial.value <= 0.01f) return

    val p = radial.value
    val radiusPx = with(density) { item.radius.toPx() }
    val sweepOffsetDeg = (1f - p.coerceIn(0f, 1.3f)) * 20f
    val rad = ((item.angleDeg - sweepOffsetDeg) * PI / 180.0)
    val dxPx = (cos(rad) * radiusPx * p).toFloat()
    val dyPx = (-sin(rad) * radiusPx * p).toFloat()

    val overshoot = (p - 1f).coerceIn(-0.35f, 0.35f)
    val baseScale = p.coerceIn(0f, 1.08f)
    val jellyScaleX = baseScale * (1f + overshoot * 0.42f)
    val jellyScaleY = baseScale * (1f - overshoot * 0.28f)

    Box(
        modifier =
            modifier
                .size(68.dp)
                .absoluteOffset { IntOffset(x = dxPx.roundToInt(), y = dyPx.roundToInt()) }
                .graphicsLayer {
                    this.alpha = alpha.value.coerceIn(0f, 1f)
                    scaleX = jellyScaleX
                    scaleY = jellyScaleY
                },
        contentAlignment = Alignment.Center,
    ) {
        ArcCircleButton(
            label = item.label,
            icon = item.icon,
            selected = item.selected,
            testTag = item.testTag,
            seed = item.seed,
            iconRotationDeg = item.iconRotationDeg,
            onClick = item.onClick,
            style = style,
        )
    }
}

/**
 * Circular sub-action button springing cleanly upward directly out of the Settings Gear center.
 */
@Composable
private fun GearSubButtonNode(
    item: GearSubDockItem,
    visible: Boolean,
    style: AppVisualStyle,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (reduceMotion) {
            progress.snapTo(if (visible) 1f else 0f)
            alpha.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        if (visible) {
            delay(item.delayMs.toLong())
            launch {
                alpha.animateTo(1f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
            }
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.50f, stiffness = 400f),
            )
        } else {
            launch {
                alpha.animateTo(0f, tween(durationMillis = 110, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
            }
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 140, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)),
            )
        }
    }

    if (!visible && alpha.value <= 0.01f && progress.value <= 0.01f) return

    val p = progress.value
    val startYPx = with(density) { (-68).dp.toPx() }
    val endYPx = with(density) { item.targetY.toPx() }
    val dyPx = startYPx + (endYPx - startYPx) * p

    val overshoot = (p - 1f).coerceIn(-0.32f, 0.32f)
    val baseScale = p.coerceIn(0f, 1.08f)
    val jellyScaleX = baseScale * (1f - overshoot * 0.24f)
    val jellyScaleY = baseScale * (1f + overshoot * 0.36f)

    Box(
        modifier =
            modifier
                .size(68.dp)
                .absoluteOffset { IntOffset(x = 0, y = dyPx.roundToInt()) }
                .graphicsLayer {
                    this.alpha = alpha.value.coerceIn(0f, 1f)
                    scaleX = jellyScaleX
                    scaleY = jellyScaleY
                },
        contentAlignment = Alignment.Center,
    ) {
        ArcCircleButton(
            label = item.label,
            icon = item.icon,
            customIcon = item.customIcon,
            selected = item.selected,
            testTag = item.testTag,
            seed = item.seed,
            iconRotationDeg = 0f,
            onClick = item.onClick,
            style = style,
        )
    }
}

@Composable
private fun ArcCircleButton(
    label: String,
    icon: AuxioIcon?,
    selected: Boolean,
    testTag: String,
    seed: Int,
    iconRotationDeg: Float,
    onClick: () -> Unit,
    style: AppVisualStyle,
    customIcon: (@Composable (tint: Color) -> Unit)? = null,
) {
    val view = LocalView.current
    val overlayLiquidState = LocalOverlayLiquidState.current

    val semanticModifier =
        Modifier
            .semantics { contentDescription = label }
            .testTag(testTag)

    when (style) {
        AppVisualStyle.LIQUID_GLASS -> {
            val interactionSource = remember { MutableInteractionSource() }
            val pressProgress = rememberLiquidPressProgress(interactionSource)
            var focalPoint by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
            val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
            // Crystal-clear optical glass droplet look (low tint, zero heavy frost haze)
            val tintOverride =
                if (selected) lerp(Color(0x280F172A), Color(0x30FFFFFF), d)
                else lerp(Color(0x1CF7FAFC), Color(0x22141822), d)
            val iconTint =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            // 48.dp touch target around crisp 44.dp visual sphere so neighbors stay cleanly separated
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                LiquidGlassHaptics.tap(view)
                                onClick()
                            },
                        )
                        .then(semanticModifier),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .liquidTouchPointTracker { focalPoint = it }
                            .graphicsLayer {
                                val pr = pressProgress.value
                                scaleX = 1f + pr * 0.08f
                                scaleY = 1f - pr * 0.08f
                            }
                            .liquidGlass(
                                shape = CircleShape,
                                preset = LiquidGlassPreset.DROPLENS,
                                tintOverride = tintOverride,
                                frostOverride = 0.5.dp,
                                stateOverride = overlayLiquidState,
                                pressProgress = { pressProgress.value },
                                focalPoint = { focalPoint },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (customIcon != null) {
                        Box(modifier = Modifier.graphicsLayer { rotationZ = iconRotationDeg }) {
                            customIcon(iconTint)
                        }
                    } else if (icon != null) {
                        AuxioThemedIcon(
                            icon = icon,
                            contentDescription = label,
                            tint = iconTint,
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = iconRotationDeg },
                        )
                    }
                }
            }
        }

        AppVisualStyle.BLUR_THEME -> {
            val overlayBlur = LocalOverlayBlurHazeState.current
            val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
            val iconTint =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            val tintOverride =
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else null
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                BlurHaptics.tap(view)
                                onClick()
                            },
                        )
                        .then(semanticModifier),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .blurGlassSurface(
                                shape = CircleShape,
                                tier = if (selected) BlurSurfaceTier.PILL else BlurSurfaceTier.ELEVATED,
                                hazeStateOverride = overlayBlur,
                                tintOverride = tintOverride,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (customIcon != null) {
                        Box(modifier = Modifier.graphicsLayer { rotationZ = iconRotationDeg }) {
                            customIcon(iconTint)
                        }
                    } else if (icon != null) {
                        AuxioThemedIcon(
                            icon = icon,
                            contentDescription = label,
                            tint = iconTint,
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = iconRotationDeg },
                        )
                    }
                }
            }
        }

        AppVisualStyle.MATERIAL3 -> {
            val container =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.primaryContainer
            val contentColor =
                if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onPrimaryContainer
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = onClick)
                        .then(semanticModifier),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = container,
                    contentColor = contentColor,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (customIcon != null) {
                            Box(modifier = Modifier.graphicsLayer { rotationZ = iconRotationDeg }) {
                                customIcon(contentColor)
                            }
                        } else if (icon != null) {
                            AuxioThemedIcon(
                                icon = icon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier =
                                    Modifier
                                        .size(20.dp)
                                        .graphicsLayer { rotationZ = iconRotationDeg },
                            )
                        }
                    }
                }
            }
        }

        AppVisualStyle.INKLET -> {
            val container =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface
            val contentColor =
                if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface
            val ink =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = onClick)
                        .then(semanticModifier),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .adaptiveSurface(
                                containerColor = container,
                                ink = ink,
                                cornerRadius = AuxioRadius.lg,
                                seed = seed,
                            )
                            .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (customIcon != null) {
                        Box(modifier = Modifier.graphicsLayer { rotationZ = iconRotationDeg }) {
                            customIcon(contentColor)
                        }
                    } else if (icon != null) {
                        AuxioThemedIcon(
                            icon = icon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = iconRotationDeg },
                        )
                    }
                }
            }
        }

        AppVisualStyle.NOTHING_OS -> {
            val container =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface
            val contentColor =
                if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface
            val borderColor =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                NothingHaptics.click(view)
                                onClick()
                            },
                        )
                        .then(semanticModifier),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .nothingSurface(
                                shape = CircleShape,
                                containerColor = container,
                                borderColor = borderColor,
                                borderWidth = 1.dp,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (customIcon != null) {
                        Box(modifier = Modifier.graphicsLayer { rotationZ = iconRotationDeg }) {
                            customIcon(contentColor)
                        }
                    } else if (icon != null) {
                        AuxioThemedIcon(
                            icon = icon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = iconRotationDeg },
                        )
                    }
                    if (selected) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(NothingRed),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cute minimalist vector icon depicting a pair of wireless AirPods earbuds.
 * Drawn in a normalized 24×24 coordinate space so it stays crisp across all visual themes.
 */
@Composable
internal fun AirPodsPairIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 24f
        val stroke =
            Stroke(
                width = 1.55f * u,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
        val softFill = tint.copy(alpha = 0.14f)

        // Draw one wireless earbud; mirror horizontally for the right earbud.
        fun buildBudPath(mirror: Boolean): Path {
            fun mx(x: Float) = if (mirror) 24f - x else x
            return Path().apply {
                moveTo(mx(7.1f) * u, 18.2f * u)
                lineTo(mx(7.1f) * u, 11.4f * u)
                cubicTo(
                    mx(6.3f) * u, 11.4f * u,
                    mx(5.0f) * u, 11.55f * u,
                    mx(4.0f) * u, 11.0f * u,
                )
                cubicTo(
                    mx(2.35f) * u, 10.1f * u,
                    mx(2.35f) * u, 6.6f * u,
                    mx(4.15f) * u, 5.55f * u,
                )
                cubicTo(
                    mx(5.7f) * u, 4.65f * u,
                    mx(8.55f) * u, 4.85f * u,
                    mx(9.45f) * u, 6.65f * u,
                )
                cubicTo(
                    mx(9.95f) * u, 7.65f * u,
                    mx(9.85f) * u, 9.4f * u,
                    mx(9.85f) * u, 11.0f * u,
                )
                lineTo(mx(9.85f) * u, 18.2f * u)
                cubicTo(
                    mx(9.85f) * u, 19.45f * u,
                    mx(7.1f) * u, 19.45f * u,
                    mx(7.1f) * u, 18.2f * u,
                )
                close()
            }
        }

        fun drawBud(mirror: Boolean) {
            fun mx(x: Float) = if (mirror) 24f - x else x
            val pivot = Offset(mx(6.5f) * u, 12.0f * u)
            val angle = if (mirror) -5f else 5f
            rotate(degrees = angle, pivot = pivot) {
                val path = buildBudPath(mirror)
                drawPath(path = path, color = softFill)
                drawPath(path = path, color = tint, style = stroke)
                // Cute acoustic speaker vent pill inside the ear tip
                val ventX = if (mirror) (24f - 5.25f) * u else 3.95f * u
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(ventX, 7.25f * u),
                    size = Size(1.3f * u, 2.25f * u),
                    cornerRadius = CornerRadius(0.65f * u, 0.65f * u),
                )
                // Subtle dot detail near the bottom tip of the stem
                drawCircle(
                    color = tint,
                    radius = 0.62f * u,
                    center = Offset(mx(8.48f) * u, 17.55f * u),
                )
            }
        }

        drawBud(mirror = false)
        drawBud(mirror = true)
    }
}
