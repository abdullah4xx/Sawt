package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import org.json.JSONObject

/**
 * In-app updates, ported from Tend (abdullah4xx/GlassTodo) so both apps behave the same.
 *
 * - Asks GitHub for the newest release of this repo only. No other source, and no link handed out.
 * - If the release is newer: download the APK, verify it is signed with this app's key, then open
 *   Android's installer - one tap instead of a manual download.
 * - The check runs silently every six hours and from "Check now" in About.
 * - Anything that goes wrong (no network, GitHub unreachable, a strange file) lands in the state:
 *   no crash and no dialog.
 */
object Updater {
    private const val REPO = "abdullah4xx/Sawt"
    private fun latestUrl() = "https://api.github.com/repos/$REPO/releases/latest"
    private fun pageUrl() = "https://github.com/$REPO/releases/latest"
    private const val PREFS = "updater_prefs"
    private const val CHANNEL_UPDATE = "app_updates"
    private const val NOTIFY_ID = 4211

    /** What the update notification opens. */
    const val EXTRA_OPEN = "open"
    const val OPEN_UPDATES = "updates"

    /** How often an app launch may check. Tend moved from 24h to 6h for the same reason. */
    private const val CHECK_EVERY_MS = 6 * 3600 * 1000L

    /** Above this version gap the full package is used instead of the smaller update one. */
    private const val FULL_APK_GAP = 5

    private const val CONNECT_TIMEOUT_MS = 30_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val ATTEMPTS = 2

    private val io = Executors.newSingleThreadExecutor()

    sealed class State {
        data object Idle : State()

        data object Checking : State()

        data object UpToDate : State()

        /**
         * Real download progress: bytes in from the total.
         * totalBytes = -1 when the server sends no length; then percent is null and the bar runs
         * indeterminate instead of lying.
         */
        data class Downloading(
            val version: String,
            val doneBytes: Long = 0L,
            val totalBytes: Long = -1L,
        ) : State() {
            val percent: Int?
                get() = if (totalBytes > 0L) ((doneBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else null
        }

        data class Ready(val version: String) : State()

        /** Failure by kind: "you are offline" is a different sentence from "GitHub is unreachable". */
        data class Failed(val kind: Kind, val detail: String = "") : State() {
            enum class Kind { NO_NETWORK, UNREACHABLE, DOWNLOAD, SIGNATURE, OTHER }
        }
    }

    var state by mutableStateOf<State>(State.Idle)
        private set

    fun installedVersion(c: Context): String = runCatching {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
    }.getOrDefault("0")

    private fun lastCheck(c: Context) = c.getSharedPreferences(PREFS, 0).getLong("last_check", 0L)

    private fun setLastCheck(c: Context, v: Long) =
        c.getSharedPreferences(PREFS, 0).edit().putLong("last_check", v).apply()

    /** Silent check: at most once every six hours. */
    fun maybeCheck(c: Context) {
        if (System.currentTimeMillis() - lastCheck(c) < CHECK_EVERY_MS) return
        check(c)
    }

    /** Manual check from the About screen. */
    fun checkNow(c: Context) = check(c)

    private fun check(c: Context) {
        val app = c.applicationContext
        if (state is State.Checking || state is State.Downloading) return
        state = State.Checking
        io.execute {
            when (val r = runCatching { latest(app) }.getOrElse { classify(it) }) {
                is Lookup.Failed -> {
                    // A failed check is not "you are up to date": say so, and try again next cycle
                    state = State.Failed(r.kind, r.detail)
                }
                is Lookup.None -> {
                    setLastCheck(app, System.currentTimeMillis())
                    state = State.UpToDate
                }
                is Lookup.Found -> {
                    setLastCheck(app, System.currentTimeMillis())
                    runCatching { download(app, r.release) }
                        .onFailure { state = State.Failed(State.Failed.Kind.DOWNLOAD, it.message ?: "") }
                }
            }
        }
    }

    /**
     * A release may carry two files: a small one for updates (one ABI) and a full one.
     * The choice between them is made at download time, not here.
     */
    private class Release(
        val version: String,
        val updateUrl: String?,
        val fullUrl: String,
        val requiresFull: Boolean,
    )

    private sealed class Lookup {
        class Found(val release: Release) : Lookup()

        data object None : Lookup()

        class Failed(val kind: State.Failed.Kind, val detail: String) : Lookup()
    }

    private fun classify(e: Throwable): Lookup.Failed {
        val kind = when (e) {
            is java.net.UnknownHostException -> State.Failed.Kind.UNREACHABLE
            is java.net.SocketTimeoutException -> State.Failed.Kind.UNREACHABLE
            is java.net.ConnectException -> State.Failed.Kind.UNREACHABLE
            is java.io.IOException -> State.Failed.Kind.UNREACHABLE
            else -> State.Failed.Kind.OTHER
        }
        return Lookup.Failed(kind, e.message ?: e.javaClass.simpleName)
    }

    /** Is there a network at all? The difference matters for the sentence shown. */
    private fun online(c: Context): Boolean = runCatching {
        val cm = c.getSystemService(android.net.ConnectivityManager::class.java) ?: return@runCatching true
        val n = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(n) ?: return@runCatching false
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)

    private fun latest(c: Context): Lookup {
        if (!online(c)) return Lookup.Failed(State.Failed.Kind.NO_NETWORK, "device offline")
        var lastFailure: Lookup.Failed? = null
        var attempt = 0
        while (attempt < ATTEMPTS) {
            when (val r = runCatching { latestIn(c) }.getOrElse { classify(it) }) {
                is Lookup.Found -> return r
                is Lookup.None -> return r
                is Lookup.Failed -> {
                    lastFailure = r
                    attempt++
                    if (attempt < ATTEMPTS) runCatching { Thread.sleep(1_200L * attempt) }
                }
            }
        }
        return lastFailure ?: Lookup.Failed(State.Failed.Kind.UNREACHABLE, "no repo")
    }

    private fun latestIn(c: Context): Lookup {
        val conn = URL(latestUrl()).openConnection() as HttpURLConnection
        try {
            // 10s was too short on a mobile network: the connection to api.github.com died
            // before it started. 30s connect, 45s read, and the check retries.
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "Sawt/" + installedVersion(c))
            val code = conn.responseCode
            if (code != 200) {
                // 403/429 = API rate limit. Read the releases page instead of going silent.
                if (code == 403 || code == 429) return fromReleasesPage(c)
                if (code == 404) return Lookup.Failed(State.Failed.Kind.OTHER, "http 404")
                return Lookup.Failed(State.Failed.Kind.OTHER, "http $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val o = JSONObject(body)
            val tag = o.optString("tag_name", "").trim()
            if (tag.isEmpty()) return Lookup.Failed(State.Failed.Kind.OTHER, "no tag")
            if (!isNewer(tag, installedVersion(c))) return Lookup.None
            val assets = o.optJSONArray("assets") ?: return Lookup.None
            var updateUrl: String? = null
            var fullUrl: String? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name", "")
                val url = a.optString("browser_download_url", "")
                if (!name.endsWith(".apk", true)) continue
                if (!url.startsWith("https://github.com/$REPO/releases/download/")) continue
                if (isUpdateAsset(name)) {
                    if (updateUrl == null) updateUrl = url
                } else if (fullUrl == null) {
                    fullUrl = url
                }
            }
            val full = fullUrl ?: updateUrl ?: return Lookup.None
            val notes = o.optString("body", "")
            return Lookup.Found(
                Release(
                    tag.removePrefix("v"),
                    updateUrl = updateUrl ?: full,
                    fullUrl = full,
                    requiresFull = needsFullApk(notes),
                ),
            )
        } finally {
            conn.disconnect()
        }
    }

    /** When the API answers 403, the releases page still does (no rate limit there). */
    private fun fromReleasesPage(c: Context): Lookup {
        val conn = URL(pageUrl()).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Sawt/" + installedVersion(c))
            if (conn.responseCode != 200) {
                return Lookup.Failed(State.Failed.Kind.UNREACHABLE, "page http ${conn.responseCode}")
            }
            val html = conn.inputStream.bufferedReader().use { it.readText() }
            val tag = Regex("/$REPO/releases/tag/(v?[0-9][0-9.]*)").find(html)?.groupValues?.get(1)
                ?: return Lookup.Failed(State.Failed.Kind.OTHER, "no tag on page")
            if (!isNewer(tag, installedVersion(c))) return Lookup.None
            val v = tag.removePrefix("v")
            val frag = URL("https://github.com/$REPO/releases/expanded_assets/$tag").openConnection() as HttpURLConnection
            val assetsHtml = try {
                frag.connectTimeout = 10_000
                frag.readTimeout = 15_000
                frag.setRequestProperty("User-Agent", "Sawt/" + installedVersion(c))
                if (frag.responseCode != 200) return Lookup.None
                frag.inputStream.bufferedReader().use { it.readText() }
            } finally {
                frag.disconnect()
            }
            val apk = Regex("/$REPO/releases/download/[^\"]+?\\.apk").find(assetsHtml)?.value ?: return Lookup.None
            val url = "https://github.com" + apk
            return Lookup.Found(Release(v, updateUrl = url, fullUrl = url, requiresFull = false))
        } finally {
            conn.disconnect()
        }
    }

    /** The small update file shows in its name: -update or update-. */
    private fun isUpdateAsset(name: String): Boolean {
        val n = name.lowercase()
        return n.contains("-update") || n.contains("update-") || n.contains("update.apk")
    }

    /** A marker in the release notes: a release with a data migration needs the full package. */
    private fun needsFullApk(notes: String): Boolean = notes.contains("FULL-APK-REQUIRED", ignoreCase = true)

    private fun installedVersionCode(c: Context): Long = runCatching {
        val info = c.packageManager.getPackageInfo(c.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(0L)

    private fun apkVersionCode(c: Context, apk: File): Long = runCatching {
        @Suppress("DEPRECATION")
        val info = c.packageManager.getPackageArchiveInfo(apk.absolutePath, 0) ?: return@runCatching 0L
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(0L)

    /** Gap between the offered build and the installed one. */
    private fun gapTo(c: Context, apk: File): Long {
        val installed = installedVersionCode(c)
        val offered = apkVersionCode(c, apk)
        return if (offered > 0 && installed > 0) offered - installed else 0L
    }

    private fun chooseUrl(rel: Release): String =
        if (rel.requiresFull) rel.fullUrl else (rel.updateUrl ?: rel.fullUrl)

    private fun apkFile(c: Context, version: String) =
        File(File(c.cacheDir, "updates").apply { mkdirs() }, "Sawt-$version.apk")

    private fun download(c: Context, rel: Release) {
        state = State.Downloading(rel.version)
        val dir = File(c.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = apkFile(c, rel.version)
        val firstUrl = chooseUrl(rel)
        fetch(c, rel, firstUrl, out)
        if (out.length() <= 0L) return
        // If the small file arrived but the gap is large, take the full package instead of
        // stepping through releases in between. The decision reads versionCode inside the file.
        val usedUpdate = firstUrl != rel.fullUrl
        if (usedUpdate && !rel.requiresFull && gapTo(c, out) >= FULL_APK_GAP) {
            out.delete()
            fetch(c, rel, rel.fullUrl, out)
        }
        if (out.length() <= 0L) return
        if (!sameSignature(c, out)) {
            out.delete()
            state = State.Failed(State.Failed.Kind.SIGNATURE, "")
            return
        }
        state = State.Ready(rel.version)
        notifyReady(c.applicationContext, rel.version)
    }

    /** Download one file into the visible state, with the percentage. */
    private fun fetch(c: Context, rel: Release, url: String, out: File) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("User-Agent", "Sawt/" + installedVersion(c))
            if (conn.responseCode != 200) {
                state = State.Failed(State.Failed.Kind.DOWNLOAD, "http ${conn.responseCode}")
                return
            }
            val total = conn.contentLengthLong
            state = State.Downloading(rel.version, 0L, total)
            var done = 0L
            var lastPct = -1
            conn.inputStream.use { input ->
                out.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        done += n
                        val pct = if (total > 0L) ((done * 100L) / total).toInt() else -1
                        if (pct != lastPct) {
                            lastPct = pct
                            state = State.Downloading(rel.version, done, total)
                        }
                    }
                }
            }
            state = State.Downloading(rel.version, done, if (total > 0L) total else done)
        } finally {
            conn.disconnect()
        }
    }

    private fun sameSignature(c: Context, apk: File): Boolean = runCatching {
        val pm = c.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        val mine = pm.getPackageInfo(c.packageName, flags)
        val theirs = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return@runCatching false
        if (theirs.packageName != c.packageName) return@runCatching false
        val a = certs(mine)
        val b = certs(theirs)
        a.isNotEmpty() && a == b
    }.getOrDefault(false)

    private fun certs(info: PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= 28) {
            val si = info.signingInfo ?: return emptySet()
            si.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            info.signatures ?: return emptySet()
        }
        return sigs.filterNotNull().map { s ->
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    /** Opens the installer. The first time Android may ask to allow installs from this app. */
    fun install(c: Context, version: String) {
        val apk = apkFile(c, version)
        if (!apk.exists()) {
            state = State.Idle
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !c.packageManager.canRequestPackageInstalls()) {
            runCatching {
                c.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure { state = State.Failed(State.Failed.Kind.OTHER, "settings") }
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(c, c.packageName + ".fileprovider", apk)
            val i = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            c.startActivity(i)
        }.onFailure { state = State.Failed(State.Failed.Kind.OTHER, "installer") }
    }

    /** Any version that is downloaded and waiting to install (newer than the installed one), or null. */
    fun downloadedVersion(c: Context): String? = runCatching {
        val dir = File(c.cacheDir, "updates")
        val installed = installedVersion(c)
        dir.listFiles().orEmpty()
            .mapNotNull { f ->
                val v = Regex("Sawt-(.+)\\.apk").find(f.name)?.groupValues?.get(1) ?: return@mapNotNull null
                if (f.length() > 0 && isNewer(v, installed)) v to f.length() else null
            }
            .maxByOrNull { (v, _) -> parts(v).fold(0L) { acc, n -> acc * 1000 + n } }
            ?.first
    }.getOrNull()

    /** On launch: if an update is already downloaded, the state is ready straight away. */
    fun adoptDownloaded(c: Context) {
        cleanupInstalled(c)
        if (state is State.Ready || state is State.Downloading || state is State.Checking) return
        downloadedVersion(c)?.let { state = State.Ready(it) }
    }

    /**
     * After the install the APK file is deleted. The condition is that the installed version is at
     * least the file's own, so a cancelled install keeps the file and can try again.
     */
    fun cleanupInstalled(c: Context) {
        runCatching {
            val installed = installedVersion(c)
            File(c.cacheDir, "updates").listFiles().orEmpty().forEach { f ->
                val v = Regex("Sawt-(.+)\\.apk").find(f.name)?.groupValues?.get(1) ?: return@forEach
                if (!isNewer(v, installed)) f.delete()
            }
        }
    }

    /** Notifications off for the app? That is the most common reason a notice never arrives. */
    fun notificationsBlocked(c: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return true
        val nm = c.getSystemService(android.app.NotificationManager::class.java) ?: return false
        return !nm.areNotificationsEnabled()
    }

    /** Takes the user to this app's own notification settings. */
    fun openNotificationSettings(c: Context) {
        val i = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName))
        }
        runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /**
     * What the WorkManager job runs: check, download, and one notification per version.
     * Returns false only when the network was the problem (so it can retry); any other failure is
     * left for the app to show when it opens.
     */
    fun backgroundUpdate(c: Context): Boolean {
        val app = c.applicationContext
        val rel = when (val r = runCatching { latest(app) }.getOrElse { classify(it) }) {
            is Lookup.Failed -> return false
            is Lookup.None -> return true
            is Lookup.Found -> r.release
        }
        val have = downloadedVersion(app)
        if (have == rel.version) {
            notifyReady(app, rel.version)
            return true
        }
        val file = apkFile(app, rel.version)
        val ok = runCatching { downloadTo(app, rel, file) }.getOrDefault(false)
        if (!ok) return true
        notifyReady(app, rel.version)
        return true
    }

    /** Download to a file without touching the visible state. */
    private fun downloadTo(c: Context, rel: Release, out: File): Boolean {
        if (!grab(c, chooseUrl(rel), out)) return false
        val usedUpdate = chooseUrl(rel) != rel.fullUrl
        if (usedUpdate && !rel.requiresFull && gapTo(c, out) >= FULL_APK_GAP) {
            out.delete()
            if (!grab(c, rel.fullUrl, out)) return false
        }
        return true
    }

    /** Raw download of one file. */
    private fun grab(c: Context, url: String, out: File): Boolean {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("User-Agent", "Sawt/" + installedVersion(c))
            if (conn.responseCode != 200) return false
            conn.inputStream.use { input -> out.outputStream().use { output -> input.copyTo(output, 64 * 1024) } }
        } finally {
            conn.disconnect()
        }
        if (out.length() <= 0L || !sameSignature(c, out)) {
            out.delete()
            return false
        }
        return true
    }

    /** One notification per version, and only when notifications are allowed. */
    private fun notifyReady(c: Context, version: String) {
        val p = c.getSharedPreferences(PREFS, 0)
        if (p.getString("notified", "") == version) return
        if (Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        val nm = c.getSystemService(android.app.NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL_UPDATE) == null) {
            nm.createNotificationChannel(
                android.app.NotificationChannel(
                    CHANNEL_UPDATE,
                    c.getString(R.string.updater_channel),
                    android.app.NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        // Tapping the notification opens the updates screen itself, not just the app
        val open = Intent(c, com.example.MainActivity::class.java)
            .putExtra(EXTRA_OPEN_UPDATES, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = android.app.PendingIntent.getActivity(
            c,
            9,
            open,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val n = androidx.core.app.NotificationCompat.Builder(c, CHANNEL_UPDATE)
            .setSmallIcon(R.drawable.ic_widget_auxio_waves)
            .setContentTitle(c.getString(R.string.updater_notif_title))
            .setContentText(c.getString(R.string.updater_notif_body, version))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        runCatching {
            nm.notify(NOTIFY_ID, n)
            p.edit().putString("notified", version).apply()
        }
    }

    /** "v1.0.10-beta" -> [1, 0, 10] */
    fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").split('-', '+').first().split('.').map { it.trim().toIntOrNull() ?: 0 }

    fun isNewer(remote: String, local: String): Boolean {
        val a = parts(remote)
        val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}

/** Kept for the notification intent: the extra MainActivity reads. */
const val EXTRA_OPEN_UPDATES = "com.example.update.EXTRA_OPEN_UPDATES"
