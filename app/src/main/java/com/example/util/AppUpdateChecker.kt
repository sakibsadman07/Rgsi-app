package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class AppUpdateInfo(
    val buildNumber: Int,
    val versionName: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val notes: String
)

sealed class UpdateCheckState {
    data object Idle : UpdateCheckState()
    data object Checking : UpdateCheckState()
    data class UpToDate(val currentVersion: String) : UpdateCheckState()
    data class Available(val info: AppUpdateInfo) : UpdateCheckState()
    data object Failed : UpdateCheckState()
}

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()
    data class Downloading(
        val bytesDownloaded: Long = 0L,
        val totalBytes: Long = -1L
    ) : UpdateDownloadState() {
        val progress: Float?
            get() = if (totalBytes > 0L) {
                (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else null
    }
    data class NeedsInstallPermission(val apkFile: File) : UpdateDownloadState()
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState()
    data class Error(val isInstallError: Boolean = false, val detail: String? = null) : UpdateDownloadState()
}

sealed class DownloadResult {
    data class Success(val apkFile: File) : DownloadResult()
    data class Failure(val reason: String) : DownloadResult()
}

/**
 * Checks `version.json` from GitHub Releases and supports in-app APK download +
 * direct FileProvider-backed installation from the update bottom sheet.
 */
object AppUpdateChecker {

    private val repoSlug: String = BuildConfig.GITHUB_REPO
    private val metadataUrl: String =
        "https://github.com/$repoSlug/releases/latest/download/version.json"
    val fallbackReleasePageUrl: String =
        "https://github.com/$repoSlug/releases/latest"

    private const val UPDATES_DIR = "updates"
    private const val MAX_APK_BYTES = 200L * 1024L * 1024L // 200 MB safety cap

    private val allowedDownloadHosts = setOf(
        "github.com",
        "github-releases.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "objects.githubusercontent.com"
    )

    val currentBuildNumber: Int get() = BuildConfig.BUILD_NUMBER
    val currentVersionName: String get() = BuildConfig.VERSION_NAME

    fun isSafeReleaseUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val trimmed = url.trim()
        // GitHub release asset redirects include long signed SAS/JWT query strings (~1 KB+).
        if (!trimmed.startsWith("https://") || trimmed.length > 4_096 || trimmed.any { it.isWhitespace() }) {
            return false
        }
        return try {
            val host = Uri.parse(trimmed).host?.lowercase(Locale.ROOT) ?: return false
            host in allowedDownloadHosts ||
                (host.startsWith("github-production-release-asset-") && host.endsWith(".s3.amazonaws.com"))
        } catch (_: Exception) {
            false
        }
    }

    private fun updatesDirectory(context: Context): File =
        File(context.cacheDir, UPDATES_DIR).apply { if (!exists()) mkdirs() }

    private fun apkFileFor(context: Context, buildNumber: Int): File =
        File(updatesDirectory(context), "rgsi-update-$buildNumber.apk")

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 4_096L) return false
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    /** Returns an already-downloaded valid APK for [info], if one exists in app cache. */
    fun cachedApkFor(context: Context, info: AppUpdateInfo): File? {
        val candidate = apkFileFor(context, info.buildNumber)
        return candidate.takeIf { isValidApkFile(it) }
    }

    /** Checks whether Android allows this app to launch the APK package installer. */
    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /** Opens the system "Install unknown apps" toggle scoped strictly to this app. */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Safe no-op if OEM settings activity is unavailable
        }
    }

    /** Launches the Android package installer for a downloaded APK via FileProvider. */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!isValidApkFile(apkFile)) return false
        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkForUpdate(): UpdateCheckState = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            var activeUrl = metadataUrl
            var activeConn: HttpURLConnection
            var responseCode = -1
            var hops = 0
            while (hops < 8) {
                val conn = (URL(activeUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "RGSI-INSIDER-Android/${BuildConfig.VERSION_NAME}")
                }
                connection = conn
                activeConn = conn
                responseCode = conn.responseCode
                if (responseCode in listOf(301, 302, 303, 307, 308)) {
                    val rawLoc = conn.getHeaderField("Location") ?: break
                    val resolved = URL(URL(activeUrl), rawLoc).toString()
                    if (!isSafeReleaseUrl(resolved)) return@withContext UpdateCheckState.Failed
                    conn.disconnect()
                    activeUrl = resolved
                    hops++
                    continue
                }
                break
            }

            activeConn = connection ?: return@withContext UpdateCheckState.Failed
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckState.Failed
            }

            val body = activeConn.inputStream.bufferedReader().use { it.readText() }
            if (body.length > 16_384) return@withContext UpdateCheckState.Failed

            val json = JSONObject(body)
            val remotePackage = json.optString("packageName", "").trim()
            if (remotePackage.isNotEmpty() && remotePackage != BuildConfig.APPLICATION_ID) {
                return@withContext UpdateCheckState.Failed
            }
            val remoteBuild = json.optInt("versionCode", json.optInt("buildNumber", 0))
            val remoteVersion = json.optString("versionName", "1.0.$remoteBuild").trim()
                .ifBlank { "1.0.$remoteBuild" }
            val rawDownload = json.optString("downloadUrl", "").trim()
            val rawReleasePage = json.optString("releasePageUrl", "").trim()
            val notes = json.optString("notes", "").trim()

            val safeReleasePage = if (isSafeReleaseUrl(rawReleasePage)) rawReleasePage else fallbackReleasePageUrl
            val safeDownload = if (isSafeReleaseUrl(rawDownload)) rawDownload else safeReleasePage

            if (remoteBuild > currentBuildNumber) {
                UpdateCheckState.Available(
                    AppUpdateInfo(
                        buildNumber = remoteBuild,
                        versionName = remoteVersion,
                        downloadUrl = safeDownload,
                        releasePageUrl = safeReleasePage,
                        notes = notes
                    )
                )
            } else {
                UpdateCheckState.UpToDate(currentVersionName)
            }
        } catch (_: Exception) {
            UpdateCheckState.Failed
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Downloads the release APK from an allowed GitHub HTTPS host straight into cache,
     * streaming live byte progress back via [onProgress]. Throws [CancellationException]
     * cleanly and removes partial files if cancelled.
     */
    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): DownloadResult = withContext(Dispatchers.IO) {
        if (!isSafeReleaseUrl(info.downloadUrl)) {
            return@withContext DownloadResult.Failure("Invalid download URL")
        }

        val dir = updatesDirectory(context)
        val targetFile = apkFileFor(context, info.buildNumber)
        if (isValidApkFile(targetFile)) {
            onProgress(targetFile.length(), targetFile.length())
            return@withContext DownloadResult.Success(targetFile)
        }

        val partFile = File(dir, "rgsi-update-${info.buildNumber}.apk.part")
        if (partFile.exists()) partFile.delete()

        var connection: HttpURLConnection? = null
        try {
            var activeUrl = info.downloadUrl.trim()
            var responseCode = -1
            var hops = 0
            while (hops < 8) {
                currentCoroutineContext().ensureActive()
                val conn = (URL(activeUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 12_000
                    readTimeout = 30_000
                    setRequestProperty("Accept", "*/*")
                    setRequestProperty("User-Agent", "RGSI-INSIDER-Android/${BuildConfig.VERSION_NAME}")
                }
                connection = conn
                responseCode = conn.responseCode
                if (responseCode in listOf(301, 302, 303, 307, 308)) {
                    val rawLoc = conn.getHeaderField("Location")
                        ?: return@withContext DownloadResult.Failure("Empty redirect")
                    val resolved = URL(URL(activeUrl), rawLoc).toString()
                    if (!isSafeReleaseUrl(resolved)) {
                        val host = runCatching { Uri.parse(resolved).host }.getOrNull().orEmpty()
                        return@withContext DownloadResult.Failure("Blocked host: $host")
                    }
                    conn.disconnect()
                    activeUrl = resolved
                    hops++
                    continue
                }
                break
            }

            val activeConn = connection ?: return@withContext DownloadResult.Failure("No connection")
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext DownloadResult.Failure("HTTP $responseCode")
            }

            val contentType = activeConn.contentType?.lowercase(Locale.ROOT).orEmpty()
            if (contentType.contains("text/html")) {
                return@withContext DownloadResult.Failure("Unexpected HTML response")
            }

            val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                activeConn.contentLengthLong
            } else {
                activeConn.contentLength.toLong()
            }
            if (totalBytes > MAX_APK_BYTES) {
                return@withContext DownloadResult.Failure("File too large")
            }

            var downloaded = 0L
            var lastEmitMs = 0L
            onProgress(0L, totalBytes)

            activeConn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            partFile.delete()
                            return@withContext DownloadResult.Failure("File too large")
                        }
                        output.write(buffer, 0, read)
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 65L) {
                            lastEmitMs = now
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (!isValidApkFile(partFile)) {
                partFile.delete()
                return@withContext DownloadResult.Failure("Invalid APK file")
            }

            // Clean up any older cached APK files
            dir.listFiles()?.forEach { file ->
                if (file.name != partFile.name && file.name != targetFile.name && file.name.endsWith(".apk")) {
                    file.delete()
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            onProgress(targetFile.length(), targetFile.length())
            DownloadResult.Success(targetFile)
        } catch (ce: CancellationException) {
            partFile.delete()
            throw ce
        } catch (e: Exception) {
            partFile.delete()
            DownloadResult.Failure(e.javaClass.simpleName)
        } finally {
            connection?.disconnect()
        }
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        val target = if (isSafeReleaseUrl(url)) url else fallbackReleasePageUrl
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Safe no-op if no browser available
        }
    }
}
