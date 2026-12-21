package com.eyadmkv.mawja.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.eyadmkv.mawja.core.model.Update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDate

/** What the app should do about an update, if anything. */
sealed interface UpdateResult {
    data object None : UpdateResult
    data class Available(val version: String, val apkUrl: String) : UpdateResult
}

/** How the install ended, so the prompt can say something instead of closing on silence. */
sealed interface UpdateInstall {
    /** The system installer was handed a verified APK; it may still be cancelled there. */
    data object HandedToInstaller : UpdateInstall

    /** Android has not been told this app may install packages yet, so the installer would refuse. */
    data object NeedsPermission : UpdateInstall

    /** The download failed, or what arrived was not this app. */
    data object Failed : UpdateInstall
}

/**
 * Looks for a newer release and, if one is there, offers it.
 *
 * Everything about this fails open. Offline, a 404, a rate limit, a release with no APK, an APK
 * whose package or signing certificate is not this app's, and an install the user cancels all end
 * in no prompt or no install, never in an error the user has to deal with. Only a real release APK
 * is ever offered: a CI artifact URL is not installable by design.
 */
class UpdateChecker(private val context: Context) {

    suspend fun check(installedVersion: String): UpdateResult = withContext(Dispatchers.IO) {
        val release = fetchLatestRelease() ?: return@withContext UpdateResult.None
        if (release.draft || release.prerelease) return@withContext UpdateResult.None
        if (!Update.isNewer(release.tag, installedVersion)) return@withContext UpdateResult.None
        val apkUrl = release.apkUrl ?: return@withContext UpdateResult.None
        UpdateResult.Available(version = release.tag.removePrefix("v"), apkUrl = apkUrl)
    }

    /**
     * Downloads, verifies and hands the APK to the installer.
     *
     * [onProgress] is called with a fraction of the download as it arrives, on this thread, at most
     * once per percent: a 7 MB APK over mobile data is several seconds in which the app would
     * otherwise look like it had ignored the tap. The certificate check is the one that matters: an
     * APK signed by somebody else cannot replace this app, so it must never reach the installer in
     * the first place.
     */
    suspend fun downloadAndInstall(
        apkUrl: String,
        onProgress: (Float) -> Unit = {},
    ): UpdateInstall = withContext(Dispatchers.IO) {
        // Android 8 and up will not start an install from an app the person has not allowed, and
        // the installer's own refusal is a dead end without that setting, so it is asked for first.
        if (!canInstall()) return@withContext UpdateInstall.NeedsPermission
        val file = runCatching { download(apkUrl, onProgress) }.getOrNull()
            ?: return@withContext UpdateInstall.Failed
        if (!isOurApk(file)) {
            file.delete()
            return@withContext UpdateInstall.Failed
        }
        // Handed over, not installed: the system's installer owns the rest, and it may still be
        // cancelled or refused, so nothing here may claim the update finished.
        if (runCatching { install(file) }.getOrDefault(false)) {
            UpdateInstall.HandedToInstaller
        } else {
            UpdateInstall.Failed
        }
    }

    /** Whether this app may install packages at all. */
    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** The screen where that is allowed, opened on this app rather than on the list of every app. */
    fun requestInstallPermission(): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    private fun fetchLatestRelease(): Release? = runCatching {
        val connection = URL(LATEST_RELEASE).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", USER_AGENT)
        try {
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val assets = json.optJSONArray("assets")
            val candidates = buildList {
                if (assets != null) {
                    for (index in 0 until assets.length()) {
                        val asset = assets.optJSONObject(index) ?: continue
                        val url = asset.optString("browser_download_url")
                        if (url.isBlank()) continue
                        add(
                            Update.Asset(
                                name = asset.optString("name"),
                                sizeBytes = asset.optLong("size"),
                                url = url,
                            ),
                        )
                    }
                }
            }
            val apkUrl = Update.apkToInstall(candidates)?.url
            Release(
                tag = json.optString("tag_name"),
                draft = json.optBoolean("draft"),
                prerelease = json.optBoolean("prerelease"),
                apkUrl = apkUrl,
            )
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun download(apkUrl: String, onProgress: (Float) -> Unit): File? {
        val target = File(context.cacheDir, UPDATE_FILE)
        // An APK left behind by an earlier attempt is deleted first: a download that failed half
        // way would otherwise sit there looking like the update, and the next check could offer it.
        if (target.exists() && !target.delete()) return null
        val connection = URL(apkUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("User-Agent", USER_AGENT)
        try {
            if (connection.responseCode != 200) return null
            val total = connection.contentLengthLong
            var written = 0L
            var lastPercent = -1
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0L) {
                            val percent = ((written * 100) / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress((written.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                    output.flush()
                }
            }
            // A write that stopped early is not an APK, and the installer would only reject it.
            if (written == 0L || (total > 0L && written != total)) {
                target.delete()
                return null
            }
            return target
        } finally {
            connection.disconnect()
        }
    }

    /** The downloaded file must be this app: same package name and the same signing certificate. */
    private fun isOurApk(file: File): Boolean {
        val packageManager = context.packageManager
        val archive = packageManager.getPackageArchiveInfo(
            file.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES,
        ) ?: return false
        if (archive.packageName != context.packageName) return false
        val candidate = archive.signingInfo?.apkContentsSigners?.map { it.toByteArray().digest() }.orEmpty()
        val installed = packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES,
        ).signingInfo?.apkContentsSigners?.map { it.toByteArray().digest() }.orEmpty()
        return candidate.isNotEmpty() && candidate == installed
    }

    private fun install(file: File): Boolean {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    private fun ByteArray.digest(): String =
        MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { "%02x".format(it) }

    private data class Release(
        val tag: String,
        val draft: Boolean,
        val prerelease: Boolean,
        val apkUrl: String?,
    )

    companion object {
        private const val LATEST_RELEASE = "https://api.github.com/repos/eyadmkv/mawja/releases/latest"
        private const val UPDATE_FILE = "update.apk"
        private const val BUFFER_BYTES = 8 * 1024
        private const val USER_AGENT = "Mawja-Update"
        private const val TIMEOUT_MS = 8_000

        /** "2026-12-18": the day stamp that keeps a declined prompt quiet until tomorrow. */
        fun today(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDate.now().toString()
        } else {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        }
    }
}
