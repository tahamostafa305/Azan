package com.taha.azanquran.domain.quran

import com.taha.azanquran.data.local.HifzProgressEntity
import com.taha.azanquran.data.local.HifzSpacedRepetition

enum class SurahHifzStatus {
  NOT_STARTED,
  IN_PROGRESS,
  DUE_REVIEW,
  MASTERED,
}

data class SurahHifzCell(
  val surahNumber: Int,
  val nameAr: String,
  val nameEn: String,
  val totalAyahs: Int,
  val memorizedAyahs: Int,
  val status: SurahHifzStatus,
) {
  val coverageFraction: Float
    get() = if (totalAyahs <= 0) {
      0f
    } else {
      (memorizedAyahs.toFloat() / totalAyahs.toFloat()).coerceIn(0f, 1f)
    }
}

data class JuzHifzCell(
  val juzNumber: Int,
  val nameAr: String,
  val nameEn: String,
  val totalSurahs: Int,
  val memorizedSurahs: Int,
  val averageCoverage: Float,
  val status: SurahHifzStatus,
)

data class HifzVisualMapSummary(
  val surahCells: List<SurahHifzCell>,
  val juzCells: List<JuzHifzCell>,
  val totalMemorizedAyahs: Int,
  val totalQuranAyahs: Int,
  val masteredSurahsCount: Int,
  val inProgressSurahsCount: Int,
  val dueSurahsCount: Int,
) {
  val overallPercent: Int
    get() = if (totalQuranAyahs <= 0) {
      0
    } else {
      ((totalMemorizedAyahs * 100.0) / totalQuranAyahs.toDouble()).toInt().coerceIn(0, 100)
    }
}

object HifzVisualMapCalculator {

  fun compute(
    entries: List<HifzProgressEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): HifzVisualMapSummary {
    val entriesBySurah = entries.groupBy { it.surahNumber }

    val surahCells = QuranCatalog.allSurahsMeta.map { surah ->
      val surahEntries = entriesBySurah[surah.number].orEmpty()
      val coveredAyahs = HashSet<Int>()
      for (entry in surahEntries) {
        val rawStart = minOf(entry.startAyah, entry.endAyah)
        val rawEnd = maxOf(entry.startAyah, entry.endAyah)
        val clampedStart = rawStart.coerceIn(1, surah.ayahCount)
        val clampedEnd = rawEnd.coerceIn(clampedStart, surah.ayahCount)
        for (ayah in clampedStart..clampedEnd) {
          coveredAyahs.add(ayah)
        }
      }
      val memorizedAyahs = coveredAyahs.size
      val status = when {
        memorizedAyahs == 0 -> SurahHifzStatus.NOT_STARTED
        surahEntries.any { HifzSpacedRepetition.isDue(it, nowMillis) } -> SurahHifzStatus.DUE_REVIEW
        memorizedAyahs >= surah.ayahCount && surahEntries.all { it.reviewStrength >= 2 } ->
          SurahHifzStatus.MASTERED
        else -> SurahHifzStatus.IN_PROGRESS
      }
      SurahHifzCell(
        surahNumber = surah.number,
        nameAr = surah.arabicName,
        nameEn = surah.englishName,
        totalAyahs = surah.ayahCount,
        memorizedAyahs = memorizedAyahs,
        status = status,
      )
    }

    val surahCellByNumber = surahCells.associateBy { it.surahNumber }
    val juzIndex = QuranCatalog.juzIndex
    val juzCells = juzIndex.mapIndexed { idx, juz ->
      val startSurah = juz.startSurah
      val endSurah = if (idx + 1 < juzIndex.size) {
        val nextJuz = juzIndex[idx + 1]
        if (nextJuz.startAyah <= 1) {
          (nextJuz.startSurah - 1).coerceAtLeast(startSurah)
        } else {
          nextJuz.startSurah.coerceAtLeast(startSurah)
        }
      } else {
        114
      }

      val cellsInJuz = (startSurah..endSurah).mapNotNull { surahCellByNumber[it] }
      val totalSurahs = cellsInJuz.size
      val memorizedSurahs = cellsInJuz.count { it.memorizedAyahs >= it.totalAyahs && it.totalAyahs > 0 }
      val averageCoverage = if (cellsInJuz.isEmpty()) {
        0f
      } else {
        (cellsInJuz.sumOf { it.coverageFraction.toDouble() } / cellsInJuz.size.toDouble())
          .toFloat()
          .coerceIn(0f, 1f)
      }
      val juzStatus = when {
        cellsInJuz.all { it.status == SurahHifzStatus.NOT_STARTED } -> SurahHifzStatus.NOT_STARTED
        cellsInJuz.any { it.status == SurahHifzStatus.DUE_REVIEW } -> SurahHifzStatus.DUE_REVIEW
        cellsInJuz.all { it.status == SurahHifzStatus.MASTERED } -> SurahHifzStatus.MASTERED
        else -> SurahHifzStatus.IN_PROGRESS
      }

      JuzHifzCell(
        juzNumber = juz.juzNumber,
        nameAr = juz.arabicName,
        nameEn = juz.englishName,
        totalSurahs = totalSurahs,
        memorizedSurahs = memorizedSurahs,
        averageCoverage = averageCoverage,
        status = juzStatus,
      )
    }

    return HifzVisualMapSummary(
      surahCells = surahCells,
      juzCells = juzCells,
      totalMemorizedAyahs = surahCells.sumOf { it.memorizedAyahs },
      totalQuranAyahs = surahCells.sumOf { it.totalAyahs },
      masteredSurahsCount = surahCells.count { it.status == SurahHifzStatus.MASTERED },
      inProgressSurahsCount = surahCells.count { it.status == SurahHifzStatus.IN_PROGRESS },
      dueSurahsCount = surahCells.count { it.status == SurahHifzStatus.DUE_REVIEW },
    )
  }
}
