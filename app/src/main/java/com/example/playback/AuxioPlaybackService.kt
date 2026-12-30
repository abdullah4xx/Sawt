package com.example.playback

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.data.AuxioDatabase
import com.example.data.MediaStoreRepository
import com.example.data.SettingsRepository
import com.example.data.Song
import com.example.widget.AuxioMusicWidgetProvider
import com.example.widget.buildWidgetStateFromMediaItem
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class AuxioPlaybackService : MediaSessionService() {
    companion object {
        const val CMD_SET_VOLUME_BOOST = "com.example.auxio.SET_VOLUME_BOOST"
        const val ARG_BOOST_PERCENT = "boost_percent"

        const val CMD_SET_CROSSFADE = "com.example.auxio.SET_CROSSFADE"
        const val ARG_CROSSFADE_SEC = "crossfade_sec"

        const val CMD_SET_BASE_GAIN = "com.example.auxio.SET_BASE_GAIN"
        const val ARG_BASE_GAIN = "base_gain"

        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.auxio.ACTION_WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.auxio.ACTION_WIDGET_NEXT"
        const val ACTION_WIDGET_PREVIOUS = "com.example.auxio.ACTION_WIDGET_PREVIOUS"

        private const val WIDGET_BOOTSTRAP_CHANNEL = "auxio_widget_bootstrap"
        private const val WIDGET_BOOTSTRAP_NOTIFICATION_ID = 9042
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaSession: MediaSession? = null
    private var mainPlayer: ExoPlayer? = null
    private var tailPlayer: ExoPlayer? = null

    private val mainBoostEngine = SmoothVolumeBoostEngine()
    private var currentBoostPercent: Int = 100
    private var activeAppliedBoost: Float = 100f
    private var boostRampJob: Job? = null

    private var crossfadeSec: Int = 0
    private var baseGain: Float = 1f
    private var isCrossfading: Boolean = false
    private var internalTransitionPending: Boolean = false
    private var watcherJob: Job? = null
    private var crossfadeJob: Job? = null
    private var widgetTickerJob: Job? = null
    private var favoritesObserverJob: Job? = null
    private var currentFavoriteIds: Set<Long> = emptySet()
    private var timeAndConfigReceiverRegistered = false

    private val timeAndConfigReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                pushWidgetUpdate()
            }
        }

    private val playerListener =
        object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                applyVolumeBoost(audioSessionId, currentBoostPercent)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    startCrossfadeWatcherIfNeeded()
                    startWidgetTicker()
                } else {
                    stopCrossfadeWatcher()
                    stopWidgetTicker()
                    cancelActiveCrossfade()
                }
                pushWidgetUpdate()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                pushWidgetUpdate()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (!internalTransitionPending && isCrossfading) {
                    cancelActiveCrossfade()
                }
                pushWidgetUpdate()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (!internalTransitionPending && isCrossfading) {
                    cancelActiveCrossfade()
                }
                pushWidgetUpdate()
            }
        }

    private val sessionCallback =
        object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val commands =
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(SessionCommand(CMD_SET_VOLUME_BOOST, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_CROSSFADE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_BASE_GAIN, Bundle.EMPTY))
                        .build()
                @Suppress("DEPRECATION")
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(commands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    CMD_SET_VOLUME_BOOST -> {
                        val percent = args.getInt(ARG_BOOST_PERCENT, 100)
                        applyVolumeBoost(session.player.audioSessionId, percent)
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    CMD_SET_CROSSFADE -> {
                        val nextSec = args.getInt(ARG_CROSSFADE_SEC, 0).coerceIn(0, 10)
                        crossfadeSec = nextSec
                        if (nextSec <= 0) {
                            stopCrossfadeWatcher()
                            cancelActiveCrossfade()
                        } else if (mainPlayer?.isPlaying == true) {
                            startCrossfadeWatcherIfNeeded()
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    CMD_SET_BASE_GAIN -> {
                        baseGain = args.getFloat(ARG_BASE_GAIN, 1f).coerceIn(0.05f, 1.0f)
                        if (!isCrossfading) {
                            mainPlayer?.volume = baseGain
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }
        }

    override fun onCreate() {
        super.onCreate()
        val player =
            ExoPlayer.Builder(this)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setUsage(C.USAGE_MEDIA)
                        .build(),
                    /* handleAudioFocus = */ true,
                )
                .setHandleAudioBecomingNoisy(true)
                .build()
        mainPlayer = player
        player.volume = baseGain
        player.addListener(playerListener)
        applyVolumeBoost(player.audioSessionId, currentBoostPercent)

        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent =
            PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        mediaSession =
            MediaSession.Builder(this, player)
                .setCallback(sessionCallback)
                .setSessionActivity(pendingIntent)
                .build()

        favoritesObserverJob =
            serviceScope.launch {
                AuxioDatabase.getInstance(this@AuxioPlaybackService)
                    .favoriteDao()
                    .observeFavoriteIds()
                    .collect { ids ->
                        currentFavoriteIds = ids.toSet()
                        pushWidgetUpdate()
                    }
            }

        runCatching {
            val filter =
                IntentFilter().apply {
                    addAction(Intent.ACTION_TIME_TICK)
                    addAction(Intent.ACTION_CONFIGURATION_CHANGED)
                }
            ContextCompat.registerReceiver(
                this,
                timeAndConfigReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            timeAndConfigReceiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (
            action == ACTION_WIDGET_PLAY_PAUSE ||
            action == ACTION_WIDGET_NEXT ||
            action == ACTION_WIDGET_PREVIOUS
        ) {
            handleWidgetCommand(action)
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun handleWidgetCommand(action: String) {
        val player = mainPlayer ?: return
        if (player.mediaItemCount > 0) {
            if (!player.isPlaying) {
                ensureBootstrapForeground()
            }
            executeWidgetActionOnPlayer(player, action)
            return
        }

        // Launched from widget while service had no queue loaded; ensure FGS contract is satisfied cleanly.
        ensureBootstrapForeground()
        serviceScope.launch {
            val loaded = bootstrapQueueFromLibraryIfPermitted(player)
            if (loaded && player.mediaItemCount > 0) {
                if (action == ACTION_WIDGET_NEXT && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                } else if (action == ACTION_WIDGET_PREVIOUS && player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                }
                player.prepare()
                player.play()
                pushWidgetUpdate()
            } else {
                stopForegroundCompat()
                pushWidgetUpdate()
                stopSelf()
            }
        }
    }

    private fun executeWidgetActionOnPlayer(player: ExoPlayer, action: String) {
        when (action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                if (player.isPlaying) {
                    player.pause()
                } else {
                    if (player.playbackState == Player.STATE_IDLE) {
                        player.prepare()
                    }
                    player.play()
                }
            }
            ACTION_WIDGET_NEXT -> {
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                } else if (player.mediaItemCount > 0) {
                    player.seekTo(0, 0L)
                }
                if (player.playbackState == Player.STATE_IDLE) {
                    player.prepare()
                }
                if (!player.isPlaying) {
                    player.play()
                }
            }
            ACTION_WIDGET_PREVIOUS -> {
                if (player.currentPosition > 3_000L) {
                    player.seekTo(0L)
                } else if (player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                } else {
                    player.seekTo(0L)
                }
                if (player.playbackState == Player.STATE_IDLE) {
                    player.prepare()
                }
                if (!player.isPlaying) {
                    player.play()
                }
            }
        }
        pushWidgetUpdate()
    }

    private suspend fun bootstrapQueueFromLibraryIfPermitted(player: ExoPlayer): Boolean {
        val perm =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val (settings, library) =
            withContext(Dispatchers.IO) {
                val loadedSettings = SettingsRepository(this@AuxioPlaybackService).settings.first()
                val scannedLibrary = MediaStoreRepository(this@AuxioPlaybackService).scanLibrary(loadedSettings)
                loadedSettings to scannedLibrary
            }
        if (library.songs.isEmpty()) return false

        val snapshot = AuxioMusicWidgetProvider.loadSnapshot(this)
        val startIndex =
            snapshot.songId
                .takeIf { it >= 0L }
                ?.let { savedId -> library.songs.indexOfFirst { it.id == savedId } }
                ?.takeIf { it >= 0 }
                ?: 0
        val startPos =
            if (snapshot.songId >= 0L && library.songs.getOrNull(startIndex)?.id == snapshot.songId) {
                snapshot.positionMs.coerceAtLeast(0L)
            } else {
                0L
            }
        val items = library.songs.map { it.toServiceMediaItem() }
        player.setMediaItems(items, startIndex, startPos)
        crossfadeSec = settings.crossfadeSec
        return true
    }

    private fun Song.toServiceMediaItem(): MediaItem =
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

    private fun ensureBootstrapForeground() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)
        if (nm != null && nm.getNotificationChannel(WIDGET_BOOTSTRAP_CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    WIDGET_BOOTSTRAP_CHANNEL,
                    getString(R.string.app_name),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val notification =
            NotificationCompat.Builder(this, WIDGET_BOOTSTRAP_CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.widget_tag_playing))
                .setSilent(true)
                .build()
        runCatching { startForeground(WIDGET_BOOTSTRAP_NOTIFICATION_ID, notification) }
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun startWidgetTicker() {
        if (widgetTickerJob?.isActive == true) return
        widgetTickerJob =
            serviceScope.launch {
                while (isActive) {
                    pushWidgetProgressTick()
                    delay(45L)
                }
            }
    }

    private fun stopWidgetTicker() {
        widgetTickerJob?.cancel()
        widgetTickerJob = null
    }

    private fun pushWidgetProgressTick() {
        val player = mainPlayer ?: return
        val item = player.currentMediaItem ?: return
        val songId = item.mediaId.toLongOrNull() ?: -1L
        val state =
            buildWidgetStateFromMediaItem(
                item = item,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                isPlaying = player.isPlaying,
                isFavorite = songId >= 0L && songId in currentFavoriteIds,
            )
        AuxioMusicWidgetProvider.updatePlaybackProgress(this, state)
    }

    private fun pushWidgetUpdate() {
        val player = mainPlayer ?: return
        val item = player.currentMediaItem
        val songId = item?.mediaId?.toLongOrNull() ?: -1L
        val state =
            if (item != null) {
                buildWidgetStateFromMediaItem(
                    item = item,
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    durationMs = player.duration.coerceAtLeast(0L),
                    isPlaying = player.isPlaying,
                    isFavorite = songId >= 0L && songId in currentFavoriteIds,
                )
            } else {
                AuxioMusicWidgetProvider.loadSnapshot(this).copy(isPlaying = false)
            }
        AuxioMusicWidgetProvider.updateAllWidgets(this, state)
    }

    private fun startCrossfadeWatcherIfNeeded() {
        if (crossfadeSec <= 0) return
        if (watcherJob?.isActive == true) return
        watcherJob =
            serviceScope.launch {
                while (isActive) {
                    delay(120L)
                    val player = mainPlayer ?: continue
                    val fadeSec = crossfadeSec
                    if (fadeSec <= 0) break
                    if (!player.isPlaying || isCrossfading) continue
                    if (player.repeatMode == Player.REPEAT_MODE_ONE) continue
                    if (!player.hasNextMediaItem()) continue

                    val duration = player.duration
                    val pos = player.currentPosition
                    if (duration <= 0L || pos < 0L) continue

                    val fadeMs = fadeSec * 1_000L
                    // Avoid overlapping tiny tracks that are shorter than double the fade window.
                    if (duration <= fadeMs * 2L) continue

                    val remainingMs = duration - pos
                    if (remainingMs in 80L..fadeMs) {
                        val outgoingItem = player.currentMediaItem ?: continue
                        val nextIdx = player.nextMediaItemIndex
                        val incomingItem =
                            if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until player.mediaItemCount) {
                                player.getMediaItemAt(nextIdx)
                            } else {
                                null
                            }

                        // RED-LINE GUARD CARVED IN ENGINE:
                        // If EITHER outgoing or incoming track is Quran / Tilawa, NEVER crossfade or cut.
                        if (!QuranRecitationGuard.canCrossfadeMediaItems(outgoingItem, incomingItem)) {
                            continue
                        }

                        startCrossfadeTransition(
                            player = player,
                            outgoingItem = outgoingItem,
                            outgoingPositionMs = pos,
                            fadeDurationMs = remainingMs.coerceIn(400L, fadeMs),
                        )
                    }
                }
            }
    }

    private fun stopCrossfadeWatcher() {
        watcherJob?.cancel()
        watcherJob = null
    }

    private fun startCrossfadeTransition(
        player: ExoPlayer,
        outgoingItem: MediaItem,
        outgoingPositionMs: Long,
        fadeDurationMs: Long,
    ) {
        val nextIdx = player.nextMediaItemIndex
        val incomingItem =
            if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until player.mediaItemCount) {
                player.getMediaItemAt(nextIdx)
            } else {
                null
            }
        // Double-check the red line immediately before spawning tail player or advancing track.
        if (!QuranRecitationGuard.canCrossfadeMediaItems(outgoingItem, incomingItem)) {
            return
        }

        cancelActiveCrossfade()
        isCrossfading = true

        val tail =
            ExoPlayer.Builder(this)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setUsage(C.USAGE_MEDIA)
                        .build(),
                    /* handleAudioFocus = */ false,
                )
                .setHandleAudioBecomingNoisy(false)
                .build()
        tailPlayer = tail

        val tailBoostEngine =
            if (currentBoostPercent > 100 && tail.audioSessionId > 0) {
                SmoothVolumeBoostEngine().apply {
                    apply(tail.audioSessionId, currentBoostPercent.toFloat())
                }
            } else {
                null
            }

        tail.setMediaItem(outgoingItem, outgoingPositionMs)
        tail.playbackParameters = player.playbackParameters
        tail.volume = baseGain
        tail.prepare()
        tail.play()

        internalTransitionPending = true
        player.volume = 0f
        player.seekToNextMediaItem()
        if (!player.isPlaying) {
            player.play()
        }
        internalTransitionPending = false

        crossfadeJob =
            serviceScope.launch {
                try {
                    val startMs = android.os.SystemClock.elapsedRealtime()
                    while (isActive) {
                        val elapsed = android.os.SystemClock.elapsedRealtime() - startMs
                        val t = (elapsed.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                        val outVol = baseGain * cos(t * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
                        val inVol = baseGain * sin(t * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
                        tail.volume = outVol
                        player.volume = inVol
                        if (t >= 1f) break
                        delay(28L)
                    }
                } finally {
                    player.volume = baseGain
                    runCatching { tailBoostEngine?.release() }
                    runCatching {
                        tail.stop()
                        tail.release()
                    }
                    if (tailPlayer === tail) {
                        tailPlayer = null
                    }
                    isCrossfading = false
                }
            }
    }

    private fun cancelActiveCrossfade() {
        crossfadeJob?.cancel()
        crossfadeJob = null
        tailPlayer?.let { tail ->
            runCatching {
                tail.stop()
                tail.release()
            }
            tailPlayer = null
        }
        isCrossfading = false
        mainPlayer?.volume = baseGain
    }

    private fun applyVolumeBoost(audioSessionId: Int, boostPercent: Int) {
        val clamped = boostPercent.coerceIn(100, 400)
        currentBoostPercent = clamped
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return

        val target = clamped.toFloat()
        val start = activeAppliedBoost
        boostRampJob?.cancel()
        if (kotlin.math.abs(target - start) < 1f) {
            activeAppliedBoost = target
            mainBoostEngine.apply(audioSessionId, target)
            return
        }

        boostRampJob =
            serviceScope.launch {
                val steps = 7
                for (i in 1..steps) {
                    val frac = i / steps.toFloat()
                    val interpolated = start + (target - start) * frac
                    activeAppliedBoost = interpolated
                    mainBoostEngine.apply(audioSessionId, interpolated)
                    if (i < steps) delay(20L)
                }
            }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        stopWidgetTicker()
        boostRampJob?.cancel()
        boostRampJob = null
        favoritesObserverJob?.cancel()
        favoritesObserverJob = null
        if (timeAndConfigReceiverRegistered) {
            runCatching { unregisterReceiver(timeAndConfigReceiver) }
            timeAndConfigReceiverRegistered = false
        }
        stopCrossfadeWatcher()
        cancelActiveCrossfade()
        serviceScope.cancel()
        mainBoostEngine.release()
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
            mediaSession = null
        }
        mainPlayer = null
        super.onDestroy()
    }
}
