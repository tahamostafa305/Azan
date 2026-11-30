package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

enum class HifzMaskMode {
  OFF,
  FULL_AYAH,
  PROGRESSIVE_WORDS,
}

data class HifzWordToken(
  val index: Int,
  val word: String,
  val isRevealed: Boolean,
)

@Entity(tableName = "hifz_progress")
data class HifzProgressEntity(
  @PrimaryKey val id: String,
  val surahNumber: Int,
  val surahNameAr: String,
  val surahNameEn: String,
  val startAyah: Int,
  val endAyah: Int,
  val reviewStrength: Int = 0, // 0 -> 1d, 1 -> 3d, 2 -> 7d, 3 -> 14d, 4 -> 30d
  val reviewCount: Int = 0,
  val lastReviewedAt: Long = System.currentTimeMillis(),
  val nextReviewAt: Long = System.currentTimeMillis() + HifzSpacedRepetition.DAY_MILLIS,
  val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Pure spaced-repetition and text-masking logic for Quran Hifz memorization & self-testing.
 * Review intervals follow the 1d -> 3d -> 7d -> 14d -> 30d schedule.
 */
object HifzSpacedRepetition {
  const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L
  val INTERVAL_DAYS: List<Int> = listOf(1, 3, 7, 14, 30)

  fun rangeId(surahNumber: Int, startAyah: Int, endAyah: Int): String {
    val s = minOf(startAyah, endAyah).coerceAtLeast(1)
    val e = maxOf(startAyah, endAyah).coerceAtLeast(s)
    return "${surahNumber}_${s}_${e}"
  }

  fun intervalDaysForStrength(strength: Int): Int {
    val clamped = strength.coerceIn(0, INTERVAL_DAYS.lastIndex)
    return INTERVAL_DAYS[clamped]
  }

  fun intervalLabel(strength: Int, isArabic: Boolean): String {
    val days = intervalDaysForStrength(strength)
    return if (isArabic) "${days} يوم" else "${days}d"
  }

  /**
   * Computes the next (reviewStrength, nextReviewAtMillis) after a self-test review.
   * Passing advances strength up to the 30-day ceiling; needing another pass resets strength
   * back to 0 (1 day) for immediate reinforcement.
   */
  fun computeNextReview(
    currentStrength: Int,
    rememberedWell: Boolean,
    nowMillis: Long,
  ): Pair<Int, Long> {
    val nextStrength = if (rememberedWell) {
      (currentStrength + 1).coerceIn(0, INTERVAL_DAYS.lastIndex)
    } else {
      0
    }
    val nextDays = intervalDaysForStrength(nextStrength)
    return nextStrength to (nowMillis + nextDays * DAY_MILLIS)
  }

  fun createInitialEntry(
    surahNumber: Int,
    surahNameAr: String,
    surahNameEn: String,
    startAyah: Int,
    endAyah: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): HifzProgressEntity {
    val safeStart = minOf(startAyah, endAyah).coerceAtLeast(1)
    val safeEnd = maxOf(startAyah, endAyah).coerceAtLeast(safeStart)
    return HifzProgressEntity(
      id = rangeId(surahNumber, safeStart, safeEnd),
      surahNumber = surahNumber,
      surahNameAr = surahNameAr,
      surahNameEn = surahNameEn,
      startAyah = safeStart,
      endAyah = safeEnd,
      reviewStrength = 0,
      reviewCount = 0,
      lastReviewedAt = nowMillis,
      nextReviewAt = nowMillis + INTERVAL_DAYS.first() * DAY_MILLIS,
      createdAt = nowMillis,
    )
  }

  fun applyReview(
    entry: HifzProgressEntity,
    rememberedWell: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): HifzProgressEntity {
    val (nextStrength, nextReviewAt) = computeNextReview(
      currentStrength = entry.reviewStrength,
      rememberedWell = rememberedWell,
      nowMillis = nowMillis,
    )
    return entry.copy(
      reviewStrength = nextStrength,
      reviewCount = entry.reviewCount + 1,
      lastReviewedAt = nowMillis,
      nextReviewAt = nextReviewAt,
    )
  }

  fun isDue(entry: HifzProgressEntity, nowMillis: Long): Boolean =
    entry.nextReviewAt <= nowMillis

  /**
   * Splits an Ayah into interactive tokens for self-test masking.
   * In [HifzMaskMode.PROGRESSIVE_WORDS], the first word stays visible as a prompt anchor
   * while subsequent words remain hidden until individually tapped.
   */
  fun tokenizeForSelfTest(
    arabicText: String,
    maskMode: HifzMaskMode,
    revealedIndices: Set<Int>,
    isFullAyahRevealed: Boolean,
  ): List<HifzWordToken> {
    val words = arabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return words.mapIndexed { idx, token ->
      val revealed = when (maskMode) {
        HifzMaskMode.OFF -> true
        HifzMaskMode.FULL_AYAH -> isFullAyahRevealed || idx in revealedIndices
        HifzMaskMode.PROGRESSIVE_WORDS -> idx == 0 || isFullAyahRevealed || idx in revealedIndices
      }
      HifzWordToken(index = idx, word = token, isRevealed = revealed)
    }
  }
}

@Dao
interface HifzProgressDao {
  @Query("SELECT * FROM hifz_progress ORDER BY nextReviewAt ASC, surahNumber ASC")
  fun observeAll(): Flow<List<HifzProgressEntity>>

  @Query("SELECT * FROM hifz_progress WHERE nextReviewAt <= :nowMillis ORDER BY nextReviewAt ASC")
  fun observeDueForReview(nowMillis: Long): Flow<List<HifzProgressEntity>>

  @Query("SELECT * FROM hifz_progress ORDER BY nextReviewAt ASC")
  suspend fun getAllOnce(): List<HifzProgressEntity>

  @Query("SELECT * FROM hifz_progress WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): HifzProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: HifzProgressEntity)

  @Query("DELETE FROM hifz_progress WHERE id = :id")
  suspend fun deleteById(id: String)
}
