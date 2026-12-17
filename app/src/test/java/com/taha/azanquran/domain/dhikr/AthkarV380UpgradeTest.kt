package com.taha.azanquran.domain.dhikr

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AthkarV380UpgradeTest {

  private fun stripDiacritics(text: String): String =
    text.replace('\u0671', 'ا').replace(Regex("[\u064B-\u065F\u0670\u06D6-\u06ED]"), "")

  @Test
  fun morningItems_neverContainEveningOnlyPhrasing_andIncludeCoreAdhkar() {
    val morning = HisnAlMuslimCatalog.morningItems()
    assertTrue("Morning adhkar should have at least 7 items", morning.size >= 7)
    assertFalse(
      "Morning adhkar must not contain evening-only 'أمسينا'",
      morning.any { stripDiacritics(it.arabicText).contains("أمسينا") || it.timeOfDay == HisnTimeOfDay.EVENING_ONLY },
    )
    assertTrue("Morning adhkar should include أصبحنا", morning.any { stripDiacritics(it.arabicText).contains("أصبحنا") })
    assertTrue("Morning adhkar should include Ayat al-Kursi", morning.any { it.id == "me_kursi" && stripDiacritics(it.arabicText).contains("القيوم") })
    assertTrue("Morning adhkar should include Al-Ikhlas", morning.any { it.id == "me_ikhlas" && stripDiacritics(it.arabicText).contains("قل هو") })
  }

  @Test
  fun eveningItems_neverContainMorningOnlyPhrasing_andIncludeCoreAdhkar() {
    val evening = HisnAlMuslimCatalog.eveningItems()
    assertTrue("Evening adhkar should have at least 7 items", evening.size >= 7)
    assertFalse(
      "Evening adhkar must not contain morning-only 'أصبحنا'",
      evening.any { stripDiacritics(it.arabicText).contains("أصبحنا") || it.timeOfDay == HisnTimeOfDay.MORNING_ONLY },
    )
    assertTrue("Evening adhkar should include أمسينا", evening.any { stripDiacritics(it.arabicText).contains("أمسينا") })
    assertTrue("Evening adhkar should include Ayat al-Kursi", evening.any { it.id == "me_kursi" && stripDiacritics(it.arabicText).contains("القيوم") })
  }

  @Test
  fun allHisnItems_haveValidArabicTextSourceAndTargetCount() {
    HisnAlMuslimCatalog.supplications.forEach { item ->
      assertTrue("${item.id} arabicText blank", item.arabicText.isNotBlank())
      assertTrue("${item.id} reference blank", item.reference.isNotBlank())
      assertTrue("${item.id} targetCount < 1", item.targetCountInt >= 1)
    }
  }
}
