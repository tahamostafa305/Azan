package com.taha.azanquran.domain.quran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    val samad = QuranWordLexicon.lookupWord("الصَّمَدُ", surahNumber = 112, ayahNumber = 2)
    assertNotNull(samad)
    assertEquals("ص م د", samad!!.rootAr)

    val qiyyum = QuranWordLexicon.lookupWord("الْقَيُّومُ")
    assertNotNull(qiyyum)
    assertEquals("ق و م", qiyyum!!.rootAr)

    // With attached prefix "و" in Surah Ad-Duha 93:1
    val waAlDuha = QuranWordLexicon.lookupWord("وَالضُّحَىٰ", surahNumber = 93, ayahNumber = 1)
    assertNotNull(waAlDuha)
    assertEquals("ض ح و", waAlDuha!!.rootAr)

    assertNull(QuranWordLexicon.lookupWord("xyz"))
  }

  @Test
  fun tanharIsFoundInSurahAdDuha93Ayah10() {
    val tanhar = QuranWordLexicon.lookupWord("تَنْهَرْ", surahNumber = 93, ayahNumber = 10)
    assertNotNull(tanhar)
    assertEquals("تنهر", tanhar!!.wordAr)
    assertEquals("ن ه ر", tanhar.rootAr)
    assertTrue(tanhar.meaningAr.contains("تزجر"))

    val extracted = QuranWordLexicon.extractKnownWords("وَأَمَّا السَّائِلَ فَلَا تَنْهَرْ", surahNumber = 93, ayahNumber = 10)
    assertTrue(extracted.any { it.second.wordAr == "تنهر" })

    // Must not match outside 93:10
    assertNull(QuranWordLexicon.lookupWord("تنهر", surahNumber = 2, ayahNumber = 1))
  }

  @Test
  fun sinahDoesNotMatchAlfSanahAndOnlyMatchesAyatAlKursi2_255() {
    val alfSanah = QuranWordLexicon.extractKnownWords("أَلْفَ سَنَةٍ إِلَّا خَمْسِينَ عَامًا", surahNumber = 29, ayahNumber = 14)
    assertFalse("سنة (النعاس) must not appear in ألف سنة", alfSanah.any { it.second.wordAr == "سنة" })

    val alfSanahUnscoped = QuranWordLexicon.extractKnownWords("ألف سنة")
    assertFalse("سنة (النعاس) must not appear without 2:255 scope", alfSanahUnscoped.any { it.second.wordAr == "سنة" })

    val kursi = QuranWordLexicon.extractKnownWords("لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ", surahNumber = 2, ayahNumber = 255)
    assertTrue(kursi.any { it.second.wordAr == "سنة" })
  }

  @Test
  fun alBirrDoesNotShowRighteousnessMeaningInAlBarrWalBahr() {
    val landAndSea = QuranWordLexicon.extractKnownWords("ظَهَرَ الْفَسَادُ فِي الْبَرِّ وَالْبَحْرِ", surahNumber = 30, ayahNumber = 41)
    assertFalse("البر والبحر must not show the 'righteousness' meaning", landAndSea.any { it.second.wordAr == "البر" })

    val alBirr2_177 = QuranWordLexicon.extractKnownWords("لَّيْسَ الْبِرَّ أَن تُوَلُّوا وُجُوهَكُمْ", surahNumber = 2, ayahNumber = 177)
    assertTrue(alBirr2_177.any { it.second.wordAr == "البر" })

    val alBirr3_92 = QuranWordLexicon.extractKnownWords("لَن تَنَالُوا الْبِرَّ حَتَّىٰ تُنفِقُوا", surahNumber = 3, ayahNumber = 92)
    assertTrue(alBirr3_92.any { it.second.wordAr == "البر" })
  }

  @Test
  fun extractKnownWordsFindsDistinctLexiconEntriesInAyah() {
    val ayah = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    val found = QuranWordLexicon.extractKnownWords(ayah, surahNumber = 1, ayahNumber = 1)
    assertTrue(found.any { it.second.wordAr == "الرحمن" })
    assertTrue(found.any { it.second.wordAr == "الرحيم" })
  }

  @Test
  fun scholarlyWordAndAsbabEntriesMatchVerifiedStandards() {
    val maun = QuranWordLexicon.lookupWord("الْمَاعُونَ", surahNumber = 107, ayahNumber = 7)
    assertNotNull(maun)
    assertEquals("small household items and everyday needs lent to others", maun!!.meaningEn)

    val ababil = QuranWordLexicon.lookupWord("أَبَابِيلَ", surahNumber = 105, ayahNumber = 3)
    assertNotNull(ababil)
    assertEquals("مختلف فيه", ababil!!.rootAr)

    assertTrue("Expected >= 25 entries", QuranWordLexicon.allAsbabEntries.size >= 25)
    assertEquals(AsbabEntryKind.VIRTUE_OR_CONTEXT, QuranWordLexicon.asbabAlNuzulFor(1, 1)?.kind)
    assertEquals(AsbabEntryKind.VIRTUE_OR_CONTEXT, QuranWordLexicon.asbabAlNuzulFor(2, 255)?.kind)
    assertEquals(AsbabEntryKind.VIRTUE_OR_CONTEXT, QuranWordLexicon.asbabAlNuzulFor(94, 1)?.kind)

    val ruh = QuranWordLexicon.asbabAlNuzulFor(17, 85)
    assertNotNull(ruh)
    assertFalse(ruh!!.narrativeAr.contains("قريش"))

    val duha = QuranWordLexicon.asbabAlNuzulFor(93, 1)
    assertNotNull(duha)
    assertFalse(duha!!.narrativeAr.contains("انقطاع الوحي"))

    assertNull(QuranWordLexicon.asbabAlNuzulFor(114, 99))
  }
}
