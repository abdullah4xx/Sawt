package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.data.AuxioSettings
import com.example.data.PlaybackState
import com.example.data.RepeatModeState
import com.example.data.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Random
import kotlin.math.pow

class PlaybackController(private val context: Context) {
    internal data class QueuePlan(
        val queue: List<Song>,
        val startIndex: Int,
        val originalQueue: List<Song>,
        val shuffleActive: Boolean,
    )

    companion object ShuffleEngine {
        internal fun buildInitialQueue(
            songs: List<Song>,
            startIndex: Int,
            shuffleRequested: Boolean,
            keepShuffle: Boolean,
            currentlyShuffled: Boolean,
            lastPlayedSongId: Long? = null,
            random: Random = SecureRandom(),
        ): QueuePlan {
            if (songs.isEmpty()) {
                return QueuePlan(emptyList(), -1, emptyList(), false)
            }
            val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
            val effectiveShuffle = shuffleRequested || (keepShuffle && currentlyShuffled)
            return when {
                shuffleRequested -> {
                    val shuffled = songs.shuffled(random)
                    val adjusted =
                        if (shuffled.size > 1 && lastPlayedSongId != null && shuffled.first().id == lastPlayedSongId) {
                            shuffled.drop(1) + shuffled.first()
                        } else {
                            shuffled
                        }
                    QueuePlan(
                        queue = adjusted,
                        startIndex = 0,
                        originalQueue = songs,
                        shuffleActive = true,
                    )
                }
                effectiveShuffle -> {
                    val chosen = songs[safeIndex]
                    val remaining = songs.filterIndexed { i, _ -> i != safeIndex }.shuffled(random)
                    QueuePlan(
                        queue = listOf(chosen) + remaining,
                        startIndex = 0,
                        originalQueue = songs,
                        shuffleActive = true,
                    )
                }
                else -> {
                    QueuePlan(
                        queue = songs,
                        startIndex = safeIndex,
                        originalQueue = songs,
                        shuffleActive = false,
                    )
                }
            }
        }

        internal fun toggleShuffleQueue(
            currentQueue: List<Song>,
            originalQueue: List<Song>,
            currentIndex: Int,
            enableShuffle: Boolean,
            random: Random = SecureRandom(),
        ): QueuePlan {
            if (currentQueue.isEmpty()) {
                return QueuePlan(emptyList(), -1, originalQueue, enableShuffle)
            }
            val safeIdx = currentIndex.coerceIn(0, currentQueue.lastIndex)
            val currentSong = currentQueue[safeIdx]
            return if (enableShuffle) {
                val remaining = currentQueue.filterIndexed { i, _ -> i != safeIdx }.shuffled(random)
                val baseOriginal = if (originalQueue.size == currentQueue.size) originalQueue else currentQueue
                QueuePlan(
                    queue = listOf(currentSong) + remaining,
                    startIndex = 0,
                    originalQueue = baseOriginal,
                    shuffleActive = true,
                )
            } else {
                val baseIds = currentQueue.map { it.id }.toSet()
                val restoredFromOriginal = originalQueue.filter { it.id in baseIds }
                val restoredOriginalIds = restoredFromOriginal.map { it.id }.toSet()
                val extraQueued = currentQueue.filter { it.id !in restoredOriginalIds }
                val restored =
                    if (restoredFromOriginal.isNotEmpty()) restoredFromOriginal + extraQueued
                    else currentQueue
                val restoredIdx = restored.indexOfFirst { it.id == currentSong.id }.coerceAtLeast(0)
                QueuePlan(
                    queue = restored,
                    startIndex = restoredIdx,
                    originalQueue = restored,
                    shuffleActive = false,
                )
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var tickerJob: Job? = null
    private var currentSettings = AuxioSettings()
    private var currentBoostPercent = 100
    private var originalQueue: List<Song> = emptyList()
    private var isShuffleActive: Boolean = false
    private val pendingActions = mutableListOf<(MediaController) -> Unit>()

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val listener =
        object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncState()
                if (isPlaying) startTicker() else stopTicker()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
                    currentSettings.repeatPause
                ) {
                    mediaController?.pause()
                }
                syncState()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncState()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncState()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncState()
            }
        }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken =
            SessionToken(context, ComponentName(context, AuxioPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val controller = runCatching { future.get() }.getOrNull() ?: return@addListener
                mediaController = controller
                controller.addListener(listener)
                applyPreAmp(currentSettings.preAmpDb)
                sendVolumeBoostCommand(controller, currentBoostPercent)
                sendCrossfadeCommand(controller, currentSettings.crossfadeSec)
                val queued = pendingActions.toList()
                pendingActions.clear()
                queued.forEach { it(controller) }
                syncState()
                if (controller.isPlaying) startTicker()
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun withController(action: (MediaController) -> Unit) {
        val existing = mediaController
        if (existing != null) {
            action(existing)
        } else {
            pendingActions.add(action)
            connect()
        }
    }

    fun updateSettings(settings: AuxioSettings) {
        currentSettings = settings
        applyPreAmp(settings.preAmpDb)
        mediaController?.let { sendCrossfadeCommand(it, settings.crossfadeSec) }
    }

    private fun applyPreAmp(db: Float) {
        // Convert dB (-15..+6) safely into ExoPlayer linear gain (clamped 0..1).
        val linear = 10.0.pow((db / 20.0)).toFloat().coerceIn(0.05f, 1.0f)
        val controller = mediaController ?: return
        runCatching {
            controller.sendCustomCommand(
                SessionCommand(AuxioPlaybackService.CMD_SET_BASE_GAIN, Bundle.EMPTY),
                Bundle(1).apply { putFloat(AuxioPlaybackService.ARG_BASE_GAIN, linear) },
            )
        }
        if (currentSettings.crossfadeSec <= 0) {
            controller.volume = linear
        }
    }

    private fun sendCrossfadeCommand(controller: MediaController, seconds: Int) {
        runCatching {
            controller.sendCustomCommand(
                SessionCommand(AuxioPlaybackService.CMD_SET_CROSSFADE, Bundle.EMPTY),
                Bundle(1).apply { putInt(AuxioPlaybackService.ARG_CROSSFADE_SEC, seconds.coerceIn(0, 10)) },
            )
        }
    }

    fun setVolumeBoostPercent(percent: Int) {
        val clamped = percent.coerceIn(100, 400)
        currentBoostPercent = clamped
        val existing = mediaController
        if (existing != null) {
            sendVolumeBoostCommand(existing, clamped)
        } else if (clamped > 100) {
            withController { ctrl -> sendVolumeBoostCommand(ctrl, currentBoostPercent) }
        }
    }

    private fun sendVolumeBoostCommand(controller: MediaController, percent: Int) {
        runCatching {
            controller.sendCustomCommand(
                SessionCommand(AuxioPlaybackService.CMD_SET_VOLUME_BOOST, Bundle.EMPTY),
                Bundle(1).apply { putInt(AuxioPlaybackService.ARG_BOOST_PERCENT, percent) },
            )
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val plan =
            ShuffleEngine.buildInitialQueue(
                songs = songs,
                startIndex = startIndex,
                shuffleRequested = shuffle,
                keepShuffle = currentSettings.keepShuffle,
                currentlyShuffled = isShuffleActive,
                lastPlayedSongId = _state.value.currentSong?.id,
            )
        originalQueue = plan.originalQueue
        isShuffleActive = plan.shuffleActive
        val queueList = plan.queue
        val targetIndex = plan.startIndex
        val controller = mediaController
        val wasPaused = controller != null && !controller.isPlaying && currentSettings.rememberPause

        _state.update {
            it.copy(
                queue = queueList,
                currentIndex = targetIndex,
                positionMs = 0L,
                durationMs = queueList[targetIndex].durationMs,
                shuffleEnabled = plan.shuffleActive,
                isPlaying = !wasPaused,
            )
        }

        withController { ctrl ->
            val items = queueList.map { it.toMediaItem() }
            ctrl.setMediaItems(items, targetIndex, 0L)
            // PlaybackController manages the randomized queue order directly so ExoPlayer
            // advances deterministically through the shuffled list shown in the Queue screen.
            ctrl.shuffleModeEnabled = false
            ctrl.prepare()
            if (!wasPaused) ctrl.play()
            syncState()
            if (ctrl.isPlaying) startTicker()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.mediaItemCount == 0 && _state.value.queue.isNotEmpty()) {
                controller.setMediaItems(
                    _state.value.queue.map { it.toMediaItem() },
                    _state.value.currentIndex.coerceAtLeast(0),
                    _state.value.positionMs,
                )
                controller.prepare()
            }
            controller.play()
        }
        syncState()
    }

    fun pause() {
        mediaController?.pause()
        syncState()
    }

    fun resume() {
        val controller = mediaController ?: return
        if (!controller.isPlaying && _state.value.currentSong != null) {
            controller.play()
            syncState()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        mediaController?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        mediaController?.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekTo(0, 0L)
        }
        syncState()
    }

    fun skipToPrevious() {
        val controller = mediaController ?: return
        if (currentSettings.rewindBeforePrev && controller.currentPosition > 3_000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
        syncState()
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekTo(index, 0L)
            controller.play()
            syncState()
        }
    }

    fun playNext(song: Song) {
        val current = _state.value.queue.toMutableList()
        if (current.isEmpty()) {
            playSongs(listOf(song))
            return
        }
        val insertIndex = (_state.value.currentIndex + 1).coerceIn(0, current.size)
        current.add(insertIndex, song)
        _state.update { it.copy(queue = current) }
        mediaController?.addMediaItem(insertIndex, song.toMediaItem())
        syncState()
    }

    fun addToQueue(song: Song) {
        val current = _state.value.queue.toMutableList()
        if (current.isEmpty()) {
            playSongs(listOf(song))
            return
        }
        current.add(song)
        _state.update { it.copy(queue = current) }
        mediaController?.addMediaItem(song.toMediaItem())
        syncState()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val current = _state.value.queue.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        val newCurrent =
            when (_state.value.currentIndex) {
                fromIndex -> toIndex
                in (toIndex until fromIndex) -> _state.value.currentIndex + 1
                in ((fromIndex + 1)..toIndex) -> _state.value.currentIndex - 1
                else -> _state.value.currentIndex
            }
        _state.update { it.copy(queue = current, currentIndex = newCurrent) }
        mediaController?.moveMediaItem(fromIndex, toIndex)
        syncState()
    }

    fun removeQueueItem(index: Int) {
        val current = _state.value.queue.toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        val nextIndex =
            when {
                current.isEmpty() -> -1
                index < _state.value.currentIndex -> _state.value.currentIndex - 1
                index == _state.value.currentIndex -> _state.value.currentIndex.coerceAtMost(current.lastIndex)
                else -> _state.value.currentIndex
            }
        _state.update { it.copy(queue = current, currentIndex = nextIndex) }
        mediaController?.removeMediaItem(index)
        syncState()
    }

    fun clearQueue() {
        originalQueue = emptyList()
        isShuffleActive = false
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _state.value = PlaybackState()
    }

    fun toggleShuffle() {
        val stateSnap = _state.value
        val nextShuffle = !isShuffleActive
        isShuffleActive = nextShuffle
        val plan =
            ShuffleEngine.toggleShuffleQueue(
                currentQueue = stateSnap.queue,
                originalQueue = originalQueue,
                currentIndex = stateSnap.currentIndex,
                enableShuffle = nextShuffle,
            )
        originalQueue = plan.originalQueue
        _state.update {
            it.copy(
                queue = plan.queue,
                currentIndex = plan.startIndex,
                shuffleEnabled = nextShuffle,
            )
        }
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = false
        if (plan.queue.isEmpty() || controller.mediaItemCount == 0) return

        val ctrlIdx = controller.currentMediaItemIndex.coerceIn(0, controller.mediaItemCount - 1)
        if (ctrlIdx + 1 < controller.mediaItemCount) {
            controller.removeMediaItems(ctrlIdx + 1, controller.mediaItemCount)
        }
        if (ctrlIdx > 0) {
            controller.removeMediaItems(0, ctrlIdx)
        }
        val before = plan.queue.take(plan.startIndex).map { it.toMediaItem() }
        val after = plan.queue.drop(plan.startIndex + 1).map { it.toMediaItem() }
        if (before.isNotEmpty()) {
            controller.addMediaItems(0, before)
        }
        if (after.isNotEmpty()) {
            controller.addMediaItems(after)
        }
        syncState()
    }

    fun cycleRepeatMode() {
        val next =
            when (_state.value.repeatMode) {
                RepeatModeState.OFF -> RepeatModeState.ALL
                RepeatModeState.ALL -> RepeatModeState.ONE
                RepeatModeState.ONE -> RepeatModeState.OFF
            }
        mediaController?.repeatMode =
            when (next) {
                RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
                RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
                RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
            }
        _state.update { it.copy(repeatMode = next) }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob =
            scope.launch {
                while (isActive) {
                    syncState()
                    delay(500L)
                }
            }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun syncState() {
        val controller = mediaController ?: return
        var activeQueue = _state.value.queue
        val mediaCount = controller.mediaItemCount
        val ctrlIdx = controller.currentMediaItemIndex
        val currentMediaId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val needsQueueSync =
            mediaCount > 0 && (
                activeQueue.size != mediaCount ||
                    (ctrlIdx in activeQueue.indices && currentMediaId != null && activeQueue[ctrlIdx].id != currentMediaId)
                )
        if (needsQueueSync) {
            activeQueue = (0 until mediaCount).map { i -> controller.getMediaItemAt(i).toFallbackSong() }
        }
        val index = ctrlIdx.takeIf { it in activeQueue.indices } ?: _state.value.currentIndex
        val duration =
            controller.duration.takeIf { it > 0L }
                ?: activeQueue.getOrNull(index)?.durationMs
                ?: 0L
        val repeat =
            when (controller.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
                else -> RepeatModeState.OFF
            }
        _state.update {
            it.copy(
                queue = activeQueue,
                currentIndex = index,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = isShuffleActive,
                repeatMode = repeat,
                playbackSpeed = controller.playbackParameters.speed,
            )
        }
    }

    fun release() {
        stopTicker()
        pendingActions.clear()
        mediaController?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun MediaItem.toFallbackSong(): Song {
        val meta = mediaMetadata
        val extras = meta.extras
        val filePath = extras?.getString(QuranRecitationGuard.EXTRA_FILE_PATH).orEmpty()
        val genre = extras?.getString(QuranRecitationGuard.EXTRA_GENRE) ?: meta.genre?.toString().orEmpty()
        val dur = extras?.getLong("auxio_duration_ms", 0L) ?: 0L
        return Song(
            id = mediaId.toLongOrNull() ?: -1L,
            title = meta.title?.toString().orEmpty(),
            artist = meta.artist?.toString().orEmpty(),
            artistId = 0L,
            album = meta.albumTitle?.toString().orEmpty(),
            albumId = 0L,
            genre = genre,
            durationMs = dur,
            trackNumber = 0,
            discNumber = 0,
            year = 0,
            dateAddedSec = 0L,
            sizeBytes = 0L,
            mimeType = "",
            path = filePath,
            contentUri = localConfiguration?.uri ?: Uri.EMPTY,
            albumArtUri = meta.artworkUri,
        )
    }

    private fun Song.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setGenre(genre)
                    .setArtworkUri(albumArtUri)
                    .setExtras(
                        Bundle(3).apply {
                            putString(QuranRecitationGuard.EXTRA_FILE_PATH, path)
                            putString(QuranRecitationGuard.EXTRA_GENRE, genre)
                            putLong("auxio_duration_ms", durationMs)
                        },
                    )
                    .build(),
            )
            .build()
}
