package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlaybackState
import com.example.data.RepeatModeState
import com.example.data.Song
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.components.InkCoverArt
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurBadge
import com.example.ui.theme.BlurCard
import com.example.ui.theme.BlurDivider
import com.example.ui.theme.BlurIconButton
import com.example.ui.theme.BlurIconToggleButton
import com.example.ui.theme.BlurSlider
import com.example.ui.theme.BlurSurfaceTier
import com.example.ui.theme.LocalBlurHazeState
import com.example.ui.theme.blurGlassSurface
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.ggoggam.inklet.material3.InkletVariant
import java.util.Locale

/**
 * Clean monochrome Frosted Glass Now Playing experience for [com.example.ui.theme.AppVisualStyle.BLUR_THEME].
 *
 * Strict compliance:
 * - Plain solid Black (Dark) & White (Light) background — zero colored waves or gradients.
 * - Zero outward 3D extrusion or drop shadows.
 * - Real Gaussian Blur: album artwork and scrolling metadata live inside `hazeSource(playerHazeState)`,
 *   while the floating Top Bar and the overlapping frosted console card blur the artwork directly beneath!
 */
@Composable
fun BlurNowPlayingScreen(
    song: Song,
    playbackState: PlaybackState,
    favoriteIds: Set<Long>,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerHazeState = rememberHazeState()
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val isFavorite = song.id in favoriteIds

    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableFloatStateOf(0f) }
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val sliderValue =
        if (isSeeking) seekPosition
        else (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val ambientState = com.example.ui.theme.LocalBlurAmbientState.current
    CompositionLocalProvider(LocalBlurHazeState provides playerHazeState) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
        ) {
            // Scrollable stage inside hazeSource so floating TopBar and overlapping control deck
            // genuinely Gaussian-blur the album artwork, monochrome studio backdrop & metadata underneath.
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .hazeSource(playerHazeState),
            ) {
                com.example.ui.theme.BlurAmbientBackdrop(
                    ambientState = ambientState,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(top = 60.dp, bottom = AuxioSpace.lg, start = AuxioSpace.md, end = AuxioSpace.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 368.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(28.dp)),
                ) {
                    InkCoverArt(
                        uri = song.albumArtUri,
                        contentDescription = song.album,
                        seed = song.id.hashCode(),
                        round = false,
                        cornerRadius = 28.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.sm, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = onBg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${song.artist} • ${song.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(210.dp))
                }
            }

            // Floating Top Bar blurring the scrolling stage underneath
            Row(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.sm)
                        .blurGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tier = BlurSurfaceTier.BAR,
                            hazeStateOverride = playerHazeState,
                        )
                        .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
            ) {
                BlurIconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("topbar_back_button"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.lbl_playback),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = onBg,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BlurIconButton(
                    onClick = { viewModel.openSheet(ActiveSheet.SongDetail(song)) },
                    modifier = Modifier.testTag("now_playing_info"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.Info,
                        contentDescription = stringResource(R.string.lbl_details),
                        modifier = Modifier.size(20.dp),
                    )
                }
                BlurIconButton(
                    onClick = onOpenQueue,
                    modifier = Modifier.testTag("now_playing_queue_button"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.QueueMusic,
                        contentDescription = stringResource(R.string.lbl_queue),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Floating Frosted Control Deck anchored near bottom, blurring album cover & metadata underneath
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
            ) {
                if (sleepTimerRemainingSec > 0L) {
                    BlurBadge(
                        text = "${stringResource(R.string.lbl_sleep_timer)}: ${formatDuration(sleepTimerRemainingSec * 1000L)}",
                    )
                }
                BlurCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    tier = BlurSurfaceTier.ELEVATED,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AuxioSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                BlurSlider(
                                    value = sliderValue,
                                    onValueChange = { value ->
                                        isSeeking = true
                                        seekPosition = value
                                    },
                                    onValueChangeFinished = {
                                        viewModel.seekTo((seekPosition * durationMs).toLong())
                                        isSeeking = false
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("now_playing_slider"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text =
                                            formatDuration(
                                                if (isSeeking) (seekPosition * durationMs).toLong()
                                                else playbackState.positionMs,
                                            ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondary,
                                    )
                                    Text(
                                        text = formatDuration(playbackState.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondary,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BlurIconToggleButton(
                                checked = playbackState.shuffleEnabled,
                                onCheckedChange = { viewModel.toggleShuffle() },
                                modifier = Modifier.testTag("now_playing_shuffle"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.Shuffle,
                                    contentDescription = stringResource(R.string.lbl_shuffle),
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            BlurIconButton(
                                onClick = { viewModel.skipToPrevious() },
                                modifier = Modifier.size(52.dp).testTag("now_playing_prev"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.SkipPrevious,
                                    contentDescription = stringResource(R.string.cd_previous),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            BlurIconButton(
                                onClick = { viewModel.togglePlayPause() },
                                variant = InkletVariant.Solid,
                                modifier = Modifier.size(68.dp).testTag("now_playing_play_pause"),
                            ) {
                                AuxioThemedIcon(
                                    icon =
                                        if (playbackState.isPlaying) AuxioIcon.Pause
                                        else AuxioIcon.Play,
                                    contentDescription =
                                        stringResource(
                                            if (playbackState.isPlaying) R.string.cd_pause
                                            else R.string.lbl_play,
                                        ),
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            BlurIconButton(
                                onClick = { viewModel.skipToNext() },
                                modifier = Modifier.size(52.dp).testTag("now_playing_next"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.SkipNext,
                                    contentDescription = stringResource(R.string.cd_next),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            BlurIconToggleButton(
                                checked = playbackState.repeatMode != RepeatModeState.OFF,
                                onCheckedChange = { viewModel.cycleRepeatMode() },
                                modifier = Modifier.testTag("now_playing_repeat"),
                            ) {
                                AuxioThemedIcon(
                                    icon =
                                        if (playbackState.repeatMode == RepeatModeState.ONE) {
                                            AuxioIcon.RepeatOne
                                        } else {
                                            AuxioIcon.Repeat
                                        },
                                    contentDescription = stringResource(R.string.lbl_repeat),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        BlurDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val favTint by animateColorAsState(
                                    targetValue =
                                        if (isFavorite) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(260),
                                    label = "blur_fav_tint",
                                )
                                BlurIconToggleButton(
                                    checked = isFavorite,
                                    onCheckedChange = { viewModel.toggleFavorite(song.id) },
                                    modifier = Modifier.testTag("now_playing_favorite"),
                                ) {
                                    AuxioThemedIcon(
                                        icon =
                                            if (isFavorite) AuxioIcon.Favorite
                                            else AuxioIcon.FavoriteBorder,
                                        contentDescription = stringResource(R.string.lbl_favorites),
                                        tint = favTint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                BlurIconToggleButton(
                                    checked = sleepTimerRemainingSec > 0L,
                                    onCheckedChange = { viewModel.openSheet(ActiveSheet.SleepTimer) },
                                    modifier = Modifier.testTag("now_playing_sleep_timer"),
                                ) {
                                    AuxioThemedIcon(
                                        icon = AuxioIcon.Timer,
                                        contentDescription = stringResource(R.string.lbl_sleep_timer),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                BlurIconButton(
                                    onClick = { viewModel.openSheet(ActiveSheet.AddToPlaylist(listOf(song))) },
                                    modifier = Modifier.testTag("now_playing_add_playlist"),
                                ) {
                                    AuxioThemedIcon(
                                        icon = AuxioIcon.PlaylistAdd,
                                        contentDescription = stringResource(R.string.lbl_playlist_add),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            BlurIconButton(
                                onClick = { viewModel.openSheet(ActiveSheet.PlaybackSpeed) },
                                modifier = Modifier.testTag("now_playing_speed"),
                            ) {
                                Text(
                                    text = String.format(Locale.getDefault(), "%.2gx", playbackState.playbackSpeed),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = onBg,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
