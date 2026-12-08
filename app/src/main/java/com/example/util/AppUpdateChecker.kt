package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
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

/**
 * Lightweight, rate-limit-free update checker that fetches `version.json`
 * from the repository's latest GitHub Release and opens the safe HTTPS release
 * page in the user's external browser (zero extra permissions, no self-install).
 */
object AppUpdateChecker {

    private val repoSlug: String = BuildConfig.GITHUB_REPO
    private val metadataUrl: String =
        "https://github.com/$repoSlug/releases/latest/download/version.json"
    val fallbackReleasePageUrl: String =
        "https://github.com/$repoSlug/releases/latest"

    private val allowedDownloadHosts = setOf(
        "github.com",
        "release-assets.githubusercontent.com",
        "objects.githubusercontent.com"
    )

    val currentBuildNumber: Int get() = BuildConfig.BUILD_NUMBER
    val currentVersionName: String get() = BuildConfig.VERSION_NAME

    fun isSafeReleaseUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") || trimmed.length > 500 || trimmed.any { it.isWhitespace() }) {
            return false
        }
        return try {
            val host = Uri.parse(trimmed).host?.lowercase(Locale.ROOT) ?: return false
            host in allowedDownloadHosts
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkForUpdate(): UpdateCheckState = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(metadataUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }

            // Handle cross-host HTTPS redirect (github.com -> release-assets.githubusercontent.com)
            var activeConn: HttpURLConnection = connection
            var responseCode = activeConn.responseCode
            var hops = 0
            while (responseCode in listOf(301, 302, 303, 307, 308) && hops < 4) {
                val nextLoc = activeConn.getHeaderField("Location") ?: break
                if (!isSafeReleaseUrl(nextLoc)) return@withContext UpdateCheckState.Failed
                activeConn.disconnect()
                val nextConn = (URL(nextLoc).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("Accept", "application/json")
                }
                connection = nextConn
                activeConn = nextConn
                responseCode = activeConn.responseCode
                hops++
            }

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
