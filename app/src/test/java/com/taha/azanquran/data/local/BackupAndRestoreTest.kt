package com.taha.azanquran.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies local JSON and ZIP backup export & restore integrity via [BackupRepository],
 * including settings, Quran bookmarks, worship logs, Ayah notes, and malformed input rejection.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupAndRestoreTest {

  private lateinit var context: Context
  private lateinit var db: NoorAzanDatabase
  private lateinit var settingsRepo: SettingsRepository
  private lateinit var backupRepo: BackupRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = NoorAzanDatabase.getInstance(context)
    settingsRepo = SettingsRepository(context)
    backupRepo = BackupRepository(context)
  }

  @Test
  fun jsonExportAndRestore_roundTripsSettingsBookmarksAndNotes() = runBlocking {
    settingsRepo.ensureDefaultsSeeded()
    settingsRepo.setLanguage(AppLanguage.AR)
    settingsRepo.setCalculationMethod(CalculationMethod.TEHRAN)
    settingsRepo.setUse24Hour(true)

    db.quranDao().upsertBookmark(
      QuranBookmarkEntity(
        key = "2_255",
        surahNumber = 2,
        ayahNumber = 255,
        surahName = "Al-Baqarah",
        arabicSnippet = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ",
        pageNumber = 42,
      )
    )
    db.unifiedUserContentDao().upsertNote(
      AyahNoteEntity(
        surahNumber = 2,
        ayahNumber = 255,
        noteText = "Ayat al-Kursi reflection",
        updatedAt = 1_760_000_000_000L,
      )
    )

    val exportedJson = backupRepo.exportToJsonString()
    assertTrue(exportedJson.contains("taha_azan_backup_v2"))
    assertTrue(exportedJson.contains("TEHRAN"))
    assertTrue(exportedJson.contains("Ayat al-Kursi reflection"))

    // Mutate state before restore to prove restore genuinely restores exported data
    settingsRepo.setLanguage(AppLanguage.EN)
    settingsRepo.setCalculationMethod(CalculationMethod.MWL)
    db.quranDao().deleteBookmark("2_255")
    db.unifiedUserContentDao().replaceAllNotes(emptyList())

    val restoreResult = backupRepo.importFromJsonString(exportedJson)
    assertTrue("JSON restore should succeed: ${restoreResult.exceptionOrNull()}", restoreResult.isSuccess)
    val summary = restoreResult.getOrThrow()
    assertTrue(summary.bookmarksRestored >= 1)
    assertTrue(summary.notesRestored >= 1)

    val restoredSettings = settingsRepo.settingsFlow.first()
    assertEquals(AppLanguage.AR, restoredSettings.language)
    assertEquals(CalculationMethod.TEHRAN, restoredSettings.calculationMethod)
    assertTrue(restoredSettings.use24Hour)
    val restoredNotes = db.unifiedUserContentDao().getAllNotesSnapshot()
    assertTrue(restoredNotes.any { it.surahNumber == 2 && it.ayahNumber == 255 })
  }

  @Test
  fun zipBackupAndRestore_createsValidArchiveAndRestoresCleanly() = runBlocking {
    settingsRepo.ensureDefaultsSeeded()
    settingsRepo.setCalculationMethod(CalculationMethod.SINGAPORE)

    val zipPath = backupRepo.createBackup()
    assertNotNull("Expected backup ZIP path", zipPath)
    val zipFile = File(zipPath!!)
    assertTrue(zipFile.exists() && zipFile.length() > 0L)

    settingsRepo.setCalculationMethod(CalculationMethod.EGYPT)
    val restored = backupRepo.restoreBackup(zipFile)
    assertTrue("ZIP restore should succeed: ${restored.exceptionOrNull()}", restored.isSuccess)
    assertEquals(CalculationMethod.SINGAPORE, settingsRepo.settingsFlow.first().calculationMethod)
  }

  @Test
  fun importFromJsonString_rejectsMalformedOrUnknownBackupFormat() = runBlocking {
    val badFormat = backupRepo.importFromJsonString("""{"format":"unknown_v99"}""")
    assertTrue(badFormat.isFailure)

    val malformed = backupRepo.importFromJsonString("not-valid-json")
    assertTrue(malformed.isFailure)
  }

  @Test
  fun restoreBackup_rejectsZipExceedingMaxEntryCount(): Unit = runBlocking {
    val zipFile = File(context.cacheDir, "too_many_entries.zip")
    try {
      ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
        repeat(BackupRepository.MAX_ZIP_ENTRIES + 1) { idx ->
          zos.putNextEntry(ZipEntry("entry_$idx.json"))
          zos.write("{}".toByteArray())
          zos.closeEntry()
        }
      }

      val result = backupRepo.restoreBackup(zipFile)
      assertTrue("ZIP exceeding max entry count must fail", result.isFailure)
    } finally {
      zipFile.delete()
    }
  }

  @Test
  fun restoreBackup_rejectsZipExceedingCumulativeByteLimit(): Unit = runBlocking {
    val zipFile = File(context.cacheDir, "cumulative_bomb.zip")
    try {
      // Two whitelisted entries each 8 MB (under 10 MB per-entry limit, over 15 MB total cap)
      val eightMbPadding = ByteArray(8 * 1024 * 1024) { ' '.code.toByte() }
      ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
        zos.putNextEntry(ZipEntry("prayer_settings.json"))
        zos.write(eightMbPadding)
        zos.closeEntry()

        zos.putNextEntry(ZipEntry("search_history.json"))
        zos.write(eightMbPadding)
        zos.closeEntry()
      }

      val result = backupRepo.restoreBackup(zipFile)
      assertTrue("ZIP exceeding cumulative decompressed byte cap must fail", result.isFailure)
    } finally {
      zipFile.delete()
    }
  }

  @Test
  fun restoreBackup_rejectsUnsafeCustomSoundUriSchemes(): Unit = runBlocking {
    val zipFile = File(context.cacheDir, "alarm_uris.zip")
    try {
      val alarmsJson = """
        [
          {
            "prayerName": "FAJR",
            "soundMode": "FULL_AZAN",
            "enabled": true,
            "adhanSoundKey": "nasser_qatami",
            "customSoundUri": "file:///etc/passwd",
            "volume": 80
          },
          {
            "prayerName": "DHUHR",
            "soundMode": "FULL_AZAN",
            "enabled": true,
            "adhanSoundKey": "nasser_qatami",
            "customSoundUri": "content://media/external/audio/media/42",
            "volume": 90
          },
          {
            "prayerName": "ASR",
            "soundMode": "FULL_AZAN",
            "enabled": true,
            "adhanSoundKey": "nasser_qatami",
            "customSoundUri": "android.resource://com.taha.azanquran/raw/azan",
            "volume": 100
          }
        ]
      """.trimIndent()
      ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
        zos.putNextEntry(ZipEntry("prayer_alarm_configs.json"))
        zos.write(alarmsJson.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
      }

      val result = backupRepo.restoreBackup(zipFile)
      assertTrue("Restore should succeed while stripping unsafe URIs: ${result.exceptionOrNull()}", result.isSuccess)

      val configs = db.prayerSettingsDao().getAlarmConfigsOnce().associateBy { it.prayerName }
      assertNull("file:// URI must be rejected", configs["FAJR"]?.customSoundUri)
      assertEquals(
        "content:// URI must be preserved",
        "content://media/external/audio/media/42",
        configs["DHUHR"]?.customSoundUri,
      )
      assertEquals(
        "android.resource:// URI must be preserved",
        "android.resource://com.taha.azanquran/raw/azan",
        configs["ASR"]?.customSoundUri,
      )
      assertNull(BackupRepository.sanitizeCustomSoundUri("https://evil.example/a.mp3"))
      assertNull(BackupRepository.sanitizeCustomSoundUri("javascript:alert(1)"))
    } finally {
      zipFile.delete()
    }
  }

  @Test
  fun backupsDirectory_usesInternalStorageWhileListingLegacyExternalBackups() {
    val dir = backupRepo.backupsDirectory()
    assertEquals(File(context.filesDir, "backups").absolutePath, dir.absolutePath)

    val legacyDir = context.getExternalFilesDir("backups")
    if (legacyDir != null) {
      legacyDir.mkdirs()
      val legacyZip = File(legacyDir, "legacy_backup.zip")
      legacyZip.writeBytes(byteArrayOf(0x50, 0x4B, 0x05, 0x06))
      try {
        val listed = backupRepo.listLocalBackups()
        assertTrue(
          "listLocalBackups should include legacy external backup",
          listed.any { it.absolutePath == legacyZip.absolutePath },
        )
      } finally {
        legacyZip.delete()
      }
    }
  }
}
