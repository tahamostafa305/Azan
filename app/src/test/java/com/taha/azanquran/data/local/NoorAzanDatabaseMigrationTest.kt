package com.taha.azanquran.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies every sequential Room migration (`11 -> 12 -> 13 -> 14 -> 15 -> 16`)
 * preserves pre-existing rows and creates all new tables, columns, and defaults cleanly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoorAzanDatabaseMigrationTest {

  private lateinit var context: Context
  private lateinit var helper: SupportSQLiteOpenHelper
  private val dbName = "noor_azan_migration_test.db"

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.deleteDatabase(dbName)
  }

  @After
  fun tearDown() {
    if (::helper.isInitialized) {
      runCatching { helper.close() }
    }
    context.deleteDatabase(dbName)
  }

  private fun createV11Database(): SupportSQLiteDatabase {
    val callback = object : SupportSQLiteOpenHelper.Callback(11) {
      override fun onCreate(db: SupportSQLiteDatabase) {
        // Seed the v11 tables modified by migrations 11->16
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `prayer_alarm_configs` (
            `prayerName` TEXT NOT NULL,
            `soundMode` TEXT NOT NULL,
            `enabled` INTEGER NOT NULL,
            `adhanSoundKey` TEXT NOT NULL,
            `reminderOffsetMinutes` INTEGER NOT NULL,
            `preAzanEnabled` INTEGER NOT NULL,
            `preAzanMinutes` INTEGER NOT NULL,
            `iqamaEnabled` INTEGER NOT NULL,
            `iqamaDelayMinutes` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`prayerName`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `saved_mosques` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `neighborhood` TEXT NOT NULL,
            `fajrIqamah` TEXT NOT NULL,
            `dhuhrIqamah` TEXT NOT NULL,
            `asrIqamah` TEXT NOT NULL,
            `maghribIqamah` TEXT NOT NULL,
            `ishaIqamah` TEXT NOT NULL,
            `jumuahTime` TEXT NOT NULL,
            `isPrimary` INTEGER NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `user_profiles` (
            `id` TEXT NOT NULL,
            `displayName` TEXT NOT NULL,
            `preferredMethod` TEXT NOT NULL,
            `streakDays` INTEGER NOT NULL,
            `totalPrayersLogged` INTEGER NOT NULL,
            `totalDhikrCount` INTEGER NOT NULL,
            `unlockedBadgesCsv` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )

        db.execSQL(
          """
          INSERT INTO `prayer_alarm_configs`
            (`prayerName`, `soundMode`, `enabled`, `adhanSoundKey`, `reminderOffsetMinutes`,
             `preAzanEnabled`, `preAzanMinutes`, `iqamaEnabled`, `iqamaDelayMinutes`, `updatedAtMillis`)
          VALUES ('FAJR', 'FULL_ADHAN', 1, 'MAKKAH', 0, 1, 10, 0, 15, 1700000000000)
          """.trimIndent(),
        )
        db.execSQL(
          """
          INSERT INTO `saved_mosques`
            (`name`, `neighborhood`, `fajrIqamah`, `dhuhrIqamah`, `asrIqamah`,
             `maghribIqamah`, `ishaIqamah`, `jumuahTime`, `isPrimary`, `createdAtMillis`)
          VALUES ('Al-Noor Mosque', 'Downtown', '05:15', '12:30', '15:45', '18:10', '19:40', '12:30', 1, 1700000000000)
          """.trimIndent(),
        )
        db.execSQL(
          """
          INSERT INTO `user_profiles`
            (`id`, `displayName`, `preferredMethod`, `streakDays`, `totalPrayersLogged`,
             `totalDhikrCount`, `unlockedBadgesCsv`, `updatedAtMillis`)
          VALUES ('local', 'Taha', 'EGYPTIAN', 5, 25, 330, 'first_prayer', 1700000000000)
          """.trimIndent(),
        )
      }

      override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbName)
      .callback(callback)
      .build()
    helper = FrameworkSQLiteOpenHelperFactory().create(config)
    return helper.writableDatabase
  }

  private fun queryColumnNames(db: SupportSQLiteDatabase, table: String): Set<String> {
    val cols = linkedSetOf<String>()
    db.query("PRAGMA table_info(`$table`)").use { cursor ->
      val nameIdx = cursor.getColumnIndex("name")
      while (cursor.moveToNext()) {
        cols.add(cursor.getString(nameIdx))
      }
    }
    return cols
  }

  private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean {
    db.query(
      "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
      arrayOf(table),
    ).use { cursor ->
      return cursor.moveToFirst()
    }
  }

  @Test
  fun migrate11To16_preservesDataAndAppliesAllSchemaChanges() {
    val db = createV11Database()

    // 11 -> 12
    NoorAzanDatabase.MIGRATION_11_12.migrate(db)
    assertTrue(tableExists(db, "quran_search_history"))
    assertTrue("volume" in queryColumnNames(db, "prayer_alarm_configs"))
    assertTrue("vibrationEnabled" in queryColumnNames(db, "prayer_alarm_configs"))
    assertTrue("latitude" in queryColumnNames(db, "saved_mosques"))
    assertTrue("longitude" in queryColumnNames(db, "saved_mosques"))
    assertTrue("readingStreak" in queryColumnNames(db, "user_profiles"))
    assertTrue("lastReadingDate" in queryColumnNames(db, "user_profiles"))
    assertTrue("totalAyahsRead" in queryColumnNames(db, "user_profiles"))
    assertTrue("unlockedMedals" in queryColumnNames(db, "user_profiles"))

    // Existing row defaults verified
    db.query("SELECT volume, vibrationEnabled FROM prayer_alarm_configs WHERE prayerName='FAJR'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(100, c.getInt(0))
      assertEquals(1, c.getInt(1))
    }
    db.query("SELECT readingStreak, totalAyahsRead, unlockedMedals FROM user_profiles WHERE id='local'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(0, c.getInt(0))
      assertEquals(0, c.getInt(1))
      assertEquals("", c.getString(2))
    }

    // 12 -> 13
    NoorAzanDatabase.MIGRATION_12_13.migrate(db)
    assertTrue("customSoundUri" in queryColumnNames(db, "prayer_alarm_configs"))
    db.query("SELECT customSoundUri FROM prayer_alarm_configs WHERE prayerName='FAJR'").use { c ->
      assertTrue(c.moveToFirst())
      assertNull(c.getString(0))
    }

    // 13 -> 14
    NoorAzanDatabase.MIGRATION_13_14.migrate(db)
    assertTrue(tableExists(db, "ayah_notes"))
    assertTrue(tableExists(db, "personal_duas"))
    assertFalse("isAnswered" in queryColumnNames(db, "personal_duas"))

    db.execSQL(
      """
      INSERT INTO `personal_duas` (`title`, `content`, `category`, `updatedAt`)
      VALUES ('Parents', 'Rabbirhamhuma', 'Family', 1700000001000)
      """.trimIndent(),
    )

    // 14 -> 15
    NoorAzanDatabase.MIGRATION_14_15.migrate(db)
    assertTrue("isAnswered" in queryColumnNames(db, "personal_duas"))
    db.query("SELECT title, isAnswered FROM personal_duas").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("Parents", c.getString(0))
      assertEquals(0, c.getInt(1))
    }

    // 15 -> 16
    NoorAzanDatabase.MIGRATION_15_16.migrate(db)
    assertTrue(tableExists(db, "hifz_progress"))
    val hifzCols = queryColumnNames(db, "hifz_progress")
    assertTrue(
      hifzCols.containsAll(
        listOf(
          "id",
          "surahNumber",
          "surahNameAr",
          "surahNameEn",
          "startAyah",
          "endAyah",
          "reviewStrength",
          "reviewCount",
          "lastReviewedAt",
          "nextReviewAt",
          "createdAt",
        ),
      ),
    )

    // Insert into migrated hifz_progress table to verify column constraints
    db.execSQL(
      """
      INSERT INTO `hifz_progress`
        (`id`, `surahNumber`, `surahNameAr`, `surahNameEn`, `startAyah`, `endAyah`,
         `reviewStrength`, `reviewCount`, `lastReviewedAt`, `nextReviewAt`, `createdAt`)
      VALUES ('1_1_7', 1, 'الفاتحة', 'Al-Fatihah', 1, 7, 3, 2, 1700000000000, 1700086400000, 1700000000000)
      """.trimIndent(),
    )
    db.query("SELECT surahNumber, endAyah, reviewStrength FROM hifz_progress WHERE id='1_1_7'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
      assertEquals(7, c.getInt(1))
      assertEquals(3, c.getInt(2))
    }
  }
}
