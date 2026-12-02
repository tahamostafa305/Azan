package com.taha.azanquran.domain.quran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranWordLexiconTest {

  @Test
  fun normalizeArabicWordStripsDiacriticsAndNormalizesAlefAndTaMarbuta() {
    assertEquals("الرحمن", QuranWordLexicon.normalizeArabicWord("الرَّحْمَٰنِ"))
    assertEquals("الصمد", QuranWordLexicon.normalizeArabicWord("ٱلصَّمَدُ"))
    assertEquals("سنه", QuranWordLexicon.normalizeArabicWord("سِنَةٌ"))
    assertEquals("غشاوه", QuranWordLexicon.normalizeArabicWord("غِشَاوَةٌ"))
  }

  @Test
  fun dictionaryContainsAtLeast60CuratedWordsAndResolvesWithDiacriticsAndPrefixes() {
    assertTrue("Expected >= 60 curated Quranic words", QuranWordLexicon.allWordEntries.size >= 60)

    val samad = QuranWordLexicon.lookupWord("الصَّمَدُ")
    assertNotNull(samad)
    assertEquals("ص م د", samad!!.rootAr)

    val qiyyum = QuranWordLexicon.lookupWord("الْقَيُّومُ")
    assertNotNull(qiyyum)
    assertEquals("ق و م", qiyyum!!.rootAr)

    // With attached prefix "و"
    val waAlFalaq = QuranWordLexicon.lookupWord("وَالضُّحَىٰ")
    assertNotNull(waAlFalaq)
    assertEquals("ض ح و", waAlFalaq!!.rootAr)

    assertNull(QuranWordLexicon.lookupWord("xyz"))
  }

  @Test
  fun extractKnownWordsFindsDistinctLexiconEntriesInAyah() {
    val ayah = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    val found = QuranWordLexicon.extractKnownWords(ayah)
    assertTrue(found.any { it.second.wordAr == "الرحمن" })
    assertTrue(found.any { it.second.wordAr == "الرحيم" })
  }

  @Test
  fun asbabAlNuzulContainsAtLeast25EntriesAndResolvesFamousAyahs() {
    assertTrue("Expected >= 25 Asbab al-Nuzul entries", QuranWordLexicon.allAsbabEntries.size >= 25)

    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(1, 1))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(2, 144))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(2, 255))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(2, 256))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(18, 10))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(93, 1))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(97, 1))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(108, 1))
    assertNotNull(QuranWordLexicon.asbabAlNuzulFor(112, 1))
    assertNull(QuranWordLexicon.asbabAlNuzulFor(114, 99))
  }
}
