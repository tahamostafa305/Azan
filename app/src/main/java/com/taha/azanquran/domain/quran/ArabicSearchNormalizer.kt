package com.taha.azanquran.domain.quran

object ArabicSearchNormalizer {

  private val multiSpaceRegex = Regex("\\s+")
  private val alefWawVariantRegex = Regex("و\\u0670")

  /**
   * Normalizes Arabic (including Uthmani script) or Latin text for accent-insensitive search:
   * - Removes harakat, tashkeel, shadda, sukun, and Quranic stop marks
   * - Unifies Alef forms (أ / إ / آ / ٱ -> ا)
   * - Unifies Ya / Alif Maqsura (ى / ئ -> ي)
   * - Unifies Ta Marbuta (ة -> ه)
   */
  fun normalizeQuery(input: String): String {
    if (input.isBlank()) return ""
    return normalizeCore(input, replaceDaggerAlefWithAlef = false)
  }

  /**
   * Normalizes text while expanding superscript dagger-alef / waw-alef forms to ا
   * so modern Arabic queries ("مالك", "الصلاة", "الكتاب") match Uthmani orthography.
   */
  fun normalizeForMatching(input: String): String {
    if (input.isBlank()) return ""
    return normalizeCore(
      alefWawVariantRegex.replace(input, "ا"),
      replaceDaggerAlefWithAlef = true,
    )
  }

  /**
   * Builds a compact indexed string containing canonical stripped form plus Uthmani
   * dagger-alef / waw-alef spelling variants (e.g. الرحمن + مالك + الكتاب + الصلاة)
   * so standard modern Arabic queries match Uthmani orthography seamlessly.
   */
  fun buildIndexedText(
    rawArabic: String,
    surahArabicName: String = "",
    surahEnglishName: String = "",
    surahNumber: Int = 0,
    ayahNumber: Int = 0,
  ): String {
    val base = normalizeCore(rawArabic, replaceDaggerAlefWithAlef = false)
    val alefExpanded = normalizeCore(
      alefWawVariantRegex.replace(rawArabic, "ا"),
      replaceDaggerAlefWithAlef = true,
    )
    val baseWords = base.split(' ').filter { it.isNotBlank() }.toSet()
    val extraTokens = alefExpanded
      .split(' ')
      .filter { it.isNotBlank() && it !in baseWords }
      .distinct()
      .joinToString(" ")

    val surahArNorm = normalizeCore(surahArabicName, replaceDaggerAlefWithAlef = false)
    val surahEnNorm = surahEnglishName.trim().lowercase()

    return buildString {
      append(base)
      if (extraTokens.isNotEmpty()) {
        append(' ')
        append(extraTokens)
      }
      if (surahArNorm.isNotEmpty()) {
        append(' ')
        append(surahArNorm)
      }
      if (surahEnNorm.isNotEmpty()) {
        append(' ')
        append(surahEnNorm)
      }
      if (surahNumber > 0 && ayahNumber > 0) {
        append(' ')
        append(surahNumber)
        append(':')
        append(ayahNumber)
      }
    }.trim()
  }

  /**
   * Maps normalized query tokens back onto character ranges in the original diacritized Uthmani string
   * so search results can visually highlight exact matching words inside the original Ayah text.
   */
  fun findHighlightRanges(rawText: String, rawQuery: String): List<IntRange> {
    val normalizedQuery = normalizeQuery(rawQuery)
    if (normalizedQuery.isBlank() || rawText.isBlank()) return emptyList()

    val tokens = normalizedQuery
      .split(' ')
      .filter { it.length >= 2 || normalizedQuery.length == 1 }
    if (tokens.isEmpty()) return emptyList()

    val ranges = ArrayList<IntRange>()
    val wordRegex = Regex("\\S+")
    for (match in wordRegex.findAll(rawText)) {
      val word = match.value
      val wordBaseNorm = normalizeQuery(word)
      val wordExpandedNorm = normalizeForMatching(word)
      val matched = tokens.any { token ->
        wordBaseNorm.contains(token) || wordExpandedNorm.contains(token)
      }
      if (matched) {
        ranges.add(match.range)
      }
    }
    return ranges
  }

  /**
   * Builds a safe SQLite FTS4 prefix query for whitespace-separated tokens.
   */
  fun buildFtsMatchQuery(normalizedQuery: String): String {
    val tokens = normalizedQuery
      .split(' ')
      .map { token ->
        token.filter { ch ->
          ch.isLetterOrDigit() || ch == '_'
        }
      }
      .filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return ""
    return tokens.joinToString(" ") { "$it*" }
  }

  private fun normalizeCore(
    input: String,
    replaceDaggerAlefWithAlef: Boolean,
  ): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      val code = ch.code
      when {
        // Superscript dagger alef
        code == 0x0670 -> {
          if (replaceDaggerAlefWithAlef) sb.append('\u0627')
        }
        // Standard Arabic harakat / tanwin / shadda / sukun / small marks
        code in 0x064B..0x065F -> Unit
        // Arabic honorific/annotation marks and Quranic pause/sajdah symbols
        code in 0x0610..0x061A || code in 0x06D6..0x06ED || code == 0x0640 -> Unit
        // Ornamental Ayah brackets or zero-width joiners
        code == 0x06DD || code == 0x200C || code == 0x200D -> Unit
        // Normalize Alef variants (including Alef Wasla ٱ) -> ا
        ch == '\u0671' || ch == '\u0623' || ch == '\u0625' || ch == '\u0622' -> sb.append('\u0627')
        // Normalize Alef Maksura -> Ya
        ch == '\u0649' -> sb.append('\u064A')
        // Normalize Ta Marbuta -> Ha
        ch == '\u0629' -> sb.append('\u0647')
        // Normalize Hamza on Waw/Ya
        ch == '\u0624' -> sb.append('\u0648')
        ch == '\u0626' -> sb.append('\u064A')
        // Keep Arabic letters, ASCII letters, digits, colon (surah:ayah)
        code in 0x0621..0x064A || ch.isLetterOrDigit() || ch == ':' -> sb.append(ch.lowercaseChar())
        // Everything else becomes space separator
        else -> sb.append(' ')
      }
    }
    return multiSpaceRegex.replace(sb.toString().trim(), " ")
  }
}
