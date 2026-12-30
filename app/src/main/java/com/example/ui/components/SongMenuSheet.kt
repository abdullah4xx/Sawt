package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Song
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.DetailRoute
import com.example.ui.RootDestination
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurHaptics
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress

@Composable
internal fun SongMenuSheet(
    song: Song,
    fromPlaylistId: Long?,
    isFav: Boolean,
    viewModel: AuxioViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val visualStyle = LocalAppVisualStyle.current
    val isLiquid = visualStyle == AppVisualStyle.LIQUID_GLASS
    val isBlur = visualStyle == AppVisualStyle.BLUR_THEME
    val isGlassSheet = isLiquid || isBlur
    val d = LocalLiquidDarkProgress.current.coerceIn(0f, 1f)

    WaterBubbleSongMenuOverlay(
        isLiquid = isLiquid,
        isBlur = isBlur,
        darkProgress = d,
        onDismiss = onDismiss,
    ) { _ ->
        val innerCardBg =
            if (isGlassSheet) {
                lerp(Color.White.copy(alpha = 0.46f), Color.White.copy(alpha = 0.08f), d)
            } else {
                MaterialTheme.colorScheme.surface
            }
        val innerBorder =
            if (isGlassSheet) {
                lerp(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.14f), d)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        val dangerColor =
            if (isGlassSheet) {
                lerp(Color(0xFFC62828), Color(0xFFFF6B6B), d)
            } else {
                MaterialTheme.colorScheme.error
            }
        val headerShape = remember { RoundedCornerShape(20.dp) }

        Box(
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .widthIn(min = 38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)),
            )
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(innerCardBg)
                    .border(0.8.dp, innerBorder, headerShape)
                    .padding(horizontal = AuxioSpace.md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                AuxioThemedIcon(
                    icon = AuxioIcon.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
                if (song.albumArtUri != null) {
                    AsyncImage(
                        model = song.albumArtUri,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${song.artist} • ${formatDuration(song.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = {
                    viewModel.toggleFavorite(song.id)
                    onDismiss()
                },
                modifier = Modifier.testTag("song_menu_favorite"),
            ) {
                AuxioThemedIcon(
                    icon = if (isFav) AuxioIcon.Favorite else AuxioIcon.FavoriteBorder,
                    contentDescription =
                        stringResource(
                            if (isFav) R.string.lbl_remove_favorite else R.string.lbl_add_favorite,
                        ),
                    tint =
                        if (isFav) {
                            lerp(Color(0xFFD81B60), Color(0xFFFF6B9D), d)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
        ) {
            SongMenuQuickTile(
                label = stringResource(R.string.lbl_play_next),
                icon = AuxioIcon.SkipNext,
                bgColor = innerCardBg,
                borderColor = innerBorder,
                modifier = Modifier.weight(1f),
                onClick = {
                    viewModel.playNext(song)
                    onDismiss()
                },
            )
            SongMenuQuickTile(
                label = stringResource(R.string.lbl_queue_add),
                icon = AuxioIcon.QueueMusic,
                bgColor = innerCardBg,
                borderColor = innerBorder,
                modifier = Modifier.weight(1f),
                onClick = {
                    viewModel.addToQueue(song)
                    onDismiss()
                },
            )
            SongMenuQuickTile(
                label = stringResource(R.string.lbl_playlist_add),
                icon = AuxioIcon.PlaylistAdd,
                bgColor = innerCardBg,
                borderColor = innerBorder,
                modifier = Modifier.weight(1f),
                onClick = {
                    viewModel.openSheet(ActiveSheet.AddToPlaylist(listOf(song)))
                },
            )
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(innerCardBg)
                    .border(0.8.dp, innerBorder, headerShape),
        ) {
            SongMenuActionRow(
                label = stringResource(R.string.lbl_album_details),
                leadingIcon = AuxioIcon.LibraryMusic,
                onClick = {
                    viewModel.selectRoot(RootDestination.LIBRARY)
                    viewModel.openDetail(DetailRoute.AlbumDetail(song.albumId))
                    onDismiss()
                },
            )
            SongMenuHairline(innerBorder)
            SongMenuActionRow(
                label = stringResource(R.string.lbl_artist_details),
                leadingIcon = AuxioIcon.MusicNote,
                onClick = {
                    viewModel.selectRoot(RootDestination.LIBRARY)
                    viewModel.openDetail(DetailRoute.ArtistDetail(song.artistId))
                    onDismiss()
                },
            )
            SongMenuHairline(innerBorder)
            SongMenuActionRow(
                label = stringResource(R.string.lbl_details),
                leadingIcon = AuxioIcon.Info,
                onClick = {
                    viewModel.openSheet(ActiveSheet.SongDetail(song))
                },
            )
            SongMenuHairline(innerBorder)
            SongMenuActionRow(
                label = stringResource(R.string.lbl_share),
                leadingIcon = AuxioIcon.Share,
                onClick = {
                    val intent =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${song.title} — ${song.artist}")
                        }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, song.title))
                    }
                    onDismiss()
                },
            )
            if (fromPlaylistId != null) {
                SongMenuHairline(innerBorder)
                SongMenuActionRow(
                    label = stringResource(R.string.lbl_remove_from_playlist),
                    leadingIcon = AuxioIcon.DeleteSweep,
                    onClick = {
                        viewModel.removeSongFromPlaylist(fromPlaylistId, song.id)
                        onDismiss()
                    },
                )
            }
        }

        val deleteShape = remember { RoundedCornerShape(18.dp) }
        SongMenuActionRow(
            label = stringResource(R.string.lbl_delete_song),
            leadingIcon = AuxioIcon.Delete,
            labelColor = dangerColor,
            iconTint = dangerColor,
            showChevron = false,
            modifier =
                Modifier
                    .clip(deleteShape)
                    .background(dangerColor.copy(alpha = if (d > 0.5f) 0.14f else 0.09f))
                    .border(0.8.dp, dangerColor.copy(alpha = 0.25f), deleteShape),
            onClick = {
                viewModel.openSheet(ActiveSheet.DeleteSong(song))
            },
        )
        Spacer(modifier = Modifier.height(AuxioSpace.xs))
    }
}

@Composable
private fun SongMenuQuickTile(
    label: String,
    icon: AuxioIcon,
    bgColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = remember { RoundedCornerShape(18.dp) }
    val style = LocalAppVisualStyle.current
    val view = LocalView.current
    Column(
        modifier =
            modifier
                .heightIn(min = 66.dp)
                .clip(shape)
                .background(bgColor)
                .border(0.8.dp, borderColor, shape)
                .clickable(
                    onClick = {
                        when (style) {
                            AppVisualStyle.LIQUID_GLASS -> LiquidGlassHaptics.tap(view)
                            AppVisualStyle.BLUR_THEME -> BlurHaptics.tap(view)
                            else -> Unit
                        }
                        onClick()
                    },
                )
                .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        AuxioThemedIcon(
            icon = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(21.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SongMenuActionRow(
    label: String,
    leadingIcon: AuxioIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
) {
    val style = LocalAppVisualStyle.current
    val view = LocalView.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(
                    onClick = {
                        when (style) {
                            AppVisualStyle.LIQUID_GLASS -> LiquidGlassHaptics.tap(view)
                            AppVisualStyle.BLUR_THEME -> BlurHaptics.tap(view)
                            else -> Unit
                        }
                        onClick()
                    },
                )
                .padding(horizontal = AuxioSpace.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.md),
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            AuxioThemedIcon(
                icon = leadingIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showChevron) {
            AuxioThemedIcon(
                icon = AuxioIcon.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SongMenuHairline(color: Color) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 56.dp, end = AuxioSpace.md)
                .height(0.6.dp)
                .background(color),
    )
}
