package com.taha.azanquran.domain.quran

import com.taha.azanquran.domain.model.QuranAyah
import kotlin.math.abs
import kotlin.math.roundToInt

data class RecitationMatchResult(
  val matchedAyahKeys: Set<String> = emptySet(),
  val bestAyahKey: String? = null,
  val matchedSpokenWords: Int = 0,
  val totalSpokenWords: Int = 0,
  val accuracyPercent: Int = 0,
) {
  companion object {
    val EMPTY = RecitationMatchResult()
  }
}

private data class NormalizedToken(
  val base: String,
  val expanded: String,
)

/**
 * Matches spoken Arabic recitation transcripts against Quran Ayahs using diacritic-insensitive
 * and Uthmani dagger-alef-normalized Arabic matching via [ArabicSearchNormalizer].
 */
object RecitationMatchHelper {

  fun matchTranscriptToPage(
    spokenTranscript: String,
    pageAyahs: List<Pair<Int, QuranAyah>>,
  ): RecitationMatchResult {
    val spokenTokens = tokenize(spokenTranscript)
    if (spokenTokens.isEmpty() || pageAyahs.isEmpty()) {
      return RecitationMatchResult.EMPTY
    }

    val matchedKeys = LinkedHashSet<String>()
    var bestKey: String? = null
    var bestAyahCoverage = 0f
    val matchedSpokenIndices = BooleanArray(spokenTokens.size)

    for ((surahNum, ayah) in pageAyahs) {
      val ayahTokens = tokenize(ayah.arabicText)
      if (ayahTokens.isEmpty()) continue

      val alignment = findBestSequentialAlignment(spokenTokens, ayahTokens)
      val ayahHits = alignment.size
      val coverage = ayahHits.toFloat() / ayahTokens.size.toFloat()
      val passesThreshold = when {
        ayahTokens.size <= 2 -> ayahHits >= ayahTokens.size
        else -> ayahHits >= 2 && coverage >= 0.35f
      }

      val key = "${surahNum}_${ayah.numberInSurah}"
      if (passesThreshold) {
        matchedKeys.add(key)
        alignment.forEach { sIdx -> matchedSpokenIndices[sIdx] = true }
      }
      if (ayahHits > 0 && coverage > bestAyahCoverage) {
        bestAyahCoverage = coverage
        bestKey = key
      }
    }

    val matchedSpokenCount = matchedSpokenIndices.count { it }.let { count ->
      if (count > 0) count else countSequentialPageHits(spokenTokens, pageAyahs)
    }
    val accuracy = ((matchedSpokenCount.toFloat() / spokenTokens.size.toFloat()) * 100f)
      .roundToInt()
      .coerceIn(0, 100)

    return RecitationMatchResult(
      matchedAyahKeys = matchedKeys,
      bestAyahKey = bestKey,
      matchedSpokenWords = matchedSpokenCount,
      totalSpokenWords = spokenTokens.size,
      accuracyPercent = accuracy,
    )
  }

  private fun tokenize(rawText: String): List<NormalizedToken> {
    if (rawText.isBlank()) return emptyList()
    return rawText
      .trim()
      .split(Regex("\\s+"))
      .mapNotNull { rawWord ->
        val base = ArabicSearchNormalizer.normalizeQuery(rawWord)
        val expanded = ArabicSearchNormalizer.normalizeForMatching(rawWord)
        if (base.isBlank() && expanded.isBlank()) {
          null
        } else {
          NormalizedToken(
            base = base.ifBlank { expanded },
            expanded = expanded.ifBlank { base },
          )
        }
      }
  }

  private fun findBestSequentialAlignment(
    spokenTokens: List<NormalizedToken>,
    ayahTokens: List<NormalizedToken>,
  ): List<Int> {
    var bestHits: List<Int> = emptyList()
    var bestStartsAtZero = false

    for (sStart in spokenTokens.indices) {
      for (aStart in ayahTokens.indices) {
        if (!tokensMatch(spokenTokens[sStart], ayahTokens[aStart])) continue

        val hits = ArrayList<Int>()
        hits.add(sStart)
        var sCursor = sStart + 1
        var aCursor = aStart + 1

        while (sCursor < spokenTokens.size && aCursor < ayahTokens.size) {
          val sWindowEnd = (sCursor + 3).coerceAtMost(spokenTokens.size)
          val aWindowEnd = (aCursor + 3).coerceAtMost(ayahTokens.size)
          var matchedPair: Pair<Int, Int>? = null

          outer@ for (sIdx in sCursor until sWindowEnd) {
            for (aIdx in aCursor until aWindowEnd) {
              if (tokensMatch(spokenTokens[sIdx], ayahTokens[aIdx])) {
                matchedPair = sIdx to aIdx
                break@outer
              }
            }
          }

          if (matchedPair == null) break
          hits.add(matchedPair.first)
          sCursor = matchedPair.first + 1
          aCursor = matchedPair.second + 1
        }

        val startsAtZero = aStart == 0
        val isBetter = hits.size > bestHits.size ||
          (hits.size == bestHits.size && startsAtZero && !bestStartsAtZero)
        if (isBetter) {
          bestHits = hits
          bestStartsAtZero = startsAtZero
        }
      }
    }

    return bestHits
  }

  private fun countSequentialPageHits(
    spokenTokens: List<NormalizedToken>,
    pageAyahs: List<Pair<Int, QuranAyah>>,
  ): Int {
    val allPageTokens = pageAyahs.flatMap { (_, ayah) -> tokenize(ayah.arabicText) }
    if (allPageTokens.isEmpty()) return 0
    var hits = 0
    var cursor = 0
    for (spoken in spokenTokens) {
      val idx = (cursor until allPageTokens.size).firstOrNull { tokensMatch(spoken, allPageTokens[it]) }
      if (idx != null) {
        hits++
        cursor = idx + 1
      }
    }
    return hits
  }

  private fun tokensMatch(spoken: NormalizedToken, target: NormalizedToken): Boolean {
    if (spoken.expanded == target.expanded ||
      spoken.base == target.base ||
      spoken.expanded == target.base ||
      spoken.base == target.expanded
    ) {
      return true
    }

    // Minor end-of-word vowel/letter inflection tolerance for spoken ASR output
    val sTrim = spoken.base.trimEnd('ا', 'ه', 'ي')
    val tTrim = target.base.trimEnd('ا', 'ه', 'ي')
    if (sTrim.length >= 3 && tTrim.length >= 3 && sTrim == tTrim) {
      return true
    }

    // Allow common 1-character medial Alef/Ta-Marbuta difference on longer words (e.g. صلوة/صلاة)
    if (abs(spoken.base.length - target.base.length) == 1 &&
      spoken.base.length >= 4 &&
      target.base.length >= 4 &&
      spoken.base.firstOrNull() == target.base.firstOrNull() &&
      (spoken.base.contains(target.base) || target.base.contains(spoken.base))
    ) {
      return true
    }

    return false
  }
}
