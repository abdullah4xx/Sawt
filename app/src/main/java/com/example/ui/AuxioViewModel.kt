package com.example.ui

import android.app.Application
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.bluetooth.BluetoothDeviceIntelligenceEngine
import com.example.audio.bluetooth.BluetoothEngineState
import com.example.audio.bluetooth.SmartAudioSettings
import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.data.Album
import com.example.data.Artist
import com.example.data.AuxioDatabase
import com.example.data.AuxioSettings
import com.example.data.Genre
import com.example.data.LibraryLoadState
import com.example.data.LibraryTab
import com.example.data.ListeningHistoryEntity
import com.example.data.MediaStoreRepository
import com.example.data.MusicLibrary
import com.example.data.PlaybackState
import com.example.data.Playlist
import com.example.data.PlaylistRepository
import com.example.data.SearchFilter
import com.example.data.SettingsRepository
import com.example.data.SmartPlaylistType
import com.example.data.Song
import com.example.data.SortField
import com.example.data.SortOption
import com.example.data.VolumeControlState
import com.example.data.sortKey
import com.example.playback.PlaybackController
import com.example.playback.QuranRecitationGuard
import com.example.widget.AuxioMusicWidgetProvider
import com.example.widget.WidgetRenderState
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RootDestination {
    LIBRARY,
    SEARCH,
    SETTINGS,
}

sealed interface DetailRoute {
    data class AlbumDetail(val albumId: Long) : DetailRoute

    data class ArtistDetail(val artistId: Long) : DetailRoute

    data class GenreDetail(val genreName: String) : DetailRoute

    data class PlaylistDetail(val playlistId: Long) : DetailRoute

    data class SmartPlaylistDetail(val type: SmartPlaylistType) : DetailRoute
}

sealed interface ActiveSheet {
    data object NowPlaying : ActiveSheet

    data object Queue : ActiveSheet

    data class SongMenu(val song: Song, val fromPlaylistId: Long? = null) : ActiveSheet

    data class AddToPlaylist(val songs: List<Song>) : ActiveSheet

    data class SongDetail(val song: Song) : ActiveSheet

    data class DeleteSong(val song: Song) : ActiveSheet

    data object Sort : ActiveSheet

    data object NewPlaylist : ActiveSheet

    data class RenamePlaylist(val playlist: Playlist) : ActiveSheet

    data class DeletePlaylist(val playlist: Playlist) : ActiveSheet

    data object CustomizeTabs : ActiveSheet

    data object PreAmp : ActiveSheet

    data object Separators : ActiveSheet

    data object ThemePicker : ActiveSheet

    data object VisualStylePicker : ActiveSheet

    data object LanguagePicker : ActiveSheet

    data object SleepTimer : ActiveSheet

    data object PlaybackSpeed : ActiveSheet

    data object Crossfade : ActiveSheet

    data object About : ActiveSheet

    data object AudioDevices : ActiveSheet
}

enum class SettingsCategory {
    HUB,
    UI,
    PERSONALIZE,
    AUDIO,
    MUSIC,
    ABOUT,
}

class AuxioViewModel(application: Application) : AndroidViewModel(application) {
    private val mediaStoreRepository = MediaStoreRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val playlistRepository =
        PlaylistRepository(
            AuxioDatabase.getInstance(application).playlistDao(),
            AuxioDatabase.getInstance(application).favoriteDao(),
            AuxioDatabase.getInstance(application).historyDao(),
        )
    private val playbackController = PlaybackController(application)
    private var autoPausedByBluetooth = false
    private val bluetoothEngine =
        BluetoothDeviceIntelligenceEngine(
            context = application,
            onAutoPauseRequested = {
                if (playbackController.state.value.isPlaying) {
                    autoPausedByBluetooth = true
                    playbackController.pause()
                }
            },
            onAutoResumeRequested = {
                if (autoPausedByBluetooth && playbackController.state.value.currentSong != null) {
                    autoPausedByBluetooth = false
                    playbackController.resume()
                }
            },
        )
    val bluetoothState: StateFlow<BluetoothEngineState> = bluetoothEngine.state
    private val audioManager = application.getSystemService(AudioManager::class.java)
    private var sleepTimerJob: kotlinx.coroutines.Job? = null
    private var volumeHudJob: kotlinx.coroutines.Job? = null
    private var volumeReceiverRegistered = false
    private var lastVolumeOverrideAtMs = 0L
    private var volumeEventSeq = 0L

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    /** Watches MediaStore so a track added by another app shows up without a manual rescan. */
    private var mediaObserver: ContentObserver? = null

    private var mediaRescanJob: Job? = null

    private val _rawLibrary = MutableStateFlow(MusicLibrary())
    private val _isScanning = MutableStateFlow(false)
    private val _scanError = MutableStateFlow<String?>(null)

    private val _rootDestination = MutableStateFlow(RootDestination.LIBRARY)
    val rootDestination: StateFlow<RootDestination> = _rootDestination.asStateFlow()

    private val _selectedTab = MutableStateFlow(LibraryTab.SONGS)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _detailStack = MutableStateFlow<List<DetailRoute>>(emptyList())
    val detailStack: StateFlow<List<DetailRoute>> = _detailStack.asStateFlow()

    private val _activeSheet = MutableStateFlow<ActiveSheet?>(null)
    val activeSheet: StateFlow<ActiveSheet?> = _activeSheet.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _showFavoritesOnly = MutableStateFlow(false)
    val showFavoritesOnly: StateFlow<Boolean> = _showFavoritesOnly.asStateFlow()

    private val _settingsCategory = MutableStateFlow(SettingsCategory.HUB)
    val settingsCategory: StateFlow<SettingsCategory> = _settingsCategory.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow(0L)
    val sleepTimerRemainingSec: StateFlow<Long> = _sleepTimerRemainingSec.asStateFlow()

    private val _volumeState = MutableStateFlow(readSystemVolumeSnapshot(boostPercent = 100, visible = false))
    val volumeState: StateFlow<VolumeControlState> = _volumeState.asStateFlow()

    private val volumeChangeReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                    syncVolumeStateFromSystem()
                }
            }
        }

    val favoriteIds: StateFlow<Set<Long>> =
        playlistRepository.favoriteIds.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    private val _sortOptions =
        MutableStateFlow(
            mapOf(
                LibraryTab.SONGS to SortOption(SortField.NAME, true),
                LibraryTab.ALBUMS to SortOption(SortField.NAME, true),
                LibraryTab.ARTISTS to SortOption(SortField.NAME, true),
                LibraryTab.GENRES to SortOption(SortField.NAME, true),
                LibraryTab.PLAYLISTS to SortOption(SortField.NAME, true),
            ),
        )
    val sortOptions: StateFlow<Map<LibraryTab, SortOption>> = _sortOptions.asStateFlow()

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _onboardingDone = MutableStateFlow(settingsRepository.isFirstInstallOnboardingDone())
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    val settings: StateFlow<AuxioSettings> =
        settingsRepository.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AuxioSettings(),
        )

    val playlists: StateFlow<List<Playlist>> =
        playlistRepository.playlists.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val historyEntries: StateFlow<List<ListeningHistoryEntity>> =
        playlistRepository.historyEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val playbackState: StateFlow<PlaybackState> = playbackController.state

    val libraryState: StateFlow<LibraryLoadState> =
        combine(
            _hasPermission,
            _isScanning,
            _scanError,
            _rawLibrary,
            playlists,
        ) { hasPerm, scanning, error, raw, pls ->
            when {
                !hasPerm -> LibraryLoadState.NeedsPermission
                scanning && raw.songs.isEmpty() -> LibraryLoadState.Loading
                error != null && raw.songs.isEmpty() -> LibraryLoadState.Error(error)
                else -> LibraryLoadState.Ready(raw.copy(playlists = pls))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LibraryLoadState.NeedsPermission,
        )

    init {
        bluetoothEngine.start()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { File(application.filesDir, "demo_audio").deleteRecursively() }
        }
        runCatching {
            ContextCompat.registerReceiver(
                application,
                volumeChangeReceiver,
                IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
                ContextCompat.RECEIVER_EXPORTED,
            )
            volumeReceiverRegistered = true
        }
        viewModelScope.launch {
            settingsRepository.settings.first()
            _settingsLoaded.value = true
        }
        viewModelScope.launch {
            settings.collect { current ->
                if (current.onboardingCompleted && !_onboardingDone.value) {
                    settingsRepository.markFirstInstallOnboardingDone()
                    _onboardingDone.value = true
                }
                playbackController.updateSettings(current)
                if (!current.volumeBoostEnabled && _volumeState.value.boostPercent > 100) {
                    applyBoostPercent(100, showHud = false)
                }
                if (_selectedTab.value !in current.visibleTabs) {
                    _selectedTab.value = current.visibleTabs.first()
                }
            }
        }
        viewModelScope.launch {
            var lastRecordedSongId: Long? = null
            var lastFullWidgetSignature: String? = null
            combine(playbackState, favoriteIds) { pb, favs -> pb to favs }
                .collect { (pb, favs) ->
                    val current = pb.currentSong
                    if (current == null) {
                        lastRecordedSongId = null
                    } else if (pb.isPlaying && current.id != lastRecordedSongId) {
                        lastRecordedSongId = current.id
                        playlistRepository.recordSongPlay(current.id)
                    }
                    val signature =
                        "${current?.id ?: -1L}|${pb.isPlaying}|${current != null && current.id in favs}|${pb.durationMs}|${current?.title.orEmpty()}"
                    val fullUpdate = signature != lastFullWidgetSignature
                    lastFullWidgetSignature = signature
                    pushWidgetSnapshot(pb, favs, fullUpdate = fullUpdate)
                }
        }
    }

    private fun pushWidgetSnapshot(
        pb: PlaybackState,
        favs: Set<Long>,
        fullUpdate: Boolean,
    ) {
        val song = pb.currentSong
        val state =
            if (song != null) {
                WidgetRenderState(
                    songId = song.id,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    filePath = song.path,
                    formatLabel =
                        song.path.takeIf { it.isNotBlank() }?.let { File(it).extension.uppercase() }.orEmpty(),
                    albumArtUri = song.albumArtUri?.toString().orEmpty(),
                    positionMs = pb.positionMs,
                    durationMs = pb.durationMs,
                    isPlaying = pb.isPlaying,
                    isFavorite = song.id in favs,
                    isProtectedRecitation = QuranRecitationGuard.isProtectedRecitation(song),
                )
            } else {
                WidgetRenderState()
            }
        if (fullUpdate) {
            AuxioMusicWidgetProvider.updateAllWidgets(getApplication(), state)
        } else {
            AuxioMusicWidgetProvider.updatePlaybackProgress(getApplication(), state)
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _hasPermission.value = granted
        if (granted) {
            startMediaObserver()
            scanLibrary()
        }
    }

    /**
     * Rescans a moment after MediaStore reports a change. Downloads, Bluetooth transfers and
     * file-manager edits all land as one or more change events, so the scan is debounced.
     */
    private fun startMediaObserver() {
        if (mediaObserver != null) return
        val resolver = getApplication<Application>().contentResolver
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    scheduleRescan()
                }
            }
        val registered =
            runCatching {
                resolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
                true
            }.getOrDefault(false)
        if (registered) mediaObserver = observer
    }

    private fun scheduleRescan() {
        mediaRescanJob?.cancel()
        mediaRescanJob =
            viewModelScope.launch {
                delay(1_500)
                scanLibrary(silent = true)
            }
    }

    fun scanLibrary(silent: Boolean = false) {
        if (!_hasPermission.value) return
        viewModelScope.launch {
            if (!silent) _isScanning.value = true
            _scanError.value = null
            runCatching { mediaStoreRepository.scanLibrary(settings.value) }
                .onSuccess { scanned -> _rawLibrary.value = scanned }
                .onFailure { err -> if (!silent) _scanError.value = err.message ?: "Scan failed" }
            if (!silent) _isScanning.value = false
        }
    }

    fun selectRoot(destination: RootDestination) {
        _rootDestination.value = destination
        if (destination != RootDestination.LIBRARY) {
            _detailStack.value = emptyList()
        }
        if (destination != RootDestination.SETTINGS) {
            _settingsCategory.value = SettingsCategory.HUB
        }
    }

    fun openSettingsCategory(category: SettingsCategory) {
        _settingsCategory.value = category
    }

    fun openSettings(category: SettingsCategory) {
        _rootDestination.value = RootDestination.SETTINGS
        _settingsCategory.value = category
    }

    fun setShowFavoritesOnly(favoritesOnly: Boolean) {
        _showFavoritesOnly.value = favoritesOnly
    }

    fun toggleFavorite(songId: Long) {
        val current = songId in favoriteIds.value
        viewModelScope.launch {
            playlistRepository.toggleFavorite(songId, current)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes <= 0) {
            _sleepTimerRemainingSec.value = 0L
            return
        }
        var remaining = minutes * 60L
        _sleepTimerRemainingSec.value = remaining
        sleepTimerJob =
            viewModelScope.launch {
                while (remaining > 0L) {
                    kotlinx.coroutines.delay(1_000L)
                    remaining -= 1L
                    _sleepTimerRemainingSec.value = remaining
                }
                playbackController.pause()
            }
    }

    fun setPlaybackSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)

    fun onHardwareVolumeUp(isRepeat: Boolean) {
        val beforeStep = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val maxStep = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val currentBoost = _volumeState.value.boostPercent
        val boostEnabled = settings.value.volumeBoostEnabled

        if (beforeStep < maxStep) {
            audioManager?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
            val afterStep = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: beforeStep
            val effectiveStep = if (afterStep > beforeStep) afterStep else (beforeStep + 1).coerceAtMost(maxStep)
            applyBoostPercent(100, showHud = true, overrideSystemStep = effectiveStep, direction = 1)
        } else if (boostEnabled) {
            // Stop at 100% when holding Vol+ from below 100%; each discrete press above 100% steps 150 -> 200 -> 300 -> 400.
            if (isRepeat) {
                showVolumeHud(direction = if (currentBoost >= 400) 1 else 0)
                return
            }
            val nextBoost =
                when {
                    currentBoost < 150 -> 150
                    currentBoost < 200 -> 200
                    currentBoost < 300 -> 300
                    else -> 400
                }
            applyBoostPercent(nextBoost, showHud = true, overrideSystemStep = maxStep, direction = 1)
        } else {
            showVolumeHud(direction = 1)
        }
    }

    fun onHardwareVolumeDown(isRepeat: Boolean) {
        val currentBoost = _volumeState.value.boostPercent
        val maxStep = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        if (currentBoost > 100) {
            if (isRepeat) {
                showVolumeHud(direction = 0)
                return
            }
            val nextBoost =
                when {
                    currentBoost > 300 -> 300
                    currentBoost > 200 -> 200
                    currentBoost > 150 -> 150
                    else -> 100
                }
            applyBoostPercent(nextBoost, showHud = true, overrideSystemStep = maxStep, direction = -1)
        } else {
            val beforeStep = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
            audioManager?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
            val afterStep = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: beforeStep
            val effectiveStep = if (afterStep < beforeStep) afterStep else (beforeStep - 1).coerceAtLeast(0)
            applyBoostPercent(100, showHud = true, overrideSystemStep = effectiveStep, direction = -1)
        }
    }

    fun setTargetVolumePercent(percent: Int) {
        val maxStep = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val boostEnabled = settings.value.volumeBoostEnabled
        val maxAllowed = if (boostEnabled) 400 else 100
        val clamped = percent.coerceIn(0, maxAllowed)
        val prevEffective = _volumeState.value.effectivePercent
        val dir = if (clamped > prevEffective) 1 else if (clamped < prevEffective) -1 else 0

        if (clamped <= 100) {
            val targetStep = ((clamped / 100f) * maxStep).let { kotlin.math.round(it).toInt() }.coerceIn(0, maxStep)
            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
            applyBoostPercent(100, showHud = true, overrideSystemStep = targetStep, direction = dir)
        } else {
            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, maxStep, 0)
            val snappedTier =
                when {
                    clamped < 175 -> 150
                    clamped < 250 -> 200
                    clamped < 350 -> 300
                    else -> 400
                }
            applyBoostPercent(snappedTier, showHud = true, overrideSystemStep = maxStep, direction = dir)
        }
    }

    fun showVolumeHud(direction: Int = 0) {
        volumeEventSeq += 1L
        _volumeState.value =
            readSystemVolumeSnapshot(
                boostPercent = _volumeState.value.boostPercent,
                visible = true,
                direction = direction,
                seq = volumeEventSeq,
            )
        scheduleVolumeHudAutoHide()
    }

    fun holdVolumeHudOpen() {
        volumeHudJob?.cancel()
        if (!_volumeState.value.hudVisible) {
            _volumeState.update { it.copy(hudVisible = true) }
        }
    }

    fun scheduleVolumeHudAutoHide() {
        volumeHudJob?.cancel()
        volumeHudJob =
            viewModelScope.launch {
                kotlinx.coroutines.delay(2_600L)
                _volumeState.update { it.copy(hudVisible = false) }
            }
    }

    fun dismissVolumeHud() {
        volumeHudJob?.cancel()
        _volumeState.update { it.copy(hudVisible = false) }
    }

    private fun syncVolumeStateFromSystem() {
        if (android.os.SystemClock.elapsedRealtime() - lastVolumeOverrideAtMs < 180L) {
            return
        }
        val currentStep = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val maxStep = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val nextBoost =
            if (currentStep < maxStep && _volumeState.value.boostPercent > 100) {
                playbackController.setVolumeBoostPercent(100)
                100
            } else {
                _volumeState.value.boostPercent
            }
        val prevEffective = _volumeState.value.effectivePercent
        val snapshot =
            readSystemVolumeSnapshot(
                boostPercent = nextBoost,
                visible = _volumeState.value.hudVisible,
            )
        val dir =
            when {
                snapshot.effectivePercent > prevEffective -> 1
                snapshot.effectivePercent < prevEffective -> -1
                else -> _volumeState.value.lastDirection
            }
        if (snapshot.effectivePercent != prevEffective) {
            volumeEventSeq += 1L
        }
        _volumeState.value = snapshot.copy(eventSeq = volumeEventSeq, lastDirection = dir)
    }

    private fun applyBoostPercent(
        boostPercent: Int,
        showHud: Boolean,
        overrideSystemStep: Int? = null,
        direction: Int = 0,
    ) {
        if (overrideSystemStep != null) {
            lastVolumeOverrideAtMs = android.os.SystemClock.elapsedRealtime()
        }
        volumeEventSeq += 1L
        val safeBoost = if (settings.value.volumeBoostEnabled) boostPercent.coerceIn(100, 400) else 100
        playbackController.setVolumeBoostPercent(safeBoost)
        _volumeState.value =
            readSystemVolumeSnapshot(
                boostPercent = safeBoost,
                visible = showHud || _volumeState.value.hudVisible,
                overrideSystemStep = overrideSystemStep,
                direction = direction,
                seq = volumeEventSeq,
            )
        if (showHud) scheduleVolumeHudAutoHide()
    }

    private fun readSystemVolumeSnapshot(
        boostPercent: Int,
        visible: Boolean,
        overrideSystemStep: Int? = null,
        direction: Int = 0,
        seq: Long = volumeEventSeq,
    ): VolumeControlState {
        val maxStep = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val step = (overrideSystemStep ?: audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0).coerceIn(0, maxStep)
        val systemPercent = ((step.toFloat() / maxStep.toFloat()) * 100f).let { kotlin.math.round(it).toInt() }.coerceIn(0, 100)
        val activeBoost = if (step >= maxStep) boostPercent.coerceIn(100, 400) else 100
        val effective = if (step >= maxStep && activeBoost > 100) activeBoost else systemPercent
        return VolumeControlState(
            systemStep = step,
            systemMaxStep = maxStep,
            systemPercent = systemPercent,
            boostPercent = activeBoost,
            effectivePercent = effective,
            hudVisible = visible,
            eventSeq = seq,
            lastDirection = direction,
        )
    }

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun openDetail(route: DetailRoute) {
        _detailStack.update { it + route }
    }

    fun popDetail(): Boolean {
        val current = _detailStack.value
        if (current.isEmpty()) return false
        _detailStack.value = current.dropLast(1)
        return true
    }

    fun navigateBack(): Boolean {
        if (_activeSheet.value != null) {
            _activeSheet.value = null
            return true
        }
        if (_rootDestination.value == RootDestination.SETTINGS && _settingsCategory.value != SettingsCategory.HUB) {
            _settingsCategory.value = SettingsCategory.HUB
            return true
        }
        if (popDetail()) return true
        if (_rootDestination.value != RootDestination.LIBRARY) {
            _rootDestination.value = RootDestination.LIBRARY
            return true
        }
        return false
    }

    fun openSheet(sheet: ActiveSheet) {
        _activeSheet.value = sheet
    }

    fun closeSheet() {
        _activeSheet.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun updateSortOption(tab: LibraryTab, option: SortOption) {
        _sortOptions.update { it + (tab to option) }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        playbackController.playSongs(songs, startIndex, shuffle)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun skipToNext() = playbackController.skipToNext()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToQueueIndex(index: Int) = playbackController.skipToQueueIndex(index)

    fun playNext(song: Song) = playbackController.playNext(song)

    fun addToQueue(song: Song) = playbackController.addToQueue(song)

    fun moveQueueItem(from: Int, to: Int) = playbackController.moveQueueItem(from, to)

    fun removeQueueItem(index: Int) = playbackController.removeQueueItem(index)

    fun clearQueue() {
        playbackController.clearQueue()
        AuxioMusicWidgetProvider.updateAllWidgets(getApplication(), WidgetRenderState())
    }

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun createPlaylist(name: String, initialSongs: List<Song> = emptyList()) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(name, initialSongs.map { it.id })
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        viewModelScope.launch {
            playlistRepository.renamePlaylist(id, newName)
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(id)
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songs: List<Song>) {
        viewModelScope.launch {
            playlistRepository.addSongsToPlaylist(playlistId, songs.map { it.id })
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            playlistRepository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun clearListeningHistory() {
        viewModelScope.launch {
            playlistRepository.clearHistory()
        }
    }

    fun onSongDeleted(song: Song) {
        // Remove from current playback queue if present (from highest index down).
        val queue = playbackState.value.queue
        queue.indices.reversed().forEach { idx ->
            if (queue[idx].id == song.id) {
                playbackController.removeQueueItem(idx)
            }
        }
        // Remove from favorites & playlists if present.
        if (song.id in favoriteIds.value) {
            toggleFavorite(song.id)
        }
        viewModelScope.launch {
            playlists.value.forEach { playlist ->
                if (song.id in playlist.songIds) {
                    playlistRepository.removeSongFromPlaylist(playlist.id, song.id)
                }
            }
        }
        // Remove immediately from in-memory library state.
        val current = _rawLibrary.value
        val remainingSongs = current.songs.filterNot { it.id == song.id }
        val remainingAlbums =
            current.albums.mapNotNull { album ->
                val filtered = album.songs.filterNot { it.id == song.id }
                if (filtered.isEmpty()) null
                else album.copy(songs = filtered, songCount = filtered.size)
            }
        val remainingArtists =
            current.artists.mapNotNull { artist ->
                val filtered = artist.songs.filterNot { it.id == song.id }
                if (filtered.isEmpty()) null
                else artist.copy(songs = filtered)
            }
        val remainingGenres =
            current.genres.mapNotNull { genre ->
                val filtered = genre.songs.filterNot { it.id == song.id }
                if (filtered.isEmpty()) null
                else genre.copy(songs = filtered)
            }
        _rawLibrary.value =
            current.copy(
                songs = remainingSongs,
                albums = remainingAlbums,
                artists = remainingArtists,
                genres = remainingGenres,
            )
        if (_hasPermission.value) {
            scanLibrary()
        }
    }

    fun updateSettings(transform: (AuxioSettings) -> AuxioSettings) {
        viewModelScope.launch {
            val prev = settings.value
            settingsRepository.update(transform)
            val updated = transform(prev)
            if (
                prev.excludeNonMusic != updated.excludeNonMusic ||
                prev.hideCollaborators != updated.hideCollaborators ||
                prev.intelligentSorting != updated.intelligentSorting ||
                prev.sepComma != updated.sepComma ||
                prev.sepSlash != updated.sepSlash ||
                prev.sepAnd != updated.sepAnd ||
                prev.sepPlus != updated.sepPlus
            ) {
                if (_hasPermission.value) {
                    runCatching { mediaStoreRepository.scanLibrary(updated) }
                        .onSuccess { _rawLibrary.value = it }
                }
            }
        }
    }

    fun completeOnboarding() {
        _onboardingDone.value = true
        settingsRepository.markFirstInstallOnboardingDone()
        updateSettings { it.copy(onboardingCompleted = true) }
    }

    fun setCustomWallpaper(uri: android.net.Uri, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val prevPath = settings.value.customWallpaperPath
            val savedPath =
                com.example.data.CustomWallpaperStore.saveFromUri(
                    context = getApplication(),
                    uri = uri,
                    previousPath = prevPath,
                )
            if (savedPath != null) {
                settingsRepository.update {
                    it.copy(
                        customWallpaperPath = savedPath,
                        customWallpaperEnabled = true,
                    )
                }
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun clearCustomWallpaper() {
        viewModelScope.launch {
            val prevPath = settings.value.customWallpaperPath
            settingsRepository.update { it.copy(customWallpaperPath = "") }
            com.example.data.CustomWallpaperStore.clear(
                context = getApplication(),
                previousPath = prevPath,
            )
        }
    }

    fun setCustomWallpaperDim(dim: Float) {
        val clamped = dim.coerceIn(0f, 0.78f)
        updateSettings { it.copy(customWallpaperDim = clamped) }
    }

    fun sortedSongs(songs: List<Song>, option: SortOption, intelligent: Boolean): List<Song> {
        val comparator =
            when (option.field) {
                SortField.NAME -> compareBy<Song> { sortKey(it.title, intelligent) }
                SortField.ARTIST -> compareBy { sortKey(it.artist, intelligent) }
                SortField.ALBUM -> compareBy { sortKey(it.album, intelligent) }
                SortField.DATE -> compareBy { it.year }
                SortField.DURATION -> compareBy { it.durationMs }
                SortField.TRACK -> compareBy({ it.discNumber }, { it.trackNumber })
                SortField.DATE_ADDED -> compareBy { it.dateAddedSec }
                SortField.SONG_COUNT -> compareBy { sortKey(it.title, intelligent) }
            }
        return songs.sortedWith(if (option.ascending) comparator else comparator.reversed())
    }

    fun sortedAlbums(albums: List<Album>, option: SortOption, intelligent: Boolean): List<Album> {
        val comparator =
            when (option.field) {
                SortField.NAME -> compareBy<Album> { sortKey(it.title, intelligent) }
                SortField.ARTIST -> compareBy { sortKey(it.artist, intelligent) }
                SortField.DATE -> compareBy { it.year }
                SortField.DURATION -> compareBy { it.totalDurationMs }
                SortField.SONG_COUNT -> compareBy { it.songCount }
                else -> compareBy { sortKey(it.title, intelligent) }
            }
        return albums.sortedWith(if (option.ascending) comparator else comparator.reversed())
    }

    fun sortedArtists(artists: List<Artist>, option: SortOption, intelligent: Boolean): List<Artist> {
        val comparator =
            when (option.field) {
                SortField.NAME -> compareBy<Artist> { sortKey(it.name, intelligent) }
                SortField.SONG_COUNT -> compareBy { it.songs.size }
                SortField.DURATION -> compareBy { it.totalDurationMs }
                else -> compareBy { sortKey(it.name, intelligent) }
            }
        return artists.sortedWith(if (option.ascending) comparator else comparator.reversed())
    }

    fun sortedGenres(genres: List<Genre>, option: SortOption, intelligent: Boolean): List<Genre> {
        val comparator =
            when (option.field) {
                SortField.NAME -> compareBy<Genre> { sortKey(it.name, intelligent) }
                SortField.SONG_COUNT -> compareBy { it.songs.size }
                SortField.DURATION -> compareBy { it.totalDurationMs }
                else -> compareBy { sortKey(it.name, intelligent) }
            }
        return genres.sortedWith(if (option.ascending) comparator else comparator.reversed())
    }

    fun sortedPlaylists(
        items: List<Playlist>,
        option: SortOption,
        intelligent: Boolean,
    ): List<Playlist> {
        val comparator =
            when (option.field) {
                SortField.NAME -> compareBy<Playlist> { sortKey(it.name, intelligent) }
                SortField.SONG_COUNT -> compareBy { it.songIds.size }
                SortField.DATE_ADDED -> compareBy { it.createdAtMs }
                else -> compareBy { sortKey(it.name, intelligent) }
            }
        return items.sortedWith(if (option.ascending) comparator else comparator.reversed())
    }

    fun refreshBluetoothDevices(requestBleScan: Boolean = false) {
        bluetoothEngine.refresh(requestBleScan = requestBleScan)
    }

    fun onBluetoothPermissionsResult() {
        bluetoothEngine.onPermissionsUpdated()
    }

    fun toggleDeviceFavorite(address: String) {
        bluetoothEngine.toggleFavorite(address)
    }

    fun renameDevice(address: String, customName: String?) {
        bluetoothEngine.renameDevice(address, customName)
    }

    fun setDeviceVisualOverride(address: String, category: AudioDeviceVisualCategory?) {
        bluetoothEngine.setVisualOverride(address, category)
    }

    fun updateSmartAudioSettings(transform: (SmartAudioSettings) -> SmartAudioSettings) {
        bluetoothEngine.updateSmartSettings(transform)
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        mediaRescanJob?.cancel()
        mediaObserver?.let { observer ->
            runCatching { getApplication<Application>().contentResolver.unregisterContentObserver(observer) }
            mediaObserver = null
        }
        volumeHudJob?.cancel()
        if (volumeReceiverRegistered) {
            runCatching { getApplication<Application>().unregisterReceiver(volumeChangeReceiver) }
            volumeReceiverRegistered = false
        }
        bluetoothEngine.release()
        playbackController.release()
        super.onCleared()
    }
}
