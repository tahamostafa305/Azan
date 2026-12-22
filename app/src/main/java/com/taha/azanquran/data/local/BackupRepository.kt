package com.taha.azanquran.data.local

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.HomeLayoutConfig
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.ui.theme.isDynamicColorEnabled
import com.taha.azanquran.ui.theme.setDynamicColorEnabled
import com.taha.azanquran.widget.WidgetStyleHelper
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupRestoreSummary(
  val bookmarksRestored: Int,
  val fastingLogsRestored: Int,
  val mosquesRestored: Int,
  val customEventsRestored: Int,
  val notesRestored: Int = 0,
  val duasRestored: Int = 0,
)

/**
 * Unified contract for all local JSON/ZIP backup & restore operations, coordinated with
 * cloud sync via a shared process-wide [Mutex] to prevent interleaved Room/DataStore writes.
 */
interface UnifiedBackupGateway {
  suspend fun exportToJsonString(): String
  suspend fun exportToJsonUri(uri: Uri): Result<Unit>
  suspend fun importFromJsonString(jsonText: String): Result<BackupRestoreSummary>
  suspend fun createBackup(): String?
  suspend fun exportBackupZipToUri(uri: Uri): Result<Unit>
  suspend fun restoreBackup(zipFile: File): Result<BackupRestoreSummary>
  suspend fun restoreBackupFromUri(uri: Uri): Result<BackupRestoreSummary>
  suspend fun importFromUri(uri: Uri): Result<BackupRestoreSummary>
  fun listLocalBackups(): List<File>
  fun shareBackupZip(file: File, chooserTitle: String): Boolean
}

/**
 * Single authoritative local backup & restore repository unifying JSON exports, ZIP archives,
 * Room worship/prayer tables, and [UnifiedUserContentDao] (`ayah_notes` + `personal_duas`).
 *
 * All mutating restore/export operations synchronize on [syncMutex] (also shared by
 * `CloudBackupRepository`) so cloud sync and local restore never race or overwrite each other.
 */
class BackupRepository(private val context: Context) : UnifiedBackupGateway {
  private val appContext = context.applicationContext
  private val database = NoorAzanDatabase.getInstance(appContext)
  private val settingsRepository = SettingsRepository(appContext)

  companion object {
    private const val ENTRY_PRAYER_SETTINGS = "prayer_settings.json"
    private const val ENTRY_ALARM_CONFIGS = "prayer_alarm_configs.json"
    private const val ENTRY_WORSHIP_BACKUP = "worship_backup.json"
    private const val ENTRY_SEARCH_HISTORY = "search_history.json"
    private const val ENTRY_UNIFIED_USER_CONTENT = "unified_user_content.json"
    private const val PREFS_PRAYER_LOG_STATUS = "taha_prayer_log_status"
    private val ALLOWED_ZIP_ENTRIES = setOf(
      ENTRY_PRAYER_SETTINGS,
      ENTRY_ALARM_CONFIGS,
      ENTRY_WORSHIP_BACKUP,
      ENTRY_SEARCH_HISTORY,
      ENTRY_UNIFIED_USER_CONTENT,
    )
    internal const val MAX_ZIP_ENTRIES = 20
    private const val MAX_ENTRY_BYTES = 10 * 1024 * 1024 // 10 MB safety ceiling per entry
    internal const val MAX_TOTAL_DECOMPRESSED_BYTES = 15L * 1024L * 1024L // 15 MB cumulative ZIP cap

    internal fun sanitizeCustomSoundUri(raw: String?, context: Context? = null): String? {
      val trimmed = raw?.trim().orEmpty()
      if (trimmed.isEmpty()) return null
      if (
        trimmed.startsWith("content://", ignoreCase = true) ||
        trimmed.startsWith("android.resource://", ignoreCase = true)
      ) {
        return trimmed
      }
      if (trimmed.startsWith("file://", ignoreCase = true) && context != null) {
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("file", ignoreCase = true)) return null
        val path = uri.path?.takeIf { it.isNotBlank() } ?: return null
        val targetFile = runCatching { File(path).canonicalFile }.getOrNull() ?: return null
        val allowedDir = runCatching {
          File(context.applicationContext.filesDir, "muezzin_packs").canonicalFile
        }.getOrNull() ?: return null
        val allowedPrefix = allowedDir.path.let {
          if (it.endsWith(File.separator)) it else "$it${File.separator}"
        }
        if (targetFile.path.startsWith(allowedPrefix) && targetFile.exists() && targetFile.isFile) {
          return trimmed
        }
      }
      return null
    }

    /** Process-wide mutual exclusion lock shared with CloudBackupRepository. */
    private val syncMutex = Mutex()

    suspend fun <T> withSyncLock(block: suspend () -> T): T =
      syncMutex.withLock { block() }

    suspend fun collectUnifiedContentSnapshots(
      context: Context,
      database: NoorAzanDatabase = NoorAzanDatabase.getInstance(context.applicationContext),
    ): Pair<List<AyahNoteEntity>, List<PersonalDuaEntity>> {
      val appCtx = context.applicationContext
      val dao = database.unifiedUserContentDao()
      val roomNotes = dao.getAllNotesSnapshot()
      val mergedNotes = LinkedHashMap<String, AyahNoteEntity>()
      AyahNotesStore.allNotes(appCtx).forEach { entry ->
        mergedNotes[entry.key] = AyahNoteEntity(
          surahNumber = entry.surahNumber,
          ayahNumber = entry.ayahNumber,
          noteText = entry.noteText,
          updatedAt = entry.updatedAtMillis,
        )
      }
      roomNotes.forEach { entity ->
        val key = "${entity.surahNumber}_${entity.ayahNumber}"
        val existing = mergedNotes[key]
        if (existing == null || entity.updatedAt >= existing.updatedAt) {
          mergedNotes[key] = entity
        }
      }

      val roomDuas = dao.getAllDuasSnapshot()
      val mergedDuas = LinkedHashMap<String, PersonalDuaEntity>()
      PersonalDuaStore.listDuas(appCtx).forEach { d ->
        val cleanTitle = d.title.trim()
        val cleanBody = d.body.trim()
        if (cleanBody.isNotBlank()) {
          mergedDuas["$cleanTitle|$cleanBody"] = PersonalDuaEntity(
            title = cleanTitle,
            content = cleanBody,
            category = d.category.key,
            isAnswered = d.isAnswered,
            updatedAt = d.createdAtMillis,
          )
        }
      }
      roomDuas.forEach { entity ->
        val cleanTitle = entity.title.trim()
        val cleanBody = entity.content.trim()
        if (cleanBody.isNotBlank()) {
          val key = "$cleanTitle|$cleanBody"
          val existing = mergedDuas[key]
          if (existing == null || entity.updatedAt >= existing.updatedAt) {
            mergedDuas[key] = entity.copy(
              isAnswered = entity.isAnswered || (existing?.isAnswered == true),
            )
          }
        }
      }
      return mergedNotes.values.toList() to mergedDuas.values.toList()
    }
  }

  fun backupsDirectory(): File {
    val dir = File(appContext.filesDir, "backups")
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return dir
  }

  override fun listLocalBackups(): List<File> {
    val internalDir = backupsDirectory()
    val legacyExternalDir = appContext.getExternalFilesDir("backups")
    val dirs = buildList {
      add(internalDir)
      if (legacyExternalDir != null && legacyExternalDir.absolutePath != internalDir.absolutePath) {
        add(legacyExternalDir)
      }
    }
    return dirs
      .flatMap { dir ->
        dir.listFiles { file -> file.isFile && file.name.endsWith(".zip", ignoreCase = true) }
          ?.toList()
          .orEmpty()
      }
      .sortedByDescending { it.lastModified() }
  }

  override suspend fun exportToJsonString(): String = withContext(Dispatchers.IO) {
    withSyncLock {
      buildWorshipJsonSnapshotLocked()
    }
  }

  override suspend fun exportToJsonUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    withSyncLock {
      runCatching {
        val json = buildWorshipJsonSnapshotLocked()
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
        } ?: error("Cannot open output stream for backup URI")
      }
    }
  }

  override suspend fun importFromJsonString(jsonText: String): Result<BackupRestoreSummary> =
    withContext(Dispatchers.IO) {
      withSyncLock {
        restoreFromWorshipJsonLocked(jsonText)
      }
    }

  override suspend fun createBackup(): String? = withContext(Dispatchers.IO) {
    withSyncLock {
      val backupDir = backupsDirectory()
      val backupFile = File(backupDir, "taha_azan_backup_${System.currentTimeMillis()}.zip")
      try {
        FileOutputStream(backupFile).use { fos ->
          writeBackupArchiveLocked(fos)
        }
        backupFile.absolutePath
      } catch (_: Exception) {
        if (backupFile.exists()) {
          runCatching { backupFile.delete() }
        }
        null
      }
    }
  }

  override suspend fun exportBackupZipToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    withSyncLock {
      runCatching {
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
          writeBackupArchiveLocked(out)
        } ?: error("Cannot open output stream for ZIP backup URI")
      }
    }
  }

  override suspend fun restoreBackup(zipFile: File): Result<BackupRestoreSummary> =
    withContext(Dispatchers.IO) {
      withSyncLock {
        runCatching {
          require(zipFile.exists() && zipFile.isFile) { "Backup ZIP file does not exist" }
          FileInputStream(zipFile).use { fis ->
            restoreFromZipStreamLocked(fis).getOrThrow()
          }
        }
      }
    }

  override suspend fun restoreBackupFromUri(uri: Uri): Result<BackupRestoreSummary> =
    withContext(Dispatchers.IO) {
      withSyncLock {
        runCatching {
          appContext.contentResolver.openInputStream(uri)?.use { input ->
            restoreFromZipStreamLocked(input).getOrThrow()
          } ?: error("Cannot open input stream for ZIP backup URI")
        }
      }
    }

  /**
   * Unified restore entry point: automatically detects ZIP vs JSON format and executes
   * inside the shared sync lock.
   */
  override suspend fun importFromUri(uri: Uri): Result<BackupRestoreSummary> =
    withContext(Dispatchers.IO) {
      withSyncLock {
        val bytes = runCatching {
          appContext.contentResolver.openInputStream(uri)?.use { readBoundedBytes(it, MAX_ENTRY_BYTES) }
            ?: error("Cannot read selected backup file")
        }.getOrElse { return@withSyncLock Result.failure(it) }

        val isZip = bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        val result = if (isZip) {
          bytes.inputStream().use { restoreFromZipStreamLocked(it) }
        } else {
          restoreFromWorshipJsonLocked(bytes.toString(Charsets.UTF_8))
        }
        if (result.isSuccess) {
          runCatching { com.taha.azanquran.notifications.PrayerNotificationService.scheduleFromStoredSettings(appContext) }
          runCatching { com.taha.azanquran.widget.NoorAzanWidgetProvider.requestUpdate(appContext) }
        }
        result
      }
    }

  override fun shareBackupZip(file: File, chooserTitle: String): Boolean {
    if (!file.exists()) return false
    val uri = runCatching {
      FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
    }.getOrNull() ?: return false
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/zip"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
      clipData = ClipData.newRawUri(chooserTitle, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, chooserTitle).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  private suspend fun collectUnifiedContentSnapshots(): Pair<List<AyahNoteEntity>, List<PersonalDuaEntity>> =
    Companion.collectUnifiedContentSnapshots(appContext, database)

  private suspend fun buildWorshipJsonSnapshotLocked(): String {
    val settings = settingsRepository.settingsFlow.first()
    val bookmarks = database.quranDao().observeBookmarks().first()
    val progress = database.quranDao().observeProgress().first()
    val khatmah = database.quranDao().observeKhatmahPlan().first()
    val fasting = database.fastingDao().observeAllFastingLogs().first()
    val qada = database.islamicToolsDao().getQadaOnce()
    val mosques = database.islamicToolsDao().getSavedMosquesOnce()
    val events = database.islamicToolsDao().getCustomEventsOnce()
    val worshipLogs = database.worshipDao().getRecentWorshipLogsOnce(365)
    val userProfile = database.worshipDao().getProfileOnce()
    val dailyDhikrCounts = database.dailyDhikrDao().getAllOnce()
    val (ayahNotes, personalDuas) = collectUnifiedContentSnapshots()

    return JSONObject().apply {
      put("format", "taha_azan_backup_v2")
      put("exportedAt", System.currentTimeMillis())

      put("settings", JSONObject().apply {
        put("language", settings.language.code)
        put("themeMode", settings.themeMode.key)
        put("themePalette", settings.themePalette.key)
        put("calculationMethod", settings.calculationMethod.key)
        put("asrJuristic", settings.asrJuristic.key)
        put("highLatitudeRule", settings.highLatitudeRule.key)
        put("use24Hour", settings.use24Hour)
        put("isSummerTimeActive", settings.isSummerTimeActive)
        put("tajweedHighlight", settings.tajweedHighlightEnabled)
        put("ongoingCountdown", settings.ongoingCountdownEnabled)
        put("fullScreenAzan", settings.fullScreenAzanEnabled)
        put("smartFajrChallenge", settings.smartFajrChallengeEnabled)
        put("fridayKahfReminder", settings.fridayKahfReminderEnabled)
        put("tahajjudReminder", settings.tahajjudReminderEnabled)
        put("exemptionPause", settings.prayerExemptionPauseEnabled)
        put("hijriDayAdjustment", settings.hijriDayAdjustment)
        put("dailyInspirationEnabled", settings.dailyInspirationEnabled)
        put("homeLayoutConfig", settings.homeLayoutConfig.toStorageString())
        put("iqamaPreferences", settings.iqamaPreferences.toStorageString())
        put("periodicReminderEnabled", settings.periodicReminderEnabled)
        put("periodicReminderIntervalMinutes", settings.periodicReminderIntervalMinutes)
        put("periodicReminderStartMinute", settings.periodicReminderStartMinutes)
        put("periodicReminderEndMinute", settings.periodicReminderEndMinutes)
        put("periodicReminderSleepDndEnabled", settings.periodicReminderSleepDndEnabled)
        put("periodicReminderVolumePercent", settings.periodicReminderVolumePercent)
        put("prayerTrackerReminderEnabled", settings.prayerTrackerReminderEnabled)
        put("prayerTrackerReminderMinutes", settings.prayerTrackerReminderMinutes)
        put("ramadanPreviewModeEnabled", settings.ramadanPreviewModeEnabled)
        put("ramadanMusaharatiEnabled", settings.ramadanMusaharatiEnabled)
        put("ramadanLaylatAlQadrEnabled", settings.ramadanLaylatAlQadrEnabled)
        put("dynamicColorEnabled", isDynamicColorEnabled(appContext))
        put("widgetBackgroundColor", WidgetStyleHelper.getSavedWidgetColor(appContext) ?: JSONObject.NULL)
        put("prayerVolumes", JSONObject().apply {
          settings.reminderConfigs.forEach { (prayer, cfg) ->
            put(prayer.name, cfg.volumePercent)
          }
        })
      })

      if (progress != null) {
        put("quranProgress", JSONObject().apply {
          put("surahNumber", progress.lastSurahNumber)
          put("ayahNumber", progress.lastAyahNumber)
          put("pageNumber", progress.lastPageNumber)
        })
      }

      if (khatmah != null) {
        put("khatmah", JSONObject().apply {
          put("dailyGoalPages", khatmah.dailyGoalPages)
          put("currentPage", khatmah.currentPage)
          put("highestPageReached", khatmah.highestPageReached)
          put("todayPagesRead", khatmah.todayPagesRead)
          put("lastReadDateKey", khatmah.lastReadDateKey)
          put("totalCompleted", khatmah.totalKhatmahsCompleted)
        })
      }

      if (qada != null) {
        put("qada", JSONObject().apply {
          put("fajr", qada.fajrRemaining)
          put("dhuhr", qada.dhuhrRemaining)
          put("asr", qada.asrRemaining)
          put("maghrib", qada.maghribRemaining)
          put("isha", qada.ishaRemaining)
          put("witr", qada.witrRemaining)
          put("fasts", qada.fastsRemaining)
          put("completed", qada.totalCompletedCount)
        })
      }

      put("bookmarks", JSONArray().apply {
        bookmarks.forEach { b ->
          put(JSONObject().apply {
            put("surahNumber", b.surahNumber)
            put("ayahNumber", b.ayahNumber)
            put("surahName", b.surahName)
            put("arabicSnippet", b.arabicSnippet)
            put("pageNumber", b.pageNumber)
            put("savedAtMillis", b.savedAtMillis)
          })
        }
      })

      put("fastingLogs", JSONArray().apply {
        fasting.forEach { f ->
          put(JSONObject().apply {
            put("dateKey", f.dateKey)
            put("hijriDateLabel", f.hijriDateLabel)
            put("fastType", f.fastType)
            put("completed", f.completed)
            put("notes", f.notes)
            put("updatedAtMillis", f.updatedAtMillis)
          })
        }
      })

      put("mosques", JSONArray().apply {
        mosques.forEach { m ->
          put(JSONObject().apply {
            put("name", m.name)
            put("neighborhood", m.neighborhood)
            put("fajrIqamah", m.fajrIqamah)
            put("dhuhrIqamah", m.dhuhrIqamah)
            put("asrIqamah", m.asrIqamah)
            put("maghribIqamah", m.maghribIqamah)
            put("ishaIqamah", m.ishaIqamah)
            put("jumuahTime", m.jumuahTime)
            put("isPrimary", m.isPrimary)
            if (m.latitude != null) put("latitude", m.latitude)
            if (m.longitude != null) put("longitude", m.longitude)
          })
        }
      })

      put("customEvents", JSONArray().apply {
        events.forEach { ev ->
          put(JSONObject().apply {
            put("title", ev.title)
            put("hijriMonth", ev.hijriMonth)
            put("hijriDay", ev.hijriDay)
            put("notes", ev.notes)
          })
        }
      })

      if (userProfile != null) {
        put("userProfile", JSONObject().apply {
          put("displayName", userProfile.displayName)
          put("preferredMethod", userProfile.preferredMethod)
          put("streakDays", userProfile.streakDays)
          put("totalPrayersLogged", userProfile.totalPrayersLogged)
          put("totalDhikrCount", userProfile.totalDhikrCount)
          put("unlockedBadgesCsv", userProfile.unlockedBadgesCsv)
          put("readingStreak", userProfile.readingStreak)
          put("lastReadingDate", userProfile.lastReadingDate)
          put("totalAyahsRead", userProfile.totalAyahsRead)
          put("unlockedMedals", userProfile.unlockedMedals)
          put("updatedAtMillis", userProfile.updatedAtMillis)
        })
      }

      put("worshipLogs", JSONArray().apply {
        worshipLogs.forEach { log ->
          put(JSONObject().apply {
            put("dateKey", log.dateKey)
            put("fajrDone", log.fajrDone)
            put("dhuhrDone", log.dhuhrDone)
            put("asrDone", log.asrDone)
            put("maghribDone", log.maghribDone)
            put("ishaDone", log.ishaDone)
            put("sunnahCount", log.sunnahCount)
            put("dhikrCount", log.dhikrCount)
            put("quranPages", log.quranPages)
            put("updatedAtMillis", log.updatedAtMillis)
          })
        }
      })

      put("dailyDhikrCounts", JSONArray().apply {
        dailyDhikrCounts.forEach { item ->
          put(JSONObject().apply {
            put("id", item.id)
            put("dateKey", item.dateKey)
            put("phraseKey", item.phraseKey)
            put("arabicPhrase", item.arabicPhrase)
            put("transliteration", item.transliteration)
            put("targetCount", item.targetCount)
            put("count", item.count)
            put("sortOrder", item.sortOrder)
            put("updatedAtMillis", item.updatedAtMillis)
          })
        }
      })

      put("ayahNotes", serializeAyahNotes(ayahNotes))
      put("personalDuas", serializePersonalDuas(personalDuas))

      val statusEntries = appContext.getSharedPreferences(PREFS_PRAYER_LOG_STATUS, Context.MODE_PRIVATE).all
      if (statusEntries.isNotEmpty()) {
        val statusesObj = JSONObject()
        statusEntries.forEach { (key, value) ->
          val strVal = value as? String
          if (key.isNotBlank() && !strVal.isNullOrBlank()) {
            statusesObj.put(key, strVal)
          }
        }
        if (statusesObj.length() > 0) {
          put("prayerLogStatuses", statusesObj)
        }
      }
    }.toString(2)
  }

  private suspend fun restoreFromWorshipJsonLocked(jsonText: String): Result<BackupRestoreSummary> =
    runCatching {
      val root = JSONObject(jsonText)
      val format = root.optString("format")
      require(format.startsWith("taha_azan_backup") || format.startsWith("taha_backup") || format.startsWith("yaqeen_backup")) {
        "Invalid backup file format"
      }

      var hasSettingsDynamicColor = false
      var hasSettingsWidgetColor = false
      root.optJSONObject("settings")?.let { s ->
        s.optString("language").takeIf { it.isNotBlank() }?.let {
          settingsRepository.setLanguage(AppLanguage.fromCode(it))
        }
        s.optString("themeMode").takeIf { it.isNotBlank() }?.let {
          settingsRepository.setThemeMode(ThemeMode.fromKey(it))
        }
        s.optString("themePalette").takeIf { it.isNotBlank() }?.let {
          settingsRepository.setThemePalette(ThemePalette.fromKey(it))
        }
        s.optString("calculationMethod").takeIf { it.isNotBlank() }?.let {
          settingsRepository.setCalculationMethod(CalculationMethod.fromKey(it))
        }
        s.optString("asrJuristic").takeIf { it.isNotBlank() }?.let {
          settingsRepository.setAsrJuristic(AsrJuristic.fromKey(it))
        }
        s.optString("highLatitudeRule").takeIf { it.isNotBlank() }?.let {
          settingsRepository.setHighLatitudeRule(HighLatitudeRuleOption.fromKey(it))
        }
        if (s.has("use24Hour")) settingsRepository.setUse24Hour(s.optBoolean("use24Hour"))
        if (s.has("isSummerTimeActive")) settingsRepository.setSummerTimeActive(s.optBoolean("isSummerTimeActive"))
        if (s.has("tajweedHighlight")) settingsRepository.setTajweedHighlightEnabled(s.optBoolean("tajweedHighlight"))
        if (s.has("ongoingCountdown")) settingsRepository.setOngoingCountdownEnabled(s.optBoolean("ongoingCountdown"))
        if (s.has("fullScreenAzan")) settingsRepository.setFullScreenAzanEnabled(s.optBoolean("fullScreenAzan"))
        if (s.has("smartFajrChallenge")) settingsRepository.setSmartFajrChallengeEnabled(s.optBoolean("smartFajrChallenge"))
        if (s.has("fridayKahfReminder")) settingsRepository.setFridayKahfReminderEnabled(s.optBoolean("fridayKahfReminder"))
        if (s.has("tahajjudReminder")) settingsRepository.setTahajjudReminderEnabled(s.optBoolean("tahajjudReminder"))
        if (s.has("exemptionPause")) settingsRepository.setPrayerExemptionPauseEnabled(s.optBoolean("exemptionPause"))
        if (s.has("hijriDayAdjustment")) settingsRepository.setHijriDayAdjustment(s.optInt("hijriDayAdjustment", 0))
        if (s.has("dailyInspirationEnabled")) {
          settingsRepository.setDailyInspirationReminder(s.optBoolean("dailyInspirationEnabled", true))
        }
        if (s.has("homeLayoutConfig")) {
          val rawLayout = s.optString("homeLayoutConfig", "")
          if (rawLayout.isNotBlank()) {
            settingsRepository.updateHomeLayoutConfig(HomeLayoutConfig.fromStorageString(rawLayout))
          }
        }
        if (s.has("iqamaPreferences")) {
          val rawIqama = s.optString("iqamaPreferences", "")
          if (rawIqama.isNotBlank()) {
            settingsRepository.updateIqamaPreferences(IqamaPreferences.fromStorageString(rawIqama))
          }
        }
        val currentSettings = settingsRepository.settingsFlow.first()
        if (s.has("periodicReminderEnabled")) {
          settingsRepository.setPeriodicReminderEnabled(s.optBoolean("periodicReminderEnabled"))
        }
        if (s.has("periodicReminderIntervalMinutes")) {
          settingsRepository.setPeriodicReminderIntervalMinutes(
            s.optInt("periodicReminderIntervalMinutes", currentSettings.periodicReminderIntervalMinutes),
          )
        }
        if (s.has("periodicReminderStartMinute") || s.has("periodicReminderEndMinute")) {
          settingsRepository.setPeriodicReminderWindow(
            startMinutes = s.optInt("periodicReminderStartMinute", currentSettings.periodicReminderStartMinutes),
            endMinutes = s.optInt("periodicReminderEndMinute", currentSettings.periodicReminderEndMinutes),
          )
        }
        if (s.has("periodicReminderSleepDndEnabled")) {
          settingsRepository.setPeriodicReminderSleepDnd(
            enabled = s.optBoolean("periodicReminderSleepDndEnabled"),
            startMinutes = currentSettings.periodicReminderSleepStartMinutes,
            endMinutes = currentSettings.periodicReminderSleepEndMinutes,
          )
        }
        if (s.has("periodicReminderVolumePercent")) {
          settingsRepository.setPeriodicReminderVolumePercent(
            s.optInt("periodicReminderVolumePercent", currentSettings.periodicReminderVolumePercent),
          )
        }
        if (s.has("prayerTrackerReminderEnabled") || s.has("prayerTrackerReminderMinutes")) {
          settingsRepository.setPrayerTrackerReminder(
            enabled = s.optBoolean("prayerTrackerReminderEnabled", currentSettings.prayerTrackerReminderEnabled),
            minutesOfDay = s.optInt("prayerTrackerReminderMinutes", currentSettings.prayerTrackerReminderMinutes),
          )
        }
        if (s.has("ramadanPreviewModeEnabled")) {
          settingsRepository.setRamadanPreviewModeEnabled(s.optBoolean("ramadanPreviewModeEnabled"))
        }
        if (s.has("ramadanMusaharatiEnabled")) {
          settingsRepository.setRamadanMusaharati(
            enabled = s.optBoolean("ramadanMusaharatiEnabled"),
            minutesBeforeFajr = currentSettings.ramadanMusaharatiMinutesBeforeFajr,
          )
        }
        if (s.has("ramadanLaylatAlQadrEnabled")) {
          settingsRepository.setRamadanLaylatAlQadrEnabled(s.optBoolean("ramadanLaylatAlQadrEnabled"))
        }
        if (s.has("dynamicColorEnabled") && !s.isNull("dynamicColorEnabled")) {
          hasSettingsDynamicColor = true
          setDynamicColorEnabled(appContext, s.optBoolean("dynamicColorEnabled", false))
        }
        if (s.has("widgetBackgroundColor")) {
          hasSettingsWidgetColor = true
          val widgetColor = parseOptionalWidgetColor(s)
          runCatching { WidgetStyleHelper.setWidgetColor(appContext, widgetColor) }
        }
        s.optJSONObject("prayerVolumes")?.let { volumesObj ->
          PrayerName.entries.forEach { prayer ->
            if (volumesObj.has(prayer.name)) {
              settingsRepository.updatePrayerVolume(prayer, volumesObj.optInt(prayer.name, 100))
            }
          }
        }
      }

      if (!hasSettingsDynamicColor && root.has("dynamicColorEnabled") && !root.isNull("dynamicColorEnabled")) {
        setDynamicColorEnabled(appContext, root.optBoolean("dynamicColorEnabled", false))
      }
      if (!hasSettingsWidgetColor && root.has("widgetBackgroundColor")) {
        val widgetColor = parseOptionalWidgetColor(root)
        runCatching { WidgetStyleHelper.setWidgetColor(appContext, widgetColor) }
      }

      root.optJSONObject("prayerLogStatuses")?.let { statusesObj ->
        val editor = appContext.getSharedPreferences(PREFS_PRAYER_LOG_STATUS, Context.MODE_PRIVATE).edit()
        val keys = statusesObj.keys()
        while (keys.hasNext()) {
          val key = keys.next()
          val value = statusesObj.opt(key) as? String
          if (key.isNotBlank() && !value.isNullOrBlank()) {
            editor.putString(key, value)
          }
        }
        editor.apply()
      }

      var bookmarksRestored = 0
      var fastingRestored = 0
      var mosquesRestored = 0
      var eventsRestored = 0
      val hasNotesField = root.has("ayahNotes")
      val hasDuasField = root.has("personalDuas")
      val restoredNotes = parseAyahNotes(root.optJSONArray("ayahNotes"))
      val restoredDuas = parsePersonalDuas(root.optJSONArray("personalDuas"))

      database.withTransaction {
        root.optJSONObject("quranProgress")?.let { qp ->
          val existingProgress = database.quranDao().getProgressOnce() ?: QuranProgressEntity()
          database.quranDao().upsertProgress(
            existingProgress.copy(
              id = "default",
              lastSurahNumber = qp.optInt("surahNumber", existingProgress.lastSurahNumber).coerceIn(1, 114),
              lastAyahNumber = qp.optInt("ayahNumber", existingProgress.lastAyahNumber).coerceAtLeast(1),
              lastPageNumber = qp.optInt("pageNumber", existingProgress.lastPageNumber).coerceIn(1, 604),
            )
          )
        }

        root.optJSONObject("khatmah")?.let { k ->
          database.quranDao().upsertKhatmahPlan(
            KhatmahPlanEntity(
              id = "default",
              dailyGoalPages = k.optInt("dailyGoalPages", 4).coerceIn(1, 60),
              currentPage = k.optInt("currentPage", 1).coerceIn(1, 604),
              highestPageReached = k.optInt("highestPageReached", 1).coerceIn(1, 604),
              todayPagesRead = k.optInt("todayPagesRead", 0).coerceAtLeast(0),
              lastReadDateKey = k.optString("lastReadDateKey", ""),
              totalKhatmahsCompleted = k.optInt("totalCompleted", 0).coerceAtLeast(0),
            )
          )
        }

        root.optJSONObject("qada")?.let { q ->
          database.islamicToolsDao().upsertQada(
            QadaProgressEntity(
              id = 1,
              fajrRemaining = q.optInt("fajr", 0).coerceAtLeast(0),
              dhuhrRemaining = q.optInt("dhuhr", 0).coerceAtLeast(0),
              asrRemaining = q.optInt("asr", 0).coerceAtLeast(0),
              maghribRemaining = q.optInt("maghrib", 0).coerceAtLeast(0),
              ishaRemaining = q.optInt("isha", 0).coerceAtLeast(0),
              witrRemaining = q.optInt("witr", 0).coerceAtLeast(0),
              fastsRemaining = q.optInt("fasts", 0).coerceAtLeast(0),
              totalCompletedCount = q.optInt("completed", 0).coerceAtLeast(0),
            )
          )
        }

        root.optJSONObject("userProfile")?.let { up ->
          val existing = database.worshipDao().getProfileOnce() ?: UserProfileEntity()
          database.worshipDao().upsertProfile(
            existing.copy(
              displayName = up.optString("displayName", existing.displayName)
                .trim().ifBlank { existing.displayName }.take(80),
              preferredMethod = up.optString("preferredMethod", existing.preferredMethod)
                .ifBlank { existing.preferredMethod },
              streakDays = up.optLong("streakDays", existing.streakDays).coerceAtLeast(0L),
              totalPrayersLogged = up.optLong("totalPrayersLogged", existing.totalPrayersLogged).coerceAtLeast(0L),
              totalDhikrCount = up.optLong("totalDhikrCount", existing.totalDhikrCount).coerceAtLeast(0L),
              unlockedBadgesCsv = up.optString("unlockedBadgesCsv", existing.unlockedBadgesCsv),
              readingStreak = up.optInt("readingStreak", existing.readingStreak).coerceAtLeast(0),
              lastReadingDate = up.optLong("lastReadingDate", existing.lastReadingDate).coerceAtLeast(0L),
              totalAyahsRead = up.optLong("totalAyahsRead", existing.totalAyahsRead).coerceAtLeast(0L),
              unlockedMedals = up.optString("unlockedMedals", existing.unlockedMedals),
              updatedAtMillis = up.optLong("updatedAtMillis", System.currentTimeMillis()),
            )
          )
        }

        root.optJSONArray("worshipLogs")?.let { arr ->
          for (i in 0 until arr.length()) {
            val log = arr.optJSONObject(i) ?: continue
            val dateKey = log.optString("dateKey", "").trim()
            if (dateKey.length != 10) continue
            database.worshipDao().upsertWorshipLog(
              WorshipLogEntity(
                dateKey = dateKey,
                fajrDone = log.optBoolean("fajrDone", false),
                dhuhrDone = log.optBoolean("dhuhrDone", false),
                asrDone = log.optBoolean("asrDone", false),
                maghribDone = log.optBoolean("maghribDone", false),
                ishaDone = log.optBoolean("ishaDone", false),
                sunnahCount = log.optLong("sunnahCount", 0L).coerceIn(0L, 50L),
                dhikrCount = log.optLong("dhikrCount", 0L).coerceIn(0L, 100000L),
                quranPages = log.optLong("quranPages", 0L).coerceIn(0L, 604L),
                updatedAtMillis = log.optLong("updatedAtMillis", System.currentTimeMillis()),
              )
            )
          }
        }

        root.optJSONArray("dailyDhikrCounts")?.let { arr ->
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val dateKey = item.optString("dateKey", "").trim()
            val phraseKey = item.optString("phraseKey", "").trim()
            val id = item.optString("id", "").trim().ifBlank {
              if (dateKey.isNotBlank() && phraseKey.isNotBlank()) DailyDhikrEntity.buildId(dateKey, phraseKey) else ""
            }
            if (id.isBlank() || dateKey.isBlank() || phraseKey.isBlank()) continue
            database.dailyDhikrDao().upsertDhikr(
              DailyDhikrEntity(
                id = id,
                dateKey = dateKey,
                phraseKey = phraseKey,
                arabicPhrase = item.optString("arabicPhrase", ""),
                transliteration = item.optString("transliteration", ""),
                targetCount = item.optInt("targetCount", 33).coerceAtLeast(1),
                count = item.optInt("count", 0).coerceAtLeast(0),
                sortOrder = item.optInt("sortOrder", i),
                updatedAtMillis = item.optLong("updatedAtMillis", System.currentTimeMillis()),
              )
            )
          }
        }

        root.optJSONArray("bookmarks")?.let { arr ->
          for (i in 0 until arr.length()) {
            val b = arr.optJSONObject(i) ?: continue
            val sNum = b.optInt("surahNumber", 1).coerceIn(1, 114)
            val aNum = b.optInt("ayahNumber", 1).coerceAtLeast(1)
            database.quranDao().upsertBookmark(
              QuranBookmarkEntity(
                key = "${sNum}_${aNum}",
                surahNumber = sNum,
                ayahNumber = aNum,
                surahName = b.optString("surahName", "Surah $sNum"),
                arabicSnippet = b.optString("arabicSnippet", ""),
                pageNumber = b.optInt("pageNumber", 1).coerceIn(1, 604),
                savedAtMillis = b.optLong("savedAtMillis", System.currentTimeMillis()),
              )
            )
            bookmarksRestored++
          }
        }

        root.optJSONArray("fastingLogs")?.let { arr ->
          for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val dateKey = f.optString("dateKey", "").trim()
            if (dateKey.isBlank()) continue
            database.fastingDao().upsertFastingLog(
              FastingLogEntity(
                dateKey = dateKey,
                hijriDateLabel = f.optString("hijriDateLabel"),
                fastType = f.optString("fastType", "MONDAY_THURSDAY"),
                completed = f.optBoolean("completed", true),
                notes = f.optString("notes", ""),
                updatedAtMillis = f.optLong("updatedAtMillis", System.currentTimeMillis()),
              )
            )
            fastingRestored++
          }
        }

        root.optJSONArray("mosques")?.let { arr ->
          val existingMosques = database.islamicToolsDao().getSavedMosquesOnce()
            .associateBy { "${it.name.trim().lowercase()}|${it.neighborhood.trim().lowercase()}" }
            .toMutableMap()
          for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val name = m.optString("name", "Mosque").trim().ifBlank { "Mosque" }
            val neighborhood = m.optString("neighborhood", "").trim()
            val dedupKey = "${name.lowercase()}|${neighborhood.lowercase()}"
            val matched = existingMosques[dedupKey]
            val lat = if (m.has("latitude") && !m.isNull("latitude")) {
              m.optDouble("latitude").takeIf { !it.isNaN() }
            } else {
              matched?.latitude
            }
            val lng = if (m.has("longitude") && !m.isNull("longitude")) {
              m.optDouble("longitude").takeIf { !it.isNaN() }
            } else {
              matched?.longitude
            }
            val entity = SavedMosqueEntity(
              id = matched?.id ?: 0L,
              name = name,
              neighborhood = neighborhood,
              fajrIqamah = m.optString("fajrIqamah", "05:30"),
              dhuhrIqamah = m.optString("dhuhrIqamah", "12:30"),
              asrIqamah = m.optString("asrIqamah", "15:45"),
              maghribIqamah = m.optString("maghribIqamah", "17:45"),
              ishaIqamah = m.optString("ishaIqamah", "19:30"),
              jumuahTime = m.optString("jumuahTime", "12:45"),
              isPrimary = m.optBoolean("isPrimary", false),
              latitude = lat,
              longitude = lng,
              createdAtMillis = matched?.createdAtMillis ?: System.currentTimeMillis(),
            )
            val savedId = database.islamicToolsDao().saveMosqueAtomic(entity)
            existingMosques[dedupKey] = entity.copy(id = savedId)
            mosquesRestored++
          }
        }

        root.optJSONArray("customEvents")?.let { arr ->
          val existingEvents = database.islamicToolsDao().getCustomEventsOnce()
            .associateBy { "${it.title.trim().lowercase()}|${it.hijriMonth}|${it.hijriDay}" }
            .toMutableMap()
          for (i in 0 until arr.length()) {
            val ev = arr.optJSONObject(i) ?: continue
            val title = ev.optString("title", "Event").trim().ifBlank { "Event" }
            val month = ev.optInt("hijriMonth", 1).coerceIn(1, 12)
            val day = ev.optInt("hijriDay", 1).coerceIn(1, 30)
            val dedupKey = "${title.lowercase()}|$month|$day"
            val matched = existingEvents[dedupKey]
            val entity = CustomHijriEventEntity(
              id = matched?.id ?: 0L,
              title = title,
              hijriMonth = month,
              hijriDay = day,
              notes = ev.optString("notes", ""),
              createdAtMillis = matched?.createdAtMillis ?: System.currentTimeMillis(),
            )
            val savedId = database.islamicToolsDao().upsertCustomEvent(entity)
            existingEvents[dedupKey] = entity.copy(id = savedId)
            eventsRestored++
          }
        }

        if (hasNotesField && hasDuasField) {
          database.unifiedUserContentDao().restoreBackup(restoredNotes, restoredDuas)
        } else {
          if (hasNotesField || restoredNotes.isNotEmpty()) {
            database.unifiedUserContentDao().replaceAllNotes(restoredNotes)
          }
          if (hasDuasField || restoredDuas.isNotEmpty()) {
            database.unifiedUserContentDao().replaceAllDuas(restoredDuas)
          }
        }
      }

      if (hasNotesField && hasDuasField) {
        AyahNotesStore.importFromEntities(appContext, restoredNotes)
        PersonalDuaStore.importFromEntities(appContext, restoredDuas)
      } else {
        if (hasNotesField || restoredNotes.isNotEmpty()) {
          AyahNotesStore.importFromEntities(appContext, restoredNotes)
        }
        if (hasDuasField || restoredDuas.isNotEmpty()) {
          PersonalDuaStore.importFromEntities(appContext, restoredDuas)
        }
      }

      BackupRestoreSummary(
        bookmarksRestored = bookmarksRestored,
        fastingLogsRestored = fastingRestored,
        mosquesRestored = mosquesRestored,
        customEventsRestored = eventsRestored,
        notesRestored = restoredNotes.size,
        duasRestored = restoredDuas.size,
      )
    }

  private suspend fun writeBackupArchiveLocked(outputStream: OutputStream) {
    val prayerSettings = database.prayerSettingsDao().getPrayerSettingsOnce()
    val alarmConfigs = database.prayerSettingsDao().getAlarmConfigsOnce()
    val searchHistory = database.quranDao().observeSearchHistory().first()
    val worshipJson = buildWorshipJsonSnapshotLocked()
    val (ayahNotes, personalDuas) = collectUnifiedContentSnapshots()

    ZipOutputStream(outputStream).use { zos ->
      if (prayerSettings != null) {
        val psJson = JSONObject().apply {
          put("cityName", prayerSettings.cityName)
          put("countryName", prayerSettings.countryName)
          put("latitude", prayerSettings.latitude)
          put("longitude", prayerSettings.longitude)
          put("timeZoneId", prayerSettings.timeZoneId)
          put("autoDetectLocation", prayerSettings.autoDetectLocation)
          put("calculationMethod", prayerSettings.calculationMethod.name)
          put("asrJuristicMethod", prayerSettings.asrJuristicMethod.name)
          put("highLatitudeRule", prayerSettings.highLatitudeRule)
          put("isSummerTimeActive", prayerSettings.isSummerTimeActive)
          put("fajrOffsetMinutes", prayerSettings.fajrOffsetMinutes)
          put("sunriseOffsetMinutes", prayerSettings.sunriseOffsetMinutes)
          put("dhuhrOffsetMinutes", prayerSettings.dhuhrOffsetMinutes)
          put("asrOffsetMinutes", prayerSettings.asrOffsetMinutes)
          put("maghribOffsetMinutes", prayerSettings.maghribOffsetMinutes)
          put("ishaOffsetMinutes", prayerSettings.ishaOffsetMinutes)
          put("flipToSilenceEnabled", prayerSettings.flipToSilenceEnabled)
          put("fadeInAzanEnabled", prayerSettings.fadeInAzanEnabled)
          put("autoSilentDuringPrayer", prayerSettings.autoSilentDuringPrayer)
          put("silentDurationMinutes", prayerSettings.silentDurationMinutes)
          put("morningAthkarEnabled", prayerSettings.morningAthkarEnabled)
          put("morningAthkarHour", prayerSettings.morningAthkarHour)
          put("morningAthkarMinute", prayerSettings.morningAthkarMinute)
          put("eveningAthkarEnabled", prayerSettings.eveningAthkarEnabled)
          put("eveningAthkarHour", prayerSettings.eveningAthkarHour)
          put("eveningAthkarMinute", prayerSettings.eveningAthkarMinute)
        }
        writeZipEntry(zos, ENTRY_PRAYER_SETTINGS, psJson.toString(2))
      }

      if (alarmConfigs.isNotEmpty()) {
        val alarmsArr = JSONArray().apply {
          alarmConfigs.forEach { cfg ->
            put(
              JSONObject().apply {
                put("prayerName", cfg.prayerName)
                put("soundMode", cfg.soundMode.name)
                put("enabled", cfg.enabled)
                put("adhanSoundKey", cfg.adhanSoundKey)
                if (!cfg.customSoundUri.isNullOrBlank()) {
                  put("customSoundUri", cfg.customSoundUri)
                }
                put("volume", cfg.volume.coerceIn(0, 100))
                put("vibrationEnabled", cfg.vibrationEnabled)
                put("reminderOffsetMinutes", cfg.reminderOffsetMinutes)
                put("preAzanEnabled", cfg.preAzanEnabled)
                put("preAzanMinutes", cfg.preAzanMinutes)
                put("iqamaEnabled", cfg.iqamaEnabled)
                put("iqamaDelayMinutes", cfg.iqamaDelayMinutes)
              }
            )
          }
        }
        writeZipEntry(zos, ENTRY_ALARM_CONFIGS, alarmsArr.toString(2))
      }

      if (searchHistory.isNotEmpty()) {
        val historyArr = JSONArray().apply {
          searchHistory.forEach { item ->
            put(
              JSONObject().apply {
                put("query", item.query)
                put("timestamp", item.timestamp)
              }
            )
          }
        }
        writeZipEntry(zos, ENTRY_SEARCH_HISTORY, historyArr.toString(2))
      }

      if (ayahNotes.isNotEmpty() || personalDuas.isNotEmpty()) {
        val unifiedObj = JSONObject().apply {
          put("ayahNotes", serializeAyahNotes(ayahNotes))
          put("personalDuas", serializePersonalDuas(personalDuas))
        }
        writeZipEntry(zos, ENTRY_UNIFIED_USER_CONTENT, unifiedObj.toString(2))
      }

      writeZipEntry(zos, ENTRY_WORSHIP_BACKUP, worshipJson)
    }
  }

  private suspend fun restoreFromZipStreamLocked(inputStream: InputStream): Result<BackupRestoreSummary> =
    runCatching {
      val entries = mutableMapOf<String, String>()
      var entryCount = 0
      var totalDecompressedBytes = 0L
      ZipInputStream(inputStream).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
          entryCount++
          require(entryCount <= MAX_ZIP_ENTRIES) {
            "Backup ZIP exceeds maximum entry count ($MAX_ZIP_ENTRIES)"
          }
          val safeName = entry.name.substringAfterLast('/').substringAfterLast('\\')
          if (!entry.isDirectory && safeName in ALLOWED_ZIP_ENTRIES) {
            val baos = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            var entryBytesRead = 0
            while (true) {
              val read = zis.read(buffer)
              if (read <= 0) break
              entryBytesRead += read
              totalDecompressedBytes += read
              require(entryBytesRead <= MAX_ENTRY_BYTES) {
                "Backup entry exceeds size limit: $safeName"
              }
              require(totalDecompressedBytes <= MAX_TOTAL_DECOMPRESSED_BYTES) {
                "Backup ZIP exceeds total decompressed size limit"
              }
              baos.write(buffer, 0, read)
            }
            entries[safeName] = baos.toString(Charsets.UTF_8.name())
          }
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }

      require(entries.isNotEmpty()) { "Selected ZIP file contains no valid backup entries" }

      var extraNotesCount = 0
      var extraDuasCount = 0
      var pendingVolumeUpdates: List<Pair<PrayerName, Int>> = emptyList()
      var unifiedNotesToSync: List<AyahNoteEntity>? = null
      var unifiedDuasToSync: List<PersonalDuaEntity>? = null

      database.withTransaction {
        entries[ENTRY_PRAYER_SETTINGS]?.let { raw ->
          val obj = JSONObject(raw)
          val existing = database.prayerSettingsDao().getPrayerSettingsOnce() ?: PrayerSettingsEntity()
          val calcMethod = runCatching {
            CalculationMethodType.valueOf(obj.optString("calculationMethod", existing.calculationMethod.name))
          }.getOrDefault(existing.calculationMethod)
          val asrMethod = runCatching {
            AsrJuristicMethod.valueOf(obj.optString("asrJuristicMethod", existing.asrJuristicMethod.name))
          }.getOrDefault(existing.asrJuristicMethod)

          database.prayerSettingsDao().upsertPrayerSettings(
            existing.copy(
              cityName = obj.optString("cityName", existing.cityName),
              countryName = obj.optString("countryName", existing.countryName),
              latitude = obj.optDouble("latitude", existing.latitude),
              longitude = obj.optDouble("longitude", existing.longitude),
              timeZoneId = obj.optString("timeZoneId", existing.timeZoneId),
              autoDetectLocation = obj.optBoolean("autoDetectLocation", existing.autoDetectLocation),
              calculationMethod = calcMethod,
              asrJuristicMethod = asrMethod,
              highLatitudeRule = obj.optString("highLatitudeRule", existing.highLatitudeRule),
              isSummerTimeActive = obj.optBoolean("isSummerTimeActive", existing.isSummerTimeActive),
              fajrOffsetMinutes = obj.optInt("fajrOffsetMinutes", existing.fajrOffsetMinutes).coerceIn(-30, 30),
              sunriseOffsetMinutes = obj.optInt("sunriseOffsetMinutes", existing.sunriseOffsetMinutes).coerceIn(-30, 30),
              dhuhrOffsetMinutes = obj.optInt("dhuhrOffsetMinutes", existing.dhuhrOffsetMinutes).coerceIn(-30, 30),
              asrOffsetMinutes = obj.optInt("asrOffsetMinutes", existing.asrOffsetMinutes).coerceIn(-30, 30),
              maghribOffsetMinutes = obj.optInt("maghribOffsetMinutes", existing.maghribOffsetMinutes).coerceIn(-30, 30),
              ishaOffsetMinutes = obj.optInt("ishaOffsetMinutes", existing.ishaOffsetMinutes).coerceIn(-30, 30),
              flipToSilenceEnabled = obj.optBoolean("flipToSilenceEnabled", existing.flipToSilenceEnabled),
              fadeInAzanEnabled = obj.optBoolean("fadeInAzanEnabled", existing.fadeInAzanEnabled),
              autoSilentDuringPrayer = obj.optBoolean("autoSilentDuringPrayer", existing.autoSilentDuringPrayer),
              silentDurationMinutes = obj.optInt("silentDurationMinutes", existing.silentDurationMinutes).coerceIn(15, 30),
              morningAthkarEnabled = obj.optBoolean("morningAthkarEnabled", existing.morningAthkarEnabled),
              morningAthkarHour = obj.optInt("morningAthkarHour", existing.morningAthkarHour).coerceIn(0, 23),
              morningAthkarMinute = obj.optInt("morningAthkarMinute", existing.morningAthkarMinute).coerceIn(0, 59),
              eveningAthkarEnabled = obj.optBoolean("eveningAthkarEnabled", existing.eveningAthkarEnabled),
              eveningAthkarHour = obj.optInt("eveningAthkarHour", existing.eveningAthkarHour).coerceIn(0, 23),
              eveningAthkarMinute = obj.optInt("eveningAthkarMinute", existing.eveningAthkarMinute).coerceIn(0, 59),
              lastUpdatedEpochMillis = System.currentTimeMillis(),
            )
          )
        }

        entries[ENTRY_ALARM_CONFIGS]?.let { raw ->
          val arr = JSONArray(raw)
          val restored = mutableListOf<PrayerAlarmConfigEntity>()
          val volumePairs = mutableListOf<Pair<PrayerName, Int>>()
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val prayerName = obj.optString("prayerName")
            if (prayerName.isBlank()) continue
            val mode = runCatching {
              AzanSoundMode.valueOf(obj.optString("soundMode", AzanSoundMode.FULL_AZAN.name))
            }.getOrDefault(AzanSoundMode.FULL_AZAN)
            val volume = obj.optInt("volume", 100).coerceIn(0, 100)
            restored.add(
              PrayerAlarmConfigEntity(
                prayerName = prayerName,
                soundMode = mode,
                enabled = obj.optBoolean("enabled", true),
                adhanSoundKey = obj.optString("adhanSoundKey", AdhanSound.NASSER_QATAMI.key),
                customSoundUri = sanitizeCustomSoundUri(obj.optString("customSoundUri", ""), appContext),
                volume = volume,
                vibrationEnabled = obj.optBoolean("vibrationEnabled", true),
                reminderOffsetMinutes = obj.optInt("reminderOffsetMinutes", 0),
                preAzanEnabled = obj.optBoolean("preAzanEnabled", true),
                preAzanMinutes = obj.optInt("preAzanMinutes", 15).coerceIn(5, 30),
                iqamaEnabled = obj.optBoolean("iqamaEnabled", true),
                iqamaDelayMinutes = obj.optInt("iqamaDelayMinutes", 15).coerceIn(5, 30),
                updatedAtMillis = System.currentTimeMillis(),
              )
            )
            runCatching { PrayerName.valueOf(prayerName) }.getOrNull()?.let { p ->
              volumePairs.add(p to volume)
            }
          }
          if (restored.isNotEmpty()) {
            database.prayerSettingsDao().upsertAlarmConfigs(restored)
          }
          pendingVolumeUpdates = volumePairs
        }

        entries[ENTRY_SEARCH_HISTORY]?.let { raw ->
          val arr = JSONArray(raw)
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val query = obj.optString("query").trim()
            if (query.isNotBlank()) {
              database.quranDao().insertSearchQuery(
                QuranSearchHistoryEntity(
                  query = query,
                  timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                )
              )
            }
          }
        }

        entries[ENTRY_UNIFIED_USER_CONTENT]?.let { raw ->
          val obj = JSONObject(raw)
          val hasNotesField = obj.has("ayahNotes")
          val hasDuasField = obj.has("personalDuas")
          val notes = parseAyahNotes(obj.optJSONArray("ayahNotes"))
          val duas = parsePersonalDuas(obj.optJSONArray("personalDuas"))
          if (hasNotesField && hasDuasField) {
            database.unifiedUserContentDao().restoreBackup(notes, duas)
            unifiedNotesToSync = notes
            unifiedDuasToSync = duas
            extraNotesCount = notes.size
            extraDuasCount = duas.size
          } else {
            if (hasNotesField || notes.isNotEmpty()) {
              database.unifiedUserContentDao().replaceAllNotes(notes)
              unifiedNotesToSync = notes
              extraNotesCount = notes.size
            }
            if (hasDuasField || duas.isNotEmpty()) {
              database.unifiedUserContentDao().replaceAllDuas(duas)
              unifiedDuasToSync = duas
              extraDuasCount = duas.size
            }
          }
        }
      }

      pendingVolumeUpdates.forEach { (p, vol) ->
        settingsRepository.updatePrayerVolume(p, vol)
      }
      unifiedNotesToSync?.let { AyahNotesStore.importFromEntities(appContext, it) }
      unifiedDuasToSync?.let { PersonalDuaStore.importFromEntities(appContext, it) }

      val worshipJson = entries[ENTRY_WORSHIP_BACKUP]
      if (worshipJson != null) {
        val base = restoreFromWorshipJsonLocked(worshipJson).getOrThrow()
        base.copy(
          notesRestored = maxOf(base.notesRestored, extraNotesCount),
          duasRestored = maxOf(base.duasRestored, extraDuasCount),
        )
      } else {
        BackupRestoreSummary(
          bookmarksRestored = 0,
          fastingLogsRestored = 0,
          mosquesRestored = 0,
          customEventsRestored = 0,
          notesRestored = extraNotesCount,
          duasRestored = extraDuasCount,
        )
      }
    }

  private fun parseOptionalWidgetColor(obj: JSONObject): Int? {
    if (obj.isNull("widgetBackgroundColor")) return null
    return when (val raw = obj.opt("widgetBackgroundColor")) {
      is Number -> raw.toInt()
      is String -> raw.toIntOrNull()
      else -> null
    }
  }

  private fun serializeAyahNotes(notes: List<AyahNoteEntity>): JSONArray = JSONArray().apply {
    notes.forEach { n ->
      put(
        JSONObject().apply {
          put("surahNumber", n.surahNumber)
          put("ayahNumber", n.ayahNumber)
          put("noteText", n.noteText)
          put("updatedAt", n.updatedAt)
        }
      )
    }
  }

  private fun serializePersonalDuas(duas: List<PersonalDuaEntity>): JSONArray = JSONArray().apply {
    duas.forEach { d ->
      put(
        JSONObject().apply {
          put("title", d.title)
          put("content", d.content)
          put("category", d.category)
          put("isAnswered", d.isAnswered)
          put("updatedAt", d.updatedAt)
        }
      )
    }
  }

  private fun parseAyahNotes(arr: JSONArray?): List<AyahNoteEntity> {
    if (arr == null) return emptyList()
    return buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val surah = obj.optInt("surahNumber", 0)
        val ayah = obj.optInt("ayahNumber", 0)
        val text = obj.optString("noteText", "").trim()
        if (surah in 1..114 && ayah > 0 && text.isNotBlank()) {
          add(
            AyahNoteEntity(
              surahNumber = surah,
              ayahNumber = ayah,
              noteText = text,
              updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }
      }
    }
  }

  private fun parsePersonalDuas(arr: JSONArray?): List<PersonalDuaEntity> {
    if (arr == null) return emptyList()
    return buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val content = obj.optString("content", "").trim()
        if (content.isNotBlank()) {
          add(
            PersonalDuaEntity(
              title = obj.optString("title", "").trim(),
              content = content,
              category = obj.optString("category", "عام").ifBlank { "عام" },
              isAnswered = obj.optBoolean("isAnswered", obj.optBoolean("answered", false)),
              updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }
      }
    }
  }

  private fun readBoundedBytes(inputStream: InputStream, maxBytes: Int = MAX_ENTRY_BYTES): ByteArray {
    val baos = ByteArrayOutputStream()
    val buffer = ByteArray(4096)
    var totalRead = 0
    while (true) {
      val read = inputStream.read(buffer)
      if (read <= 0) break
      totalRead += read
      require(totalRead <= maxBytes) { "Backup file exceeds maximum allowed size ($maxBytes bytes)" }
      baos.write(buffer, 0, read)
    }
    return baos.toByteArray()
  }

  private fun writeZipEntry(zos: ZipOutputStream, entryName: String, data: String) {
    zos.putNextEntry(ZipEntry(entryName))
    zos.write(data.toByteArray(Charsets.UTF_8))
    zos.closeEntry()
  }
}
