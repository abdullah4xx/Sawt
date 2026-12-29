package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlaybackState
import com.example.data.RepeatModeState
import com.example.data.formatDuration
import com.example.ui.RootDestination
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import dev.ggoggam.inklet.material3.InkletVariant

/**
 * Adaptive side NavigationRail for tablets, foldables, and landscape expanded screens (>= 840.dp).
 */
@Composable
fun TabletNavigationRail(
    selected: RootDestination,
    isDark: Boolean,
    onSelectDestination: (RootDestination) -> Unit,
    onOpenAudioDevices: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = AuxioSpace.md, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
        ) {
            Image(
                painter = painterResource(
                    if (isDark) R.drawable.auxio_ink_icon_dark
                    else R.drawable.auxio_ink_icon_art_1798451257212,
                ),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )

            Spacer(modifier = Modifier.height(AuxioSpace.md))

            TabletRailItem(
                label = stringResource(R.string.nav_library),
                selected = selected == RootDestination.LIBRARY,
                onClick = { onSelectDestination(RootDestination.LIBRARY) },
                modifier = Modifier.testTag("tablet_rail_library"),
                icon = { tint ->
                    AuxioThemedIcon(
                        icon = AuxioIcon.LibraryMusic,
                        contentDescription = stringResource(R.string.nav_library),
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
            )
            TabletRailItem(
                label = stringResource(R.string.lbl_search),
                selected = selected == RootDestination.SEARCH,
                onClick = { onSelectDestination(RootDestination.SEARCH) },
                modifier = Modifier.testTag("tablet_rail_search"),
                icon = { tint ->
                    AuxioThemedIcon(
                        icon = AuxioIcon.Search,
                        contentDescription = stringResource(R.string.lbl_search),
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
            )
            TabletRailItem(
                label = stringResource(R.string.tablet_audio_devices),
                selected = false,
                onClick = onOpenAudioDevices,
                modifier = Modifier.testTag("tablet_rail_audio_devices"),
                icon = { tint ->
                    AirPodsPairIcon(
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                },
            )
            TabletRailItem(
                label = stringResource(R.string.lbl_settings),
                selected = selected == RootDestination.SETTINGS,
                onClick = { onSelectDestination(RootDestination.SETTINGS) },
                modifier = Modifier.testTag("tablet_rail_settings"),
                icon = { tint ->
                    AuxioThemedIcon(
                        icon = AuxioIcon.Settings,
                        contentDescription = stringResource(R.string.lbl_settings),
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
            )

            Spacer(modifier = Modifier.weight(1f))

            TabletRailItem(
                label = stringResource(R.string.tablet_toggle_theme),
                selected = false,
                onClick = onToggleTheme,
                modifier = Modifier.testTag("tablet_rail_theme_toggle"),
                icon = { tint ->
                    AuxioThemedIcon(
                        icon = if (isDark) AuxioIcon.LightMode else AuxioIcon.DarkMode,
                        contentDescription = stringResource(R.string.tablet_toggle_theme),
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
            )
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
}

@Composable
private fun TabletRailItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (androidx.compose.ui.graphics.Color) -> Unit,
) {
    val containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent
    val tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon(tint)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Always-visible supporting Now-Playing side pane for tablet and landscape expanded layouts (>= 840.dp).
 */
@Composable
fun TabletNowPlayingPane(
    playbackState: PlaybackState,
    roundCovers: Boolean,
    isFavorite: Boolean,
    canShuffleAll: Boolean,
    onShuffleAll: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenQueue: () -> Unit,
    onExpandNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playbackState.currentSong
    Row(modifier = modifier.fillMaxHeight()) {
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Column(
            modifier = Modifier
                .width(340.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(AuxioSpace.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (song == null) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    )
                }
                Spacer(modifier = Modifier.height(AuxioSpace.md))
                Text(
                    text = stringResource(R.string.tablet_empty_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.tablet_empty_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (canShuffleAll) {
                    Spacer(modifier = Modifier.height(AuxioSpace.lg))
                    AdaptiveButton(
                        onClick = onShuffleAll,
                        variant = InkletVariant.Solid,
                        modifier = Modifier.testTag("tablet_empty_shuffle_button"),
                    ) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.lbl_shuffle_shortcut_long), maxLines = 1)
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.lbl_playback),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(AuxioSpace.md))

                InkCoverArt(
                    uri = song.albumArtUri,
                    contentDescription = song.title,
                    seed = song.id.hashCode(),
                    round = roundCovers,
                    cornerRadius = AuxioRadius.lg,
                    modifier = Modifier
                        .size(220.dp)
                        .clickable(onClick = onExpandNowPlaying)
                        .testTag("tablet_now_playing_artwork"),
                )

                Spacer(modifier = Modifier.height(AuxioSpace.lg))

                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(AuxioSpace.md))

                val duration = playbackState.durationMs.coerceAtLeast(1L)
                var isDragging by remember(song.id) { mutableStateOf(false) }
                var dragFraction by remember(song.id) { mutableFloatStateOf(0f) }
                val liveFraction = (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                val shownFraction = if (isDragging) dragFraction else liveFraction

                Slider(
                    value = shownFraction,
                    onValueChange = {
                        isDragging = true
                        dragFraction = it
                    },
                    onValueChangeFinished = {
                        onSeekTo((dragFraction * duration).toLong())
                        isDragging = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration((shownFraction * duration).toLong()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatDuration(playbackState.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(AuxioSpace.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("tablet_shuffle_button")) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.Shuffle,
                            contentDescription = stringResource(R.string.lbl_shuffle),
                            tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.testTag("tablet_prev_button")) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.SkipPrevious,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onTogglePlay)
                            .testTag("tablet_play_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        AuxioThemedIcon(
                            icon = if (playbackState.isPlaying) AuxioIcon.Pause else AuxioIcon.Play,
                            contentDescription = stringResource(R.string.lbl_play),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.testTag("tablet_next_button")) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("tablet_repeat_button")) {
                        AuxioThemedIcon(
                            icon = if (playbackState.repeatMode == RepeatModeState.ONE) AuxioIcon.RepeatOne else AuxioIcon.Repeat,
                            contentDescription = stringResource(R.string.lbl_repeat),
                            tint = if (playbackState.repeatMode != RepeatModeState.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AuxioSpace.md))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(AuxioSpace.xs))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("tablet_favorite_button")) {
                        AuxioThemedIcon(
                            icon = if (isFavorite) AuxioIcon.Favorite else AuxioIcon.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = onOpenQueue, modifier = Modifier.testTag("tablet_queue_button")) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.QueueMusic,
                            contentDescription = stringResource(R.string.lbl_queue),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = onExpandNowPlaying, modifier = Modifier.testTag("tablet_expand_player_button")) {
                        AuxioThemedIcon(
                            icon = AuxioIcon.ChevronRight,
                            contentDescription = stringResource(R.string.tablet_open_player),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
