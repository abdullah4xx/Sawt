package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.MainActivity
import com.example.R
import com.example.data.AuxioDatabase
import com.example.data.FavoriteEntity
import com.example.data.formatDuration
import com.example.playback.AuxioPlaybackService
import com.example.playback.QuranRecitationGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AuxioMusicWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.auxio.widget.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.auxio.widget.NEXT"
        const val ACTION_PREVIOUS = "com.example.auxio.widget.PREVIOUS"
        const val ACTION_TOGGLE_FAVORITE = "com.example.auxio.widget.TOGGLE_FAVORITE"
        const val EXTRA_OPEN_NOW_PLAYING = "com.example.auxio.OPEN_NOW_PLAYING"

        private const val PROGRESS_MAX = 4000

        private const val PREFS_NAME = "auxio_widget_snapshot"
        private const val KEY_SONG_ID = "song_id"
        private const val KEY_TITLE = "title"
        private const val KEY_ARTIST = "artist"
        private const val KEY_ALBUM = "album"
        private const val KEY_PATH = "path"
        private const val KEY_FORMAT = "format"
        private const val KEY_ART_URI = "art_uri"
        private const val KEY_POS_MS = "pos_ms"
        private const val KEY_DUR_MS = "dur_ms"
        private const val KEY_IS_PLAYING = "is_playing"
        private const val KEY_IS_FAV = "is_fav"
        private const val KEY_IS_PROTECTED = "is_protected"

        @OptIn(ExperimentalCoroutinesApi::class)
        private val widgetDispatcher = Dispatchers.IO.limitedParallelism(1)
        private val scope = CoroutineScope(SupervisorJob() + widgetDispatcher)

        @Volatile private var lastPartialSongId: Long = -2L
        @Volatile private var lastPartialStep: Int = -1
        @Volatile private var lastPartialSec: Long = -1L
        @Volatile private var lastPartialLyricIdx: Int = -2

        fun saveSnapshot(context: Context, state: WidgetRenderState) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_SONG_ID, state.songId)
                .putString(KEY_TITLE, state.title)
                .putString(KEY_ARTIST, state.artist)
                .putString(KEY_ALBUM, state.album)
                .putString(KEY_PATH, state.filePath)
                .putString(KEY_FORMAT, state.formatLabel)
                .putString(KEY_ART_URI, state.albumArtUri)
                .putLong(KEY_POS_MS, state.positionMs)
                .putLong(KEY_DUR_MS, state.durationMs)
                .putBoolean(KEY_IS_PLAYING, state.isPlaying)
                .putBoolean(KEY_IS_FAV, state.isFavorite)
                .putBoolean(KEY_IS_PROTECTED, state.isProtectedRecitation)
                .apply()
        }

        fun loadSnapshot(context: Context): WidgetRenderState {
            val prefs =
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return WidgetRenderState(
                songId = prefs.getLong(KEY_SONG_ID, -1L),
                title = prefs.getString(KEY_TITLE, "") ?: "",
                artist = prefs.getString(KEY_ARTIST, "") ?: "",
                album = prefs.getString(KEY_ALBUM, "") ?: "",
                filePath = prefs.getString(KEY_PATH, "") ?: "",
                formatLabel = prefs.getString(KEY_FORMAT, "") ?: "",
                albumArtUri = prefs.getString(KEY_ART_URI, "") ?: "",
                positionMs = prefs.getLong(KEY_POS_MS, 0L),
                durationMs = prefs.getLong(KEY_DUR_MS, 0L),
                isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false),
                isFavorite = prefs.getBoolean(KEY_IS_FAV, false),
                isProtectedRecitation = prefs.getBoolean(KEY_IS_PROTECTED, false),
            )
        }

        /**
         * Full widget update (runs asynchronously on a serialized IO dispatcher so Main/Playback never drops frames).
         */
        fun updateAllWidgets(
            context: Context,
            explicitState: WidgetRenderState? = null,
        ) {
            val appContext = context.applicationContext
            scope.launch {
                updateAllWidgetsNow(appContext, explicitState)
            }
        }

        private fun updateAllWidgetsNow(
            appContext: Context,
            explicitState: WidgetRenderState?,
        ) {
            val manager = AppWidgetManager.getInstance(appContext)
            val ids =
                manager.getAppWidgetIds(
                    ComponentName(appContext, AuxioMusicWidgetProvider::class.java),
                )
            if (ids.isEmpty()) return

            val state =
                explicitState?.also { saveSnapshot(appContext, it) }
                    ?: loadSnapshot(appContext)

            val palette = AuxioMusicWidgetRenderer.resolveSystemPalette(appContext)
            val threeLines = AuxioMusicWidgetRenderer.resolveThreePreviewLines(appContext, state)

            val duration = state.durationMs.coerceAtLeast(0L)
            val position = state.positionMs.coerceIn(0L, duration.coerceAtLeast(0L))
            val step =
                if (duration > 0L) {
                    ((position.toDouble() / duration.toDouble()) * PROGRESS_MAX).toInt().coerceIn(0, PROGRESS_MAX)
                } else {
                    0
                }
            lastPartialSongId = state.songId
            lastPartialStep = step
            lastPartialSec = position / 1_000L
            lastPartialLyricIdx = threeLines.activeIndex

            ids.forEach { widgetId ->
                val options = manager.getAppWidgetOptions(widgetId)
                val views = buildFullRemoteViews(appContext, state, palette, threeLines, step, options)
                manager.updateAppWidget(widgetId, views)
            }
        }

        /**
         * Ultra-lightweight partial update for high-FPS live playback progress, second rollovers,
         * and synced LRC lyric transitions. Never transfers Bitmaps or rebuilds PendingIntents.
         */
        fun updatePlaybackProgress(
            context: Context,
            state: WidgetRenderState,
        ) {
            val duration = state.durationMs.coerceAtLeast(0L)
            val position = state.positionMs.coerceIn(0L, duration.coerceAtLeast(0L))
            val step =
                if (duration > 0L) {
                    ((position.toDouble() / duration.toDouble()) * PROGRESS_MAX).toInt().coerceIn(0, PROGRESS_MAX)
                } else {
                    0
                }
            val posSec = position / 1_000L
            val threeLines =
                if (state.filePath.isNotBlank()) {
                    AuxioMusicWidgetRenderer.resolveThreePreviewLines(context, state)
                } else {
                    null
                }
            val lyricIdx = threeLines?.activeIndex ?: -1

            val stepChanged = step != lastPartialStep || state.songId != lastPartialSongId
            val secChanged = posSec != lastPartialSec || state.songId != lastPartialSongId
            val lyricChanged = threeLines != null && (lyricIdx != lastPartialLyricIdx || state.songId != lastPartialSongId)

            if (!stepChanged && !secChanged && !lyricChanged) return

            val resolvedLines = if (lyricChanged) threeLines else null
            lastPartialSongId = state.songId
            lastPartialStep = step
            lastPartialSec = posSec
            lastPartialLyricIdx = lyricIdx

            val appContext = context.applicationContext
            scope.launch {
                val manager = AppWidgetManager.getInstance(appContext)
                val ids =
                    manager.getAppWidgetIds(
                        ComponentName(appContext, AuxioMusicWidgetProvider::class.java),
                    )
                if (ids.isEmpty()) return@launch

                val partial = RemoteViews(appContext.packageName, R.layout.widget_auxio_player)
                if (stepChanged) {
                    partial.setProgressBar(R.id.widget_progress, PROGRESS_MAX, step, false)
                }
                if (secChanged) {
                    val hasSong = state.songId >= 0L && state.title.isNotBlank()
                    val posLabel = if (hasSong) formatDuration(position) else "0:00"
                    partial.setTextViewText(R.id.widget_time_pos, posLabel)
                }
                if (resolvedLines != null) {
                    partial.setTextViewText(R.id.widget_lyric_1, resolvedLines.top)
                    partial.setTextViewText(R.id.widget_lyric_2, resolvedLines.active)
                    partial.setTextViewText(R.id.widget_lyric_3, resolvedLines.bottom)
                }
                manager.partiallyUpdateAppWidget(ids, partial)
            }
        }

        private fun buildFullRemoteViews(
            context: Context,
            state: WidgetRenderState,
            palette: WidgetPalette,
            threeLines: WidgetThreeLines,
            progressStep: Int,
            options: Bundle?,
        ): RemoteViews {
            val density = context.resources.displayMetrics.density.coerceAtLeast(1.5f)
            val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160) ?: 160
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160) ?: 160

            val aspect =
                (minWidthDp.toFloat() / minHeightDp.toFloat().coerceAtLeast(100f)).coerceIn(0.82f, 1.50f)
            val shellH = (minHeightDp * density.coerceAtMost(3.2f)).toInt().coerceIn(420, 560)
            val shellW = (shellH * aspect).toInt().coerceIn(420, 600)

            val shellBitmap = AuxioMusicWidgetRenderer.renderShell(palette, shellW, shellH)
            val artSizePx = (shellH * 0.42f).toInt().coerceIn(192, 320)
            val artBitmap =
                AuxioMusicWidgetRenderer.renderAlbumArt(
                    context = context,
                    uriString = state.albumArtUri,
                    palette = palette,
                    sizePx = artSizePx,
                )

            val views = RemoteViews(context.packageName, R.layout.widget_auxio_player)

            // Crisp cached Folder-Tab Shell + Album Art
            views.setImageViewBitmap(R.id.widget_shell_image, shellBitmap)
            views.setImageViewBitmap(R.id.widget_album_art, artBitmap)

            // Dynamic System Colors (Light/Dark + Material You Accent)
            applyImageTint(views, R.id.widget_brand_circle, palette.accent)
            applyImageTint(views, R.id.widget_brand_waves, palette.onAccent)
            views.setTextColor(R.id.widget_brand_name, palette.accent)
            views.setTextColor(R.id.widget_clock, palette.onAccent)

            // Favorite Check Badge — strictly reflects isFavorite!
            val favBgColor = if (state.isFavorite) palette.accent else palette.trackUnfilled
            val favCheckColor = if (state.isFavorite) palette.onAccent else palette.textMuted
            applyImageTint(views, R.id.widget_fav_bg, favBgColor)
            applyImageTint(views, R.id.widget_fav_check, favCheckColor)

            // Status & 3-Line Preview
            val hasSong = state.songId >= 0L && state.title.isNotBlank()
            val statusLabel =
                when {
                    !hasSong -> "• ${context.getString(R.string.widget_tag_ready)}"
                    state.isProtectedRecitation -> "• ${context.getString(R.string.widget_tag_protected)}"
                    state.isPlaying -> "• ${context.getString(R.string.widget_tag_playing)}"
                    else -> "• ${context.getString(R.string.widget_tag_paused)}"
                }
            views.setTextViewText(R.id.widget_status_tag, statusLabel)
            views.setTextColor(
                R.id.widget_status_tag,
                if (state.isProtectedRecitation && hasSong) palette.accent else palette.textPrimary,
            )

            views.setTextViewText(R.id.widget_lyric_1, threeLines.top)
            views.setTextColor(R.id.widget_lyric_1, ColorUtils.setAlphaComponent(palette.accent, 96))
            views.setTextViewText(R.id.widget_lyric_2, threeLines.active)
            views.setTextColor(R.id.widget_lyric_2, palette.accent)
            views.setTextViewText(R.id.widget_lyric_3, threeLines.bottom)
            views.setTextColor(R.id.widget_lyric_3, ColorUtils.setAlphaComponent(palette.accent, 72))

            // Track Title & Artist
            val displayTitle =
                if (hasSong) state.title else context.getString(R.string.widget_idle_title)
            val displayArtist =
                if (hasSong && state.artist.isNotBlank()) state.artist
                else context.getString(R.string.widget_idle_subtitle)
            views.setTextViewText(R.id.widget_title, displayTitle)
            views.setTextColor(R.id.widget_title, palette.textPrimary)
            views.setTextViewText(R.id.widget_artist, displayArtist)
            views.setTextColor(R.id.widget_artist, palette.textSecondary)

            // Scrubber Bar & Timestamps
            val duration = state.durationMs.coerceAtLeast(0L)
            val position = state.positionMs.coerceIn(0L, duration.coerceAtLeast(0L))
            views.setProgressBar(R.id.widget_progress, PROGRESS_MAX, progressStep, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_progress,
                    "setProgressTintList",
                    ColorStateList.valueOf(palette.accent),
                )
                views.setColorStateList(
                    R.id.widget_progress,
                    "setProgressBackgroundTintList",
                    ColorStateList.valueOf(palette.trackUnfilled),
                )
            }
            views.setTextViewText(
                R.id.widget_time_pos,
                if (hasSong) formatDuration(position) else "0:00",
            )
            views.setTextColor(R.id.widget_time_pos, palette.textMuted)
            views.setTextViewText(
                R.id.widget_time_dur,
                if (hasSong && duration > 0L) formatDuration(duration) else "0:00",
            )
            views.setTextColor(R.id.widget_time_dur, palette.textMuted)

            // Transport Controls
            applyImageTint(views, R.id.widget_action_prev, palette.transportTint)
            applyImageTint(views, R.id.widget_action_next, palette.transportTint)
            applyImageTint(views, R.id.widget_play_circle_bg, palette.accent)
            views.setImageViewResource(
                R.id.widget_action_play_pause,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            applyImageTint(views, R.id.widget_action_play_pause, palette.onAccent)

            // PendingIntents
            val openAppIntent = pendingOpenApp(context, openNowPlaying = false, requestCode = 100)
            val openPlayerIntent = pendingOpenApp(context, openNowPlaying = true, requestCode = 105)
            views.setOnClickPendingIntent(R.id.widget_action_open_header, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_action_open_card, openPlayerIntent)
            views.setOnClickPendingIntent(R.id.widget_action_open_meta, openPlayerIntent)

            views.setOnClickPendingIntent(
                R.id.widget_action_favorite,
                pendingBroadcast(context, ACTION_TOGGLE_FAVORITE, 101),
            )
            views.setOnClickPendingIntent(
                R.id.widget_action_prev,
                pendingBroadcast(context, ACTION_PREVIOUS, 102),
            )
            views.setOnClickPendingIntent(
                R.id.widget_action_play_pause,
                pendingBroadcast(context, ACTION_PLAY_PAUSE, 103),
            )
            views.setOnClickPendingIntent(
                R.id.widget_action_next,
                pendingBroadcast(context, ACTION_NEXT, 104),
            )

            return views
        }

        private fun applyImageTint(
            views: RemoteViews,
            viewId: Int,
            color: Int,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(viewId, "setImageTintList", ColorStateList.valueOf(color))
            } else {
                views.setInt(viewId, "setColorFilter", color)
            }
        }

        private fun pendingOpenApp(
            context: Context,
            openNowPlaying: Boolean,
            requestCode: Int,
        ): PendingIntent {
            val intent =
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_OPEN_NOW_PLAYING, openNowPlaying)
                }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun pendingBroadcast(
            context: Context,
            action: String,
            requestCode: Int,
        ): PendingIntent {
            val intent =
                Intent(context, AuxioMusicWidgetProvider::class.java).apply {
                    this.action = action
                }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAllWidgets(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        updateAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PLAY_PAUSE -> forwardServiceAction(context, AuxioPlaybackService.ACTION_WIDGET_PLAY_PAUSE)
            ACTION_NEXT -> forwardServiceAction(context, AuxioPlaybackService.ACTION_WIDGET_NEXT)
            ACTION_PREVIOUS -> forwardServiceAction(context, AuxioPlaybackService.ACTION_WIDGET_PREVIOUS)
            ACTION_TOGGLE_FAVORITE -> {
                val pending = goAsync()
                scope.launch {
                    try {
                        val current = loadSnapshot(context)
                        if (current.songId >= 0L) {
                            val favDao = AuxioDatabase.getInstance(context).favoriteDao()
                            val favIds = favDao.observeFavoriteIds().first().toSet()
                            val nextFav = current.songId !in favIds
                            if (nextFav) {
                                favDao.addFavorite(FavoriteEntity(songId = current.songId))
                            } else {
                                favDao.removeFavorite(current.songId)
                            }
                            val updated = current.copy(isFavorite = nextFav)
                            saveSnapshot(context, updated)

                            // Instant visual feedback via partial update (no heavy bitmap transfer!)
                            val appContext = context.applicationContext
                            val manager = AppWidgetManager.getInstance(appContext)
                            val ids =
                                manager.getAppWidgetIds(
                                    ComponentName(appContext, AuxioMusicWidgetProvider::class.java),
                                )
                            if (ids.isNotEmpty()) {
                                val palette = AuxioMusicWidgetRenderer.resolveSystemPalette(appContext)
                                val partial = RemoteViews(appContext.packageName, R.layout.widget_auxio_player)
                                applyImageTint(
                                    partial,
                                    R.id.widget_fav_bg,
                                    if (nextFav) palette.accent else palette.trackUnfilled,
                                )
                                applyImageTint(
                                    partial,
                                    R.id.widget_fav_check,
                                    if (nextFav) palette.onAccent else palette.textMuted,
                                )
                                manager.partiallyUpdateAppWidget(ids, partial)
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                runCatching {
                                    val openIntent =
                                        Intent(context, MainActivity::class.java).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        }
                                    context.startActivity(openIntent)
                                }
                            }
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
            Intent.ACTION_CONFIGURATION_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> updateAllWidgets(context)
        }
    }

    private fun forwardServiceAction(context: Context, serviceAction: String) {
        val intent =
            Intent(context, AuxioPlaybackService::class.java).apply {
                action = serviceAction
            }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

fun buildWidgetStateFromMediaItem(
    item: androidx.media3.common.MediaItem?,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isFavorite: Boolean,
): WidgetRenderState {
    if (item == null) return WidgetRenderState()
    val meta = item.mediaMetadata
    val path = meta.extras?.getString(QuranRecitationGuard.EXTRA_FILE_PATH).orEmpty()
    val ext =
        path.takeIf { it.isNotBlank() }?.let { File(it).extension.uppercase() }.orEmpty()
    val songId = item.mediaId.toLongOrNull() ?: -1L
    return WidgetRenderState(
        songId = songId,
        title = meta.title?.toString().orEmpty(),
        artist = meta.artist?.toString().orEmpty(),
        album = meta.albumTitle?.toString().orEmpty(),
        filePath = path,
        formatLabel = ext,
        albumArtUri = meta.artworkUri?.toString().orEmpty(),
        positionMs = positionMs.coerceAtLeast(0L),
        durationMs = durationMs.coerceAtLeast(0L),
        isPlaying = isPlaying,
        isFavorite = isFavorite,
        isProtectedRecitation = QuranRecitationGuard.isProtectedMediaItem(item),
    )
}
