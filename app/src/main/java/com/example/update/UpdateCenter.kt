package com.example.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Extra that opens the updates page when the app is launched from the update notification. */
const val EXTRA_OPEN_UPDATES = "com.example.update.EXTRA_OPEN_UPDATES"

private const val GITHUB_OWNER = "abdullah4xx"
private const val GITHUB_REPO = "axuio1"
private const val RELEASE_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
private const val USER_AGENT = "Auxio-Android"
private const val PREFS = "auxio_updates"
private const val KEY_AUTO_CHECK = "auto_check"
private const val KEY_LAST_CHECK = "last_check_at"
private const val CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L
private const val CHANNEL_ID = "auxio_updates"
private const val NOTIFICATION_ID = 7301

/** A published release on GitHub that carries a downloadable APK. */
data class UpdateRelease(
    val versionName: String,
    val versionCode: Int,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    val sha256: String?,
)

sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data class UpToDate(val installedVersionName: String) : UpdateState

    data class Available(val release: UpdateRelease) : UpdateState

    data class Downloading(val release: UpdateRelease, val progress: Int) : UpdateState

    data class Ready(val release: UpdateRelease, val file: File) : UpdateState

    data class Failed(val message: String) : UpdateState
}

/**
 * Checks GitHub Releases for a newer build, downloads the APK, verifies it was signed with the same
 * key as the installed app, then hands it to the system installer. The user never leaves the app to
 * find a download link.
 */
object UpdateCenter {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun autoCheckEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_CHECK, true)

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    /** Called when the app starts: checks at most once every [CHECK_INTERVAL_MS] if the toggle is on. */
    fun maybeAutoCheck(context: Context) {
        val app = context.applicationContext
        if (!autoCheckEnabled(app)) return
        val last = prefs(app).getLong(KEY_LAST_CHECK, 0L)
        if (System.currentTimeMillis() - last < CHECK_INTERVAL_MS) return
        check(app, manual = false)
    }

    fun check(context: Context, manual: Boolean = true) {
        val app = context.applicationContext
        val current = _state.value
        if (current is UpdateState.Checking || current is UpdateState.Downloading) return
        _state.value = UpdateState.Checking
        scope.launch {
            runCatching { fetchLatestRelease() }
                .onSuccess { release ->
                    prefs(app).edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                    if (release == null || !isNewer(release)) {
                        _state.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    } else {
                        _state.value = UpdateState.Available(release)
                        notifyAvailable(app, release)
                    }
                }
                .onFailure { error ->
                    _state.value =
                        if (manual) {
                            UpdateState.Failed(error.message ?: app.getString(R.string.msg_update_failed))
                        } else {
                            UpdateState.Idle
                        }
                }
        }
    }

    /** Downloads the available release, verifies it, and opens the system installer. */
    fun startUpdate(context: Context) {
        val app = context.applicationContext
        when (val current = _state.value) {
            is UpdateState.Available -> download(app, current.release)
            is UpdateState.Ready -> scope.launch { install(app, current.release, current.file) }
            else -> Unit
        }
    }

    private fun isNewer(release: UpdateRelease): Boolean {
        if (release.versionCode > 0) return release.versionCode > BuildConfig.VERSION_CODE
        return compareVersions(release.versionName, BuildConfig.VERSION_NAME) > 0
    }

    private fun compareVersions(left: String, right: String): Int {
        val a = left.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
        val b = right.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun fetchLatestRelease(): UpdateRelease? {
        val connection =
            (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
        try {
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (code !in 200..299) throw IllegalStateException("Update check failed ($code)")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return parseRelease(JSONObject(body))
        } finally {
            connection.disconnect()
        }
    }

    private fun parseRelease(json: JSONObject): UpdateRelease? {
        if (json.optBoolean("draft") || json.optBoolean("prerelease")) return null
        val tag = json.optString("tag_name")
        val notes = json.optString("body")
        val assets = json.optJSONArray("assets") ?: return null
        var apkName = ""
        var apkUrl = ""
        var apkSize = 0L
        var sha256: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            apkName = name
            apkUrl = asset.optString("browser_download_url")
            apkSize = asset.optLong("size")
            val digest = asset.optString("digest")
            if (digest.startsWith("sha256:")) sha256 = digest.removePrefix("sha256:")
            break
        }
        if (apkUrl.isEmpty()) return null
        val versionName = tag.removePrefix("v").ifEmpty { apkName.removeSuffix(".apk") }
        return UpdateRelease(
            versionName = versionName,
            versionCode = parseVersionCode(notes),
            notes = notes,
            apkName = apkName,
            apkUrl = apkUrl,
            apkSize = apkSize,
            sha256 = sha256,
        )
    }

    private fun parseVersionCode(notes: String): Int {
        val match = Regex("versionCode\\s*[:=]\\s*(\\d+)").find(notes) ?: return 0
        return match.groupValues.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private fun download(context: Context, release: UpdateRelease) {
        if (_state.value is UpdateState.Downloading) return
        _state.value = UpdateState.Downloading(release, 0)
        scope.launch {
            try {
                val directory = File(context.cacheDir, "updates").apply { mkdirs() }
                val fileName = release.apkName.ifEmpty { "auxio-${release.versionName}.apk" }
                val target = File(directory, fileName)
                if (target.exists()) target.delete()
                downloadFile(release.apkUrl, target) { percent ->
                    _state.value = UpdateState.Downloading(release, percent)
                }
                val expected = release.sha256
                if (expected != null && !sha256(target).equals(expected, ignoreCase = true)) {
                    target.delete()
                    _state.value = UpdateState.Failed(context.getString(R.string.msg_update_checksum_failed))
                    return@launch
                }
                if (!hasMatchingSignature(context, target)) {
                    target.delete()
                    _state.value = UpdateState.Failed(context.getString(R.string.msg_update_signature_mismatch))
                    return@launch
                }
                _state.value = UpdateState.Ready(release, target)
                install(context, release, target)
            } catch (error: Exception) {
                _state.value = UpdateState.Failed(error.message ?: context.getString(R.string.msg_update_failed))
            }
        }
    }

    private fun downloadFile(url: String, target: File, onProgress: (Int) -> Unit) {
        val connection =
            (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("User-Agent", USER_AGENT)
            }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Download failed ($code)")
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var written = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0) {
                            val percent = ((written * 100L) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                    output.flush()
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun signerDigest(context: Context, file: File): ByteArray? {
        val flags =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
        val info = context.packageManager.getPackageArchiveInfo(file.absolutePath, flags) ?: return null
        val signature =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners?.firstOrNull()
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()
            } ?: return null
        return MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
    }

    private fun installedSignerDigest(context: Context): ByteArray? {
        val manager = context.packageManager
        val info =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                manager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                manager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
        val signature =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners?.firstOrNull()
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()
            } ?: return null
        return MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
    }

    private fun hasMatchingSignature(context: Context, file: File): Boolean {
        val downloaded = signerDigest(context, file) ?: return false
        val installed = installedSignerDigest(context) ?: return false
        return downloaded.contentEquals(installed)
    }

    private suspend fun install(context: Context, release: UpdateRelease, file: File) {
        withContext(Dispatchers.Main) {
            val app = context.applicationContext
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
                _state.value = UpdateState.Failed(app.getString(R.string.msg_update_allow_installs))
                runCatching {
                    app.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                return@withContext
            }
            runCatching {
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
                val intent =
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                app.startActivity(intent)
            }.onFailure { error ->
                _state.value = UpdateState.Failed(error.message ?: app.getString(R.string.msg_update_failed))
            }
        }
    }

    private fun notifyAvailable(context: Context, release: UpdateRelease) {
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notif_update_channel),
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ),
                )
            }
            val intent =
                Intent(context, MainActivity::class.java).apply {
                    putExtra(EXTRA_OPEN_UPDATES, true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
            val pendingIntent =
                PendingIntent.getActivity(
                    context,
                    1,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            val notification =
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_widget_auxio_waves)
                    .setContentTitle(context.getString(R.string.notif_update_title, release.versionName))
                    .setContentText(context.getString(R.string.notif_update_body))
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()
            manager.notify(NOTIFICATION_ID, notification)
        }
    }
}
