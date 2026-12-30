package com.example.ui.components

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AuxioSettings
import com.example.data.LibraryTab
import com.example.data.Playlist
import com.example.data.SortField
import com.example.data.SortOption
import com.example.data.formatDuration
import com.example.ui.ActiveSheet
import com.example.ui.AuxioViewModel
import com.example.ui.screens.tabLabelRes
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AdaptiveCheckbox
import com.example.ui.theme.AdaptiveDivider
import com.example.ui.theme.AdaptiveFilterChip
import com.example.ui.theme.AdaptiveRadioButton
import com.example.ui.theme.AdaptiveSlider
import com.example.ui.theme.AdaptiveTextField
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguageManager
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioButtonInkScope
import com.example.ui.theme.AuxioRadius
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.BlurHaptics
import com.example.ui.theme.LiquidGlassHaptics
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.ThemeMode
import dev.ggoggam.inklet.material3.InkletVariant
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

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
        ActiveSheet.NowPlaying, ActiveSheet.Queue, ActiveSheet.AudioDevices -> Unit

        is ActiveSheet.SongMenu -> {
            SongMenuSheet(
                song = activeSheet.song,
                fromPlaylistId = activeSheet.fromPlaylistId,
                isFav = activeSheet.song.id in favoriteIds,
                viewModel = viewModel,
                onDismiss = onDismiss,
            )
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
                        AdaptiveButton(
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
                remember(selectedTab) {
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
                            AdaptiveRadioButton(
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
                    AdaptiveDivider(seed = 3250)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = AuxioSpace.xs),
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    ) {
                        AdaptiveFilterChip(
                            selected = ascending,
                            onClick = { ascending = true },
                            label = { Text(stringResource(R.string.lbl_sort_asc)) },
                            cornerRadius = AuxioRadius.md,
                            modifier = Modifier.weight(1f),
                            seed = 3260,
                        )
                        AdaptiveFilterChip(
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
                    AdaptiveTextField(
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
                    AdaptiveTextField(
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
                            AdaptiveCheckbox(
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
                    AdaptiveSlider(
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
                        remember {
                            listOf(
                                ThemeMode.LIGHT to R.string.set_theme_light,
                                ThemeMode.DARK to R.string.set_theme_dark,
                                ThemeMode.SYSTEM to R.string.set_theme_auto,
                            )
                        }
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
                            AdaptiveRadioButton(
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
                        remember {
                            listOf(
                                Triple(AppVisualStyle.INKLET, R.string.set_style_inklet, R.string.set_style_inklet_desc),
                                Triple(AppVisualStyle.MATERIAL3, R.string.set_style_m3, R.string.set_style_m3_desc),
                                Triple(AppVisualStyle.LIQUID_GLASS, R.string.set_style_liquid, R.string.set_style_liquid_desc),
                                Triple(AppVisualStyle.BLUR_THEME, R.string.set_style_blur, R.string.set_style_blur_desc),
                            )
                        }
                    val view = LocalView.current
                    val currentStyle = LocalAppVisualStyle.current
                    val applyStyle: (AppVisualStyle) -> Unit = { style ->
                        if (currentStyle == AppVisualStyle.LIQUID_GLASS) LiquidGlassHaptics.tap(view)
                        else if (currentStyle == AppVisualStyle.BLUR_THEME) BlurHaptics.tap(view)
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
                            AdaptiveRadioButton(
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
                        remember {
                            listOf(
                                AppLanguage.SYSTEM to R.string.set_lang_system,
                                AppLanguage.ARABIC to R.string.set_lang_ar,
                                AppLanguage.ENGLISH to R.string.set_lang_en,
                            )
                        }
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
                            AdaptiveRadioButton(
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
            val options = remember { listOf(0, 15, 30, 45, 60) }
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
            val speeds = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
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
                            AdaptiveRadioButton(
                                selected = abs(liveSpeed - value) < 0.01f,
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
            val presets = remember { listOf(0, 3, 5, 8, 10) }
            InkDialogShell(title = stringResource(R.string.lbl_crossfade), onDismiss = onDismiss) {
                Column(verticalArrangement = Arrangement.spacedBy(AuxioSpace.md)) {
                    Text(
                        text =
                            if (seconds <= 0) stringResource(R.string.lbl_crossfade_off)
                            else stringResource(R.string.fmt_crossfade_sec, seconds),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    AdaptiveSlider(
                        value = seconds.toFloat(),
                        onValueChange = { seconds = round(it).toInt().coerceIn(0, 10) },
                        valueRange = 0f..10f,
                        modifier = Modifier.fillMaxWidth().testTag("crossfade_slider"),
                        seed = 3760,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.xs),
                    ) {
                        presets.forEachIndexed { idx, value ->
                            AdaptiveFilterChip(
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
                    AdaptiveDivider(seed = 3801)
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
    }
}
