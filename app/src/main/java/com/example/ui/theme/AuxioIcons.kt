package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sketchy.library.icons.Icon as SketchyGlyph
import com.sketchy.library.icons.IconStyle as SketchyStyle
import com.sketchy.library.icons.SketchyIcon
import io.github.hlcaptain.symbols.material.Filled
import io.github.hlcaptain.symbols.material.Icons as MaterialSymbolIcons
import io.github.hlcaptain.symbols.material.Rounded
import io.github.hlcaptain.symbols.material.rounded.vectors.Add
import io.github.hlcaptain.symbols.material.rounded.vectors.ArrowBack
import io.github.hlcaptain.symbols.material.rounded.vectors.Check
import io.github.hlcaptain.symbols.material.rounded.vectors.ChevronRight
import io.github.hlcaptain.symbols.material.rounded.vectors.Close
import io.github.hlcaptain.symbols.material.rounded.vectors.DarkMode
import io.github.hlcaptain.symbols.material.rounded.vectors.Delete
import io.github.hlcaptain.symbols.material.rounded.vectors.DeleteSweep
import io.github.hlcaptain.symbols.material.rounded.vectors.DragHandle
import io.github.hlcaptain.symbols.material.rounded.vectors.Edit
import io.github.hlcaptain.symbols.material.rounded.vectors.Equalizer
import io.github.hlcaptain.symbols.material.rounded.vectors.Favorite
import io.github.hlcaptain.symbols.material.rounded.vectors.GraphicEq
import io.github.hlcaptain.symbols.material.rounded.vectors.Info
import io.github.hlcaptain.symbols.material.rounded.vectors.LibraryMusic
import io.github.hlcaptain.symbols.material.rounded.vectors.LightMode
import io.github.hlcaptain.symbols.material.rounded.vectors.MoreVert
import io.github.hlcaptain.symbols.material.rounded.vectors.MusicNote
import io.github.hlcaptain.symbols.material.rounded.vectors.Palette
import io.github.hlcaptain.symbols.material.rounded.vectors.Pause
import io.github.hlcaptain.symbols.material.rounded.vectors.PlayArrow
import io.github.hlcaptain.symbols.material.rounded.vectors.PlaylistAdd
import io.github.hlcaptain.symbols.material.rounded.vectors.QueueMusic
import io.github.hlcaptain.symbols.material.rounded.vectors.Refresh
import io.github.hlcaptain.symbols.material.rounded.vectors.Repeat
import io.github.hlcaptain.symbols.material.rounded.vectors.RepeatOne
import io.github.hlcaptain.symbols.material.rounded.vectors.Search
import io.github.hlcaptain.symbols.material.rounded.vectors.Settings
import io.github.hlcaptain.symbols.material.rounded.vectors.Share
import io.github.hlcaptain.symbols.material.rounded.vectors.Shuffle
import io.github.hlcaptain.symbols.material.rounded.vectors.SkipNext
import io.github.hlcaptain.symbols.material.rounded.vectors.SkipPrevious
import io.github.hlcaptain.symbols.material.rounded.vectors.Sort
import io.github.hlcaptain.symbols.material.rounded.vectors.Timer
import io.github.hlcaptain.symbols.material.rounded.vectors.Tune
import io.github.hlcaptain.symbols.material.rounded.vectors.VolumeDown
import io.github.hlcaptain.symbols.material.rounded.vectors.VolumeUp
import io.github.thelacspace.lucide.LocalLucideIconConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Four strictly independent theme-specific icon systems:
 * - [AppVisualStyle.INKLET]: Hand-drawn Sketchy (`io.github.ali0092:sketchy`) + matching hand-inked audio glyphs.
 * - [AppVisualStyle.MATERIAL3]: Official Google Material Symbols Rounded (`io.github.hlcaptain:symbols-material-vectors-rounded`).
 * - [AppVisualStyle.LIQUID_GLASS]: Clean linear Lucide geometry (`io.github.thelacspace:lucide-compose` config).
 * - [AppVisualStyle.BLUR_THEME]: Multi-weight Phosphor Icons (`Thin`, `Light`, `Regular`, `Bold`, `Fill`, `Duotone`).
 */
enum class AuxioIcon {
    Add,
    ArrowBack,
    Check,
    ChevronRight,
    Close,
    DarkMode,
    Delete,
    DeleteSweep,
    DragHandle,
    Edit,
    Equalizer,
    Favorite,
    FavoriteBorder,
    GraphicEq,
    Info,
    LibraryMusic,
    LightMode,
    MoreVert,
    MusicNote,
    Palette,
    Pause,
    Play,
    PlaylistAdd,
    QueueMusic,
    Refresh,
    Repeat,
    RepeatOne,
    Search,
    Settings,
    Share,
    Shuffle,
    SkipNext,
    SkipPrevious,
    Sort,
    Timer,
    Tune,
    VolumeDown,
    VolumeUp,
}

@Composable
fun AuxioThemedIcon(
    icon: AuxioIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val style = LocalAppVisualStyle.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val autoMirror =
        icon == AuxioIcon.ArrowBack ||
            icon == AuxioIcon.ChevronRight ||
            icon == AuxioIcon.PlaylistAdd ||
            icon == AuxioIcon.QueueMusic
    val mirrorModifier =
        if (autoMirror && isRtl) {
            Modifier.graphicsLayer { scaleX = -1f }
        } else {
            Modifier
        }
    val semanticMod =
        if (contentDescription != null) {
            Modifier.semantics {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        } else {
            Modifier
        }

    when (style) {
        AppVisualStyle.BLUR_THEME -> {
            BlurPhosphorIconImpl(
                icon = icon,
                contentDescription = contentDescription,
                modifier = modifier.then(mirrorModifier).then(semanticMod),
                tint = tint,
            )
        }
        AppVisualStyle.INKLET -> {
            InkletSketchyIconImpl(
                icon = icon,
                contentDescription = contentDescription,
                modifier = modifier.then(mirrorModifier).then(semanticMod),
                tint = tint,
            )
        }
        AppVisualStyle.MATERIAL3 -> {
            val vector =
                when (icon) {
                    AuxioIcon.Add -> MaterialSymbolIcons.Rounded.Add
                    AuxioIcon.ArrowBack -> MaterialSymbolIcons.Rounded.ArrowBack
                    AuxioIcon.Check -> MaterialSymbolIcons.Rounded.Check
                    AuxioIcon.ChevronRight -> MaterialSymbolIcons.Rounded.ChevronRight
                    AuxioIcon.Close -> MaterialSymbolIcons.Rounded.Close
                    AuxioIcon.DarkMode -> MaterialSymbolIcons.Rounded.DarkMode
                    AuxioIcon.Delete -> MaterialSymbolIcons.Rounded.Delete
                    AuxioIcon.DeleteSweep -> MaterialSymbolIcons.Rounded.DeleteSweep
                    AuxioIcon.DragHandle -> MaterialSymbolIcons.Rounded.DragHandle
                    AuxioIcon.Edit -> MaterialSymbolIcons.Rounded.Edit
                    AuxioIcon.Equalizer -> MaterialSymbolIcons.Rounded.Equalizer
                    AuxioIcon.Favorite -> MaterialSymbolIcons.Rounded.Filled.Favorite
                    AuxioIcon.FavoriteBorder -> MaterialSymbolIcons.Rounded.Favorite
                    AuxioIcon.GraphicEq -> MaterialSymbolIcons.Rounded.GraphicEq
                    AuxioIcon.Info -> MaterialSymbolIcons.Rounded.Info
                    AuxioIcon.LibraryMusic -> MaterialSymbolIcons.Rounded.LibraryMusic
                    AuxioIcon.LightMode -> MaterialSymbolIcons.Rounded.LightMode
                    AuxioIcon.MoreVert -> MaterialSymbolIcons.Rounded.MoreVert
                    AuxioIcon.MusicNote -> MaterialSymbolIcons.Rounded.MusicNote
                    AuxioIcon.Palette -> MaterialSymbolIcons.Rounded.Palette
                    AuxioIcon.Pause -> MaterialSymbolIcons.Rounded.Filled.Pause
                    AuxioIcon.Play -> MaterialSymbolIcons.Rounded.Filled.PlayArrow
                    AuxioIcon.PlaylistAdd -> MaterialSymbolIcons.Rounded.PlaylistAdd
                    AuxioIcon.QueueMusic -> MaterialSymbolIcons.Rounded.QueueMusic
                    AuxioIcon.Refresh -> MaterialSymbolIcons.Rounded.Refresh
                    AuxioIcon.Repeat -> MaterialSymbolIcons.Rounded.Repeat
                    AuxioIcon.RepeatOne -> MaterialSymbolIcons.Rounded.RepeatOne
                    AuxioIcon.Search -> MaterialSymbolIcons.Rounded.Search
                    AuxioIcon.Settings -> MaterialSymbolIcons.Rounded.Settings
                    AuxioIcon.Share -> MaterialSymbolIcons.Rounded.Share
                    AuxioIcon.Shuffle -> MaterialSymbolIcons.Rounded.Shuffle
                    AuxioIcon.SkipNext -> MaterialSymbolIcons.Rounded.SkipNext
                    AuxioIcon.SkipPrevious -> MaterialSymbolIcons.Rounded.SkipPrevious
                    AuxioIcon.Sort -> MaterialSymbolIcons.Rounded.Sort
                    AuxioIcon.Timer -> MaterialSymbolIcons.Rounded.Timer
                    AuxioIcon.Tune -> MaterialSymbolIcons.Rounded.Tune
                    AuxioIcon.VolumeDown -> MaterialSymbolIcons.Rounded.VolumeDown
                    AuxioIcon.VolumeUp -> MaterialSymbolIcons.Rounded.VolumeUp
                }
            Icon(
                imageVector = vector,
                contentDescription = contentDescription,
                modifier = modifier.then(mirrorModifier),
                tint = tint,
            )
        }
        AppVisualStyle.LIQUID_GLASS -> {
            val lucideStroke = LocalLucideIconConfig.current.strokeWidth
            Canvas(
                modifier = modifier.size(24.dp).then(mirrorModifier).then(semanticMod),
            ) {
                drawLinearGeometricIcon(
                    icon = icon,
                    tint = tint,
                    strokeWidthDp = lucideStroke.coerceIn(1.35f, 2.2f),
                    filledAccent = icon == AuxioIcon.Favorite,
                )
            }
        }
    }
}

@Composable
private fun InkletSketchyIconImpl(
    icon: AuxioIcon,
    contentDescription: String?,
    modifier: Modifier,
    tint: Color,
) {
    val mapped: Pair<SketchyGlyph, SketchyStyle>? =
        when (icon) {
            AuxioIcon.Search -> SketchyGlyph.Search to SketchyStyle.Default
            AuxioIcon.Settings -> SketchyGlyph.Settings to SketchyStyle.Default
            AuxioIcon.Add -> SketchyGlyph.Plus to SketchyStyle.Default
            AuxioIcon.Close -> SketchyGlyph.Close to SketchyStyle.Default
            AuxioIcon.Check -> SketchyGlyph.Check to SketchyStyle.Default
            AuxioIcon.ArrowBack -> SketchyGlyph.ArrowLeft to SketchyStyle.Default
            AuxioIcon.ChevronRight -> SketchyGlyph.ChevronRight to SketchyStyle.Default
            AuxioIcon.Play -> SketchyGlyph.Play to SketchyStyle.Filled
            AuxioIcon.Pause -> SketchyGlyph.Pause to SketchyStyle.Filled
            AuxioIcon.Favorite -> SketchyGlyph.Heart to SketchyStyle.Filled
            AuxioIcon.FavoriteBorder -> SketchyGlyph.Heart to SketchyStyle.Outlined
            AuxioIcon.Sort -> SketchyGlyph.Sort to SketchyStyle.Default
            AuxioIcon.Refresh -> SketchyGlyph.Refresh to SketchyStyle.Default
            AuxioIcon.Edit -> SketchyGlyph.Edit to SketchyStyle.Default
            AuxioIcon.Delete -> SketchyGlyph.Trash to SketchyStyle.Default
            AuxioIcon.MoreVert -> SketchyGlyph.More to SketchyStyle.Default
            AuxioIcon.Info -> SketchyGlyph.Info to SketchyStyle.Default
            AuxioIcon.Timer -> SketchyGlyph.Clock to SketchyStyle.Default
            AuxioIcon.DarkMode -> SketchyGlyph.Moon to SketchyStyle.Default
            AuxioIcon.LightMode -> SketchyGlyph.Sun to SketchyStyle.Default
            AuxioIcon.VolumeUp, AuxioIcon.VolumeDown -> SketchyGlyph.Volume to SketchyStyle.Default
            else -> null
        }

    if (mapped != null) {
        SketchyIcon(
            icon = mapped.first,
            style = mapped.second,
            tint = tint,
            strokeWidth = 2.0f,
            animate = false,
            modifier = modifier.size(24.dp),
        )
    } else {
        // Custom hand-inked double-stroke wobbly paths matching Sketchy's fountain-pen style
        Canvas(modifier = modifier.size(24.dp)) {
            drawLinearGeometricIcon(
                icon = icon,
                tint = tint,
                strokeWidthDp = 1.85f,
                filledAccent = false,
                sketchWobble = true,
            )
            // Secondary subtle organic ink overdraw for authentic Sketchy double-pass feel
            drawLinearGeometricIcon(
                icon = icon,
                tint = tint.copy(alpha = 0.28f),
                strokeWidthDp = 1.0f,
                filledAccent = false,
                sketchWobble = true,
                offsetShift = Offset(0.55.dp.toPx(), (-0.45).dp.toPx()),
            )
        }
    }
}

private fun DrawScope.drawLinearGeometricIcon(
    icon: AuxioIcon,
    tint: Color,
    strokeWidthDp: Float,
    filledAccent: Boolean,
    sketchWobble: Boolean = false,
    offsetShift: Offset = Offset.Zero,
) {
    val s = size.minDimension / 24f
    val strokePx = strokeWidthDp.dp.toPx() * (size.minDimension / 24.dp.toPx()).coerceIn(0.65f, 1.45f)
    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val ox = offsetShift.x
    val oy = offsetShift.y

    fun pt(x: Float, y: Float): Offset {
        val wx = if (sketchWobble) ((x * 7 + y) % 3 - 1) * 0.22f else 0f
        val wy = if (sketchWobble) ((x + y * 5) % 3 - 1) * 0.22f else 0f
        return Offset((x + wx) * s + ox, (y + wy) * s + oy)
    }

    when (icon) {
        AuxioIcon.Add -> {
            drawLine(tint, pt(12f, 5f), pt(12f, 19f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(5f, 12f), pt(19f, 12f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.ArrowBack -> {
            drawLine(tint, pt(19f, 12f), pt(5f, 12f), strokePx, StrokeCap.Round)
            val p =
                Path().apply {
                    moveTo(pt(12f, 19f).x, pt(12f, 19f).y)
                    lineTo(pt(5f, 12f).x, pt(5f, 12f).y)
                    lineTo(pt(12f, 5f).x, pt(12f, 5f).y)
                }
            drawPath(p, tint, style = stroke)
        }
        AuxioIcon.Check -> {
            val p =
                Path().apply {
                    moveTo(pt(20f, 6f).x, pt(20f, 6f).y)
                    lineTo(pt(9f, 17f).x, pt(9f, 17f).y)
                    lineTo(pt(4f, 12f).x, pt(4f, 12f).y)
                }
            drawPath(p, tint, style = stroke)
        }
        AuxioIcon.ChevronRight -> {
            val p =
                Path().apply {
                    moveTo(pt(9f, 18f).x, pt(9f, 18f).y)
                    lineTo(pt(15f, 12f).x, pt(15f, 12f).y)
                    lineTo(pt(9f, 6f).x, pt(9f, 6f).y)
                }
            drawPath(p, tint, style = stroke)
        }
        AuxioIcon.Close -> {
            drawLine(tint, pt(18f, 6f), pt(6f, 18f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(6f, 6f), pt(18f, 18f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.DarkMode -> {
            val p =
                Path().apply {
                    moveTo(pt(12f, 3f).x, pt(12f, 3f).y)
                    cubicTo(
                        pt(7.2f, 3.6f).x,
                        pt(7.2f, 3.6f).y,
                        pt(3.5f, 7.6f).x,
                        pt(3.5f, 7.6f).y,
                        pt(3.5f, 12.5f).x,
                        pt(3.5f, 12.5f).y,
                    )
                    cubicTo(
                        pt(3.5f, 17.5f).x,
                        pt(3.5f, 17.5f).y,
                        pt(7.8f, 21f).x,
                        pt(7.8f, 21f).y,
                        pt(12.8f, 21f).x,
                        pt(12.8f, 21f).y,
                    )
                    cubicTo(
                        pt(17.1f, 21f).x,
                        pt(17.1f, 21f).y,
                        pt(20.5f, 18.2f).x,
                        pt(20.5f, 18.2f).y,
                        pt(21f, 14.3f).x,
                        pt(21f, 14.3f).y,
                    )
                    cubicTo(
                        pt(17f, 15.2f).x,
                        pt(17f, 15.2f).y,
                        pt(12.5f, 12.8f).x,
                        pt(12.5f, 12.8f).y,
                        pt(12f, 3f).x,
                        pt(12f, 3f).y,
                    )
                    close()
                }
            drawPath(p, tint, style = stroke)
        }
        AuxioIcon.LightMode -> {
            drawCircle(tint, radius = 4f * s, center = pt(12f, 12f), style = stroke)
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                val r1 = 7f * s
                val r2 = 9.5f * s
                val cx = pt(12f, 12f).x
                val cy = pt(12f, 12f).y
                drawLine(
                    tint,
                    Offset((cx + cos(angle) * r1).toFloat(), (cy + sin(angle) * r1).toFloat()),
                    Offset((cx + cos(angle) * r2).toFloat(), (cy + sin(angle) * r2).toFloat()),
                    strokePx,
                    StrokeCap.Round,
                )
            }
        }
        AuxioIcon.Delete -> {
            drawLine(tint, pt(3f, 6f), pt(21f, 6f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(8f, 6f), pt(9f, 3.5f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(9f, 3.5f), pt(15f, 3.5f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(15f, 3.5f), pt(16f, 6f), strokePx, StrokeCap.Round)
            val body =
                Path().apply {
                    moveTo(pt(5f, 6f).x, pt(5f, 6f).y)
                    lineTo(pt(6.5f, 19.5f).x, pt(6.5f, 19.5f).y)
                    lineTo(pt(17.5f, 19.5f).x, pt(17.5f, 19.5f).y)
                    lineTo(pt(19f, 6f).x, pt(19f, 6f).y)
                }
            drawPath(body, tint, style = stroke)
            drawLine(tint, pt(10f, 10.5f), pt(10f, 16f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(14f, 10.5f), pt(14f, 16f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.DeleteSweep -> {
            drawLine(tint, pt(3f, 6f), pt(13f, 6f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(4.5f, 12f), pt(11.5f, 12f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(6f, 18f), pt(10f, 18f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(15f, 9f), pt(20f, 14f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(20f, 9f), pt(15f, 14f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.DragHandle -> {
            drawLine(tint, pt(4f, 9f), pt(20f, 9f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(4f, 15f), pt(20f, 15f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Edit -> {
            val p =
                Path().apply {
                    moveTo(pt(16.5f, 3.5f).x, pt(16.5f, 3.5f).y)
                    lineTo(pt(20.5f, 7.5f).x, pt(20.5f, 7.5f).y)
                    lineTo(pt(8f, 20f).x, pt(8f, 20f).y)
                    lineTo(pt(3.5f, 20.5f).x, pt(3.5f, 20.5f).y)
                    lineTo(pt(4f, 16f).x, pt(4f, 16f).y)
                    close()
                }
            drawPath(p, tint, style = stroke)
            drawLine(tint, pt(14f, 6f), pt(18f, 10f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Equalizer -> {
            drawLine(tint, pt(6f, 18f), pt(6f, 12f), strokePx * 1.15f, StrokeCap.Round)
            drawLine(tint, pt(12f, 18f), pt(12f, 5f), strokePx * 1.15f, StrokeCap.Round)
            drawLine(tint, pt(18f, 18f), pt(18f, 9f), strokePx * 1.15f, StrokeCap.Round)
        }
        AuxioIcon.GraphicEq -> {
            drawLine(tint, pt(4f, 10f), pt(4f, 14f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(8f, 7f), pt(8f, 17f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(12f, 4f), pt(12f, 20f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(16f, 7f), pt(16f, 17f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(20f, 10f), pt(20f, 14f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Favorite, AuxioIcon.FavoriteBorder -> {
            val heart =
                Path().apply {
                    moveTo(pt(12f, 20.5f).x, pt(12f, 20.5f).y)
                    cubicTo(
                        pt(4f, 15.2f).x,
                        pt(4f, 15.2f).y,
                        pt(2.5f, 10.5f).x,
                        pt(2.5f, 10.5f).y,
                        pt(3.2f, 7.6f).x,
                        pt(3.2f, 7.6f).y,
                    )
                    cubicTo(
                        pt(4f, 4.4f).x,
                        pt(4f, 4.4f).y,
                        pt(8.2f, 3.6f).x,
                        pt(8.2f, 3.6f).y,
                        pt(12f, 7.2f).x,
                        pt(12f, 7.2f).y,
                    )
                    cubicTo(
                        pt(15.8f, 3.6f).x,
                        pt(15.8f, 3.6f).y,
                        pt(20f, 4.4f).x,
                        pt(20f, 4.4f).y,
                        pt(20.8f, 7.6f).x,
                        pt(20.8f, 7.6f).y,
                    )
                    cubicTo(
                        pt(21.5f, 10.5f).x,
                        pt(21.5f, 10.5f).y,
                        pt(20f, 15.2f).x,
                        pt(20f, 15.2f).y,
                        pt(12f, 20.5f).x,
                        pt(12f, 20.5f).y,
                    )
                    close()
                }
            if (icon == AuxioIcon.Favorite || filledAccent) {
                drawPath(heart, tint)
            } else {
                drawPath(heart, tint, style = stroke)
            }
        }
        AuxioIcon.Info -> {
            drawCircle(tint, radius = 9.5f * s, center = pt(12f, 12f), style = stroke)
            drawLine(tint, pt(12f, 16f), pt(12f, 11.5f), strokePx, StrokeCap.Round)
            drawCircle(tint, radius = 1.1f * s, center = pt(12f, 8.2f))
        }
        AuxioIcon.LibraryMusic -> {
            drawRoundRect(
                tint,
                topLeft = pt(7f, 3.5f),
                size = Size(13.5f * s, 13.5f * s),
                cornerRadius = CornerRadius(2.5f * s, 2.5f * s),
                style = stroke,
            )
            val back =
                Path().apply {
                    moveTo(pt(3.5f, 8f).x, pt(3.5f, 8f).y)
                    lineTo(pt(3.5f, 19f).x, pt(3.5f, 19f).y)
                    cubicTo(
                        pt(3.5f, 20f).x,
                        pt(3.5f, 20f).y,
                        pt(4.5f, 20.5f).x,
                        pt(4.5f, 20.5f).y,
                        pt(5.5f, 20.5f).x,
                        pt(5.5f, 20.5f).y,
                    )
                    lineTo(pt(16f, 20.5f).x, pt(16f, 20.5f).y)
                }
            drawPath(back, tint, style = stroke)
            drawCircle(tint, radius = 1.6f * s, center = pt(12.2f, 13f), style = stroke)
            drawLine(tint, pt(13.8f, 13f), pt(13.8f, 7.2f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(13.8f, 7.2f), pt(16.6f, 8f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.MoreVert -> {
            drawCircle(tint, radius = 1.5f * s, center = pt(12f, 5.5f))
            drawCircle(tint, radius = 1.5f * s, center = pt(12f, 12f))
            drawCircle(tint, radius = 1.5f * s, center = pt(12f, 18.5f))
        }
        AuxioIcon.MusicNote -> {
            drawCircle(tint, radius = 2.8f * s, center = pt(7.5f, 18f), style = stroke)
            drawCircle(tint, radius = 2.8f * s, center = pt(17.5f, 16f), style = stroke)
            val stems =
                Path().apply {
                    moveTo(pt(10.3f, 18f).x, pt(10.3f, 18f).y)
                    lineTo(pt(10.3f, 5.5f).x, pt(10.3f, 5.5f).y)
                    lineTo(pt(20.3f, 4f).x, pt(20.3f, 4f).y)
                    lineTo(pt(20.3f, 16f).x, pt(20.3f, 16f).y)
                }
            drawPath(stems, tint, style = stroke)
        }
        AuxioIcon.Palette -> {
            val palette =
                Path().apply {
                    addArc(Rect(pt(3f, 3f), Size(18f * s, 18f * s)), startAngleDegrees = 140f, sweepAngleDegrees = 250f)
                    cubicTo(
                        pt(20f, 16f).x,
                        pt(20f, 16f).y,
                        pt(15f, 15.5f).x,
                        pt(15.5f, 15.5f).y,
                        pt(14f, 18.5f).x,
                        pt(14f, 18.5f).y,
                    )
                    cubicTo(
                        pt(13.2f, 20.5f).x,
                        pt(13.2f, 20.5f).y,
                        pt(8.5f, 21f).x,
                        pt(8.5f, 21f).y,
                        pt(5.3f, 17.8f).x,
                        pt(5.3f, 17.8f).y,
                    )
                }
            drawPath(palette, tint, style = stroke)
            drawCircle(tint, radius = 1.2f * s, center = pt(8.5f, 8.5f))
            drawCircle(tint, radius = 1.2f * s, center = pt(13.5f, 7.5f))
            drawCircle(tint, radius = 1.2f * s, center = pt(16.5f, 11.5f))
            drawCircle(tint, radius = 1.2f * s, center = pt(7.5f, 13f))
        }
        AuxioIcon.Pause -> {
            if (filledAccent) {
                drawRoundRect(tint, pt(6.5f, 4.5f), Size(4f * s, 15f * s), CornerRadius(1.2f * s, 1.2f * s))
                drawRoundRect(tint, pt(13.5f, 4.5f), Size(4f * s, 15f * s), CornerRadius(1.2f * s, 1.2f * s))
            } else {
                drawRoundRect(tint, pt(6.5f, 4.5f), Size(3.8f * s, 15f * s), CornerRadius(1f * s, 1f * s), style = stroke)
                drawRoundRect(tint, pt(13.7f, 4.5f), Size(3.8f * s, 15f * s), CornerRadius(1f * s, 1f * s), style = stroke)
            }
        }
        AuxioIcon.Play -> {
            val tri =
                Path().apply {
                    moveTo(pt(7f, 4.8f).x, pt(7f, 4.8f).y)
                    lineTo(pt(19.5f, 12f).x, pt(19.5f, 12f).y)
                    lineTo(pt(7f, 19.2f).x, pt(7f, 19.2f).y)
                    close()
                }
            if (filledAccent) {
                drawPath(tri, tint)
            } else {
                drawPath(tri, tint, style = stroke)
            }
        }
        AuxioIcon.PlaylistAdd -> {
            drawLine(tint, pt(4f, 6f), pt(16f, 6f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(4f, 11f), pt(16f, 11f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(4f, 16f), pt(11f, 16f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(17f, 13f), pt(17f, 20f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(13.5f, 16.5f), pt(20.5f, 16.5f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.QueueMusic -> {
            drawLine(tint, pt(4f, 6f), pt(15f, 6f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(4f, 11f), pt(15f, 11f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(4f, 16f), pt(11f, 16f), strokePx, StrokeCap.Round)
            drawCircle(tint, radius = 2.1f * s, center = pt(15.5f, 18f), style = stroke)
            drawLine(tint, pt(17.6f, 18f), pt(17.6f, 10f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(17.6f, 10f), pt(20.5f, 11f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Refresh -> {
            drawArc(
                tint,
                startAngle = -55f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = pt(4f, 4f),
                size = Size(16f * s, 16f * s),
                style = stroke,
            )
            val tip =
                Path().apply {
                    moveTo(pt(16f, 3.5f).x, pt(16f, 3.5f).y)
                    lineTo(pt(19.5f, 6.5f).x, pt(19.5f, 6.5f).y)
                    lineTo(pt(15.5f, 9f).x, pt(15.5f, 9f).y)
                }
            drawPath(tip, tint, style = stroke)
        }
        AuxioIcon.Repeat, AuxioIcon.RepeatOne -> {
            val top =
                Path().apply {
                    moveTo(pt(17f, 3.5f).x, pt(17f, 3.5f).y)
                    lineTo(pt(20f, 6.5f).x, pt(20f, 6.5f).y)
                    lineTo(pt(17f, 9.5f).x, pt(17f, 9.5f).y)
                }
            drawPath(top, tint, style = stroke)
            val topLine =
                Path().apply {
                    moveTo(pt(4f, 11f).x, pt(4f, 11f).y)
                    lineTo(pt(4f, 9f).x, pt(4f, 9f).y)
                    cubicTo(pt(4f, 7f).x, pt(4f, 7f).y, pt(5.5f, 6.5f).x, pt(5.5f, 6.5f).y, pt(7f, 6.5f).x, pt(7f, 6.5f).y)
                    lineTo(pt(20f, 6.5f).x, pt(20f, 6.5f).y)
                }
            drawPath(topLine, tint, style = stroke)

            val bot =
                Path().apply {
                    moveTo(pt(7f, 20.5f).x, pt(7f, 20.5f).y)
                    lineTo(pt(4f, 17.5f).x, pt(4f, 17.5f).y)
                    lineTo(pt(7f, 14.5f).x, pt(7f, 14.5f).y)
                }
            drawPath(bot, tint, style = stroke)
            val botLine =
                Path().apply {
                    moveTo(pt(20f, 13f).x, pt(20f, 13f).y)
                    lineTo(pt(20f, 15f).x, pt(20f, 15f).y)
                    cubicTo(pt(20f, 17f).x, pt(20f, 17f).y, pt(18.5f, 17.5f).x, pt(18.5f, 17.5f).y, pt(17f, 17.5f).x, pt(17.5f, 17.5f).y)
                    lineTo(pt(4f, 17.5f).x, pt(4f, 17.5f).y)
                }
            drawPath(botLine, tint, style = stroke)

            if (icon == AuxioIcon.RepeatOne) {
                drawLine(tint, pt(12.2f, 9.5f), pt(12.2f, 14.5f), strokePx, StrokeCap.Round)
                drawLine(tint, pt(10.8f, 10.6f), pt(12.2f, 9.5f), strokePx, StrokeCap.Round)
            }
        }
        AuxioIcon.Search -> {
            drawCircle(tint, radius = 6.8f * s, center = pt(10.5f, 10.5f), style = stroke)
            drawLine(tint, pt(15.5f, 15.5f), pt(20.5f, 20.5f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Settings -> {
            drawCircle(tint, radius = 3.2f * s, center = pt(12f, 12f), style = stroke)
            drawCircle(tint, radius = 7.4f * s, center = pt(12f, 12f), style = stroke)
            for (i in 0 until 8) {
                val a = i * (PI / 4.0)
                val cx = pt(12f, 12f).x
                val cy = pt(12f, 12f).y
                drawLine(
                    tint,
                    Offset((cx + cos(a) * 7.4f * s).toFloat(), (cy + sin(a) * 7.4f * s).toFloat()),
                    Offset((cx + cos(a) * 10.2f * s).toFloat(), (cy + sin(a) * 10.2f * s).toFloat()),
                    strokePx * 1.15f,
                    StrokeCap.Round,
                )
            }
        }
        AuxioIcon.Share -> {
            val r = 2.4f * s
            val left = pt(6f, 12f)
            val top = pt(17.8f, 5.6f)
            val bottom = pt(17.8f, 18.4f)
            drawLine(tint, Offset(left.x + r * 0.85f, left.y - r * 0.45f), Offset(top.x - r * 0.85f, top.y + r * 0.45f), strokePx, StrokeCap.Round)
            drawLine(tint, Offset(left.x + r * 0.85f, left.y + r * 0.45f), Offset(bottom.x - r * 0.85f, bottom.y - r * 0.45f), strokePx, StrokeCap.Round)
            drawCircle(tint, radius = r, center = left, style = stroke)
            drawCircle(tint, radius = r, center = top, style = stroke)
            drawCircle(tint, radius = r, center = bottom, style = stroke)
        }
        AuxioIcon.Shuffle -> {
            drawLine(tint, pt(3.5f, 7f), pt(8f, 7f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(8f, 7f), pt(16f, 17f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(16f, 17f), pt(20.5f, 17f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(3.5f, 17f), pt(8f, 17f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(8f, 17f), pt(10.5f, 13.8f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(13.5f, 10.2f), pt(16f, 7f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(16f, 7f), pt(20.5f, 7f), strokePx, StrokeCap.Round)
            val a1 =
                Path().apply {
                    moveTo(pt(18f, 4.5f).x, pt(18f, 4.5f).y)
                    lineTo(pt(20.5f, 7f).x, pt(20.5f, 7f).y)
                    lineTo(pt(18f, 9.5f).x, pt(18f, 9.5f).y)
                }
            drawPath(a1, tint, style = stroke)
            val a2 =
                Path().apply {
                    moveTo(pt(18f, 14.5f).x, pt(18f, 14.5f).y)
                    lineTo(pt(20.5f, 17f).x, pt(20.5f, 17f).y)
                    lineTo(pt(18f, 19.5f).x, pt(18f, 19.5f).y)
                }
            drawPath(a2, tint, style = stroke)
        }
        AuxioIcon.SkipNext -> {
            val tri =
                Path().apply {
                    moveTo(pt(5.5f, 5.5f).x, pt(5.5f, 5.5f).y)
                    lineTo(pt(14.5f, 12f).x, pt(14.5f, 12f).y)
                    lineTo(pt(5.5f, 18.5f).x, pt(5.5f, 18.5f).y)
                    close()
                }
            if (filledAccent) drawPath(tri, tint) else drawPath(tri, tint, style = stroke)
            drawLine(tint, pt(18f, 5.5f), pt(18f, 18.5f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.SkipPrevious -> {
            val tri =
                Path().apply {
                    moveTo(pt(18.5f, 5.5f).x, pt(18.5f, 5.5f).y)
                    lineTo(pt(9.5f, 12f).x, pt(9.5f, 12f).y)
                    lineTo(pt(18.5f, 18.5f).x, pt(18.5f, 18.5f).y)
                    close()
                }
            if (filledAccent) drawPath(tri, tint) else drawPath(tri, tint, style = stroke)
            drawLine(tint, pt(6f, 5.5f), pt(6f, 18.5f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Sort -> {
            drawLine(tint, pt(3.5f, 7f), pt(20.5f, 7f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(6f, 12f), pt(18f, 12f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(9.5f, 17f), pt(14.5f, 17f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Timer -> {
            drawLine(tint, pt(9.5f, 2.8f), pt(14.5f, 2.8f), strokePx, StrokeCap.Round)
            drawCircle(tint, radius = 8f * s, center = pt(12f, 13f), style = stroke)
            drawLine(tint, pt(12f, 13f), pt(15.5f, 9.5f), strokePx, StrokeCap.Round)
        }
        AuxioIcon.Tune -> {
            drawLine(tint, pt(4f, 7f), pt(11f, 7f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(15f, 7f), pt(20f, 7f), strokePx, StrokeCap.Round)
            drawCircle(tint, radius = 2f * s, center = pt(13f, 7f), style = stroke)
            drawLine(tint, pt(4f, 12f), pt(7f, 12f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(11f, 12f), pt(20f, 12f), strokePx, StrokeCap.Round)
            drawCircle(tint, radius = 2f * s, center = pt(9f, 12f), style = stroke)
            drawLine(tint, pt(4f, 17f), pt(14f, 17f), strokePx, StrokeCap.Round)
            drawLine(tint, pt(18f, 17f), pt(20f, 17f), strokePx, StrokeCap.Round)
            drawCircle(tint, radius = 2f * s, center = pt(16f, 17f), style = stroke)
        }
        AuxioIcon.VolumeDown, AuxioIcon.VolumeUp -> {
            val spk =
                Path().apply {
                    moveTo(pt(4f, 9.5f).x, pt(4f, 9.5f).y)
                    lineTo(pt(8f, 9.5f).x, pt(8f, 9.5f).y)
                    lineTo(pt(13f, 5.5f).x, pt(13f, 5.5f).y)
                    lineTo(pt(13f, 18.5f).x, pt(13f, 18.5f).y)
                    lineTo(pt(8f, 14.5f).x, pt(8f, 14.5f).y)
                    lineTo(pt(4f, 14.5f).x, pt(4f, 14.5f).y)
                    close()
                }
            drawPath(spk, tint, style = stroke)
            drawArc(
                tint,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = pt(14.5f, 8.5f),
                size = Size(4f * s, 7f * s),
                style = stroke,
            )
            if (icon == AuxioIcon.VolumeUp) {
                drawArc(
                    tint,
                    startAngle = -52f,
                    sweepAngle = 104f,
                    useCenter = false,
                    topLeft = pt(16.2f, 5.8f),
                    size = Size(5.5f * s, 12.4f * s),
                    style = stroke,
                )
            }
        }
    }
}
