package com.taha.azanquran.domain.quran

import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

/**
 * Pure-offline rule-based Tajweed colorizer for Uthmani Quranic script.
 * Highlights Madd (~ / ٓ), Ghunnah (نّ / مّ), and Qalqalah (ق ط ب ج د with sukun).
 *
 * Results are cached in a bounded thread-safe [LruCache] keyed by text, default ink color,
 * and surface polarity to avoid re-scanning combining marks across Compose recompositions
 * and Mushaf page swipes.
 */
object TajweedHighlighter {

  private const val MAX_CACHE_ENTRIES = 512

  private data class CacheKey(
    val text: String,
    val defaultColorValue: ULong,
    val isDarkSurface: Boolean,
  )

  private val cache = LruCache<CacheKey, AnnotatedString>(MAX_CACHE_ENTRIES)

  private val qalqalahLetters = setOf('ق', 'ط', 'ب', 'ج', 'د')
  private val sukunMarks = setOf('\u0652', '\u06E1') // Arabic sukun & Quranic small high dotless head of khah
  private val shaddah = '\u0651'
  private val maddSign = '\u0653' // Maddah above
  private val smallMaddLetters = setOf('\u0670', '\u06E5', '\u06E6') // Superscript alef, small waw/ya
  private val ghunnahLetters = setOf('ن', 'م')
  private val tanweenMarks = setOf('\u064B', '\u064C', '\u064D')

  fun formatAnnotatedAyah(
    text: String,
    defaultColor: Color,
    isDarkSurface: Boolean,
  ): AnnotatedString {
    val key = CacheKey(
      text = text,
      defaultColorValue = defaultColor.value,
      isDarkSurface = isDarkSurface,
    )
    cache.get(key)?.let { return it }

    val computed = computeAnnotatedAyah(
      text = text,
      defaultColor = defaultColor,
      isDarkSurface = isDarkSurface,
    )
    cache.put(key, computed)
    return computed
  }

  fun clearCache() {
    cache.evictAll()
  }

  private fun computeAnnotatedAyah(
    text: String,
    defaultColor: Color,
    isDarkSurface: Boolean,
  ): AnnotatedString {
    val ghunnahColor = if (isDarkSurface) Color(0xFF7BE0A8) else Color(0xFF157A46)
    val qalqalahColor = if (isDarkSurface) Color(0xFF76BFFF) else Color(0xFF1565C0)
    val maddColor = if (isDarkSurface) Color(0xFFFF8A80) else Color(0xFFC62828)
    val ikhfaColor = if (isDarkSurface) Color(0xFFFFD180) else Color(0xFFAD5A00)

    return buildAnnotatedString {
      append(text)
      addStyle(SpanStyle(color = defaultColor), 0, text.length)

      var i = 0
      while (i < text.length) {
        val ch = text[i]
        var end = i + 1
        while (end < text.length && isCombiningArabicMark(text[end])) {
          end++
        }
        val cluster = text.substring(i, end)

        when {
          cluster.contains(maddSign) || (ch in smallMaddLetters) -> {
            addStyle(SpanStyle(color = maddColor), i, end)
          }
          ch in ghunnahLetters && cluster.contains(shaddah) -> {
            addStyle(SpanStyle(color = ghunnahColor), i, end)
          }
          ch in qalqalahLetters && cluster.any { it in sukunMarks } -> {
            addStyle(SpanStyle(color = qalqalahColor), i, end)
          }
          cluster.any { it in tanweenMarks } -> {
            addStyle(SpanStyle(color = ikhfaColor), i, end)
          }
        }
        i = end
      }
    }
  }

  private fun isCombiningArabicMark(c: Char): Boolean {
    val code = c.code
    return code in 0x064B..0x065F ||
      code == 0x0670 ||
      code in 0x06D6..0x06ED
  }
}
