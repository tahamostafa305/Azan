package com.taha.azanquran.data.local

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "quran_surahs")
data class QuranSurahEntity(
  @PrimaryKey val number: Int,
  val arabicName: String,
  val englishName: String,
  val englishTranslation: String,
  val revelationType: String,
  val ayahCount: Int,
)

@Entity(tableName = "quran_ayahs")
data class QuranAyahEntity(
  @PrimaryKey val key: String, // "{surahNumber}_{numberInSurah}_{translationEdition}_{reciterId}"
  val surahNumber: Int,
  val globalNumber: Int,
  val numberInSurah: Int,
  val arabicText: String,
  val translationText: String,
  val audioUrl: String,
  val translationEdition: String,
  val reciterId: String,
  val juz: Int,
  val page: Int,
  val hizbQuarter: Int = 1,
)

@Entity(tableName = "quran_bookmarks")
data class QuranBookmarkEntity(
  @PrimaryKey val key: String, // "{surahNumber}_{ayahNumber}"
  val surahNumber: Int,
  val ayahNumber: Int,
  val surahName: String,
  val arabicSnippet: String,
  val savedAtMillis: Long = System.currentTimeMillis(),
  val pageNumber: Int = 1,
)

@Entity(tableName = "quran_progress")
data class QuranProgressEntity(
  @PrimaryKey val id: String = "default",
  val lastSurahNumber: Int = 1,
  val lastAyahNumber: Int = 1,
  val lastSurahName: String = "Al-Faatiha",
  val preferredReciterId: String = "ar.alafasy",
  val arabicFontSizeSp: Float = 26f,
  val lastPageNumber: Int = 1,
)

@Entity(
  tableName = "quran_search_index",
  indices = [
    Index(value = ["surahNumber"]),
    Index(value = ["juz"]),
    Index(value = ["page"]),
  ],
)
data class QuranSearchAyahEntity(
  @PrimaryKey val globalNumber: Int,
  val surahNumber: Int,
  val numberInSurah: Int,
  val juz: Int,
  val page: Int,
  val surahArabicName: String,
  val surahEnglishName: String,
  val arabicText: String,
  val normalizedText: String,
)

@Fts4(contentEntity = QuranSearchAyahEntity::class)
@Entity(tableName = "quran_search_fts")
data class QuranSearchFtsEntity(
  val normalizedText: String,
  val surahEnglishName: String,
)

@Entity(
  tableName = "quran_downloaded_audio",
  indices = [Index(value = ["reciterId", "surahNumber"])],
)
data class DownloadedSurahAudioEntity(
  @PrimaryKey val key: String, // "{reciterId}_{surahNumber}"
  val reciterId: String,
  val surahNumber: Int,
  val totalAyahs: Int,
  val downloadedAyahs: Int,
  val totalBytes: Long,
  val isComplete: Boolean,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "khatmah_plans")
data class KhatmahPlanEntity(
  @PrimaryKey val id: String = "default",
  val dailyGoalPages: Int = 4,
  val currentPage: Int = 1,
  val highestPageReached: Int = 1,
  val todayPagesRead: Int = 0,
  val lastReadDateKey: String = "",
  val totalKhatmahsCompleted: Int = 0,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quran_search_history")
data class QuranSearchHistoryEntity(
  @PrimaryKey val query: String,
  val timestamp: Long = System.currentTimeMillis(),
)
