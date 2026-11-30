package com.taha.azanquran.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.taha.azanquran.BuildConfig

@Database(
  entities = [
    OfflineScheduleEntity::class,
    SavedCityEntity::class,
    UserProfileEntity::class,
    WorshipLogEntity::class,
    QuranSurahEntity::class,
    QuranAyahEntity::class,
    QuranBookmarkEntity::class,
    QuranProgressEntity::class,
    QuranSearchAyahEntity::class,
    QuranSearchFtsEntity::class,
    QuranSearchHistoryEntity::class,
    DownloadedSurahAudioEntity::class,
    PrayerSettingsEntity::class,
    PrayerAlarmConfigEntity::class,
    DailyDhikrEntity::class,
    FastingLogEntity::class,
    KhatmahPlanEntity::class,
    QadaProgressEntity::class,
    SavedMosqueEntity::class,
    CustomHijriEventEntity::class,
    AyahNoteEntity::class,
    PersonalDuaEntity::class,
    HifzProgressEntity::class,
  ],
  version = 16,
  exportSchema = true,
)
@TypeConverters(PrayerSettingsConverters::class)
abstract class NoorAzanDatabase : RoomDatabase() {
  abstract fun offlineScheduleDao(): OfflineScheduleDao
  abstract fun worshipDao(): WorshipDao
  abstract fun quranDao(): QuranDao
  abstract fun prayerSettingsDao(): PrayerSettingsDao
  abstract fun dailyDhikrDao(): DailyDhikrDao
  abstract fun fastingDao(): FastingDao
  abstract fun islamicToolsDao(): IslamicToolsDao
  abstract fun unifiedUserContentDao(): UnifiedUserContentDao
  abstract fun hifzProgressDao(): HifzProgressDao

  companion object {
    val MIGRATION_11_12 = object : Migration(11, 12) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `quran_search_history` (
            `query` TEXT NOT NULL,
            `timestamp` INTEGER NOT NULL,
            PRIMARY KEY(`query`)
          )
          """.trimIndent()
        )
        db.execSQL(
          "ALTER TABLE `prayer_alarm_configs` ADD COLUMN `volume` INTEGER NOT NULL DEFAULT 100"
        )
        db.execSQL(
          "ALTER TABLE `prayer_alarm_configs` ADD COLUMN `vibrationEnabled` INTEGER NOT NULL DEFAULT 1"
        )
        db.execSQL(
          "ALTER TABLE `saved_mosques` ADD COLUMN `latitude` REAL"
        )
        db.execSQL(
          "ALTER TABLE `saved_mosques` ADD COLUMN `longitude` REAL"
        )
        db.execSQL(
          "ALTER TABLE `user_profiles` ADD COLUMN `readingStreak` INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
          "ALTER TABLE `user_profiles` ADD COLUMN `lastReadingDate` INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
          "ALTER TABLE `user_profiles` ADD COLUMN `totalAyahsRead` INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
          "ALTER TABLE `user_profiles` ADD COLUMN `unlockedMedals` TEXT NOT NULL DEFAULT ''"
        )
      }
    }

    val MIGRATION_12_13 = object : Migration(12, 13) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE `prayer_alarm_configs` ADD COLUMN `customSoundUri` TEXT"
        )
      }
    }

    val MIGRATION_13_14 = object : Migration(13, 14) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `ayah_notes` (
            `surahNumber` INTEGER NOT NULL,
            `ayahNumber` INTEGER NOT NULL,
            `noteText` TEXT NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            PRIMARY KEY(`surahNumber`, `ayahNumber`)
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `personal_duas` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `title` TEXT NOT NULL,
            `content` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `updatedAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    val MIGRATION_14_15 = object : Migration(14, 15) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE `personal_duas` ADD COLUMN `isAnswered` INTEGER NOT NULL DEFAULT 0"
        )
      }
    }

    val MIGRATION_15_16 = object : Migration(15, 16) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `hifz_progress` (
            `id` TEXT NOT NULL,
            `surahNumber` INTEGER NOT NULL,
            `surahNameAr` TEXT NOT NULL,
            `surahNameEn` TEXT NOT NULL,
            `startAyah` INTEGER NOT NULL,
            `endAyah` INTEGER NOT NULL,
            `reviewStrength` INTEGER NOT NULL,
            `reviewCount` INTEGER NOT NULL,
            `lastReviewedAt` INTEGER NOT NULL,
            `nextReviewAt` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    @Volatile
    private var INSTANCE: NoorAzanDatabase? = null

    fun getInstance(context: Context): NoorAzanDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          NoorAzanDatabase::class.java,
          "noor_azan_offline.db",
        )
          .addMigrations(
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
          )
          .apply {
            if (BuildConfig.DEBUG) {
              fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
              fallbackToDestructiveMigration(dropAllTables = false)
            }
          }
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
