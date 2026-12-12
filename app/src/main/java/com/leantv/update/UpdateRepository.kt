package com.leantv.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** A newer LeanTV release found on GitHub, with its downloadable APK. */
data class AvailableUpdate(
    val versionName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

enum class InstallLaunch { INSTALLER, PERMISSION_SETTINGS }

/**
 * Self-update via GitHub Releases (no Play Store needed on TV):
 * check the latest release, download its APK asset to the cache, then
 * hand it to the system installer. The new APK must be signed with the
 * same key as the installed app or Android will reject the update.
 */
object UpdateRepository {

    private const val TAG = "UpdateCheck"

    // NOTE: deliberately NOT api.github.com — unauthenticated API calls are
    // limited to 60/hour per IP, which shared ISP/NAT addresses exhaust
    // (403 "API rate limit exceeded"). The web endpoints below have no
    // such quota: /releases/latest redirects to /releases/tag/vX.Y.Z, and
    // /releases/latest/download/<asset> serves the asset directly.
    private const val LATEST_RELEASE_URL =
        "https://github.com/rvctech/TVLauncher/releases/latest"
    private const val LATEST_ASSET_URL =
        "https://github.com/rvctech/TVLauncher/releases/latest/download/LeanTV.apk"

    /** Dotted-numeric version compare ("v1.2.0" > "1.1.9"). Pure — unit-tested. */
    fun isNewerVersion(remote: String, current: String): Boolean {
        val r = parseVersion(remote)
        val c = parseVersion(current)
        val n = maxOf(r.size, c.size)
        for (i in 0 until n) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    private fun parseVersion(value: String): List<Int> =
        value.trim().removePrefix("v").removePrefix("V")
            .split('.')
            .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

    /**
     * Fetches the latest published release. Returns null when the repo has
     * no release yet (GitHub 404) — a normal state, not an error.
     */
    suspend fun fetchLatest(): Result<AvailableUpdate?> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("User-Agent", "LeanTV-Updater")
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext Result.success(null)
            }
            if (code !in 300..399) {
                return@withContext Result.failure(IOException("HTTP $code"))
            }
            val location = connection.getHeaderField("Location")
                ?: return@withContext Result.failure(IOException("No redirect from releases/latest"))
            val tag = location.substringAfterLast("/tag/")
                .substringBefore('?').substringBefore('/')
            val version = tag.trim().removePrefix("v").removePrefix("V")
            if (version.isBlank() || version == tag && tag.isBlank()) {
                return@withContext Result.success(null)
            }
            Result.success(
                AvailableUpdate(
                    versionName = version,
                    downloadUrl = LATEST_ASSET_URL,
                    sizeBytes = -1L, // unknown until download; progress uses content length
                ),
            )
        } catch (e: Exception) {
            Log.w(TAG, "Update check failed", e)
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Downloads [update] to cacheDir/updates, reporting percent progress
     * (0..100, or -1 when the server sent no length). Throws IOException
     * on network failure or size mismatch.
     */
    suspend fun downloadApk(
        context: Context,
        update: AvailableUpdate,
        onProgress: (Int) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "LeanTV-${update.versionName}.apk")
        var connection: HttpURLConnection? = null
        try {
            connection = URL(update.downloadUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "LeanTV-Updater")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Download HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong // -1 when unknown
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var readTotal = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        readTotal += read
                        onProgress(
                            if (total > 0) ((readTotal * 100) / total).toInt() else -1,
                        )
                    }
                }
            }
            if (update.sizeBytes > 0 && target.length() != update.sizeBytes) {
                target.delete()
                throw IOException(
                    "Downloaded size ${target.length()} != expected ${update.sizeBytes}",
                )
            }
            target
        } catch (e: Exception) {
            if (target.exists()) target.delete()
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    /**
     * Opens the system installer for [apk]. When this app hasn't been
     * granted "install via unknown apps" yet, opens that settings screen
     * instead. Returns which screen was launched.
     */
    fun installApk(context: Context, apk: File): InstallLaunch {
        if (!canInstallPackages(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return InstallLaunch.PERMISSION_SETTINGS
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        context.startActivity(intent)
        return InstallLaunch.INSTALLER
    }
}
