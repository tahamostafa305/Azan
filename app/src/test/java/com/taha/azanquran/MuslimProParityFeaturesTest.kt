package com.taha.azanquran

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.data.local.AyahNotesStore
import com.taha.azanquran.data.local.PersonalDuaCategory
import com.taha.azanquran.data.local.PersonalDuaStore
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.HadithLibraryCatalog
import com.taha.azanquran.domain.dhikr.HisnAlMuslimCatalog
import com.taha.azanquran.domain.dhikr.HisnCategory
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.quran.OnlineTafsirRepository
import com.taha.azanquran.domain.quran.TafsirBook
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.location.NearbyMosqueRepository
import com.taha.azanquran.location.NearbyPlaceCategory
import com.taha.azanquran.notifications.IslamicGreetingCardHelper
import com.taha.azanquran.notifications.PrayerNotificationService
import com.taha.azanquran.ui.components.HadithLibrarySheet
import com.taha.azanquran.ui.components.QuranRadioSheet
import com.taha.azanquran.ui.components.WuduPrayerGuideSheet
import com.taha.azanquran.ui.screens.SettingsScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MuslimProParityFeaturesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun tenVerifiedQuranRecitersHaveUniqueEditionIds() {
    assertEquals(10, QuranReciter.entries.size)
    assertEquals(10, QuranReciter.entries.map { it.editionId }.toSet().size)
    QuranReciter.entries.forEach { reciter ->
      assertTrue("Expected ar.* editionId for ${reciter.name}", reciter.editionId.startsWith("ar."))
    }
    assertEquals(QuranReciter.SHATRI, QuranReciter.fromId("ar.shaatree"))
    assertEquals(QuranReciter.HUSARY_MUJAWWAD, QuranReciter.fromId("ar.husarymujawwad"))
  }

  @Test
  fun audioPayloadValidatorRejectsHtmlAndAcceptsMp3AndFallbackUrls() {
    val htmlError = "<!DOCTYPE html><html><body>404 Not Found</body></html>".repeat(10).toByteArray()
    assertFalse(com.taha.azanquran.audio.OkHttpAyahAudioFetcher.isLikelyValidAudioPayload(htmlError))

    val validMp3 = ByteArray(512).apply {
      this[0] = 0x49 // 'I'
      this[1] = 0x44 // 'D'
      this[2] = 0x33 // '3'
    }
    assertTrue(com.taha.azanquran.audio.OkHttpAyahAudioFetcher.isLikelyValidAudioPayload(validMp3))

    val urls = com.taha.azanquran.domain.quran.QuranFallbackData.candidateAudioUrlsFor(1, QuranReciter.ABDUL_BASIT)
    assertTrue(urls.first().contains("/192/ar.abdulbasitmurattal/1.mp3"))
    assertTrue(urls.any { it.contains("/64/ar.abdulbasitmurattal/1.mp3") })
  }

  @Test
  fun fortyNawawiHadithLibraryHasAllFortyAndSupportsSearch() {
    val all = HadithLibraryCatalog.fortyNawawi
    assertEquals(40, all.size)
    assertEquals((1..40).toList(), all.map { it.number })
    val intentionsHits = HadithLibraryCatalog.search("بالنيات")
    assertTrue(intentionsHits.any { it.number == 1 })
    val englishHits = HadithLibraryCatalog.search("charity")
    assertTrue(englishHits.isNotEmpty())
  }

  @Test
  fun expandedHisnAlMuslimCatalogIncludesAfterPrayerAndAdhanFood() {
    val afterPrayer = HisnAlMuslimCatalog.forCategory(HisnCategory.AFTER_PRAYER)
    val adhanFood = HisnAlMuslimCatalog.forCategory(HisnCategory.ADHAN_FOOD)
    assertTrue(afterPrayer.size >= 5)
    assertTrue(adhanFood.size >= 3)
    val tasbih33 = afterPrayer.first { it.id == "ap_3" }
    assertEquals(33, tasbih33.targetCountInt)
  }

  @Test
  fun personalDuaStoreSupportsCrudAndAnsweredToggle() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    PersonalDuaStore.listDuas(context).forEach { PersonalDuaStore.deleteDua(context, it.id) }

    val added = PersonalDuaStore.addOrUpdateDua(
      context = context,
      title = "دعاء للوالدين",
      body = "رب ارحمهما كما ربياني صغيرا",
      category = PersonalDuaCategory.FAMILY,
    )
    assertEquals(1, PersonalDuaStore.listDuas(context).size)
    assertFalse(added.isAnswered)

    PersonalDuaStore.toggleAnswered(context, added.id)
    assertTrue(PersonalDuaStore.listDuas(context).first().isAnswered)

    PersonalDuaStore.deleteDua(context, added.id)
    assertTrue(PersonalDuaStore.listDuas(context).isEmpty())
  }

  @Test
  fun ayahNotesStoreSavesReadsAndDeletesPersonalNote() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    AyahNotesStore.saveNote(context, surahNumber = 2, ayahNumber = 255, noteText = "آية الكرسي للحفظ اليومي")
    assertEquals("آية الكرسي للحفظ اليومي", AyahNotesStore.getNote(context, 2, 255))

    AyahNotesStore.deleteNote(context, 2, 255)
    assertEquals("", AyahNotesStore.getNote(context, 2, 255))
  }

  @Test
  fun ayahImageCardRendersNonEmptyPngFile() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pngFile = IslamicGreetingCardHelper.renderAyahImageCardPng(
      context = context,
      surahArabicName = "سورة الإخلاص",
      surahEnglishName = "Al-Ikhlas",
      surahNumber = 112,
      ayahNumber = 1,
      arabicText = "قُلْ هُوَ اللَّهُ أَحَدٌ",
      translationText = "Say: He is Allah, the One.",
      useArabic = true,
    )
    assertTrue("Expected PNG file to exist", pngFile.exists())
    val bytes = pngFile.readBytes()
    assertTrue("Expected non-empty PNG output", bytes.size > 1000)
    // PNG magic signature
    assertEquals(0x89.toByte(), bytes[0])
    assertEquals(0x50.toByte(), bytes[1])
  }

  @Test
  fun onlineTafsirRepositoryReturnsOfflineUnavailableWhenNetworkDisabledAndNoVerifiedCache() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val res = OnlineTafsirRepository.fetchTafsir(
      context = context,
      surahNumber = 1,
      ayahNumber = 1,
      book = TafsirBook.MUYASSAR,
      allowNetwork = false,
    )
    assertTrue(res is com.taha.azanquran.domain.quran.TafsirLoadResult.OfflineUnavailable)
    val unavailable = res as com.taha.azanquran.domain.quran.TafsirLoadResult.OfflineUnavailable
    assertEquals(TafsirBook.MUYASSAR, unavailable.book)
    assertEquals(1, unavailable.surahNumber)
    assertEquals(1, unavailable.ayahNumber)
  }

  @Test
  fun nextSunnahFastingEveReturnsValidUpcomingOccasion() {
    val now = 1_763_600_000_000L
    val eve = PrayerNotificationService.findNextSunnahFastingEve(nowMillis = now, hijriDayAdjustment = 0)
    assertNotNull(eve)
    assertTrue(eve!!.triggerAtMillis > now)
    assertTrue(eve.occasionAr.isNotBlank())
    assertTrue(eve.occasionEn.isNotBlank())
  }

  @Test
  fun nearbyHalalOverpassQueryTargetsHalalDietAndButchers() {
    val halalQuery = NearbyMosqueRepository.buildOverpassQuery(
      latitude = 30.0444,
      longitude = 31.2357,
      radiusMeters = 3000,
      category = NearbyPlaceCategory.HALAL_FOOD,
    )
    assertTrue(halalQuery.contains("diet:halal"))
    assertTrue(halalQuery.contains("butcher"))

    val mosqueQuery = NearbyMosqueRepository.buildOverpassQuery(
      latitude = 30.0444,
      longitude = 31.2357,
      radiusMeters = 3000,
      category = NearbyPlaceCategory.MOSQUES,
    )
    assertTrue(mosqueQuery.contains("place_of_worship"))
  }

  @Test
  fun quranRadioSheetDisplaysAllElevenStations() {
    assertEquals(11, QuranRadioPlayer.stations.size)
    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.AR)) {
          QuranRadioSheet(language = AppLanguage.AR, onDismiss = {})
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_radio_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("radio_station_cairo_quran").assertIsDisplayed()
  }

  @Test
  fun wuduPrayerGuideSheetSwitchesBetweenWuduAndPrayerTabs() {
    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.AR)) {
          WuduPrayerGuideSheet(language = AppLanguage.AR, onDismiss = {})
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("guide_step_0_1").assertIsDisplayed()
    composeRule.onNodeWithTag("guide_tab_prayer").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("guide_step_1_1").assertIsDisplayed()
  }

  @Test
  fun hadithLibrarySheetFiltersFortyNawawiBySearch() {
    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.AR)) {
          HadithLibrarySheet(language = AppLanguage.AR, onDismiss = {})
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hadith_search_input").performTextInput("بالنيات")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hadith_card_1").assertIsDisplayed()
  }

  @Test
  fun settingsScreenRendersDuhaAndSunnahFastingSwitches() {
    var duhaToggled: Boolean? = null
    var sunnahFastToggled: Boolean? = null
    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.AR)) {
          SettingsScreen(
            settings = UserAppSettings(language = AppLanguage.AR),
            onBack = {},
            onOpenLanguageDialog = {},
            onThemeChange = {},
            onUse24HourChange = {},
            onHijriDayAdjustmentChange = {},
            onMethodChange = {},
            onAsrChange = {},
            onHighLatitudeRuleChange = {},
            onSummerTimeChange = {},
            onManualOffsetChange = { _, _ -> },
            onFullScreenAzanChange = {},
            onOngoingCountdownChange = {},
            onKhushuChange = { _, _, _, _ -> },
            onPreReminder15mChange = {},
            onIqamah15mChange = {},
            onCustomAzanUriChange = {},
            onMorningAthkarChange = { _, _, _ -> },
            onEveningAthkarChange = { _, _, _ -> },
            onFridayKahfChange = {},
            onTahajjudChange = {},
            onDuhaReminderChange = { duhaToggled = it },
            onSunnahFastingReminderChange = { sunnahFastToggled = it },
            onDailyInspirationChange = {},
            onPeriodicReminderEnabledChange = {},
            onPeriodicReminderModeChange = {},
            onPeriodicReminderIntervalChange = {},
            onPeriodicReminderReciterChange = {},
            onTestPeriodicReminder = {},
            onOpenOptimizationGuide = {},
            onOpenAboutAndPrivacy = {},
            onNotifyStatus = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_full_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_list").performScrollToKey("sec_reminders")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_duha_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_sunnah_fasting_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(true, duhaToggled)
    assertEquals(true, sunnahFastToggled)
  }
}
