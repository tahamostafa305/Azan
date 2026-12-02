package com.taha.azanquran.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkRouterTest {

  @Test
  fun parsesCustomSchemeBasicTargets() {
    assertEquals(DeepLinkTarget.PrayerHome, DeepLinkRouter.parse("taha://prayer"))
    assertEquals(DeepLinkTarget.Qibla, DeepLinkRouter.parse("taha://qibla"))
    assertEquals(DeepLinkTarget.Khatmah, DeepLinkRouter.parse("taha://khatmah"))
    assertEquals(DeepLinkTarget.Settings, DeepLinkRouter.parse("taha://settings"))
  }

  @Test
  fun parsesAthkarWithAndWithoutPeriod() {
    assertEquals(DeepLinkTarget.Athkar(null), DeepLinkRouter.parse("taha://athkar"))
    assertEquals(DeepLinkTarget.Athkar("morning"), DeepLinkRouter.parse("taha://athkar/morning"))
    assertEquals(DeepLinkTarget.Athkar("evening"), DeepLinkRouter.parse("taha://athkar/evening"))
    assertEquals(DeepLinkTarget.Athkar("morning"), DeepLinkRouter.parse("taha://athkar/MORNING/"))
    assertEquals(DeepLinkTarget.Athkar(null), DeepLinkRouter.parse("taha://athkar/unknown"))
  }

  @Test
  fun parsesQuranHomeSurahAndAyah() {
    assertEquals(DeepLinkTarget.QuranSurah(0, null), DeepLinkRouter.parse("taha://quran"))
    assertEquals(DeepLinkTarget.QuranSurah(18, null), DeepLinkRouter.parse("taha://quran/18"))
    assertEquals(DeepLinkTarget.QuranSurah(2, 255), DeepLinkRouter.parse("taha://quran/2/255"))
    assertNull(DeepLinkRouter.parse("taha://quran/0"))
    assertNull(DeepLinkRouter.parse("taha://quran/115"))
    assertNull(DeepLinkRouter.parse("taha://quran/abc"))
  }

  @Test
  fun parsesHttpsAppLinks() {
    assertEquals(
      DeepLinkTarget.PrayerHome,
      DeepLinkRouter.parse("https://tahamostafa305.github.io/Azan/open/prayer"),
    )
    assertEquals(
      DeepLinkTarget.Qibla,
      DeepLinkRouter.parse("https://tahamostafa305.github.io/Azan/open/qibla"),
    )
    assertEquals(
      DeepLinkTarget.Athkar("evening"),
      DeepLinkRouter.parse("https://tahamostafa305.github.io/Azan/open/athkar/evening"),
    )
    assertEquals(
      DeepLinkTarget.QuranSurah(36, 1),
      DeepLinkRouter.parse("https://tahamostafa305.github.io/Azan/open/quran/36/1"),
    )
    assertEquals(
      DeepLinkTarget.Khatmah,
      DeepLinkRouter.parse("https://tahamostafa305.github.io/Azan/open/khatmah"),
    )
    assertEquals(
      DeepLinkTarget.Settings,
      DeepLinkRouter.parse("https://tahamostafa305.github.io/Azan/open/settings"),
    )
  }

  @Test
  fun rejectsUnknownOrMalformedUris() {
    assertNull(DeepLinkRouter.parse(null as String?))
    assertNull(DeepLinkRouter.parse(""))
    assertNull(DeepLinkRouter.parse("taha://unknown"))
    assertNull(DeepLinkRouter.parse("https://example.com/Azan/open/qibla"))
    assertNull(DeepLinkRouter.parse("https://tahamostafa305.github.io/other/qibla"))
    assertNull(DeepLinkRouter.parse("http://tahamostafa305.github.io/Azan/open/qibla"))
  }
}
