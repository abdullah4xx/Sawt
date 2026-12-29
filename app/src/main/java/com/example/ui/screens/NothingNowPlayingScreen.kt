package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlaybackState
import com.example.data.RepeatModeState
import com.example.data.Song
import com.example.data.formatDuration
import com.example.playback.QuranRecitationGuard
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.components.InkCoverArt
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.NothingBadge
import com.example.ui.theme.NothingCard
import com.example.ui.theme.NothingDivider
import com.example.ui.theme.NothingDotBackdrop
import com.example.ui.theme.NothingDotFontFamily
import com.example.ui.theme.NothingIconButton
import com.example.ui.theme.NothingIconToggleButton
import com.example.ui.theme.NothingMonoFontFamily
import com.example.ui.theme.NothingMotion
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSlider
import com.example.ui.theme.nothingSurface
import dev.ggoggam.inklet.material3.InkletVariant
import java.util.Locale

/**
 * Nothing OS / Nothing Phone inspired Now Playing experience for [com.example.ui.theme.AppVisualStyle.NOTHING_OS].
 *
 * Features OLED #000000 / Matte #F3F3F3 dot-matrix backdrop, Doto headline typography,
 * Space Mono tabular timecodes, 1dp monochrome structural hairlines with industrial corner
 * reticle ticks around the artwork, inverted solid monochrome transport primary button,
 * and purposeful Nothing Red (#D71921) live indicator dot & scrubber cursor.
 */
@Composable
fun NothingNowPlayingScreen(
    song: Song,
    playbackState: PlaybackState,
    favoriteIds: Set<Long>,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val isFavorite = song.id in favoriteIds
    val isProtectedRecitation = remember(song.id) { QuranRecitationGuard.isProtectedRecitation(song) }

    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableFloatStateOf(0f) }
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val sliderValue =
        if (isSeeking) seekPosition
        else (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val liveDotAlpha =
        if (playbackState.isPlaying) {
            val pulse = rememberInfiniteTransition(label = "nothing_live_dot")
            pulse.animateFloat(
                initialValue = 1f,
                targetValue = 0.28f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 820),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "nothing_live_dot_alpha",
            ).value
        } else {
            0.35f
        }

    Box(modifier = modifier.fillMaxSize()) {
        NothingDotBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = AuxioSpace.md),
        ) {
            // Industrial monochrome top bar with live signal dot
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = AuxioSpace.sm)
                        .nothingSurface(
                            shape = RoundedCornerShape(22.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            borderWidth = 1.dp,
                        )
                        .padding(horizontal = AuxioSpace.xs, vertical = AuxioSpace.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
            ) {
                NothingIconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("topbar_back_button"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        modifier = Modifier.size(20.dp),
                    )
                }

                Row(
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (playbackState.isPlaying) NothingRed.copy(alpha = liveDotAlpha)
                                    else outline,
                                ),
                    )
                    Text(
                        text = stringResource(R.string.lbl_playback).uppercase(Locale.getDefault()),
                        style =
                            MaterialTheme.typography.labelLarge.copy(
                                fontFamily = NothingMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        color = onBg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                NothingIconButton(
                    onClick = { viewModel.openSheet(ActiveSheet.SongDetail(song)) },
                    modifier = Modifier.testTag("now_playing_info"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.Info,
                        contentDescription = stringResource(R.string.lbl_details),
                        modifier = Modifier.size(20.dp),
                    )
                }

                NothingIconButton(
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

            // Scrollable hardware cover art + Doto track title
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(0.86f)
                            .widthIn(max = 336.dp)
                            .aspectRatio(1f),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                                .nothingSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    borderWidth = 1.dp,
                                )
                                .padding(6.dp),
                    ) {
                        InkCoverArt(
                            uri = song.albumArtUri,
                            contentDescription = song.album,
                            seed = song.id.hashCode(),
                            round = false,
                            cornerRadius = 16.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Subtle industrial corner registration ticks
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val tick = 10.dp.toPx()
                        val stroke = 1.4.dp.toPx()
                        val w = size.width
                        val h = size.height
                        val tickColor = outline

                        // Top-left L
                        drawLine(tickColor, Offset(0f, 0f), Offset(tick, 0f), stroke, StrokeCap.Square)
                        drawLine(tickColor, Offset(0f, 0f), Offset(0f, tick), stroke, StrokeCap.Square)
                        // Top-right L
                        drawLine(tickColor, Offset(w - tick, 0f), Offset(w, 0f), stroke, StrokeCap.Square)
                        drawLine(tickColor, Offset(w, 0f), Offset(w, tick), stroke, StrokeCap.Square)
                        // Bottom-left L
                        drawLine(tickColor, Offset(0f, h), Offset(tick, h), stroke, StrokeCap.Square)
                        drawLine(tickColor, Offset(0f, h - tick), Offset(0f, h), stroke, StrokeCap.Square)
                        // Bottom-right L
                        drawLine(tickColor, Offset(w - tick, h), Offset(w, h), stroke, StrokeCap.Square)
                        drawLine(tickColor, Offset(w, h - tick), Offset(w, h), stroke, StrokeCap.Square)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isProtectedRecitation) {
                        NothingBadge(
                            text = stringResource(R.string.widget_tag_protected),
                            showSignalDot = true,
                            signalColor = NothingRed,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = song.title,
                        style =
                            MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = NothingDotFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        color = onBg,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${song.artist}  •  ${song.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Anchored monochrome hardware control console
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = AuxioSpace.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
            ) {
                if (sleepTimerRemainingSec > 0L) {
                    NothingBadge(
                        text = "${stringResource(R.string.lbl_sleep_timer)}: ${formatDuration(sleepTimerRemainingSec * 1000L)}",
                        showSignalDot = true,
                        signalColor = NothingRed,
                    )
                }

                NothingCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AuxioSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                NothingSlider(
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
                            NothingIconToggleButton(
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

                            NothingIconButton(
                                onClick = { viewModel.skipToPrevious() },
                                modifier = Modifier.size(52.dp).testTag("now_playing_prev"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.SkipPrevious,
                                    contentDescription = stringResource(R.string.cd_previous),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            NothingIconButton(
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

                            NothingIconButton(
                                onClick = { viewModel.skipToNext() },
                                modifier = Modifier.size(52.dp).testTag("now_playing_next"),
                            ) {
                                AuxioThemedIcon(
                                    icon = AuxioIcon.SkipNext,
                                    contentDescription = stringResource(R.string.cd_next),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            NothingIconToggleButton(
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

                        NothingDivider()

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
                                        if (isFavorite) NothingRed
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = NothingMotion.colorSpec(220),
                                    label = "nothing_fav_tint",
                                )
                                NothingIconToggleButton(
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
                                NothingIconToggleButton(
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
                                NothingIconButton(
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
                            NothingIconButton(
                                onClick = { viewModel.openSheet(ActiveSheet.PlaybackSpeed) },
                                modifier = Modifier.testTag("now_playing_speed"),
                            ) {
                                Text(
                                    text = String.format(Locale.getDefault(), "%.2gx", playbackState.playbackSpeed),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
