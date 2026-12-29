package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PlaybackState
import com.example.data.Song
import com.example.data.formatDuration
import com.example.ui.RootDestination
import com.example.ui.theme.AdaptiveButton as InkletButton
import com.example.ui.theme.AdaptiveCard as InkletCard
import com.example.ui.theme.AdaptiveCircularProgressIndicator as InkletCircularProgressIndicator
import com.example.ui.theme.AdaptiveDivider as InkletDivider
import com.example.ui.theme.AdaptiveIconButton as InkletIconButton
import com.example.ui.theme.AdaptiveLinearProgressIndicator as InkletLinearProgressIndicator
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioButtonInkScope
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
import com.example.ui.theme.LocalOverlayBlurHazeState
import com.example.ui.theme.LocalOverlayLiquidState
import com.example.ui.theme.NothingHaptics
import com.example.ui.theme.NothingMotion
import com.example.ui.theme.NothingRed
import com.example.ui.theme.adaptiveBorder as inkletBorder
import com.example.ui.theme.adaptiveDecoration as inkletDecoration
import com.example.ui.theme.adaptiveSurface as inkletSurface
import com.example.ui.theme.nothingSurface
import com.example.ui.theme.blurGlassSurface
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidSquish
import com.example.ui.theme.liquidTouchPointTracker
import com.example.ui.theme.rememberLiquidPressProgress
import com.example.ui.theme.rememberLiquidSurfacePhase
import dev.ggoggam.inklet.InkletDecoration
import dev.ggoggam.inklet.material3.InkletVariant
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun InkCoverArt(
    uri: Uri?,
    contentDescription: String,
    seed: Int,
    round: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AuxioRadius.md,
    drawStaticTonearm: Boolean = true,
) {
    val style = LocalAppVisualStyle.current
    val isClean = style != AppVisualStyle.INKLET
    val shape =
        if (round) CircleShape
        else RoundedCornerShape(if (isClean && cornerRadius == AuxioRadius.lg) 28.dp else cornerRadius)
    val ink =
        if (style == AppVisualStyle.INKLET && round) MaterialTheme.colorScheme.onBackground
        else MaterialTheme.colorScheme.outline
    val surface =
        if (isClean) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant
    val context = LocalContext.current

    val d = com.example.ui.theme.LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
    val isDark = d >= 0.5f
    Box(
        modifier =
            when (style) {
                AppVisualStyle.NOTHING_OS -> {
                    modifier
                        .clip(shape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                }
                AppVisualStyle.BLUR_THEME -> {
                    modifier
                        .clip(shape)
                        .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                }
                AppVisualStyle.LIQUID_GLASS -> {
                    modifier.clip(shape)
                }
                AppVisualStyle.MATERIAL3 -> {
                    modifier
                        .shadow(elevation = if (cornerRadius >= AuxioRadius.lg) 6.dp else 1.dp, shape = shape)
                        .clip(shape)
                }
                AppVisualStyle.INKLET -> {
                    if (round) {
                        // Round vinyl discs float freely on the paper/chalkboard with no square enclosing box
                        modifier.clip(CircleShape)
                    } else {
                        modifier
                            .inkletSurface(
                                containerColor = surface,
                                ink = ink,
                                cornerRadius = cornerRadius,
                                seed = seed,
                            )
                            .padding(AuxioSpace.xs)
                            .clip(shape)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (uri != null) {
            val imageRequest =
                remember(context, uri) {
                    ImageRequest.Builder(context)
                        .data(uri)
                        .crossfade(true)
                        .build()
                }
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    SketchedVinylGlyph(
                        seed = seed,
                        ink = ink,
                        drawStaticTonearm = drawStaticTonearm,
                    )
                },
                error = {
                    SketchedVinylGlyph(
                        seed = seed,
                        ink = ink,
                        drawStaticTonearm = drawStaticTonearm,
                    )
                },
            )
        } else {
            SketchedVinylGlyph(
                seed = seed,
                ink = ink,
                drawStaticTonearm = drawStaticTonearm,
            )
        }
    }
}

/**
 * Hand-drawn ink vinyl record placeholder in Inklet mode, or clean tonal M3 MusicNote badge in M3 mode.
 */
@Composable
fun SketchedVinylGlyph(
    seed: Int,
    ink: Color,
    modifier: Modifier = Modifier,
    drawStaticTonearm: Boolean = true,
) {
    if (LocalAppVisualStyle.current == AppVisualStyle.NOTHING_OS) {
        val surface = MaterialTheme.colorScheme.surfaceVariant
        val mono = MaterialTheme.colorScheme.onSurface
        val outline = MaterialTheme.colorScheme.outline
        Box(
            modifier = modifier.fillMaxSize().background(surface),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = minOf(size.width, size.height) * 0.40f
                drawCircle(
                    color = outline,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = outline.copy(alpha = 0.55f),
                    radius = r * 0.62f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = mono,
                    radius = r * 0.22f,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = NothingRed,
                    radius = (r * 0.09f).coerceAtLeast(2.dp.toPx()),
                    center = Offset(cx + r * 0.54f, cy - r * 0.54f),
                )
            }
        }
        return
    }
    if (LocalAppVisualStyle.current == AppVisualStyle.LIQUID_GLASS) {
        val d = com.example.ui.theme.LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
        val bgTop = androidx.compose.ui.graphics.lerp(Color(0xFFE5E5EA), Color(0xFF2C2C2E), d)
        val bgBottom = androidx.compose.ui.graphics.lerp(Color(0xFFD1D1D6), Color(0xFF1C1C1E), d)
        val glyphColor = androidx.compose.ui.graphics.lerp(Color(0x553C3C43), Color(0x66FFFFFF), d)
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(bgTop, bgBottom)),
                    ),
            contentAlignment = Alignment.Center,
        ) {
            AuxioThemedIcon(
                icon = AuxioIcon.MusicNote,
                contentDescription = null,
                tint = glyphColor,
                modifier = Modifier.fillMaxSize(0.42f),
            )
        }
        return
    }
    if (LocalAppVisualStyle.current != AppVisualStyle.INKLET) {
        val primary = MaterialTheme.colorScheme.primary
        val primaryContainer = MaterialTheme.colorScheme.primaryContainer
        val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
        val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
        val surface = MaterialTheme.colorScheme.surface
        Canvas(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(
                        brush =
                            androidx.compose.ui.graphics.Brush.radialGradient(
                                colors = listOf(primaryContainer, tertiaryContainer.copy(alpha = 0.85f)),
                            ),
                    ),
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * 0.46f
            // Subtle minimal vinyl grooves
            drawCircle(
                color = onPrimaryContainer.copy(alpha = 0.10f),
                radius = r * 0.84f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = onPrimaryContainer.copy(alpha = 0.14f),
                radius = r * 0.66f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = onPrimaryContainer.copy(alpha = 0.10f),
                radius = r * 0.48f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
            // Soft diagonal light sheen arcs
            drawArc(
                color = surface.copy(alpha = 0.22f),
                startAngle = -145f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(cx - r * 0.78f, cy - r * 0.78f),
                size = androidx.compose.ui.geometry.Size(r * 1.56f, r * 1.56f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = surface.copy(alpha = 0.16f),
                startAngle = 35f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(cx - r * 0.78f, cy - r * 0.78f),
                size = androidx.compose.ui.geometry.Size(r * 1.56f, r * 1.56f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
            // Clean minimal center label & spindle dot
            drawCircle(
                color = primary.copy(alpha = 0.88f),
                radius = r * 0.26f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = surface.copy(alpha = 0.92f),
                radius = r * 0.08f,
                center = Offset(cx, cy),
            )
        }
        return
    }
    val onBg = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background
    Canvas(
        modifier =
            modifier
                .fillMaxSize()
                .padding(if (drawStaticTonearm) AuxioSpace.xs else 0.dp),
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(size.width, size.height) * (if (drawStaticTonearm) 0.44f else 0.47f)
        val chalk = if (drawStaticTonearm) ink else onBg

        // Subtle filled vinyl matte base so grooves feel tactile on chalkboard & paper
        drawCircle(
            color = onBg.copy(alpha = if (drawStaticTonearm) 0.04f else 0.06f),
            radius = radius,
            center = Offset(cx, cy),
        )

        // Outer rim drawn boldly with crisp chalk stroke
        drawCircle(
            color = chalk.copy(alpha = 0.86f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = (if (drawStaticTonearm) 1.5.dp else 2.dp).toPx(), cap = StrokeCap.Round),
        )

        // Crisp concentric micro-grooves
        val grooveRatios =
            if (drawStaticTonearm) floatArrayOf(0.76f, 0.56f)
            else floatArrayOf(0.88f, 0.78f, 0.68f, 0.58f, 0.48f, 0.39f)
        grooveRatios.forEachIndexed { i, ratio ->
            val alpha =
                if (drawStaticTonearm) 0.48f - i * 0.1f
                else if (i % 2 == 0) 0.42f else 0.22f
            drawCircle(
                color = chalk.copy(alpha = alpha),
                radius = radius * ratio,
                center = Offset(cx, cy),
                style = Stroke(width = (if (i == 0 && !drawStaticTonearm) 1.2.dp else 0.9.dp).toPx()),
            )
        }

        // Tactile diagonal chalk sheen arcs that rotate with the disc
        if (!drawStaticTonearm) {
            val sheenR = radius * 0.73f
            drawArc(
                color = chalk.copy(alpha = 0.58f),
                startAngle = -142f,
                sweepAngle = 48f,
                useCenter = false,
                topLeft = Offset(cx - sheenR, cy - sheenR),
                size = Size(sheenR * 2f, sheenR * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = chalk.copy(alpha = 0.34f),
                startAngle = 36f,
                sweepAngle = 38f,
                useCenter = false,
                topLeft = Offset(cx - sheenR, cy - sheenR),
                size = Size(sheenR * 2f, sheenR * 2f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
            )
            // Inner broken label accent
            val innerR = radius * 0.62f
            drawArc(
                color = chalk.copy(alpha = 0.4f),
                startAngle = 15f,
                sweepAngle = 24f,
                useCenter = false,
                topLeft = Offset(cx - innerR, cy - innerR),
                size = Size(innerR * 2f, innerR * 2f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Sculpted center paper/chalk record label
        val labelR = radius * (if (drawStaticTonearm) 0.25f else 0.27f)
        drawCircle(
            color = onBg.copy(alpha = if (drawStaticTonearm) 0.14f else 0.92f),
            radius = labelR,
            center = Offset(cx, cy),
        )
        if (!drawStaticTonearm) {
            // Hand-drawn inner label ring & subtle editorial tick marks
            drawCircle(
                color = bg.copy(alpha = 0.55f),
                radius = labelR * 0.72f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
            val tickAngle = ((seed % 12) * 30f).toDouble()
            val tRad = Math.toRadians(tickAngle)
            drawLine(
                color = bg.copy(alpha = 0.7f),
                start = Offset(cx + cos(tRad).toFloat() * labelR * 0.34f, cy + sin(tRad).toFloat() * labelR * 0.34f),
                end = Offset(cx + cos(tRad).toFloat() * labelR * 0.6f, cy + sin(tRad).toFloat() * labelR * 0.6f),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        } else {
            drawCircle(
                color = chalk,
                radius = labelR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4.dp.toPx()),
            )
        }

        // Spindle cutout hole
        drawCircle(
            color = if (drawStaticTonearm) chalk else bg,
            radius = (radius * 0.065f).coerceAtLeast(2.2.dp.toPx()),
            center = Offset(cx, cy),
        )

        // Small static tonearm hint strictly for compact list thumbnails
        if (drawStaticTonearm) {
            val angle = ((seed % 7) * 0.04f) - 0.55f
            val armStart = Offset(cx + radius * 0.85f, cy - radius * 0.75f)
            val armEnd = Offset(cx + cos(angle) * radius * 0.35f, cy - sin(angle) * radius * 0.1f)
            drawLine(color = chalk, start = armStart, end = armEnd, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/**
 * Hand-drawn ink empty/permission/error illustrations rendered with Canvas.
 */
@Composable
fun InkEmptyIllustration(
    modifier: Modifier = Modifier,
    seed: Int = 42,
) {
    when (LocalAppVisualStyle.current) {
        AppVisualStyle.BLUR_THEME -> {
            Box(
                modifier =
                    modifier
                        .size(104.dp)
                        .blurGlassSurface(
                            shape = CircleShape,
                            tier = BlurSurfaceTier.ELEVATED,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(46.dp),
                )
            }
            return
        }
        AppVisualStyle.LIQUID_GLASS -> {
            Box(
                modifier =
                    modifier
                        .size(104.dp)
                        .liquidGlass(shape = CircleShape, preset = LiquidGlassPreset.DROPLENS),
                contentAlignment = Alignment.Center,
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
            }
            return
        }
        AppVisualStyle.MATERIAL3 -> {
            Surface(
                modifier = modifier.size(104.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                tonalElevation = 2.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.LibraryMusic,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
            return
        }
        AppVisualStyle.NOTHING_OS -> {
            Box(
                modifier =
                    modifier
                        .size(104.dp)
                        .nothingSurface(
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.surface,
                            borderColor = MaterialTheme.colorScheme.outline,
                            borderWidth = 1.dp,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(42.dp),
                )
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NothingRed),
                )
            }
            return
        }
        AppVisualStyle.INKLET -> Unit
    }
    val ink = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.size(120.dp)) {
        val w = size.width
        val h = size.height
        val mainStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val softStroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)

        // Open sketchbook / sheet outline
        val pageRectTop = h * 0.22f
        val pageRectBottom = h * 0.82f
        drawRect(
            color = ink,
            topLeft = Offset(w * 0.16f, pageRectTop),
            size = Size(w * 0.68f, pageRectBottom - pageRectTop),
            style = mainStroke,
        )
        // Ruled staff lines
        for (i in 0..3) {
            val y = h * (0.36f + i * 0.09f)
            drawLine(
                color = ink.copy(alpha = 0.4f),
                start = Offset(w * 0.24f, y),
                end = Offset(w * 0.76f, y),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        // Eighth note drawn on the staff
        val noteX = w * 0.44f
        val noteY = h * 0.54f
        drawCircle(color = ink, radius = w * 0.06f, center = Offset(noteX, noteY))
        drawLine(
            color = ink,
            start = Offset(noteX + w * 0.055f, noteY),
            end = Offset(noteX + w * 0.055f, noteY - h * 0.22f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        val flag =
            Path().apply {
                moveTo(noteX + w * 0.055f, noteY - h * 0.22f)
                quadraticTo(
                    noteX + w * 0.19f,
                    noteY - h * 0.17f,
                    noteX + w * 0.16f,
                    noteY - h * 0.07f,
                )
            }
        drawPath(flag, color = ink, style = mainStroke)

        // Decorative pencil hatch lines around corner
        val offset = (seed % 3) * 2f
        drawLine(
            color = ink.copy(alpha = 0.35f),
            start = Offset(w * 0.1f, pageRectTop - 4.dp.toPx() + offset),
            end = Offset(w * 0.2f, pageRectTop - 10.dp.toPx() + offset),
            strokeWidth = softStroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun InkStateMessage(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isLoading: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(AuxioSpace.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        if (isLoading) {
            InkletCircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                seed = 77,
            )
        } else {
            InkEmptyIllustration(seed = title.hashCode())
        }
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }
        if (description.isNotBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            AuxioButtonInkScope {
                InkletButton(
                    onClick = onAction,
                    variant = InkletVariant.Solid,
                    cornerRadius = AuxioRadius.md,
                    modifier = Modifier.testTag("state_action_button"),
                    seed = actionLabel.hashCode(),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun AuxioTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showBack: Boolean = false,
    showBrandMark: Boolean = false,
    borderlessInkletBack: Boolean = false,
    blurHazeStateOverride: dev.chrisbanes.haze.HazeState? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    val style = LocalAppVisualStyle.current
    val isClean = style != AppVisualStyle.INKLET
    val isBlur = style == AppVisualStyle.BLUR_THEME
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isNothing = style == AppVisualStyle.NOTHING_OS
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm)
                .then(
                    when {
                        isNothing -> {
                            Modifier
                                .nothingSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    borderWidth = 1.dp,
                                )
                                .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm)
                        }
                        isBlur -> {
                            Modifier
                                .blurGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    tier = BlurSurfaceTier.BAR,
                                    hazeStateOverride = blurHazeStateOverride,
                                )
                                .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm)
                        }
                        isLiquid -> {
                            Modifier
                                .liquidGlass(
                                    shape = RoundedCornerShape(26.dp),
                                    preset = LiquidGlassPreset.BAR,
                                )
                                .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm)
                        }
                        else -> Modifier
                    },
                ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            if (showBack && onBack != null) {
                when (style) {
                    AppVisualStyle.NOTHING_OS,
                    AppVisualStyle.BLUR_THEME,
                    AppVisualStyle.LIQUID_GLASS -> {
                        InkletIconButton(
                            onClick = onBack,
                            variant = InkletVariant.Outline,
                            modifier = Modifier.testTag("topbar_back_button"),
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    AppVisualStyle.MATERIAL3 -> {
                        FilledTonalIconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("topbar_back_button"),
                        ) {
                            AuxioThemedIcon(
                                icon = AuxioIcon.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    }
                    AppVisualStyle.INKLET -> {
                        if (borderlessInkletBack) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(48.dp).testTag("topbar_back_button"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        } else {
                            InkletIconButton(
                                onClick = onBack,
                                variant = InkletVariant.Outline,
                                modifier = Modifier.testTag("topbar_back_button"),
                                seed = 11,
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                }
            } else if (showBrandMark) {
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                androidx.compose.foundation.Image(
                    painter =
                        androidx.compose.ui.res.painterResource(
                            if (isDark) R.drawable.auxio_ink_icon_dark
                            else R.drawable.auxio_ink_icon_art_1798451257212,
                        ),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(36.dp).clip(CircleShape),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        if (!showBack && !isClean) {
                            Modifier.inkletDecoration(
                                decoration = InkletDecoration.Underline,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                seed = title.hashCode(),
                            )
                        } else {
                            Modifier
                        },
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            actions()
        }
        if (!isClean) {
            Spacer(modifier = Modifier.height(AuxioSpace.xs))
            InkletDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                seed = title.hashCode() + 3,
            )
        }
    }
}

@Composable
fun SongCardRow(
    song: Song,
    isCurrent: Boolean,
    roundCovers: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIndex: Int? = null,
    isPlaying: Boolean = false,
) {
    val style = LocalAppVisualStyle.current
    val isM3 = style == AppVisualStyle.MATERIAL3
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val seed = remember(song.id) { song.id.hashCode() }
    val ink =
        if (isCurrent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    val container =
        if (isCurrent) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            if (isM3) Color.Transparent else MaterialTheme.colorScheme.surface
        }

    if (isLiquid) {
        val view = LocalView.current
        val rowShape = remember { RoundedCornerShape(22.dp) }
        val rowInteraction = remember { MutableInteractionSource() }
        val rowPress = rememberLiquidPressProgress(rowInteraction)
        var focalPoint by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val currentTint =
            if (isDark) Color(0x24FFFFFF) else Color(0x2CFFFFFF)
        Row(
            modifier =
                modifier
                    .fillMaxWidth()
                    .liquidTouchPointTracker { focalPoint = it }
                    .liquidSquish(
                        pressProgress = { rowPress.value },
                        amplitude = 0.025f,
                        tiltFocal = { focalPoint },
                        tiltDegrees = 0f,
                    )
                    .liquidGlass(
                        shape = rowShape,
                        preset = if (isCurrent) LiquidGlassPreset.BAR else LiquidGlassPreset.CARD,
                        tintOverride = if (isCurrent) currentTint else null,
                        pressProgress = { rowPress.value },
                        focalPoint = { focalPoint },
                    )
                    .clickable(
                        interactionSource = rowInteraction,
                        indication = null,
                        onClick = {
                            LiquidGlassHaptics.tap(view)
                            onClick()
                        },
                    )
                    .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.sm)
                    .testTag("song_card_${song.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            if (leadingIndex != null) {
                Text(
                    text = leadingIndex.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                    textAlign = TextAlign.Center,
                )
            } else {
                InkCoverArt(
                    uri = song.albumArtUri,
                    contentDescription = song.album,
                    seed = seed,
                    round = roundCovers,
                    modifier = Modifier.size(48.dp),
                    cornerRadius = 14.dp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCurrent) {
                ChalkMiniEqualizer(isPlaying = isPlaying)
            }
            Text(
                text = formatDuration(song.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("song_more_${song.id}"),
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    if (isM3) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = container,
            contentColor =
                if (isCurrent) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurface,
            modifier = modifier.fillMaxWidth().testTag("song_card_${song.id}"),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
            ) {
                if (leadingIndex != null) {
                    Text(
                        text = leadingIndex.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(24.dp),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    InkCoverArt(
                        uri = song.albumArtUri,
                        contentDescription = song.album,
                        seed = seed,
                        round = roundCovers,
                        modifier = Modifier.size(48.dp),
                        cornerRadius = 12.dp,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            if (isCurrent) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isCurrent) {
                    ChalkMiniEqualizer(isPlaying = isPlaying)
                }
                Text(
                    text = formatDuration(song.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.testTag("song_more_${song.id}"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    InkletCard(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("song_card_${song.id}"),
        onClick = onClick,
        containerColor = container,
        ink = ink,
        cornerRadius = AuxioRadius.md,
        seed = seed,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            if (leadingIndex != null) {
                Text(
                    text = leadingIndex.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                    textAlign = TextAlign.Center,
                )
            } else {
                InkCoverArt(
                    uri = song.albumArtUri,
                    contentDescription = song.album,
                    seed = seed,
                    round = roundCovers,
                    modifier = Modifier.size(48.dp),
                    cornerRadius = AuxioRadius.sm,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCurrent) {
                ChalkMiniEqualizer(isPlaying = isPlaying)
            }
            Text(
                text = formatDuration(song.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("song_more_${song.id}"),
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun MiniPlaybackBar(
    playbackState: PlaybackState,
    roundCovers: Boolean,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppVisualStyle.current
    val overlayLiquidState = LocalOverlayLiquidState.current
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val song = playbackState.currentSong ?: return
    val progress =
        if (playbackState.durationMs > 0L) {
            (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val liquidPhase =
        if (isLiquid) rememberLiquidSurfacePhase(active = playbackState.isPlaying, periodMillis = 2800)
        else null
    val view = LocalView.current
    val miniSwipeX = remember { Animatable(0f) }
    val miniScope = rememberCoroutineScope()
    val miniInteraction = remember { MutableInteractionSource() }
    val miniPress = rememberLiquidPressProgress(miniInteraction)
    var miniFocal by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    val currentOnNext by rememberUpdatedState(onNext)
    val playIconBounce =
        androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (playbackState.isPlaying) 1.06f else 1f,
            animationSpec = LiquidGlassMotion.dropletSpring(),
            label = "mini_play_icon_scale",
        )

    Column(
        modifier =
            when (style) {
                AppVisualStyle.BLUR_THEME -> {
                    val shape = RoundedCornerShape(26.dp)
                    val overlayBlur = LocalOverlayBlurHazeState.current
                    modifier
                        .fillMaxWidth()
                        .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs)
                        .offset { IntOffset(miniSwipeX.value.roundToInt(), 0) }
                        .pointerInput(Unit) {
                            var crossedSnap = false
                            detectHorizontalDragGestures(
                                onDragStart = { crossedSnap = false },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    miniScope.launch {
                                        val limit = 96.dp.toPx()
                                        val nextVal = (miniSwipeX.value + dragAmount * 0.78f).coerceIn(-limit, limit)
                                        if (!crossedSnap && nextVal < -110f) {
                                            crossedSnap = true
                                            BlurHaptics.tick(view)
                                        }
                                        miniSwipeX.snapTo(nextVal)
                                    }
                                },
                                onDragEnd = {
                                    miniScope.launch {
                                        if (miniSwipeX.value < -110f) {
                                            currentOnNext()
                                        }
                                        miniSwipeX.animateTo(0f, BlurMotion.gentleSpring())
                                    }
                                },
                                onDragCancel = {
                                    miniScope.launch {
                                        miniSwipeX.animateTo(0f, BlurMotion.gentleSpring())
                                    }
                                },
                            )
                        }
                        .graphicsLayer {
                            val p = miniPress.value
                            scaleX = 1f - p * 0.02f
                            scaleY = 1f - p * 0.02f
                        }
                        .blurGlassSurface(
                            shape = shape,
                            tier = BlurSurfaceTier.ELEVATED,
                            hazeStateOverride = overlayBlur,
                            interactivePress = miniPress.value,
                        )
                        .clickable(
                            interactionSource = miniInteraction,
                            indication = null,
                            onClick = {
                                BlurHaptics.tap(view)
                                onExpand()
                            },
                        )
                        .testTag("mini_playback_bar")
                }
                AppVisualStyle.LIQUID_GLASS -> {
                    val shape = RoundedCornerShape(30.dp)
                    modifier
                        .fillMaxWidth()
                        .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs)
                        .offset { IntOffset(miniSwipeX.value.roundToInt(), 0) }
                        .liquidTouchPointTracker { miniFocal = it }
                        .pointerInput(Unit) {
                            var crossedSnap = false
                            detectHorizontalDragGestures(
                                onDragStart = { crossedSnap = false },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    miniScope.launch {
                                        val limit = 96.dp.toPx()
                                        val nextVal = (miniSwipeX.value + dragAmount * 0.78f).coerceIn(-limit, limit)
                                        if (!crossedSnap && nextVal < -110f) {
                                            crossedSnap = true
                                            LiquidGlassHaptics.tick(view)
                                        }
                                        miniSwipeX.snapTo(nextVal)
                                    }
                                },
                                onDragEnd = {
                                    miniScope.launch {
                                        if (miniSwipeX.value < -110f) {
                                            LiquidGlassHaptics.snapThreshold(view)
                                            currentOnNext()
                                        }
                                        miniSwipeX.animateTo(
                                            0f,
                                            LiquidGlassMotion.snapReboundSpring(),
                                        )
                                    }
                                },
                                onDragCancel = {
                                    miniScope.launch {
                                        miniSwipeX.animateTo(
                                            0f,
                                            LiquidGlassMotion.snapReboundSpring(),
                                        )
                                    }
                                },
                            )
                        }
                        .graphicsLayer {
                            val dragFrac = (abs(miniSwipeX.value) / 220f).coerceIn(0f, 0.16f)
                            val p = miniPress.value
                            scaleX = 1f + dragFrac * 0.45f + p * 0.035f
                            scaleY = 1f - dragFrac * 0.25f - p * 0.055f
                            if (p > 0.01f) {
                                rotationY = ((miniFocal.x - 0.5f) * 2f) * 2.5f * p
                                rotationX = -((miniFocal.y - 0.5f) * 2f) * 2.5f * p
                                cameraDistance = 14f * density
                            }
                        }
                        .liquidGlass(
                            shape = shape,
                            preset = LiquidGlassPreset.BAR,
                            stateOverride = overlayLiquidState,
                            pressProgress = {
                                val dragFrac = (abs(miniSwipeX.value) / 140f).coerceIn(0f, 1.25f)
                                maxOf(miniPress.value, dragFrac)
                            },
                            fluidPhase = liquidPhase?.let { s -> { s.value } },
                            focalPoint = { miniFocal },
                        )
                        .clickable(
                            interactionSource = miniInteraction,
                            indication = null,
                            onClick = {
                                LiquidGlassHaptics.tap(view)
                                onExpand()
                            },
                        )
                        .testTag("mini_playback_bar")
                }
                AppVisualStyle.NOTHING_OS -> {
                    val shape = RoundedCornerShape(22.dp)
                    modifier
                        .fillMaxWidth()
                        .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs)
                        .offset { IntOffset(miniSwipeX.value.roundToInt(), 0) }
                        .pointerInput(Unit) {
                            var crossedSnap = false
                            detectHorizontalDragGestures(
                                onDragStart = { crossedSnap = false },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    miniScope.launch {
                                        val limit = 96.dp.toPx()
                                        val nextVal = (miniSwipeX.value + dragAmount * 0.78f).coerceIn(-limit, limit)
                                        if (!crossedSnap && nextVal < -110f) {
                                            crossedSnap = true
                                            NothingHaptics.tick(view)
                                        }
                                        miniSwipeX.snapTo(nextVal)
                                    }
                                },
                                onDragEnd = {
                                    miniScope.launch {
                                        if (miniSwipeX.value < -110f) {
                                            currentOnNext()
                                        }
                                        miniSwipeX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f))
                                    }
                                },
                                onDragCancel = {
                                    miniScope.launch {
                                        miniSwipeX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f))
                                    }
                                },
                            )
                        }
                        .nothingSurface(
                            shape = shape,
                            containerColor = MaterialTheme.colorScheme.surface,
                            borderColor = MaterialTheme.colorScheme.outline,
                            borderWidth = 1.dp,
                        )
                        .clickable(
                            interactionSource = miniInteraction,
                            indication = null,
                            onClick = {
                                NothingHaptics.click(view)
                                onExpand()
                            },
                        )
                        .testTag("mini_playback_bar")
                }
                AppVisualStyle.MATERIAL3 -> {
                    modifier
                        .fillMaxWidth()
                        .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs)
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(onClick = onExpand)
                        .testTag("mini_playback_bar")
                }
                AppVisualStyle.INKLET -> {
                    modifier
                        .fillMaxWidth()
                        .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs)
                        .inkletSurface(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ink = MaterialTheme.colorScheme.outline,
                            cornerRadius = AuxioRadius.md,
                            seed = 9001,
                        )
                        .clip(RoundedCornerShape(AuxioRadius.md))
                        .clickable(onClick = onExpand)
                        .testTag("mini_playback_bar")
                }
            },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            InkCoverArt(
                uri = song.albumArtUri,
                contentDescription = song.album,
                seed = song.id.hashCode(),
                round = roundCovers,
                modifier = Modifier.size(44.dp).aspectRatio(1f),
                cornerRadius = AuxioRadius.sm,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ChalkMiniEqualizer(isPlaying = playbackState.isPlaying)
            InkletIconButton(
                onClick = onTogglePlay,
                variant = InkletVariant.Solid,
                modifier = Modifier.testTag("mini_play_pause_button"),
                seed = 9002,
            ) {
                AuxioThemedIcon(
                    icon = if (playbackState.isPlaying) AuxioIcon.Pause else AuxioIcon.Play,
                    contentDescription =
                        stringResource(
                            if (playbackState.isPlaying) R.string.cd_pause else R.string.lbl_play,
                        ),
                    tint = if (isLiquid) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                    modifier =
                        Modifier.graphicsLayer {
                            val b = playIconBounce.value
                            scaleX = b
                            scaleY = b
                        },
                )
            }
            InkletIconButton(
                onClick = onNext,
                variant = InkletVariant.Outline,
                modifier = Modifier.testTag("mini_next_button"),
                seed = 9004,
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        InkletLinearProgressIndicator(
            progress = { progress },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuxioSpace.sm)
                    .height(if (isLiquid || style == AppVisualStyle.NOTHING_OS) 4.dp else 8.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            seed = 9003,
        )
        Spacer(modifier = Modifier.height(AuxioSpace.xs))
    }
}

@Composable
fun AuxioBottomBar(
    selected: RootDestination,
    onSelect: (RootDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.xs),
    ) {
        InkletDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            seed = 8001,
        )
        Spacer(modifier = Modifier.height(AuxioSpace.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            BottomNavItem(
                label = stringResource(R.string.nav_library),
                icon = AuxioIcon.LibraryMusic,
                selected = selected == RootDestination.LIBRARY,
                onClick = { onSelect(RootDestination.LIBRARY) },
                modifier = Modifier.weight(1f).testTag("nav_library"),
                seed = 8101,
            )
            BottomNavItem(
                label = stringResource(R.string.lbl_search),
                icon = AuxioIcon.Search,
                selected = selected == RootDestination.SEARCH,
                onClick = { onSelect(RootDestination.SEARCH) },
                modifier = Modifier.weight(1f).testTag("nav_search"),
                seed = 8102,
            )
            BottomNavItem(
                label = stringResource(R.string.lbl_settings),
                icon = AuxioIcon.Settings,
                selected = selected == RootDestination.SETTINGS,
                onClick = { onSelect(RootDestination.SETTINGS) },
                modifier = Modifier.weight(1f).testTag("nav_settings"),
                seed = 8103,
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: AuxioIcon,
    selected: Boolean,
    onClick: () -> Unit,
    seed: Int,
    modifier: Modifier = Modifier,
) {
    val contentColor =
        if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    Box(
        modifier =
            modifier
                .height(48.dp)
                .then(
                    if (selected) {
                        Modifier.inkletSurface(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ink = MaterialTheme.colorScheme.outline,
                            cornerRadius = AuxioRadius.md,
                            seed = seed,
                        )
                    } else {
                        Modifier.inkletBorder(
                            color = Color.Transparent,
                            cornerRadius = AuxioRadius.md,
                            seed = seed,
                        )
                    },
                )
                .clip(RoundedCornerShape(AuxioRadius.md))
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
            modifier = Modifier.padding(horizontal = AuxioSpace.sm),
        ) {
            AuxioThemedIcon(
                icon = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
