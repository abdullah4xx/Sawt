package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Safely persists a user-picked wallpaper image inside app-private storage.
 * Uses only the URI granted temporarily by the zero-permission Android Photo Picker,
 * downsampling oversized images to keep memory usage low and scrolling smooth.
 */
object CustomWallpaperStore {
    private const val FILE_PREFIX = "custom_wallpaper_"
    private const val MAX_EDGE_PX = 1920
    private const val JPEG_QUALITY = 88

    fun resolveModel(path: String): File? =
        if (path.isBlank()) null
        else File(path).takeIf { it.exists() && it.length() > 0L }

    /**
     * Computes a readability veil alpha calibrated for both Light and Dark themes:
     * - Light mode protects dark text over dark sky regions (64%..90% pearl veil).
     * - Dark mode tames bright highlights while keeping starry detail vivid (28%..86% obsidian veil).
     */
    fun effectiveVeilAlpha(
        dim: Float,
        darkProgress: Float,
    ): Float {
        val clampedDim = dim.coerceIn(0f, 0.78f)
        val norm = clampedDim / 0.78f
        val lightAlpha = 0.64f + norm * 0.26f
        val darkAlpha = 0.28f + norm * 0.58f
        val d = darkProgress.coerceIn(0f, 1f)
        return lightAlpha + (darkAlpha - lightAlpha) * d
    }

    suspend fun saveFromUri(
        context: Context,
        uri: Uri,
        previousPath: String = "",
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                } ?: return@runCatching null

                val srcW = bounds.outWidth
                val srcH = bounds.outHeight
                if (srcW <= 0 || srcH <= 0) return@runCatching null

                var sampleSize = 1
                while ((srcW / sampleSize) > MAX_EDGE_PX * 2 || (srcH / sampleSize) > MAX_EDGE_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded =
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    } ?: return@runCatching null

                val scaled = scaleDownIfNeeded(decoded, MAX_EDGE_PX)
                val outDir = File(context.filesDir, "wallpapers").apply { mkdirs() }
                val outFile = File(outDir, "$FILE_PREFIX${System.currentTimeMillis()}.jpg")

                try {
                    FileOutputStream(outFile).use { fos ->
                        val ok = scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                        if (!ok) return@runCatching null
                    }
                } finally {
                    if (scaled !== decoded) scaled.recycle()
                    decoded.recycle()
                }

                // Remove older wallpaper copies once the new image is safely written
                cleanupOldWallpapers(outDir, keepName = outFile.name)
                if (previousPath.isNotBlank() && previousPath != outFile.absolutePath) {
                    runCatching { File(previousPath).delete() }
                }
                outFile.absolutePath
            }.getOrNull()
        }

    suspend fun clear(
        context: Context,
        previousPath: String = "",
    ) {
        withContext(Dispatchers.IO) {
            if (previousPath.isNotBlank()) {
                runCatching { File(previousPath).delete() }
            }
            val outDir = File(context.filesDir, "wallpapers")
            if (outDir.exists()) {
                cleanupOldWallpapers(outDir, keepName = null)
            }
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun cleanupOldWallpapers(dir: File, keepName: String?) {
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith(FILE_PREFIX) && file.name != keepName) {
                runCatching { file.delete() }
            }
        }
    }
}
