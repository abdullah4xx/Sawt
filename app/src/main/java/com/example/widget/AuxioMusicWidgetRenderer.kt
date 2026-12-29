package com.example.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import android.util.TypedValue
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.formatDuration
import java.io.File

data class WidgetRenderState(
    val songId: Long = -1L,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val filePath: String = "",
    val formatLabel: String = "",
    val albumArtUri: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isFavorite: Boolean = false,
    val isProtectedRecitation: Boolean = false,
)

data class WidgetPalette(
    val isDark: Boolean,
    val accent: Int,
    val accentBright: Int,
    val onAccent: Int,
    val baseTop: Int,
    val baseBottom: Int,
    val baseBorder: Int,
    val outerShadow: Int,
    val floatingTop: Int,
    val floatingBottom: Int,
    val floatingBorderTop: Int,
    val floatingBorderBottom: Int,
    val floatingShadow: Int,
    val coverFallbackBg: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val trackUnfilled: Int,
    val transportTint: Int,
)

data class WidgetThreeLines(
    val top: String,
    val active: String,
    val bottom: String,
    val activeIndex: Int,
)

object AuxioMusicWidgetRenderer {
    private val shellCache = LruCache<String, Bitmap>(4)
    private val artCache = LruCache<String, Bitmap>(6)
    private val lrcCache = LruCache<String, List<Pair<Long, String>>>(12)
    private val lrcMissingMarker = emptyList<Pair<Long, String>>()

    fun resolveSystemPalette(context: Context): WidgetPalette {
        val isDark =
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val accent =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val resId =
                    if (isDark) android.R.color.system_accent1_300
                    else android.R.color.system_accent1_600
                runCatching { ContextCompat.getColor(context, resId) }.getOrNull()
                    ?: fallbackAccentColor(context, isDark)
            } else {
                fallbackAccentColor(context, isDark)
            }
        val accentBright = ColorUtils.blendARGB(accent, Color.WHITE, if (isDark) 0.14f else 0.08f)
        val onAccent =
            if (ColorUtils.calculateLuminance(accent) > 0.34) 0xFF0A110C.toInt()
            else 0xFFFFFFFF.toInt()

        return if (isDark) {
            val baseTop =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val neutralDark =
                        runCatching {
                            ContextCompat.getColor(context, android.R.color.system_neutral1_900)
                        }.getOrNull() ?: 0xFF141615.toInt()
                    ColorUtils.blendARGB(0xFF131514.toInt(), neutralDark, 0.45f)
                } else {
                    0xFF131514.toInt()
                }
            val baseBottom = ColorUtils.blendARGB(baseTop, Color.BLACK, 0.24f)
            val floatingTop = ColorUtils.blendARGB(baseTop, Color.WHITE, 0.065f)
            val floatingBottom = ColorUtils.blendARGB(baseTop, Color.WHITE, 0.02f)
            WidgetPalette(
                isDark = true,
                accent = accent,
                accentBright = accentBright,
                onAccent = onAccent,
                baseTop = baseTop,
                baseBottom = baseBottom,
                baseBorder = 0x22FFFFFF,
                outerShadow = 0x70000000,
                floatingTop = floatingTop,
                floatingBottom = floatingBottom,
                floatingBorderTop = 0x38FFFFFF,
                floatingBorderBottom = 0x14FFFFFF,
                floatingShadow = 0x8A000000.toInt(),
                coverFallbackBg = ColorUtils.blendARGB(floatingTop, Color.BLACK, 0.35f),
                textPrimary = 0xFFF5F7F6.toInt(),
                textSecondary = 0xFF9EA5A1.toInt(),
                textMuted = 0xFF7B827E.toInt(),
                trackUnfilled = 0x38FFFFFF,
                transportTint = 0xEBF2F4F3.toInt(),
            )
        } else {
            val baseTop =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val neutralLight =
                        runCatching {
                            ContextCompat.getColor(context, android.R.color.system_neutral1_50)
                        }.getOrNull() ?: 0xFFF3F5F7.toInt()
                    ColorUtils.blendARGB(0xFFF4F5F8.toInt(), neutralLight, 0.65f)
                } else {
                    0xFFF4F5F8.toInt()
                }
            val baseBottom = ColorUtils.blendARGB(baseTop, 0xFFE6E9EE.toInt(), 0.45f)
            WidgetPalette(
                isDark = false,
                accent = accent,
                accentBright = accentBright,
                onAccent = onAccent,
                baseTop = baseTop,
                baseBottom = baseBottom,
                baseBorder = 0x1C000000,
                outerShadow = 0x2E000000,
                floatingTop = 0xFFFFFFFF.toInt(),
                floatingBottom = 0xFFF9FAFC.toInt(),
                floatingBorderTop = 0xFFFFFFFF.toInt(),
                floatingBorderBottom = 0x1C000000,
                floatingShadow = 0x30000000,
                coverFallbackBg = ColorUtils.blendARGB(baseBottom, accent, 0.12f),
                textPrimary = 0xFF101316.toInt(),
                textSecondary = 0xFF5D646E.toInt(),
                textMuted = 0xFF767D87.toInt(),
                trackUnfilled = 0x24000000,
                transportTint = 0xEB14171A.toInt(),
            )
        }
    }

    /**
     * Renders ONLY the crisp Spotify-inspired folder-tab & floating card backdrop shell.
     * Text, clock, cover art, progress bar, and buttons are rendered natively in RemoteViews
     * at full display DPI. Cached across playback/progress ticks.
     */
    fun renderShell(
        palette: WidgetPalette,
        widthPx: Int,
        heightPx: Int,
    ): Bitmap {
        val w = widthPx.coerceIn(360, 620)
        val h = heightPx.coerceIn(360, 620)
        val cacheKey = "${w}x${h}_${palette.isDark}_${palette.accent}_${palette.baseTop}"
        shellCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cardLeft = w * 0.024f
        val cardRight = w * 0.976f
        val cardTop = h * 0.024f
        val cardBottom = h * 0.974f
        val cardW = cardRight - cardLeft

        // Exact alignment with widget_auxio_player.xml weightSum="100":
        // Header = 0%..21%, Floating Middle Card = 21%..56%, Lower Controls = 56%..100%
        val midTop = h * 0.210f
        val midBottom = h * 0.560f

        // 1. Top-right System-Accent Time Tab tucked cleanly behind the folder shoulder & card
        val accentTabLeft = cardLeft + cardW * 0.43f
        val accentTabTop = h * 0.082f
        val accentTabCorner = cardW * 0.095f
        val accentTabPath =
            Path().apply {
                moveTo(accentTabLeft, accentTabTop)
                lineTo(cardRight - accentTabCorner, accentTabTop)
                quadTo(cardRight, accentTabTop, cardRight, accentTabTop + accentTabCorner)
                lineTo(cardRight, midTop + h * 0.03f)
                lineTo(accentTabLeft, midTop + h * 0.03f)
                close()
            }
        val accentTabPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        accentTabLeft,
                        accentTabTop,
                        cardRight,
                        midTop,
                        palette.accentBright,
                        palette.accent,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawPath(accentTabPath, accentTabPaint)

        // 2. Main Folder-Tab Card Body
        val rTopLeft = cardW * 0.112f
        val rBottom = cardW * 0.112f
        val slopeStartX = cardLeft + cardW * 0.445f
        val slopeEndX = cardLeft + cardW * 0.585f
        val folderPath =
            Path().apply {
                moveTo(cardLeft + rTopLeft, cardTop)
                lineTo(slopeStartX, cardTop)
                cubicTo(
                    slopeStartX + cardW * 0.062f,
                    cardTop,
                    slopeEndX - cardW * 0.052f,
                    midTop,
                    slopeEndX,
                    midTop,
                )
                lineTo(cardRight, midTop)
                lineTo(cardRight, cardBottom - rBottom)
                quadTo(cardRight, cardBottom, cardRight - rBottom, cardBottom)
                lineTo(cardLeft + rBottom, cardBottom)
                quadTo(cardLeft, cardBottom, cardLeft, cardBottom - rBottom)
                lineTo(cardLeft, cardTop + rTopLeft)
                quadTo(cardLeft, cardTop, cardLeft + rTopLeft, cardTop)
                close()
            }
        val baseShadowPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.baseTop
                setShadowLayer(cardW * 0.022f, 0f, h * 0.010f, palette.outerShadow)
            }
        canvas.drawPath(folderPath, baseShadowPaint)

        val baseFillPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        0f,
                        cardTop,
                        0f,
                        cardBottom,
                        palette.baseTop,
                        palette.baseBottom,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawPath(folderPath, baseFillPaint)

        val baseStrokePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (cardW * 0.0045f).coerceAtLeast(1.4f)
                color = palette.baseBorder
            }
        canvas.drawPath(folderPath, baseStrokePaint)

        // 3. Floating Middle Overlapping Card
        val midLeft = cardLeft - cardW * 0.009f
        val midRight = cardRight + cardW * 0.009f
        val midRect = RectF(midLeft, midTop, midRight, midBottom)
        val midCorner = cardW * 0.082f

        val midShadowPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.floatingTop
                setShadowLayer(cardW * 0.032f, 0f, h * 0.016f, palette.floatingShadow)
            }
        canvas.drawRoundRect(midRect, midCorner, midCorner, midShadowPaint)

        val midFillPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        midLeft,
                        midTop,
                        midRight,
                        midBottom,
                        palette.floatingTop,
                        palette.floatingBottom,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRoundRect(midRect, midCorner, midCorner, midFillPaint)

        val midBorderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (cardW * 0.005f).coerceAtLeast(1.5f)
                shader =
                    LinearGradient(
                        0f,
                        midTop,
                        0f,
                        midBottom,
                        palette.floatingBorderTop,
                        palette.floatingBorderBottom,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRoundRect(midRect, midCorner, midCorner, midBorderPaint)

        shellCache.put(cacheKey, bitmap)
        return bitmap
    }

    /**
     * Decodes and caches crisp high-DPI rounded album artwork (or vinyl fallback).
     */
    fun renderAlbumArt(
        context: Context,
        uriString: String,
        palette: WidgetPalette,
        sizePx: Int = 288,
    ): Bitmap {
        val target = sizePx.coerceIn(192, 360)
        val key = "${uriString.ifBlank { "fallback" }}@${target}_${palette.isDark}_${palette.accent}"
        artCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val out = Bitmap.createBitmap(target, target, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(0f, 0f, target.toFloat(), target.toFloat())
        val corner = target * 0.165f

        val raw = decodeHighResAlbumArt(context, uriString, target)
        if (raw != null) {
            val shader = BitmapShader(raw, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = Matrix()
            val scale = maxOf(target / raw.width.toFloat(), target / raw.height.toFloat())
            val dx = (target - raw.width * scale) * 0.5f
            val dy = (target - raw.height * scale) * 0.5f
            matrix.setScale(scale, scale)
            matrix.postTranslate(dx, dy)
            shader.setLocalMatrix(matrix)

            val artPaint =
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
                    this.shader = shader
                }
            canvas.drawRoundRect(rect, corner, corner, artPaint)

            val borderPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (target * 0.015f).coerceAtLeast(1.5f)
                    color = if (palette.isDark) 0x26FFFFFF else 0x1A000000
                }
            canvas.drawRoundRect(rect, corner, corner, borderPaint)
            if (raw !== out && !raw.isRecycled) {
                raw.recycle()
            }
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.coverFallbackBg }
            canvas.drawRoundRect(rect, corner, corner, bgPaint)

            val cx = target * 0.5f
            val cy = target * 0.5f
            val outerRing =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = target * 0.032f
                    color = ColorUtils.setAlphaComponent(palette.accent, 90)
                }
            canvas.drawCircle(cx, cy, target * 0.34f, outerRing)

            val innerRing =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = target * 0.045f
                    color = ColorUtils.setAlphaComponent(palette.accent, 160)
                }
            canvas.drawCircle(cx, cy, target * 0.22f, innerRing)

            val centerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
            canvas.drawCircle(cx, cy, target * 0.085f, centerDot)
        }

        artCache.put(key, out)
        return out
    }

    fun resolveThreePreviewLines(
        context: Context,
        state: WidgetRenderState,
    ): WidgetThreeLines {
        if (state.songId < 0L || state.title.isBlank()) {
            return WidgetThreeLines(
                top = context.getString(R.string.app_name),
                active = context.getString(R.string.widget_idle_title),
                bottom = context.getString(R.string.widget_idle_subtitle),
                activeIndex = -1,
            )
        }
        val lrcEntries = getOrLoadLrcEntries(state.filePath)
        if (lrcEntries.isNotEmpty()) {
            val activeIdx = lrcEntries.indexOfLast { it.first <= state.positionMs }.coerceAtLeast(0)
            val prev = lrcEntries.getOrNull(activeIdx - 1)?.second.orEmpty()
            val curr = lrcEntries.getOrNull(activeIdx)?.second.orEmpty()
            val next = lrcEntries.getOrNull(activeIdx + 1)?.second.orEmpty()
            return WidgetThreeLines(
                top = prev,
                active = curr,
                bottom = next,
                activeIndex = activeIdx,
            )
        }

        val topLine = state.artist.ifBlank { state.album }
        val midLine =
            state.album.takeIf { it.isNotBlank() && it != "Unknown Album" } ?: state.title
        val bottomLine =
            listOfNotNull(
                state.formatLabel.takeIf { it.isNotBlank() },
                state.durationMs.takeIf { it > 0L }?.let { formatDuration(it) },
            ).joinToString(" • ").ifBlank { state.title }
        return WidgetThreeLines(
            top = topLine,
            active = midLine,
            bottom = bottomLine,
            activeIndex = -1,
        )
    }

    private fun getOrLoadLrcEntries(audioPath: String): List<Pair<Long, String>> {
        if (audioPath.isBlank()) return emptyList()
        lrcCache.get(audioPath)?.let { return it }

        val parsed =
            runCatching {
                val audioFile = File(audioPath)
                val baseName = audioFile.nameWithoutExtension
                val lrcFile = File(audioFile.parentFile ?: return@runCatching null, "$baseName.lrc")
                if (!lrcFile.exists() || !lrcFile.canRead() || lrcFile.length() > 512_000L) {
                    return@runCatching null
                }
                val timeRegex = Regex("""\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
                val entries = mutableListOf<Pair<Long, String>>()
                lrcFile.forEachLine { line ->
                    val match = timeRegex.matchEntire(line.trim()) ?: return@forEachLine
                    val min = match.groupValues[1].toLongOrNull() ?: 0L
                    val sec = match.groupValues[2].toLongOrNull() ?: 0L
                    val msRaw = match.groupValues[3]
                    val ms =
                        when (msRaw.length) {
                            1 -> (msRaw.toLongOrNull() ?: 0L) * 100L
                            2 -> (msRaw.toLongOrNull() ?: 0L) * 10L
                            else -> msRaw.take(3).toLongOrNull() ?: 0L
                        }
                    val text = match.groupValues[4].trim()
                    if (text.isNotEmpty()) {
                        entries.add((min * 60_000L + sec * 1_000L + ms) to text)
                    }
                }
                entries.sortBy { it.first }
                entries
            }.getOrNull() ?: lrcMissingMarker

        lrcCache.put(audioPath, parsed)
        return parsed
    }

    private fun decodeHighResAlbumArt(
        context: Context,
        uriString: String,
        targetPx: Int,
    ): Bitmap? {
        if (uriString.isBlank()) return null
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val thumb =
                runCatching {
                    context.contentResolver.loadThumbnail(uri, Size(targetPx, targetPx), null)
                }.getOrNull()
            if (thumb != null) return thumb
        }

        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var inSampleSize = 1
            while (
                (boundsOpts.outWidth / inSampleSize) > targetPx * 2 &&
                (boundsOpts.outHeight / inSampleSize) > targetPx * 2
            ) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun fallbackAccentColor(context: Context, isDark: Boolean): Int {
        val tv = TypedValue()
        if (context.theme.resolveAttribute(android.R.attr.colorAccent, tv, true) && tv.data != 0) {
            return tv.data
        }
        return if (isDark) 0xFF1ED760.toInt() else 0xFF179C46.toInt()
    }
}
