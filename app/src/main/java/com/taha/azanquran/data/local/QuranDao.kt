package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
  @Query("SELECT * FROM quran_surahs ORDER BY number ASC")
  fun observeSurahs(): Flow<List<QuranSurahEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSurahs(surahs: List<QuranSurahEntity>)

  @Query(
    "SELECT * FROM quran_ayahs WHERE surahNumber = :surahNumber AND translationEdition = :translationEdition AND reciterId = :reciterId ORDER BY numberInSurah ASC"
  )
  suspend fun getCachedAyahs(
    surahNumber: Int,
    translationEdition: String,
    reciterId: String,
  ): List<QuranAyahEntity>

  @Query(
    "SELECT * FROM quran_ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC"
  )
  suspend fun getAnyCachedAyahsForSurah(surahNumber: Int): List<QuranAyahEntity>

  @Query("SELECT COUNT(DISTINCT surahNumber) FROM quran_ayahs")
  fun observeCachedSurahCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAyahs(ayahs: List<QuranAyahEntity>)

  @Query("DELETE FROM quran_ayahs")
  suspend fun clearCachedAyahs()

  @Query("SELECT * FROM quran_bookmarks ORDER BY savedAtMillis DESC")
  fun observeBookmarks(): Flow<List<QuranBookmarkEntity>>

  @Query("SELECT * FROM quran_bookmarks WHERE `key` = :key LIMIT 1")
  suspend fun getBookmark(key: String): QuranBookmarkEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBookmark(bookmark: QuranBookmarkEntity)

  @Query("DELETE FROM quran_bookmarks WHERE `key` = :key")
  suspend fun deleteBookmark(key: String)

  @Query("SELECT * FROM quran_progress WHERE id = 'default' LIMIT 1")
  fun observeProgress(): Flow<QuranProgressEntity?>

  @Query("SELECT * FROM quran_progress WHERE id = 'default' LIMIT 1")
  suspend fun getProgressOnce(): QuranProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProgress(progress: QuranProgressEntity)

  @Query("SELECT COUNT(*) FROM quran_search_index")
  suspend fun countSearchIndex(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSearchIndex(items: List<QuranSearchAyahEntity>)

  @Query("DELETE FROM quran_search_index")
  suspend fun clearSearchIndex()

  @Query(
    """
    SELECT quran_search_index.* FROM quran_search_index
    JOIN quran_search_fts ON quran_search_index.rowid = quran_search_fts.rowid
    WHERE quran_search_fts MATCH :ftsQuery
      AND (:surahFilter <= 0 OR quran_search_index.surahNumber = :surahFilter)
      AND (:juzFilter <= 0 OR quran_search_index.juz = :juzFilter)
    ORDER BY quran_search_index.globalNumber ASC
    LIMIT :limit
    """
  )
  suspend fun searchAyahsFts(
    ftsQuery: String,
    limit: Int = 60,
    surahFilter: Int = 0,
    juzFilter: Int = 0,
  ): List<QuranSearchAyahEntity>

  @Query(
    """
    SELECT COUNT(*) FROM quran_search_index
    JOIN quran_search_fts ON quran_search_index.rowid = quran_search_fts.rowid
    WHERE quran_search_fts MATCH :ftsQuery
      AND (:surahFilter <= 0 OR quran_search_index.surahNumber = :surahFilter)
      AND (:juzFilter <= 0 OR quran_search_index.juz = :juzFilter)
    """
  )
  suspend fun countAyahsFts(
    ftsQuery: String,
    surahFilter: Int = 0,
    juzFilter: Int = 0,
  ): Int

  @Query(
    """
    SELECT * FROM quran_search_index
    WHERE normalizedText LIKE '%' || :normalizedQuery || '%'
      AND (:surahFilter <= 0 OR surahNumber = :surahFilter)
      AND (:juzFilter <= 0 OR juz = :juzFilter)
    ORDER BY globalNumber ASC
    LIMIT :limit
    """
  )
  suspend fun searchAyahsSubstring(
    normalizedQuery: String,
    limit: Int = 60,
    surahFilter: Int = 0,
    juzFilter: Int = 0,
  ): List<QuranSearchAyahEntity>

  @Query(
    """
    SELECT COUNT(*) FROM quran_search_index
    WHERE normalizedText LIKE '%' || :normalizedQuery || '%'
      AND (:surahFilter <= 0 OR surahNumber = :surahFilter)
      AND (:juzFilter <= 0 OR juz = :juzFilter)
    """
  )
  suspend fun countAyahsSubstring(
    normalizedQuery: String,
    surahFilter: Int = 0,
    juzFilter: Int = 0,
  ): Int

  @Query("SELECT * FROM quran_downloaded_audio WHERE reciterId = :reciterId ORDER BY surahNumber ASC")
  fun observeDownloadedAudioForReciter(reciterId: String): Flow<List<DownloadedSurahAudioEntity>>

  @Query("SELECT * FROM quran_downloaded_audio ORDER BY updatedAtMillis DESC")
  fun observeAllDownloadedAudio(): Flow<List<DownloadedSurahAudioEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownloadedSurahAudio(item: DownloadedSurahAudioEntity)

  @Query("DELETE FROM quran_downloaded_audio WHERE `key` = :key")
  suspend fun deleteDownloadedSurahAudio(key: String)

  @Query("SELECT * FROM khatmah_plans WHERE id = 'default' LIMIT 1")
  fun observeKhatmahPlan(): Flow<KhatmahPlanEntity?>

  @Query("SELECT * FROM khatmah_plans WHERE id = 'default' LIMIT 1")
  suspend fun getKhatmahPlanOnce(): KhatmahPlanEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertKhatmahPlan(plan: KhatmahPlanEntity)

  @Query("SELECT * FROM quran_search_history ORDER BY timestamp DESC LIMIT 20")
  fun observeSearchHistory(): Flow<List<QuranSearchHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSearchQuery(query: QuranSearchHistoryEntity)

  @Query("DELETE FROM quran_search_history WHERE query = :query")
  suspend fun deleteSearchQuery(query: String)
}
