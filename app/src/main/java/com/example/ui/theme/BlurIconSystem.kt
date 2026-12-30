package com.example.ui.theme

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.phosphor.icons.PhIcons
import com.phosphor.icons.bold.CheckBold
import com.phosphor.icons.bold.SkipBackBold
import com.phosphor.icons.bold.SkipForwardBold
import com.phosphor.icons.duotone.FadersDuotone
import com.phosphor.icons.duotone.MusicNoteDuotone
import com.phosphor.icons.duotone.MusicNotesDuotone
import com.phosphor.icons.duotone.PaletteDuotone
import com.phosphor.icons.duotone.TimerDuotone
import com.phosphor.icons.duotone.WaveformDuotone
import com.phosphor.icons.filled.HeartFill
import com.phosphor.icons.filled.PauseFill
import com.phosphor.icons.filled.PlayFill
import com.phosphor.icons.filled.RepeatOnceFill
import com.phosphor.icons.light.ArrowLeftLight
import com.phosphor.icons.light.CaretRightLight
import com.phosphor.icons.light.DotsThreeVerticalLight
import com.phosphor.icons.light.EqualsLight
import com.phosphor.icons.light.HeartLight
import com.phosphor.icons.light.InfoLight
import com.phosphor.icons.light.SpeakerLowLight
import com.phosphor.icons.light.XLight
import com.phosphor.icons.regular.ArrowsClockwise
import com.phosphor.icons.regular.ArrowsDownUp
import com.phosphor.icons.regular.Broom
import com.phosphor.icons.regular.GearSix
import com.phosphor.icons.regular.MagnifyingGlass
import com.phosphor.icons.regular.PencilSimple
import com.phosphor.icons.regular.Playlist
import com.phosphor.icons.regular.Plus
import com.phosphor.icons.regular.Queue
import com.phosphor.icons.regular.Repeat
import com.phosphor.icons.regular.ShareNetwork
import com.phosphor.icons.regular.Shuffle
import com.phosphor.icons.regular.SlidersHorizontal
import com.phosphor.icons.regular.SpeakerHigh
import com.phosphor.icons.regular.Trash
import com.phosphor.icons.thin.MoonStarsThin
import com.phosphor.icons.thin.SunThin

/**
 * Resolves the **Phosphor Icons** `ImageVector` for [AppVisualStyle.BLUR_THEME] using
 * `io.github.dev778g-me:phosphoricon-compose:1.0.5`.
 * Intentionally leverages ALL SIX Phosphor weights for visual hierarchy over frosted glass:
 * - **Light**: Calm secondary/utility controls (back, chevron, close, drag handle, info, volume down).
 * - **Regular**: Standard navigation & actions (search, settings, add, edit, delete, refresh, tune, sort).
 * - **Duotone**: Expressive focal/category icons (library, equalizer, music note, palette, timer, audio wave).
 * - **Filled**: Active/filled focal controls (play, pause, favorite active, repeat-one highlight).
 * - **Bold**: High-emphasis transport skips & confirmation checkmarks.
 * - **Thin**: Airy ambient mode glyphs (light/dark sun & moon).
 */
@Composable
internal fun BlurPhosphorIconImpl(
    icon: AuxioIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color,
) {
    val vector: ImageVector = resolveBlurPhosphorVector(icon)
    Icon(
        imageVector = vector,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}

internal fun resolveBlurPhosphorVector(icon: AuxioIcon): ImageVector =
    when (icon) {
        // Regular — primary interactive actions
        AuxioIcon.Add -> PhIcons.Regular.Plus
        AuxioIcon.Delete -> PhIcons.Regular.Trash
        AuxioIcon.DeleteSweep -> PhIcons.Regular.Broom
        AuxioIcon.Edit -> PhIcons.Regular.PencilSimple
        AuxioIcon.PlaylistAdd -> PhIcons.Regular.Playlist
        AuxioIcon.QueueMusic -> PhIcons.Regular.Queue
        AuxioIcon.Refresh -> PhIcons.Regular.ArrowsClockwise
        AuxioIcon.Repeat -> PhIcons.Regular.Repeat
        AuxioIcon.Search -> PhIcons.Regular.MagnifyingGlass
        AuxioIcon.Settings -> PhIcons.Regular.GearSix
        AuxioIcon.Share -> PhIcons.Regular.ShareNetwork
        AuxioIcon.Shuffle -> PhIcons.Regular.Shuffle
        AuxioIcon.Sort -> PhIcons.Regular.ArrowsDownUp
        AuxioIcon.Tune -> PhIcons.Regular.SlidersHorizontal
        AuxioIcon.VolumeUp -> PhIcons.Regular.SpeakerHigh

        // Light — calm utility & directional navigation
        AuxioIcon.ArrowBack -> PhIcons.Light.ArrowLeftLight
        AuxioIcon.ChevronRight -> PhIcons.Light.CaretRightLight
        AuxioIcon.Close -> PhIcons.Light.XLight
        AuxioIcon.DragHandle -> PhIcons.Light.EqualsLight
        AuxioIcon.FavoriteBorder -> PhIcons.Light.HeartLight
        AuxioIcon.Info -> PhIcons.Light.InfoLight
        AuxioIcon.MoreVert -> PhIcons.Light.DotsThreeVerticalLight
        AuxioIcon.VolumeDown -> PhIcons.Light.SpeakerLowLight

        // Duotone — rich ambient depth for featured/category glyphs
        AuxioIcon.Equalizer -> PhIcons.Duotone.FadersDuotone
        AuxioIcon.GraphicEq -> PhIcons.Duotone.WaveformDuotone
        AuxioIcon.LibraryMusic -> PhIcons.Duotone.MusicNotesDuotone
        AuxioIcon.MusicNote -> PhIcons.Duotone.MusicNoteDuotone
        AuxioIcon.Palette -> PhIcons.Duotone.PaletteDuotone
        AuxioIcon.Timer -> PhIcons.Duotone.TimerDuotone

        // Filled — unmistakable active & focal playback states
        AuxioIcon.Favorite -> PhIcons.Filled.HeartFill
        AuxioIcon.Pause -> PhIcons.Filled.PauseFill
        AuxioIcon.Play -> PhIcons.Filled.PlayFill
        AuxioIcon.RepeatOne -> PhIcons.Filled.RepeatOnceFill

        // Bold — crisp transport & confirmation anchors
        AuxioIcon.Check -> PhIcons.Bold.CheckBold
        AuxioIcon.SkipNext -> PhIcons.Bold.SkipForwardBold
        AuxioIcon.SkipPrevious -> PhIcons.Bold.SkipBackBold

        // Thin — airy ambient theme symbols
        AuxioIcon.DarkMode -> PhIcons.Thin.MoonStarsThin
        AuxioIcon.LightMode -> PhIcons.Thin.SunThin
    }
