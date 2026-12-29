package com.example.ui.components

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.example.R
import com.example.data.AuxioSettings
import com.example.data.LibraryTab
import com.example.data.Playlist
import com.example.data.Song
import com.example.data.SortField
import com.example.data.SortOption
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.DetailRoute
import com.example.ui.RootDestination
import com.example.ui.screens.tabLabelRes
import com.example.ui.theme.AdaptiveButton as InkletButton
import com.example.ui.theme.AdaptiveCard as InkletCard
import com.example.ui.theme.AdaptiveCheckbox as InkletCheckbox
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguageManager
import com.example.ui.theme.AdaptiveDivider as InkletDivider
import com.example.ui.theme.AdaptiveFilterChip as InkletFilterChip
import com.example.ui.theme.AdaptiveRadioButton as InkletRadioButton
import com.example.ui.theme.AdaptiveSlider as InkletSlider
import com.example.ui.theme.AdaptiveTextField as InkletTextField
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioButtonInkScope
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.BlurAmbientBackdrop
import com.example.ui.theme.BlurHaptics
import com.example.ui.theme.BlurMotion
import com.example.ui.theme.BlurSurfaceTier
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LiquidGlassMotion
import com.example.ui.theme.LiquidGlassPreset
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalBlurAmbientState
import com.example.ui.theme.LocalBlurHazeState
import com.example.ui.theme.LocalLiquidState
import com.example.ui.theme.LocalOverlayBlurHazeState
import com.example.ui.theme.LocalOverlayLiquidState
import com.example.ui.theme.NothingHaptics
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.adaptiveSurface as inkletSurface
import com.example.ui.theme.blurGlassSurface
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidSquish
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.ui.theme.liquidTouchPointTracker
import com.example.ui.theme.rememberLiquidPressProgress
import dev.ggoggam.inklet.material3.InkletVariant
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuxioDialogsHost(
    activeSheet: ActiveSheet?,
    selectedTab: LibraryTab,
    sortOptions: Map<LibraryTab, SortOption>,
    settings: AuxioSettings,
    playlists: List<Playlist>,
    favoriteIds: Set<Long>,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
) {
    val visualStyle = LocalAppVisualStyle.current
    val isBlurStyle = visualStyle == AppVisualStyle.BLUR_THEME
    val isBlurOverlayActive =
        isBlurStyle &&
            activeSheet != null &&
            activeSheet != ActiveSheet.NowPlaying &&
            activeSheet != ActiveSheet.Queue
    var lastBlurSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    if (isBlurOverlayActive) {
        lastBlurSheet = activeSheet
    } else if (!isBlurStyle) {
        lastBlurSheet = null
    }

    if (!isBlurStyle) {
        val nonBlurSheet = activeSheet ?: return
        AuxioDialogsHostContent(
            activeSheet = nonBlurSheet,
            selectedTab = selectedTab,
            sortOptions = sortOptions,
            settings = settings,
            playlists = playlists,
            favoriteIds = favoriteIds,
            playbackSpeed = playbackSpeed,
            sleepTimerRemainingSec = sleepTimerRemainingSec,
            viewModel = viewModel,
        )
        return
    }

    AnimatedVisibility(
        visible = isBlurOverlayActive,
        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(200, easing = FastOutSlowInEasing)),
    ) {
        val rendered =
            (if (isBlurOverlayActive) activeSheet else lastBlurSheet) ?: return@AnimatedVisibility
        AuxioDialogsHostContent(
            activeSheet = rendered,
            selectedTab = selectedTab,
            sortOptions = sortOptions,
            settings = settings,
            playlists = playlists,
            favoriteIds = favoriteIds,
            playbackSpeed = playbackSpeed,
            sleepTimerRemainingSec = sleepTimerRemainingSec,
            viewModel = viewModel,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuxioDialogsHostContent(
    activeSheet: ActiveSheet,
    selectedTab: LibraryTab,
    sortOptions: Map<LibraryTab, SortOption>,
    settings: AuxioSettings,
    playlists: List<Playlist>,
    favoriteIds: Set<Long>,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Long,
    viewModel: AuxioViewModel,
) {
    val onDismiss = { viewModel.closeSheet() }

    when (activeSheet) {
        ActiveSheet.NowPlaying, ActiveSheet.Queue -> Unit // Full-screen overlays handled in MainActivity

        is ActiveSheet.SongMenu -> {
            val context = LocalContext.current
            val visualStyle = LocalAppVisualStyle.current
            val isLiquid = visualStyle == AppVisualStyle.LIQUID_GLASS
            val isBlur = visualStyle == AppVisualStyle.BLUR_THEME

            val songMenuBody: @Composable () -> Unit = {
                Text(
                    text = activeSheet.song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${activeSheet.song.artist} • ${activeSheet.song.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                InkletDivider(seed = 3001)
                val isFav = activeSheet.song.id in favoriteIds
                SheetActionItem(
                    stringResource(
                        if (isFav) R.string.lbl_remove_favorite else R.string.lbl_add_favorite,
                    ),
                ) {
                    viewModel.toggleFavorite(activeSheet.song.id)
                    onDismiss()
                }
                SheetActionItem(stringResource(R.string.lbl_play_next)) {
                    viewModel.playNext(activeSheet.song)
                    onDismiss()
                }
                SheetActionItem(stringResource(R.string.lbl_queue_add)) {
                    viewModel.addToQueue(activeSheet.song)
                    onDismiss()
                }
                SheetActionItem(stringResource(R.string.lbl_playlist_add)) {
                    viewModel.openSheet(ActiveSheet.AddToPlaylist(listOf(activeSheet.song)))
                }
                SheetActionItem(stringResource(R.string.lbl_album_details)) {
                    viewModel.selectRoot(RootDestination.LIBRARY)
                    viewModel.openDetail(DetailRoute.AlbumDetail(activeSheet.song.albumId))
                    onDismiss()
                }
                SheetActionItem(stringResource(R.string.lbl_artist_details)) {
                    viewModel.selectRoot(RootDestination.LIBRARY)
                    viewModel.openDetail(DetailRoute.ArtistDetail(activeSheet.song.artistId))
                    onDismiss()
                }
                SheetActionItem(stringResource(R.string.lbl_details)) {
                    viewModel.openSheet(ActiveSheet.SongDetail(activeSheet.song))
                }
                SheetActionItem(stringResource(R.string.lbl_share)) {
                    val intent =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${activeSheet.song.title} — ${activeSheet.song.artist}",
                            )
                        }
                    context.startActivity(Intent.createChooser(intent, activeSheet.song.title))
                    onDismiss()
                }
                if (activeSheet.fromPlaylistId != null) {
                    SheetActionItem(stringResource(R.string.lbl_remove_from_playlist)) {
                        viewModel.removeSongFromPlaylist(
                            activeSheet.fromPlaylistId,
                            activeSheet.song.id,
                        )
                        onDismiss()
                    }
                }
                SheetActionItem(stringResource(R.string.lbl_delete_song)) {
                    viewModel.openSheet(ActiveSheet.DeleteSong(activeSheet.song))
                }
                Spacer(modifier = Modifier.height(AuxioSpace.md))
            }

            if (isBlur) {
                BackHandler(onBack = onDismiss)
                val overlayBlur = LocalOverlayBlurHazeState.current
                val sheetBloom = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    sheetBloom.animateTo(1f, BlurMotion.gentleSpring())
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = sheetBloom.value.coerceIn(0f, 1f) }
                                .blurGlassSurface(
                                    shape = RectangleShape,
                                    tier = BlurSurfaceTier.BASE,
                                    hazeStateOverride = overlayBlur,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onDismiss,
                                ),
                    )
                    CompositionLocalProvider(LocalBlurHazeState provides overlayBlur) {
                        Column(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = AuxioSpace.sm, vertical = AuxioSpace.sm)
                                    .graphicsLayer {
                                        val t = sheetBloom.value
                                        translationY = (1f - t) * 140f
                                        alpha = t.coerceIn(0f, 1f)
                                    }
                                    .blurGlassSurface(
                                        shape = RoundedCornerShape(28.dp),
                                        tier = BlurSurfaceTier.SHEET,
                                        hazeStateOverride = overlayBlur,
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    )
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = AuxioSpace.lg, vertical = AuxioSpace.md),
                            verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            songMenuBody()
                        }
                    }
                }
            } else {
                val sheetLiquidState = if (isLiquid) rememberLayerBackdrop() else null
                val d = com.example.ui.theme.LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
                ModalBottomSheet(
                    onDismissRequest = onDismiss,
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    dragHandle = null,
                    containerColor =
                        when {
                            isLiquid -> androidx.compose.ui.graphics.lerp(Color(0xA6F1F4FC), Color(0xA610141E), d)
                            else -> MaterialTheme.colorScheme.background
                        },
                ) {
                    CompositionLocalProvider(LocalLiquidState provides (sheetLiquidState ?: LocalLiquidState.current)) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isLiquid && sheetLiquidState != null) Modifier.layerBackdrop(sheetLiquidState)
                                        else Modifier,
                                    ),
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = AuxioSpace.lg, vertical = AuxioSpace.sm),
                                verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                            ) {
                                songMenuBody()
                            }
                        }
                    }
                }
            }
        }

        is ActiveSheet.DeleteSong -> {
            val targetSong = activeSheet.song
            val context = LocalContext.current
            val deletedMsg = stringResource(R.string.msg_song_deleted)
            val failedMsg = stringResource(R.string.msg_song_delete_failed)
            val deleteLauncher =
                rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult(),
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        viewModel.onSongDeleted(targetSong)
                        Toast.makeText(context, deletedMsg, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                    }
                    onDismiss()
                }

            InkDialogShell(title = stringResource(R.string.lbl_delete_song), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.md)) {
                    Text(
                        text = stringResource(R.string.msg_delete_song_confirm, targetSong.title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_delete),
                        onCancel = onDismiss,
                        onConfirm = {
                            if (targetSong.contentUri.scheme == "file") {
                                val deleted =
                                    runCatching {
                                        val path = targetSong.contentUri.path ?: targetSong.path
                                        File(path).delete()
                                    }.getOrDefault(false)
                                if (deleted) {
                                    viewModel.onSongDeleted(targetSong)
                                    Toast.makeText(context, deletedMsg, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                                }
                                onDismiss()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                runCatching {
                                    val pendingIntent =
                                        MediaStore.createDeleteRequest(
                                            context.contentResolver,
                                            listOf(targetSong.contentUri),
                                        )
                                    deleteLauncher.launch(
                                        IntentSenderRequest.Builder(pendingIntent.intentSender).build(),
                                    )
                                }.onFailure {
                                    Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            } else {
                                try {
                                    val rows =
                                        context.contentResolver.delete(
                                            targetSong.contentUri,
                                            null,
                                            null,
                                        )
                                    if (rows > 0) {
                                        viewModel.onSongDeleted(targetSong)
                                        Toast.makeText(context, deletedMsg, Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                    onDismiss()
                                } catch (e: SecurityException) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                        e is RecoverableSecurityException
                                    ) {
                                        deleteLauncher.launch(
                                            IntentSenderRequest.Builder(
                                                e.userAction.actionIntent.intentSender,
                                            ).build(),
                                        )
                                    } else {
                                        Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        is ActiveSheet.AddToPlaylist -> {
            InkDialogShell(
                title = stringResource(R.string.lbl_playlist_add),
                onDismiss = onDismiss,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm)) {
                    AuxioButtonInkScope {
                        InkletButton(
                            onClick = { viewModel.openSheet(ActiveSheet.NewPlaylist) },
                            variant = InkletVariant.Outline,
                            cornerRadius = AuxioRadius.md,
                            modifier = Modifier.fillMaxWidth(),
                            seed = 3101,
                        ) {
                            Text(stringResource(R.string.lbl_new_playlist))
                        }
                    }
                    if (playlists.isEmpty()) {
                        Text(
                            text = stringResource(R.string.empty_playlists_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        playlists.forEach { playlist ->
                            SheetActionItem(
                                label =
                                    "${playlist.name} (${stringResource(R.string.fmt_song_count, playlist.songIds.size)})",
                            ) {
                                viewModel.addSongsToPlaylist(playlist.id, activeSheet.songs)
                                onDismiss()
                            }
                        }
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        onCancel = onDismiss,
                    )
                }
            }
        }

        is ActiveSheet.SongDetail -> {
            val s = activeSheet.song
            InkDialogShell(title = stringResource(R.string.lbl_details), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm)) {
                    DetailLine(stringResource(R.string.lbl_name), s.title)
                    DetailLine(stringResource(R.string.lbl_artist), s.artist)
                    DetailLine(stringResource(R.string.lbl_album), s.album)
                    DetailLine(stringResource(R.string.lbl_genre), s.genre)
                    DetailLine(stringResource(R.string.lbl_duration), formatDuration(s.durationMs))
                    if (s.year > 0) DetailLine(stringResource(R.string.lbl_date), s.year.toString())
                    if (s.trackNumber > 0) DetailLine(stringResource(R.string.lbl_track), s.trackNumber.toString())
                    DetailLine(stringResource(R.string.lbl_format), s.mimeType)
                    DetailLine(stringResource(R.string.lbl_path), s.path)
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        onCancel = onDismiss,
                    )
                }
            }
        }

        ActiveSheet.Sort -> {
            val current = sortOptions[selectedTab] ?: SortOption()
            val fields =
                when (selectedTab) {
                    LibraryTab.SONGS ->
                        listOf(
                            SortField.NAME,
                            SortField.ARTIST,
                            SortField.ALBUM,
                            SortField.DATE,
                            SortField.DURATION,
                            SortField.DATE_ADDED,
                        )
                    LibraryTab.ALBUMS ->
                        listOf(
                            SortField.NAME,
                            SortField.ARTIST,
                            SortField.DATE,
                            SortField.SONG_COUNT,
                            SortField.DURATION,
                        )
                    LibraryTab.ARTISTS, LibraryTab.GENRES ->
                        listOf(SortField.NAME, SortField.SONG_COUNT, SortField.DURATION)
                    LibraryTab.PLAYLISTS ->
                        listOf(SortField.NAME, SortField.SONG_COUNT, SortField.DATE_ADDED)
                }
            var chosenField by remember { mutableStateOf(current.field.takeIf { it in fields } ?: fields.first()) }
            var ascending by remember { mutableStateOf(current.ascending) }

            InkDialogShell(title = stringResource(R.string.lbl_sort), onDismiss = onDismiss) {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                ) {
                    fields.forEach { field ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(AuxioRadius.sm))
                                    .clickable { chosenField = field }
                                    .padding(vertical = AuxioSpace.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkletRadioButton(
                                selected = chosenField == field,
                                onClick = { chosenField = field },
                                seed = 3200 + field.ordinal,
                            )
                            Text(
                                text = stringResource(sortFieldLabel(field)),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                    InkletDivider(seed = 3250)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = AuxioSpace.xs),
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    ) {
                        InkletFilterChip(
                            selected = ascending,
                            onClick = { ascending = true },
                            label = { Text(stringResource(R.string.lbl_sort_asc)) },
                            cornerRadius = AuxioRadius.md,
                            modifier = Modifier.weight(1f),
                            seed = 3260,
                        )
                        InkletFilterChip(
                            selected = !ascending,
                            onClick = { ascending = false },
                            label = { Text(stringResource(R.string.lbl_sort_dsc)) },
                            cornerRadius = AuxioRadius.md,
                            modifier = Modifier.weight(1f),
                            seed = 3261,
                        )
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_save),
                        onCancel = onDismiss,
                        onConfirm = {
                            viewModel.updateSortOption(selectedTab, SortOption(chosenField, ascending))
                            onDismiss()
                        },
                    )
                }
            }
        }

        ActiveSheet.NewPlaylist -> {
            var name by remember { mutableStateOf("") }
            InkDialogShell(title = stringResource(R.string.lbl_new_playlist), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.md)) {
                    InkletTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.lbl_name)) },
                        singleLine = true,
                        cornerRadius = AuxioRadius.md,
                        modifier = Modifier.fillMaxWidth().testTag("playlist_name_input"),
                        seed = 3301,
                    )
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_save),
                        onCancel = onDismiss,
                        confirmEnabled = name.isNotBlank(),
                        onConfirm = {
                            viewModel.createPlaylist(name)
                            onDismiss()
                        },
                    )
                }
            }
        }

        is ActiveSheet.RenamePlaylist -> {
            var name by remember { mutableStateOf(activeSheet.playlist.name) }
            InkDialogShell(
                title = stringResource(R.string.lbl_rename_playlist),
                onDismiss = onDismiss,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.md)) {
                    InkletTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.lbl_name)) },
                        singleLine = true,
                        cornerRadius = AuxioRadius.md,
                        modifier = Modifier.fillMaxWidth(),
                        seed = 3310,
                    )
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_save),
                        onCancel = onDismiss,
                        confirmEnabled = name.isNotBlank(),
                        onConfirm = {
                            viewModel.renamePlaylist(activeSheet.playlist.id, name)
                            onDismiss()
                        },
                    )
                }
            }
        }

        is ActiveSheet.DeletePlaylist -> {
            InkDialogShell(
                title = stringResource(R.string.lbl_confirm_delete_playlist),
                onDismiss = onDismiss,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.md)) {
                    Text(
                        text = activeSheet.playlist.name,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_delete),
                        onCancel = onDismiss,
                        onConfirm = {
                            viewModel.deletePlaylist(activeSheet.playlist.id)
                            viewModel.popDetail()
                            onDismiss()
                        },
                    )
                }
            }
        }

        ActiveSheet.CustomizeTabs -> {
            var chosen by remember { mutableStateOf(settings.visibleTabs.toSet()) }
            InkDialogShell(title = stringResource(R.string.set_lib_tabs), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs)) {
                    LibraryTab.entries.forEach { tab ->
                        val checked = tab in chosen
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(AuxioRadius.sm))
                                    .clickable {
                                        val next =
                                            if (checked && chosen.size > 1) chosen - tab
                                            else chosen + tab
                                        chosen = next
                                    },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkletCheckbox(
                                checked = checked,
                                onCheckedChange = { isOn ->
                                    val next =
                                        if (!isOn && chosen.size > 1) chosen - tab
                                        else if (isOn) chosen + tab
                                        else chosen
                                    chosen = next
                                },
                                seed = 3400 + tab.ordinal,
                            )
                            Text(text = stringResource(tabLabelRes(tab)))
                        }
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_save),
                        onCancel = onDismiss,
                        onConfirm = {
                            val ordered = LibraryTab.entries.filter { it in chosen }
                            viewModel.updateSettings { it.copy(visibleTabs = ordered) }
                            onDismiss()
                        },
                    )
                }
            }
        }

        ActiveSheet.PreAmp -> {
            var db by remember { mutableFloatStateOf(settings.preAmpDb) }
            InkDialogShell(title = stringResource(R.string.set_replay_gain), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.md)) {
                    Text(
                        text = stringResource(R.string.fmt_pre_amp_db, db),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    InkletSlider(
                        value = db,
                        onValueChange = { db = it },
                        valueRange = -15f..0f,
                        modifier = Modifier.fillMaxWidth(),
                        seed = 3501,
                    )
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_save),
                        onCancel = onDismiss,
                        onConfirm = {
                            viewModel.updateSettings { it.copy(preAmpDb = db) }
                            onDismiss()
                        },
                    )
                }
            }
        }

        ActiveSheet.Separators -> {
            var comma by remember { mutableStateOf(settings.sepComma) }
            var slash by remember { mutableStateOf(settings.sepSlash) }
            var amp by remember { mutableStateOf(settings.sepAnd) }
            var plus by remember { mutableStateOf(settings.sepPlus) }

            InkDialogShell(title = stringResource(R.string.set_separators), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs)) {
                    SeparatorCheckRow(stringResource(R.string.set_separators_comma), comma, 3601) { comma = it }
                    SeparatorCheckRow(stringResource(R.string.set_separators_slash), slash, 3602) { slash = it }
                    SeparatorCheckRow(stringResource(R.string.set_separators_and), amp, 3603) { amp = it }
                    SeparatorCheckRow(stringResource(R.string.set_separators_plus), plus, 3604) { plus = it }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_save),
                        onCancel = onDismiss,
                        onConfirm = {
                            viewModel.updateSettings {
                                it.copy(sepComma = comma, sepSlash = slash, sepAnd = amp, sepPlus = plus)
                            }
                            onDismiss()
                        },
                    )
                }
            }
        }

        ActiveSheet.ThemePicker -> {
            InkDialogShell(title = stringResource(R.string.set_theme), onDismiss = onDismiss) {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                ) {
                    val options =
                        listOf(
                            ThemeMode.LIGHT to R.string.set_theme_light,
                            ThemeMode.DARK to R.string.set_theme_dark,
                            ThemeMode.SYSTEM to R.string.set_theme_auto,
                        )
                    val view = LocalView.current
                    val style = LocalAppVisualStyle.current
                    val applyMode: (ThemeMode) -> Unit = { mode ->
                        if (style == AppVisualStyle.LIQUID_GLASS) LiquidGlassHaptics.tap(view)
                        viewModel.updateSettings { it.copy(themeMode = mode) }
                        onDismiss()
                    }
                    options.forEachIndexed { idx, (mode, labelRes) ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(AuxioRadius.sm))
                                    .clickable { applyMode(mode) }
                                    .padding(end = AuxioSpace.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkletRadioButton(
                                selected = settings.themeMode == mode,
                                onClick = { applyMode(mode) },
                                seed = 3700 + idx,
                            )
                            Text(text = stringResource(labelRes))
                        }
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        onCancel = onDismiss,
                    )
                }
            }
        }

        ActiveSheet.VisualStylePicker -> {
            InkDialogShell(
                title = stringResource(R.string.set_visual_style),
                onDismiss = onDismiss,
            ) {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                ) {
                    val options =
                        listOf(
                            Triple(
                                AppVisualStyle.INKLET,
                                R.string.set_style_inklet,
                                R.string.set_style_inklet_desc,
                            ),
                            Triple(
                                AppVisualStyle.MATERIAL3,
                                R.string.set_style_m3,
                                R.string.set_style_m3_desc,
                            ),
                            Triple(
                                AppVisualStyle.LIQUID_GLASS,
                                R.string.set_style_liquid,
                                R.string.set_style_liquid_desc,
                            ),
                            Triple(
                                AppVisualStyle.BLUR_THEME,
                                R.string.set_style_blur,
                                R.string.set_style_blur_desc,
                            ),
                            Triple(
                                AppVisualStyle.NOTHING_OS,
                                R.string.set_style_nothing,
                                R.string.set_style_nothing_desc,
                            ),
                        )
                    val view = LocalView.current
                    val currentStyle = LocalAppVisualStyle.current
                    val applyStyle: (AppVisualStyle) -> Unit = { style ->
                        if (currentStyle == AppVisualStyle.LIQUID_GLASS) LiquidGlassHaptics.tap(view)
                        else if (currentStyle == AppVisualStyle.BLUR_THEME) com.example.ui.theme.BlurHaptics.tap(view)
                        else if (currentStyle == AppVisualStyle.NOTHING_OS) NothingHaptics.click(view)
                        viewModel.updateSettings { it.copy(visualStyle = style) }
                        onDismiss()
                    }
                    options.forEachIndexed { idx, (style, labelRes, descRes) ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(AuxioRadius.sm))
                                    .clickable { applyStyle(style) }
                                    .padding(vertical = AuxioSpace.xs, horizontal = AuxioSpace.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkletRadioButton(
                                selected = settings.visualStyle == style,
                                onClick = { applyStyle(style) },
                                seed = 3750 + idx,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = stringResource(descRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        onCancel = onDismiss,
                    )
                }
            }
        }

        ActiveSheet.LanguagePicker -> {
            val context = LocalContext.current
            val view = LocalView.current
            val style = LocalAppVisualStyle.current
            val activeLang = remember { AppLanguageManager.getSavedLanguage(context) }
            InkDialogShell(
                title = stringResource(R.string.set_language),
                onDismiss = onDismiss,
            ) {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                ) {
                    val options =
                        listOf(
                            AppLanguage.SYSTEM to R.string.set_lang_system,
                            AppLanguage.ARABIC to R.string.set_lang_ar,
                            AppLanguage.ENGLISH to R.string.set_lang_en,
                        )
                    val applyLanguage: (AppLanguage) -> Unit = { chosen ->
                        if (style == AppVisualStyle.LIQUID_GLASS) LiquidGlassHaptics.tap(view)
                        viewModel.updateSettings { it.copy(appLanguage = chosen) }
                        onDismiss()
                        AppLanguageManager.applyLanguage(context, chosen)
                    }
                    options.forEachIndexed { idx, (lang, labelRes) ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(AuxioRadius.sm))
                                    .clickable { applyLanguage(lang) }
                                    .padding(end = AuxioSpace.sm)
                                    .testTag("lang_option_${lang.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkletRadioButton(
                                selected = activeLang == lang,
                                onClick = { applyLanguage(lang) },
                                seed = 3740 + idx,
                            )
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        onCancel = onDismiss,
                    )
                }
            }
        }

        ActiveSheet.SleepTimer -> {
            val options = listOf(0, 15, 30, 45, 60)
            InkDialogShell(title = stringResource(R.string.lbl_sleep_timer), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm)) {
                    if (sleepTimerRemainingSec > 0L) {
                        Text(
                            text =
                                stringResource(
                                    R.string.fmt_timer_remaining,
                                    formatDuration(sleepTimerRemainingSec * 1000L),
                                ),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    options.forEach { minutes ->
                        val label =
                            if (minutes == 0) stringResource(R.string.lbl_timer_off)
                            else stringResource(R.string.fmt_minutes, minutes)
                        SheetActionItem(label) {
                            viewModel.setSleepTimerMinutes(minutes)
                            onDismiss()
                        }
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        onCancel = onDismiss,
                    )
                }
            }
        }

        ActiveSheet.PlaybackSpeed -> {
            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
            var liveSpeed by remember { mutableFloatStateOf(playbackSpeed) }
            InkDialogShell(
                title = stringResource(R.string.lbl_playback_speed),
                onDismiss = onDismiss,
            ) {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                ) {
                    speeds.forEachIndexed { idx, value ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(AuxioRadius.sm))
                                    .clickable {
                                        liveSpeed = value
                                        viewModel.setPlaybackSpeed(value)
                                        onDismiss()
                                    },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkletRadioButton(
                                selected = kotlin.math.abs(liveSpeed - value) < 0.01f,
                                onClick = {
                                    liveSpeed = value
                                    viewModel.setPlaybackSpeed(value)
                                    onDismiss()
                                },
                                seed = 3750 + idx,
                            )
                            Text(
                                text = String.format(Locale.getDefault(), "%.2gx", value),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        onCancel = onDismiss,
                    )
                }
            }
        }

        ActiveSheet.Crossfade -> {
            var seconds by remember { mutableIntStateOf(settings.crossfadeSec.coerceIn(0, 10)) }
            val presets = listOf(0, 3, 5, 8, 10)
            InkDialogShell(title = stringResource(R.string.lbl_crossfade), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.md)) {
                    Text(
                        text =
                            if (seconds <= 0) stringResource(R.string.lbl_crossfade_off)
                            else stringResource(R.string.fmt_crossfade_sec, seconds),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InkletSlider(
                        value = seconds.toFloat(),
                        onValueChange = { seconds = kotlin.math.round(it).toInt().coerceIn(0, 10) },
                        valueRange = 0f..10f,
                        modifier = Modifier.fillMaxWidth().testTag("crossfade_slider"),
                        seed = 3760,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                    ) {
                        presets.forEachIndexed { idx, value ->
                            InkletFilterChip(
                                selected = seconds == value,
                                onClick = { seconds = value },
                                label = {
                                    Text(
                                        text =
                                            if (value == 0) stringResource(R.string.lbl_timer_off)
                                            else "${value}s",
                                        maxLines = 1,
                                    )
                                },
                                cornerRadius = AuxioRadius.md,
                                modifier = Modifier.weight(1f).testTag("crossfade_preset_$value"),
                                seed = 3770 + idx,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.msg_crossfade_quran_red_line),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DialogButtons(
                        cancelLabel = stringResource(R.string.lbl_cancel),
                        confirmLabel = stringResource(R.string.lbl_save),
                        onCancel = onDismiss,
                        onConfirm = {
                            viewModel.updateSettings { it.copy(crossfadeSec = seconds) }
                            onDismiss()
                        },
                    )
                }
            }
        }

        ActiveSheet.About -> {
            val dialogContext = LocalContext.current
            InkDialogShell(title = stringResource(R.string.lbl_about), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.info_app_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    InkletDivider(seed = 3801)
                    Text(
                        text = stringResource(R.string.info_version_line),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.about_license_line),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DialogButtons(
                        cancelLabel = stringResource(R.string.about_link_github),
                        confirmLabel = stringResource(R.string.about_link_website),
                        onCancel = {
                            runCatching {
                                dialogContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/abdullah4xx/Sawt")))
                            }
                        },
                        onConfirm = {
                            runCatching {
                                dialogContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://abdullah4xx.github.io/Sawt/")))
                            }
                            onDismiss()
                        },
                    )
                }
            }
        }

        ActiveSheet.AudioDevices -> Unit
    }
}

@Composable
private fun InkDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val style = LocalAppVisualStyle.current
    val isLiquid = style == AppVisualStyle.LIQUID_GLASS
    val isBlur = style == AppVisualStyle.BLUR_THEME

    if (isBlur) {
        BackHandler(onBack = onDismiss)
        val overlayBlur = LocalOverlayBlurHazeState.current
        val bloom = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            bloom.animateTo(1f, BlurMotion.gentleSpring())
        }
        val shellShape = RoundedCornerShape(28.dp)
        Box(modifier = Modifier.fillMaxSize()) {
            // Full-screen Thin Haze scrim blurring the live screen directly behind the dialog
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = bloom.value.coerceIn(0f, 1f) }
                        .blurGlassSurface(
                            shape = RectangleShape,
                            tier = BlurSurfaceTier.BASE,
                            hazeStateOverride = overlayBlur,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
            CompositionLocalProvider(LocalBlurHazeState provides overlayBlur) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = AuxioSpace.lg)
                            .widthIn(max = 520.dp)
                            .graphicsLayer {
                                val t = bloom.value
                                val s = 0.94f + 0.06f * t
                                scaleX = s
                                scaleY = s
                                alpha = t.coerceIn(0f, 1f)
                            }
                            .blurGlassSurface(
                                shape = shellShape,
                                tier = BlurSurfaceTier.SHEET,
                                hazeStateOverride = overlayBlur,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(AuxioSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    content()
                }
            }
        }
        return
    }

    if (isLiquid) {
        BackHandler(onBack = onDismiss)
        val overlayLiquid = LocalOverlayLiquidState.current
        val bloom = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            bloom.animateTo(1f, LiquidGlassMotion.sheetBloomSpring())
        }
        val d = com.example.ui.theme.LocalLiquidDarkProgress.current.coerceIn(0f, 1f)
        val shellShape = RoundedCornerShape(30.dp)
        val scrimColor = androidx.compose.ui.graphics.lerp(Color(0x380E1424), Color(0x66040508), d)
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle optical scrim dimming the live screen directly behind the refracting glass dialog
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = bloom.value.coerceIn(0f, 1f) }
                        .background(scrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
            CompositionLocalProvider(LocalLiquidState provides overlayLiquid) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = AuxioSpace.lg)
                            .widthIn(max = 520.dp)
                            .graphicsLayer {
                                val t = bloom.value
                                val s = 0.90f + 0.10f * t
                                scaleX = s
                                scaleY = s
                                alpha = t.coerceIn(0f, 1f)
                            }
                            .liquidGlass(
                                shape = shellShape,
                                preset = LiquidGlassPreset.SHEET,
                                stateOverride = overlayLiquid,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(AuxioSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    content()
                }
            }
        }
        return
    }

    Dialog(onDismissRequest = onDismiss) {
        when {
            else -> {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .inkletSurface(
                                containerColor = MaterialTheme.colorScheme.background,
                                ink = MaterialTheme.colorScheme.outline,
                                cornerRadius = AuxioRadius.lg,
                                seed = title.hashCode(),
                            )
                            .padding(AuxioSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    label: String,
    onClick: () -> Unit,
) {
    val style = LocalAppVisualStyle.current
    if (style == AppVisualStyle.BLUR_THEME) {
        val view = LocalView.current
        val itemShape = RoundedCornerShape(16.dp)
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .blurGlassSurface(
                        shape = itemShape,
                        tier = BlurSurfaceTier.CARD,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            BlurHaptics.tap(view)
                            onClick()
                        },
                    ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.md),
            )
        }
        return
    }
    if (style == AppVisualStyle.LIQUID_GLASS) {
        val view = LocalView.current
        val interactionSource = remember { MutableInteractionSource() }
        val pressProgress = rememberLiquidPressProgress(interactionSource)
        var focalPoint by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
        val itemShape = RoundedCornerShape(16.dp)
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .liquidTouchPointTracker { focalPoint = it }
                    .liquidSquish(
                        pressProgress = { pressProgress.value },
                        amplitude = 0.05f,
                        tiltFocal = { focalPoint },
                        tiltDegrees = 3.5f,
                    )
                    .liquidGlass(
                        shape = itemShape,
                        preset = LiquidGlassPreset.CARD,
                        pressProgress = { pressProgress.value },
                        focalPoint = { focalPoint },
                    )
                    .clip(itemShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            LiquidGlassHaptics.tap(view)
                            onClick()
                        },
                    ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.md),
            )
        }
        return
    }
    InkletCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface,
        ink = MaterialTheme.colorScheme.outlineVariant,
        cornerRadius = AuxioRadius.sm,
        seed = label.hashCode(),
        onClick = onClick,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = AuxioSpace.md, vertical = AuxioSpace.md),
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SeparatorCheckRow(
    label: String,
    checked: Boolean,
    seed: Int,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AuxioRadius.sm))
                .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InkletCheckbox(checked = checked, onCheckedChange = onCheckedChange, seed = seed)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun DialogButtons(
    cancelLabel: String,
    onCancel: () -> Unit,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    onConfirm: (() -> Unit)? = null,
) {
    AuxioButtonInkScope {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AuxioSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm, Alignment.End),
        ) {
            InkletButton(
                onClick = onCancel,
                variant = InkletVariant.Outline,
                cornerRadius = AuxioRadius.md,
                seed = 3901,
            ) {
                Text(cancelLabel)
            }
            if (confirmLabel != null && onConfirm != null) {
                InkletButton(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    variant = InkletVariant.Solid,
                    cornerRadius = AuxioRadius.md,
                    seed = 3902,
                ) {
                    Text(confirmLabel)
                }
            }
        }
    }
}

private fun sortFieldLabel(field: SortField): Int =
    when (field) {
        SortField.NAME -> R.string.lbl_name
        SortField.ARTIST -> R.string.lbl_artist
        SortField.ALBUM -> R.string.lbl_album
        SortField.DATE -> R.string.lbl_date
        SortField.DURATION -> R.string.lbl_duration
        SortField.TRACK -> R.string.lbl_track
        SortField.SONG_COUNT -> R.string.lbl_song_count
        SortField.DATE_ADDED -> R.string.lbl_date_added
    }
