package com.taha.azanquran.data.cloud

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.Keep
import androidx.room.withTransaction
import com.taha.azanquran.R
import com.taha.azanquran.data.local.AyahNoteEntity
import com.taha.azanquran.data.local.AyahNotesStore
import com.taha.azanquran.data.local.BackupRepository
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.PersonalDuaEntity
import com.taha.azanquran.data.local.PersonalDuaStore
import com.taha.azanquran.data.local.QuranBookmarkEntity
import com.taha.azanquran.data.local.QuranProgressEntity
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserProfileEntity
import com.taha.azanquran.data.local.WorshipLogEntity
import com.taha.azanquran.notifications.PrayerNotificationService
import com.taha.azanquran.widget.NoorAzanWidgetProvider
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.HomeLayoutConfig
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Keep
@IgnoreExtraProperties
data class CloudBackupSnapshot(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schemaVersion: Int = 1,
  val deviceLabel: String = "",
  val settings: Map<String, Any> = emptyMap(),
  val worshipSummary: Map<String, Any> = emptyMap(),
  val recentPrayerLogs: List<Map<String, Any>> = emptyList(),
  val recentDhikrSessions: List<Map<String, Any>> = emptyList(),
  val quranBookmarks: List<Map<String, Any>> = emptyList(),
  val customTasbihPresets: List<Map<String, Any>> = emptyList(),
  val ayahNotes: List<Map<String, Any>> = emptyList(),
  val personalDuas: List<Map<String, Any>> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CloudRestoreSummary(
  val prayerLogsRestored: Int,
  val bookmarksRestored: Int,
  val settingsRestored: Boolean,
  val deviceLabel: String,
  val ayahNotesRestored: Int = 0,
  val personalDuasRestored: Int = 0,
)

/**
 * Owner-only Cloud Backup & Sync repository backed by the provisioned named Firestore database.
 * Uses native Firestore Maps/Lists and server timestamps matching firestore.rules strictly.
 */
object CloudBackupRepository {

  private const val TAG = "CloudBackupRepository"
  private const val LATEST_DOC_ID = "latest"
  private const val SCHEMA_VERSION = 2

  private fun getDbOrNull(context: Context): FirebaseFirestore? {
    val appCtx = context.applicationContext
    if (runCatching { FirebaseApp.getApps(appCtx).isEmpty() }.getOrDefault(true)) {
      return null
    }
    return runCatching {
      val dbId = appCtx.getString(R.string.firestore_database_id)
      FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
  }

  private fun backupPath(userId: String): String =
    "users/$userId/cloud_backups/$LATEST_DOC_ID"

  fun observeLatestBackup(context: Context, userId: String): Flow<CloudBackupSnapshot?> {
    val db = getDbOrNull(context) ?: return flowOf(null)
    val path = backupPath(userId)
    val docRef = db.collection("users")
      .document(userId)
      .collection("cloud_backups")
      .document(LATEST_DOC_ID)

    return callbackFlow {
      val listener = docRef.addSnapshotListener { snapshot, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.GET, path)
          close(error)
          return@addSnapshotListener
        }
        if (snapshot == null || !snapshot.exists()) {
          trySend(null)
          return@addSnapshotListener
        }
        val parsed = runCatching {
          snapshot.toObject(
            CloudBackupSnapshot::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }.onFailure { e ->
          Log.w(TAG, "Failed to deserialize CloudBackupSnapshot at $path", e)
        }.getOrNull()
        trySend(parsed)
      }
      awaitClose { listener.remove() }
    }
  }

  /**
   * Uploads a structured cloud backup snapshot of the user's local settings,
   * prayer check-in logs, dhikr summary, and Quran bookmarks.
   */
  suspend fun backupNow(context: Context, userId: String): Result<CloudBackupSnapshot> =
    withContext(Dispatchers.IO) {
      BackupRepository.withSyncLock {
        val db = getDbOrNull(context)
          ?: return@withSyncLock Result.failure(IllegalStateException("Cloud database not initialized"))
        val path = backupPath(userId)

        try {
        val localDb = NoorAzanDatabase.getInstance(context)
        val settingsRepo = SettingsRepository(context)
        val settings = settingsRepo.settingsFlow.first()
        val profile = localDb.worshipDao().getProfileOnce()
        val logs = localDb.worshipDao().getRecentWorshipLogsOnce(90)
        val dhikrSessions = localDb.dailyDhikrDao().getAllOnce().take(100)
        val bookmarks = localDb.quranDao().observeBookmarks().first().take(100)
        val progress = localDb.quranDao().observeProgress().first()
        val (allNotes, allDuas) = BackupRepository.collectUnifiedContentSnapshots(context, localDb)
        val ayahNotes = allNotes.take(200)
        val personalDuas = allDuas.take(150)

        val deviceLabel = buildString {
          val mfg = Build.MANUFACTURER?.trim().orEmpty()
          val model = Build.MODEL?.trim().orEmpty()
          if (mfg.isNotEmpty() && !model.startsWith(mfg, ignoreCase = true)) {
            append(mfg.replaceFirstChar { it.uppercase() }).append(' ')
          }
          append(model.ifBlank { "Android Device" })
        }.take(80)

        val settingsMap: Map<String, Any> = mapOf(
          "cityName" to settings.activeCity.name.take(80),
          "countryName" to settings.activeCity.country.take(80),
          "latitude" to settings.activeCity.latitude,
          "longitude" to settings.activeCity.longitude,
          "timeZoneId" to settings.activeCity.timeZoneId.take(64),
          "calculationMethod" to settings.calculationMethod.key,
          "asrJuristic" to settings.asrJuristic.key,
          "highLatitudeRule" to settings.highLatitudeRule.key,
          "language" to settings.language.code,
          "themeMode" to settings.themeMode.key,
          "themePalette" to settings.themePalette.key,
          "use24Hour" to settings.use24Hour,
          "isSummerTimeActive" to settings.isSummerTimeActive,
          "hijriDayAdjustment" to settings.hijriDayAdjustment,
          "dailyInspirationEnabled" to settings.dailyInspirationEnabled,
          "fullScreenAzanEnabled" to settings.fullScreenAzanEnabled,
          "fridayKahfReminderEnabled" to settings.fridayKahfReminderEnabled,
          "tahajjudReminderEnabled" to settings.tahajjudReminderEnabled,
          "useGpsLocation" to settings.useGpsLocation,
          "homeLayoutConfig" to settings.homeLayoutConfig.toStorageString(),
          "iqamaPreferences" to settings.iqamaPreferences.toStorageString(),
        )

        val worshipSummaryMap: Map<String, Any> = mapOf(
          "streakDays" to (profile?.streakDays ?: 0L),
          "totalPrayersLogged" to (profile?.totalPrayersLogged ?: 0L),
          "totalDhikrCount" to (profile?.totalDhikrCount ?: 0L),
          "bookmarksCount" to bookmarks.size,
          "lastSurahNumber" to (progress?.lastSurahNumber ?: 1),
          "lastAyahNumber" to (progress?.lastAyahNumber ?: 1),
          "lastPageNumber" to (progress?.lastPageNumber ?: 1),
        )

        val recentLogsList: List<Map<String, Any>> = logs.take(90).map { log ->
          mapOf(
            "dateKey" to log.dateKey,
            "fajrDone" to log.fajrDone,
            "dhuhrDone" to log.dhuhrDone,
            "asrDone" to log.asrDone,
            "maghribDone" to log.maghribDone,
            "ishaDone" to log.ishaDone,
            "sunnahCount" to log.sunnahCount,
            "dhikrCount" to log.dhikrCount,
            "quranPages" to log.quranPages,
          )
        }

        val recentDhikrSessionsList: List<Map<String, Any>> = dhikrSessions.take(100).map { d ->
          mapOf(
            "id" to d.id.take(120),
            "dateKey" to d.dateKey.take(16),
            "phraseKey" to d.phraseKey.take(64),
            "arabicPhrase" to d.arabicPhrase.take(200),
            "transliteration" to d.transliteration.take(200),
            "targetCount" to d.targetCount.coerceAtLeast(0),
            "count" to d.count.coerceAtLeast(0),
            "sortOrder" to d.sortOrder,
            "updatedAtMillis" to d.updatedAtMillis,
          )
        }

        val bookmarksList: List<Map<String, Any>> = bookmarks.take(100).map { b ->
          mapOf(
            "surahNumber" to b.surahNumber,
            "ayahNumber" to b.ayahNumber,
            "surahName" to b.surahName.take(80),
            "arabicSnippet" to b.arabicSnippet.take(180),
            "pageNumber" to b.pageNumber,
            "savedAtMillis" to b.savedAtMillis,
          )
        }

        val ayahNotesList: List<Map<String, Any>> = ayahNotes.map { n ->
          mapOf(
            "surahNumber" to n.surahNumber,
            "ayahNumber" to n.ayahNumber,
            "noteText" to n.noteText.take(1500),
            "updatedAt" to n.updatedAt,
          )
        }

        val personalDuasList: List<Map<String, Any>> = personalDuas.map { d ->
          mapOf(
            "title" to d.title.take(160),
            "content" to d.content.take(2000),
            "category" to d.category.take(60),
            "isAnswered" to d.isAnswered,
            "updatedAt" to d.updatedAt,
          )
        }

        val docRef = db.collection("users")
          .document(userId)
          .collection("cloud_backups")
          .document(LATEST_DOC_ID)

        val updatePayload = mapOf<String, Any>(
          "schemaVersion" to SCHEMA_VERSION,
          "deviceLabel" to deviceLabel,
          "settings" to settingsMap,
          "worshipSummary" to worshipSummaryMap,
          "recentPrayerLogs" to recentLogsList,
          "recentDhikrSessions" to recentDhikrSessionsList,
          "quranBookmarks" to bookmarksList,
          "customTasbihPresets" to emptyList<Map<String, Any>>(),
          "ayahNotes" to ayahNotesList,
          "personalDuas" to personalDuasList,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        val createPayload = mapOf<String, Any>(
          "userId" to userId,
          "schemaVersion" to SCHEMA_VERSION,
          "deviceLabel" to deviceLabel,
          "settings" to settingsMap,
          "worshipSummary" to worshipSummaryMap,
          "recentPrayerLogs" to recentLogsList,
          "recentDhikrSessions" to recentDhikrSessionsList,
          "quranBookmarks" to bookmarksList,
          "customTasbihPresets" to emptyList<Map<String, Any>>(),
          "ayahNotes" to ayahNotesList,
          "personalDuas" to personalDuasList,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

        db.runTransaction { tx ->
          val existingDoc = tx.get(docRef)
          if (existingDoc.exists()) {
            tx.update(docRef, updatePayload)
          } else {
            tx.set(docRef, createPayload)
          }
          null
        }.await()

        val refreshed = docRef.get().await()
          .toObject(
            CloudBackupSnapshot::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ) ?: CloudBackupSnapshot(
          id = LATEST_DOC_ID,
          userId = userId,
          schemaVersion = SCHEMA_VERSION,
          deviceLabel = deviceLabel,
          settings = settingsMap,
          worshipSummary = worshipSummaryMap,
          recentPrayerLogs = recentLogsList,
          recentDhikrSessions = recentDhikrSessionsList,
          quranBookmarks = bookmarksList,
          ayahNotes = ayahNotesList,
          personalDuas = personalDuasList,
        )
        Result.success(refreshed)
      } catch (ce: CancellationException) {
        val cause = ce.cause
        if (cause is Exception) {
          handleFirestoreError(cause, OperationType.WRITE, path)
          return@withSyncLock Result.failure(cause)
        }
        throw ce
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, path)
        Result.failure(e)
      }
      }
    }

  private data class ParsedCloudSettings(
    val language: AppLanguage? = null,
    val themeMode: ThemeMode? = null,
    val themePalette: ThemePalette? = null,
    val calculationMethod: CalculationMethod? = null,
    val asrJuristic: AsrJuristic? = null,
    val highLatitudeRule: HighLatitudeRuleOption? = null,
    val use24Hour: Boolean? = null,
    val isSummerTimeActive: Boolean? = null,
    val hijriDayAdjustment: Int? = null,
    val dailyInspirationEnabled: Boolean? = null,
    val fullScreenAzanEnabled: Boolean? = null,
    val fridayKahfReminderEnabled: Boolean? = null,
    val tahajjudReminderEnabled: Boolean? = null,
    val useGpsLocation: Boolean? = null,
    val homeLayoutConfig: HomeLayoutConfig? = null,
    val iqamaPreferences: IqamaPreferences? = null,
    val city: TravelerCity? = null,
  )

  private data class ParsedCloudBackup(
    val deviceLabel: String,
    val settings: ParsedCloudSettings?,
    val worshipLogs: List<WorshipLogEntity>,
    val dhikrSessions: List<DailyDhikrEntity>,
    val bookmarks: List<QuranBookmarkEntity>,
    val streakDays: Long?,
    val totalPrayersLogged: Long?,
    val totalDhikrCount: Long?,
    val lastSurahNumber: Int?,
    val lastAyahNumber: Int?,
    val lastPageNumber: Int?,
    val hasNotesField: Boolean,
    val hasDuasField: Boolean,
    val ayahNotes: List<AyahNoteEntity>,
    val personalDuas: List<PersonalDuaEntity>,
  )

  private fun validateAndParseCloudBackup(
    doc: DocumentSnapshot,
    expectedUserId: String,
  ): Result<ParsedCloudBackup> = runCatching {
    val rawData = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      ?: throw IllegalArgumentException("Cloud backup document is empty")

    val rawSchemaVersion = (rawData["schemaVersion"] as? Number)?.toInt()
      ?: throw IllegalArgumentException("Cloud backup is missing a valid schemaVersion")
    require(rawSchemaVersion in 1..100) {
      "Unsupported cloud backup schemaVersion: $rawSchemaVersion"
    }

    val docUserId = rawData["userId"] as? String
    require(docUserId.isNullOrBlank() || docUserId == expectedUserId) {
      "Cloud backup userId does not match authenticated user"
    }

    fun requireOptionalMap(field: String): Map<String, Any?>? {
      if (!rawData.containsKey(field) || rawData[field] == null) return null
      val map = rawData[field] as? Map<*, *>
        ?: throw IllegalArgumentException("Malformed cloud backup field '$field': expected map")
      val typed = LinkedHashMap<String, Any?>(map.size)
      for ((k, v) in map) {
        val key = k as? String
          ?: throw IllegalArgumentException("Malformed key in cloud backup field '$field'")
        typed[key] = v
      }
      return typed
    }

    fun requireOptionalMapList(field: String): List<Map<String, Any?>> {
      if (!rawData.containsKey(field) || rawData[field] == null) return emptyList()
      val list = rawData[field] as? List<*>
        ?: throw IllegalArgumentException("Malformed cloud backup field '$field': expected list")
      return list.mapIndexed { idx, item ->
        val map = item as? Map<*, *>
          ?: throw IllegalArgumentException("Malformed item at $field[$idx]: expected map")
        val typed = LinkedHashMap<String, Any?>(map.size)
        for ((k, v) in map) {
          val key = k as? String
            ?: throw IllegalArgumentException("Malformed key in $field[$idx]")
          typed[key] = v
        }
        typed
      }
    }

    val rawSettings = requireOptionalMap("settings")
    val rawSummary = requireOptionalMap("worshipSummary")
    val rawLogs = requireOptionalMapList("recentPrayerLogs")
    val rawDhikr = requireOptionalMapList("recentDhikrSessions")
    val rawBookmarks = requireOptionalMapList("quranBookmarks")
    val rawNotes = requireOptionalMapList("ayahNotes")
    val rawDuas = requireOptionalMapList("personalDuas")

    val parsedSettings = rawSettings?.takeIf { it.isNotEmpty() }?.let { s ->
      val cityName = s["cityName"] as? String
      val countryName = s["countryName"] as? String
      val lat = (s["latitude"] as? Number)?.toDouble()
      val lng = (s["longitude"] as? Number)?.toDouble()
      val tz = s["timeZoneId"] as? String
      val parsedCity = if (!cityName.isNullOrBlank() && lat != null && lng != null) {
        require(lat.isFinite() && lat in -90.0..90.0 && lng.isFinite() && lng in -180.0..180.0) {
          "Malformed cloud backup coordinates"
        }
        TravelerCity(
          id = "cloud_restored",
          name = cityName.take(80),
          country = countryName.orEmpty().take(80),
          latitude = lat,
          longitude = lng,
          timeZoneId = tz?.takeIf { it.isNotBlank() }?.take(64) ?: "UTC",
        )
      } else {
        null
      }
      ParsedCloudSettings(
        language = (s["language"] as? String)?.let { AppLanguage.fromCode(it) },
        themeMode = (s["themeMode"] as? String)?.let { ThemeMode.fromKey(it) },
        themePalette = (s["themePalette"] as? String)?.let { ThemePalette.fromKey(it) },
        calculationMethod = (s["calculationMethod"] as? String)?.let { CalculationMethod.fromKey(it) },
        asrJuristic = (s["asrJuristic"] as? String)?.let { AsrJuristic.fromKey(it) },
        highLatitudeRule = (s["highLatitudeRule"] as? String)?.let { HighLatitudeRuleOption.fromKey(it) },
        use24Hour = s["use24Hour"] as? Boolean,
        isSummerTimeActive = s["isSummerTimeActive"] as? Boolean,
        hijriDayAdjustment = (s["hijriDayAdjustment"] as? Number)?.toInt()?.coerceIn(-3, 3),
        dailyInspirationEnabled = s["dailyInspirationEnabled"] as? Boolean,
        fullScreenAzanEnabled = s["fullScreenAzanEnabled"] as? Boolean,
        fridayKahfReminderEnabled = s["fridayKahfReminderEnabled"] as? Boolean,
        tahajjudReminderEnabled = s["tahajjudReminderEnabled"] as? Boolean,
        useGpsLocation = s["useGpsLocation"] as? Boolean,
        homeLayoutConfig = (s["homeLayoutConfig"] as? String)
          ?.takeIf { it.isNotBlank() }
          ?.let { HomeLayoutConfig.fromStorageString(it) },
        iqamaPreferences = (s["iqamaPreferences"] as? String)
          ?.takeIf { it.isNotBlank() }
          ?.let { IqamaPreferences.fromStorageString(it) },
        city = parsedCity,
      )
    }

    val parsedLogs = rawLogs.mapNotNull { map ->
      val dateKey = map["dateKey"] as? String ?: return@mapNotNull null
      if (dateKey.length != 10) return@mapNotNull null
      WorshipLogEntity(
        dateKey = dateKey,
        fajrDone = map["fajrDone"] as? Boolean ?: false,
        dhuhrDone = map["dhuhrDone"] as? Boolean ?: false,
        asrDone = map["asrDone"] as? Boolean ?: false,
        maghribDone = map["maghribDone"] as? Boolean ?: false,
        ishaDone = map["ishaDone"] as? Boolean ?: false,
        sunnahCount = ((map["sunnahCount"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
        dhikrCount = ((map["dhikrCount"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
        quranPages = ((map["quranPages"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
      )
    }

    val parsedDhikr = rawDhikr.mapNotNull { map ->
      val id = (map["id"] as? String)?.trim().orEmpty()
      val dateKey = (map["dateKey"] as? String)?.trim().orEmpty()
      val phraseKey = (map["phraseKey"] as? String)?.trim().orEmpty()
      val arabicPhrase = (map["arabicPhrase"] as? String)?.trim().orEmpty()
      if (id.isBlank() || dateKey.isBlank() || phraseKey.isBlank() || arabicPhrase.isBlank()) {
        return@mapNotNull null
      }
      DailyDhikrEntity(
        id = id.take(120),
        dateKey = dateKey.take(16),
        phraseKey = phraseKey.take(64),
        arabicPhrase = arabicPhrase.take(200),
        transliteration = (map["transliteration"] as? String).orEmpty().take(200),
        targetCount = ((map["targetCount"] as? Number)?.toInt() ?: 33).coerceAtLeast(0),
        count = ((map["count"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
        sortOrder = (map["sortOrder"] as? Number)?.toInt() ?: 0,
        updatedAtMillis = (map["updatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
      )
    }

    val parsedBookmarks = rawBookmarks.mapNotNull { map ->
      val surah = (map["surahNumber"] as? Number)?.toInt() ?: return@mapNotNull null
      val ayah = (map["ayahNumber"] as? Number)?.toInt() ?: return@mapNotNull null
      QuranBookmarkEntity(
        key = "${surah}_${ayah}",
        surahNumber = surah.coerceIn(1, 114),
        ayahNumber = ayah.coerceAtLeast(1),
        surahName = (map["surahName"] as? String).orEmpty().ifBlank { "Surah $surah" },
        arabicSnippet = (map["arabicSnippet"] as? String).orEmpty(),
        pageNumber = ((map["pageNumber"] as? Number)?.toInt() ?: 1).coerceIn(1, 604),
        savedAtMillis = (map["savedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
      )
    }

    val parsedNotes = rawNotes.mapNotNull { map ->
      val surah = (map["surahNumber"] as? Number)?.toInt() ?: return@mapNotNull null
      val ayah = (map["ayahNumber"] as? Number)?.toInt() ?: return@mapNotNull null
      val text = (map["noteText"] as? String)?.trim().orEmpty()
      if (text.isBlank()) return@mapNotNull null
      AyahNoteEntity(
        surahNumber = surah.coerceIn(1, 114),
        ayahNumber = ayah.coerceAtLeast(1),
        noteText = text.take(1500),
        updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
      )
    }

    val parsedDuas = rawDuas.mapNotNull { map ->
      val title = (map["title"] as? String)?.trim().orEmpty()
      val content = (map["content"] as? String)?.trim().orEmpty()
      if (content.isBlank()) return@mapNotNull null
      PersonalDuaEntity(
        title = title.ifBlank { content.take(40) }.take(160),
        content = content.take(2000),
        category = (map["category"] as? String)?.trim().orEmpty().ifBlank { "عام" }.take(60),
        isAnswered = map["isAnswered"] as? Boolean ?: false,
        updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
      )
    }

    ParsedCloudBackup(
      deviceLabel = (rawData["deviceLabel"] as? String).orEmpty().take(80),
      settings = parsedSettings,
      worshipLogs = parsedLogs,
      dhikrSessions = parsedDhikr,
      bookmarks = parsedBookmarks,
      streakDays = (rawSummary?.get("streakDays") as? Number)?.toLong()?.coerceAtLeast(0L),
      totalPrayersLogged = (rawSummary?.get("totalPrayersLogged") as? Number)?.toLong()?.coerceAtLeast(0L),
      totalDhikrCount = (rawSummary?.get("totalDhikrCount") as? Number)?.toLong()?.coerceAtLeast(0L),
      lastSurahNumber = (rawSummary?.get("lastSurahNumber") as? Number)?.toInt()?.coerceIn(1, 114),
      lastAyahNumber = (rawSummary?.get("lastAyahNumber") as? Number)?.toInt()?.coerceAtLeast(1),
      lastPageNumber = (rawSummary?.get("lastPageNumber") as? Number)?.toInt()?.coerceIn(1, 604),
      hasNotesField = doc.contains("ayahNotes"),
      hasDuasField = doc.contains("personalDuas"),
      ayahNotes = parsedNotes,
      personalDuas = parsedDuas,
    )
  }

  /**
   * Restores the owner's latest cloud backup into Room & DataStore under the unified
   * backup sync lock so concurrent local/cloud restores cannot conflict.
   */
  suspend fun restoreLatest(context: Context, userId: String): Result<CloudRestoreSummary> =
    withContext(Dispatchers.IO) {
      BackupRepository.withSyncLock {
        val db = getDbOrNull(context)
          ?: return@withSyncLock Result.failure(IllegalStateException("Cloud database not initialized"))
        val path = backupPath(userId)

        try {
          val doc = db.collection("users")
            .document(userId)
            .collection("cloud_backups")
            .document(LATEST_DOC_ID)
            .get()
            .await()

          if (!doc.exists()) {
            return@withSyncLock Result.failure(NoSuchElementException("No cloud backup found"))
          }

          // Validate & parse all fields before mutating Room or DataStore so malformed
          // cloud payloads fail cleanly without leaving partial writes behind.
          val parsed = validateAndParseCloudBackup(doc, userId).getOrElse { error ->
            return@withSyncLock Result.failure(error)
          }

          val localDb = NoorAzanDatabase.getInstance(context)
          val settingsRepo = SettingsRepository(context)

          localDb.withTransaction {
            parsed.worshipLogs.forEach { log ->
              localDb.worshipDao().upsertWorshipLog(log)
            }

            parsed.dhikrSessions.forEach { dhikr ->
              localDb.dailyDhikrDao().upsertDhikr(dhikr)
            }

            parsed.bookmarks.forEach { bookmark ->
              localDb.quranDao().upsertBookmark(bookmark)
            }

            if (parsed.streakDays != null || parsed.totalPrayersLogged != null || parsed.totalDhikrCount != null) {
              val existingProfile = localDb.worshipDao().getProfileOnce() ?: UserProfileEntity()
              localDb.worshipDao().upsertProfile(
                existingProfile.copy(
                  streakDays = parsed.streakDays ?: existingProfile.streakDays,
                  totalPrayersLogged = parsed.totalPrayersLogged ?: existingProfile.totalPrayersLogged,
                  totalDhikrCount = parsed.totalDhikrCount ?: existingProfile.totalDhikrCount,
                  updatedAtMillis = System.currentTimeMillis(),
                ),
              )
            }

            if (parsed.lastSurahNumber != null || parsed.lastAyahNumber != null || parsed.lastPageNumber != null) {
              val existingProgress = localDb.quranDao().getProgressOnce() ?: QuranProgressEntity()
              localDb.quranDao().upsertProgress(
                existingProgress.copy(
                  lastSurahNumber = parsed.lastSurahNumber ?: existingProgress.lastSurahNumber,
                  lastAyahNumber = parsed.lastAyahNumber ?: existingProgress.lastAyahNumber,
                  lastPageNumber = parsed.lastPageNumber ?: existingProgress.lastPageNumber,
                ),
              )
            }

            if (parsed.hasNotesField && parsed.hasDuasField) {
              localDb.unifiedUserContentDao().restoreBackup(parsed.ayahNotes, parsed.personalDuas)
            } else {
              if (parsed.hasNotesField || parsed.ayahNotes.isNotEmpty()) {
                localDb.unifiedUserContentDao().replaceAllNotes(parsed.ayahNotes)
              }
              if (parsed.hasDuasField || parsed.personalDuas.isNotEmpty()) {
                localDb.unifiedUserContentDao().replaceAllDuas(parsed.personalDuas)
              }
            }
          }

          var settingsRestored = false
          parsed.settings?.let { s ->
            s.language?.let { settingsRepo.setLanguage(it) }
            s.themeMode?.let { settingsRepo.setThemeMode(it) }
            s.themePalette?.let { settingsRepo.setThemePalette(it) }
            s.calculationMethod?.let { settingsRepo.setCalculationMethod(it) }
            s.asrJuristic?.let { settingsRepo.setAsrJuristic(it) }
            s.highLatitudeRule?.let { settingsRepo.setHighLatitudeRule(it) }
            s.use24Hour?.let { settingsRepo.setUse24Hour(it) }
            s.isSummerTimeActive?.let { settingsRepo.setSummerTimeActive(it) }
            s.hijriDayAdjustment?.let { settingsRepo.setHijriDayAdjustment(it) }
            s.dailyInspirationEnabled?.let { settingsRepo.setDailyInspirationReminder(it) }
            s.fullScreenAzanEnabled?.let { settingsRepo.setFullScreenAzanEnabled(it) }
            s.fridayKahfReminderEnabled?.let { settingsRepo.setFridayKahfReminderEnabled(it) }
            s.tahajjudReminderEnabled?.let { settingsRepo.setTahajjudReminderEnabled(it) }
            s.homeLayoutConfig?.let { settingsRepo.updateHomeLayoutConfig(it) }
            s.iqamaPreferences?.let { settingsRepo.updateIqamaPreferences(it) }
            s.city?.let { settingsRepo.selectCity(it, fromGps = s.useGpsLocation ?: false) }
            settingsRestored = true
          }

          if (parsed.hasNotesField && parsed.hasDuasField) {
            AyahNotesStore.importFromEntities(context, parsed.ayahNotes)
            PersonalDuaStore.importFromEntities(context, parsed.personalDuas)
          } else {
            if (parsed.hasNotesField || parsed.ayahNotes.isNotEmpty()) {
              AyahNotesStore.importFromEntities(context, parsed.ayahNotes)
            }
            if (parsed.hasDuasField || parsed.personalDuas.isNotEmpty()) {
              PersonalDuaStore.importFromEntities(context, parsed.personalDuas)
            }
          }

          if (settingsRestored) {
            runCatching { PrayerNotificationService.scheduleFromStoredSettings(context) }
          }
          runCatching { NoorAzanWidgetProvider.requestUpdate(context) }

          Result.success(
            CloudRestoreSummary(
              prayerLogsRestored = parsed.worshipLogs.size,
              bookmarksRestored = parsed.bookmarks.size,
              settingsRestored = settingsRestored,
              deviceLabel = parsed.deviceLabel,
              ayahNotesRestored = parsed.ayahNotes.size,
              personalDuasRestored = parsed.personalDuas.size,
            ),
          )
        } catch (ce: CancellationException) {
        val cause = ce.cause
        if (cause is Exception) {
          handleFirestoreError(cause, OperationType.GET, path)
          return@withSyncLock Result.failure(cause)
        }
        throw ce
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, path)
        Result.failure(e)
      }
      }
    }

  /**
   * Permanently deletes the authenticated user's cloud backups, worship logs,
   * and profile document in Firestore to support Google Play account deletion.
   */
  suspend fun deleteAllUserCloudData(context: Context, userId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      if (userId.isBlank()) {
        return@withContext Result.failure(IllegalArgumentException("User ID is required"))
      }
      val db = getDbOrNull(context)
        ?: return@withContext Result.failure(IllegalStateException("Cloud database is unavailable"))
      var lastPath = "users/$userId"
      try {
        val userDoc = db.collection("users").document(userId)

        // 1. Delete cloud backup snapshot(s)
        lastPath = "users/$userId/cloud_backups"
        val backups = userDoc.collection("cloud_backups").get().await()
        backups.documents.forEach { doc ->
          lastPath = doc.reference.path
          doc.reference.delete().await()
        }
        lastPath = "users/$userId/cloud_backups/$LATEST_DOC_ID"
        userDoc.collection("cloud_backups").document(LATEST_DOC_ID).delete().await()

        // 2. Delete synced worship logs if present
        lastPath = "users/$userId/worship_logs"
        val logs = userDoc.collection("worship_logs").get().await()
        logs.documents.forEach { doc ->
          lastPath = doc.reference.path
          doc.reference.delete().await()
        }

        // 3. Delete root user profile document if present
        lastPath = "users/$userId"
        userDoc.delete().await()

        // 4. Clean up collaborative Group Khatmah rooms:
        //    - Delete rooms owned by this user
        //    - Leave rooms joined by this user and release/anonymize their Juz claims
        lastPath = "khatmah_rooms"
        val joinedRooms = db.collection("khatmah_rooms")
          .whereArrayContains("memberUids", userId)
          .get()
          .await()
        joinedRooms.documents.forEach { doc ->
          lastPath = doc.reference.path
          if (doc.getString("ownerId") == userId) {
            doc.reference.delete().await()
          } else {
            db.runTransaction { tx ->
              val fresh = tx.get(doc.reference)
              if (!fresh.exists()) return@runTransaction null
              val currentMembers = (fresh.get("memberUids") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
              if (userId !in currentMembers) return@runTransaction null

              val updatedMembers = currentMembers.filter { it != userId }
              val rawJuz = (fresh.get("juzStatuses") as? Map<*, *>).orEmpty()
              val updatedJuz = LinkedHashMap<String, Map<String, Any>>()
              for ((keyObj, valueObj) in rawJuz) {
                val key = keyObj as? String ?: continue
                val entry = valueObj as? Map<*, *> ?: continue
                val entryUid = entry["uid"] as? String
                if (entryUid == userId) continue
                val cleanEntry = LinkedHashMap<String, Any>()
                for ((ek, ev) in entry) {
                  if (ek is String && ev != null) {
                    cleanEntry[ek] = ev
                  }
                }
                updatedJuz[key] = cleanEntry
              }
              val completedCount = GroupKhatmahRepository.computeCompletedCount(updatedJuz)
              tx.update(
                doc.reference,
                mapOf(
                  "memberUids" to updatedMembers,
                  "juzStatuses" to updatedJuz,
                  "completedCount" to completedCount,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
              null
            }.await()
          }
        }

        Result.success(Unit)
      } catch (ce: CancellationException) {
        val cause = ce.cause
        if (cause is Exception) {
          handleFirestoreError(cause, OperationType.DELETE, lastPath)
          return@withContext Result.failure(cause)
        }
        throw ce
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, lastPath)
        Result.failure(e)
      }
    }
}

