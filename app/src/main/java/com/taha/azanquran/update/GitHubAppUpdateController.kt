package com.taha.azanquran.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class GitHubReleaseInfo(
  val versionName: String,
  val releaseNotes: String,
  val apkDownloadUrl: String,
)

/**
 * Over-The-Air (OTA) app update controller backed by GitHub Releases.
 *
 * Replace [GITHUB_USER] (and [GITHUB_REPO] if needed) with your GitHub account/repository name
 * before publishing an APK release on GitHub Releases with a `vX.Y.Z` tag and attached `.apk`.
 */
class GitHubAppUpdateController(context: Context) {

  private val appContext: Context = context.applicationContext
  @Volatile
  private var activeReceiver: BroadcastReceiver? = null

  companion object {
    const val GITHUB_USER: String = "tahamostafa305"
    const val GITHUB_REPO: String = "Azan"

    private const val PREFS_NAME: String = "taha_github_ota_prefs"
    private const val KEY_LAST_CHECK_MS: String = "last_check_ms"
    private const val CHECK_INTERVAL_MS: Long = 12L * 60L * 60L * 1000L

    private const val API_URL: String =
      "https://api.github.com/repos/$GITHUB_USER/$GITHUB_REPO/releases/latest"

    private val TRUSTED_DOWNLOAD_PREFIXES = listOf(
      "https://github.com/",
      "https://objects.githubusercontent.com/",
      "https://release-assets.githubusercontent.com/",
    )

    internal fun isConfigured(): Boolean =
      GITHUB_USER.isNotBlank() &&
        GITHUB_USER != "YOUR_GITHUB_USERNAME" &&
        GITHUB_REPO.isNotBlank()

    internal fun isTrustedDownloadUrl(url: String): Boolean {
      val trimmed = url.trim()
      return TRUSTED_DOWNLOAD_PREFIXES.any { trimmed.startsWith(it, ignoreCase = true) }
    }

    internal fun isNewerVersion(remote: String, local: String): Boolean {
      val cleanRemote = remote.removePrefix("v").removePrefix("V").substringBefore("-").trim()
      val cleanLocal = local.removePrefix("v").removePrefix("V").substringBefore("-").trim()
      val rParts = cleanRemote.split(".").mapNotNull { it.toIntOrNull() }
      val lParts = cleanLocal.split(".").mapNotNull { it.toIntOrNull() }
      if (rParts.isEmpty()) return false
      for (i in 0 until maxOf(rParts.size, lParts.size)) {
        val r = rParts.getOrElse(i) { 0 }
        val l = lParts.getOrElse(i) { 0 }
        if (r > l) return true
        if (r < l) return false
      }
      return false
    }

    internal fun formatReleaseNotes(rawBody: String?): String {
      if (rawBody.isNullOrBlank()) return ""
      val normalized = rawBody.replace("\r\n", "\n").replace('\r', '\n')
      val cleanedLines = mutableListOf<String>()
      var inCodeFence = false
      for (rawLine in normalized.lines()) {
        val trimmed = rawLine.trim()
        if (trimmed.startsWith("```")) {
          inCodeFence = !inCodeFence
          continue
        }
        if (trimmed.isEmpty()) {
          if (cleanedLines.isNotEmpty() && cleanedLines.last().isNotEmpty()) {
            cleanedLines.add("")
          }
          continue
        }
        // Drop pure horizontal rules like --- or ***
        if (!inCodeFence && Regex("^[-*_]{3,}$").matches(trimmed)) {
          continue
        }
        var line = trimmed
        // Strip blockquote markers & heading hashes
        line = line.replace(Regex("^>+\\s*"), "")
        line = line.replace(Regex("^#{1,6}\\s+"), "")
        // Convert markdown images ![alt](url) and links [label](url) to plain text
        line = line.replace(Regex("!\\[([^\\]]*)\\]\\([^)]*\\)"), "$1")
        line = line.replace(Regex("\\[([^\\]]+)\\]\\([^)]*\\)"), "$1")
        // Strip inline emphasis/code/strikethrough symbols
        line = line.replace(Regex("`+"), "")
        line = line.replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
        line = line.replace(Regex("__([^_]+)__"), "$1")
        line = line.replace(Regex("~~([^~]+)~~"), "$1")
        line = line.replace(Regex("(?<=\\s|^)\\*([^*]+)\\*(?=\\s|$|[.,،؛:])"), "$1")
        line = line.replace("**", "").replace("__", "").replace("~~", "")
        // Convert markdown list markers (- / * / +) into clean bullet prefix
        val bulletMatch = Regex("^[-*+•]\\s+(.+)$").matchEntire(line)
        line = if (bulletMatch != null) {
          "• ${bulletMatch.groupValues[1].trim()}"
        } else {
          line.trim()
        }
        if (line.isNotEmpty()) {
          cleanedLines.add(line)
        }
      }
      while (cleanedLines.isNotEmpty() && cleanedLines.last().isEmpty()) {
        cleanedLines.removeAt(cleanedLines.lastIndex)
      }
      return cleanedLines.joinToString("\n").trim()
    }

    internal fun parseReleaseJson(
      jsonText: String,
      currentVersionName: String,
    ): GitHubReleaseInfo? {
      val json = JSONObject(jsonText)
      val tagName = json.optString("tag_name", "").removePrefix("v").removePrefix("V").trim()
      if (tagName.isBlank()) return null
      val rawBody = if (json.isNull("body")) "" else json.optString("body", "")
      val body = formatReleaseNotes(rawBody)
      val assets = json.optJSONArray("assets") ?: return null

      var apkUrl: String? = null
      for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name", "")
        val downloadUrl = asset.optString("browser_download_url", "")
        if (
          name.endsWith(".apk", ignoreCase = true) &&
          !name.contains("wear", ignoreCase = true) &&
          isTrustedDownloadUrl(downloadUrl)
        ) {
          apkUrl = downloadUrl
          break
        }
      }

      return if (apkUrl != null && isNewerVersion(tagName, currentVersionName)) {
        GitHubReleaseInfo(
          versionName = tagName,
          releaseNotes = body,
          apkDownloadUrl = apkUrl,
        )
      } else {
        null
      }
    }
  }

  suspend fun checkForUpdate(force: Boolean = false): GitHubReleaseInfo? = withContext(Dispatchers.IO) {
    if (!isConfigured()) return@withContext null
    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val now = System.currentTimeMillis()
    if (!force) {
      val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
      if (lastCheck > 0L && (now - lastCheck) < CHECK_INTERVAL_MS) {
        return@withContext null
      }
    }
    prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()

    runCatching {
      val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("Accept", "application/vnd.github.v3+json")
        setRequestProperty("User-Agent", "TahaAzanQuran-OTA")
        connectTimeout = 10_000
        readTimeout = 10_000
      }
      try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
        val payload = connection.inputStream.bufferedReader().use { it.readText() }
        parseReleaseJson(payload, getCurrentVersionName())
      } finally {
        connection.disconnect()
      }
    }.getOrNull()
  }

  fun downloadAndInstall(release: GitHubReleaseInfo): Boolean {
    if (!isTrustedDownloadUrl(release.apkDownloadUrl)) return false

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
      !appContext.packageManager.canRequestPackageInstalls()
    ) {
      val permIntent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${appContext.packageName}"),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { appContext.startActivity(permIntent) }
      return false
    }

    val safeVersion = release.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val fileName = "taha-azan-v$safeVersion.apk"
    val downloadsDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return false
    val destFile = File(downloadsDir, fileName)
    if (destFile.exists()) runCatching { destFile.delete() }

    val request = DownloadManager.Request(Uri.parse(release.apkDownloadUrl)).apply {
      setTitle("تحديث طه أذان (${release.versionName})")
      setDescription("جارٍ تحميل التحديث الجديد...")
      setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
      setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, fileName)
      setMimeType("application/vnd.android.package-archive")
    }

    val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return false
    val downloadId = runCatching { dm.enqueue(request) }.getOrNull() ?: return false

    cleanup()
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) == downloadId) {
          runCatching { appContext.unregisterReceiver(this) }
          if (activeReceiver === this) {
            activeReceiver = null
          }
          val succeeded = runCatching {
            dm.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
              if (cursor.moveToFirst()) {
                val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                statusCol >= 0 && cursor.getInt(statusCol) == DownloadManager.STATUS_SUCCESSFUL
              } else {
                false
              }
            } ?: false
          }.getOrDefault(false)
          if (succeeded) {
            installApk(destFile)
          }
        }
      }
    }
    activeReceiver = receiver
    ContextCompat.registerReceiver(
      appContext,
      receiver,
      IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
      ContextCompat.RECEIVER_EXPORTED,
    )
    return true
  }

  fun cleanup() {
    val receiver = activeReceiver
    activeReceiver = null
    if (receiver != null) {
      runCatching { appContext.unregisterReceiver(receiver) }
    }
  }

  private fun installApk(apkFile: File) {
    if (!apkFile.exists()) return
    runCatching {
      val uri = FileProvider.getUriForFile(
        appContext,
        "${appContext.packageName}.fileprovider",
        apkFile,
      )
      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      appContext.startActivity(intent)
    }
  }

  private fun getCurrentVersionName(): String = runCatching {
    appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "1.0.0"
  }.getOrDefault("1.0.0")
}
