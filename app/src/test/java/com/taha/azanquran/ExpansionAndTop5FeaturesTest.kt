package com.taha.azanquran

import com.taha.azanquran.data.cloud.GroupKhatmahRepository
import com.taha.azanquran.data.cloud.JuzActionType
import com.taha.azanquran.domain.dhikr.HisnCategory
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.KhatmahPlanState
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranTranslationEdition
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.quran.KhatmahShareHelper
import com.taha.azanquran.domain.quran.QuranFallbackData
import com.taha.azanquran.domain.quran.RecitationMatchHelper
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.FastingEventsCopy
import com.taha.azanquran.localization.GroupKhatmahCopy
import com.taha.azanquran.localization.OptimizationGuideCopy
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.localization.TasbeehCopy
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.OemManufacturerGroup
import com.taha.azanquran.ui.components.MonthlyConsistencyCopy
import com.taha.azanquran.ui.components.NearbyMapStrings
import com.taha.azanquran.ui.components.QuranBookmarksCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExpansionAndTop5FeaturesTest {

  @Test
  fun allTenLanguagesProvideDistinctCompleteLocalization() {
    assertEquals(10, AppLanguage.entries.size)
    assertTrue(AppLanguage.entries.containsAll(listOf(AppLanguage.MS, AppLanguage.BN, AppLanguage.DE, AppLanguage.ES)))

    val samplePlan = KhatmahPlanState(
      dailyGoalPages = 10,
      currentPage = 45,
      highestPageReached = 45,
      todayPagesRead = 5,
    )

    for (lang in AppLanguage.entries) {
      val strings = stringsFor(lang)
      assertTrue("Empty appName for $lang", strings.appName.isNotBlank())
      assertTrue("Empty prayerFajr for $lang", strings.prayerFajr.isNotBlank())
      assertTrue(
        "Empty oemBatteryTip for $lang",
        strings.oemBatteryTip(OemManufacturerGroup.SAMSUNG).isNotBlank(),
      )
      assertTrue("Empty preReminderTitle for $lang", strings.preReminderTitle(PrayerName.FAJR).isNotBlank())
      assertTrue("Empty iqamahTitle for $lang", strings.iqamahTitle(PrayerName.DHUHR).isNotBlank())

      assertTrue("Empty EnhancementCopy for $lang", EnhancementCopy.forLanguage(lang).readingThemeTitle.isNotBlank())
      assertTrue("Empty FastingEventsCopy for $lang", FastingEventsCopy.forLanguage(lang).fastingTrackerTitle.isNotBlank())
      assertTrue("Empty GroupKhatmahCopy for $lang", GroupKhatmahCopy.forLanguage(lang).title.isNotBlank())
      assertTrue("Empty OptimizationGuideCopy screen for $lang", OptimizationGuideCopy.screenCopy(lang).title.isNotBlank())
      assertTrue(
        "Empty OptimizationGuideCopy OEM guide for $lang",
        OptimizationGuideCopy.oemGuide(OemManufacturerGroup.SAMSUNG, lang).steps.isNotEmpty(),
      )
      assertTrue("Empty QuranPlusCopy for $lang", QuranPlusCopy.forLanguage(lang).khatmahTitle.isNotBlank())
      assertTrue("Empty TasbeehCopy for $lang", TasbeehCopy.forLanguage(lang).title.isNotBlank())
      assertTrue("Empty QuranBookmarksCopy for $lang", QuranBookmarksCopy.forLanguage(lang).sheetTitle.isNotBlank())
      assertTrue("Empty MonthlyConsistencyCopy for $lang", MonthlyConsistencyCopy.forLanguage(lang).title.isNotBlank())
      assertTrue("Empty NearbyMapStrings for $lang", NearbyMapStrings.forLanguage(lang).title.isNotBlank())
      assertTrue("Empty searchUnavailableError for $lang", NearbyMapStrings.searchUnavailableError(lang).isNotBlank())

      val hijri = HijriDateConverter.formatHijriDate(HijriDate(1447, 9, 15), lang, includeWeekday = true)
      assertTrue("Empty Hijri date for $lang", hijri.isNotBlank())

      val hisn = HisnCategory.MORNING_EVENING.label(lang)
      assertTrue("Empty Hisn category label for $lang", hisn.isNotBlank())

      val shareText = KhatmahShareHelper.buildShareText(samplePlan, lang)
      assertTrue("Empty Khatmah share message for $lang", shareText.contains("45"))

      val edition = QuranFallbackData.translationEditionFor(lang)
      assertTrue("Empty translation edition for $lang", edition.isNotBlank())
    }

    assertEquals("ms.basmeih", QuranFallbackData.translationEditionFor(AppLanguage.MS))
    assertEquals("bn.bengali", QuranFallbackData.translationEditionFor(AppLanguage.BN))
    assertEquals("de.aburida", QuranFallbackData.translationEditionFor(AppLanguage.DE))
    assertEquals("es.cortes", QuranFallbackData.translationEditionFor(AppLanguage.ES))
    assertEquals(QuranTranslationEdition.MS_BASMEIH.editionId, "ms.basmeih")
    assertEquals(QuranTranslationEdition.BN_BENGALI.editionId, "bn.bengali")
    assertEquals(QuranTranslationEdition.DE_ABURIDA.editionId, "de.aburida")
    assertEquals(QuranTranslationEdition.ES_CORTES.editionId, "es.cortes")
  }

  @Test
  fun recitationMatchHelperMatchesExactDiacriticAndUthmaniForms() {
    val fatihaAyahs = listOf(
      1 to QuranAyah(
        globalNumber = 1,
        numberInSurah = 1,
        arabicText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
        translationText = "",
        audioUrl = "",
        juz = 1,
        page = 1,
      ),
      1 to QuranAyah(
        globalNumber = 2,
        numberInSurah = 2,
        arabicText = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ",
        translationText = "",
        audioUrl = "",
        juz = 1,
        page = 1,
      ),
      1 to QuranAyah(
        globalNumber = 4,
        numberInSurah = 4,
        arabicText = "مَـٰلِكِ يَوْمِ ٱلدِّينِ",
        translationText = "",
        audioUrl = "",
        juz = 1,
        page = 1,
      ),
    )

    // Standard modern Arabic without tashkeel + expanded dagger alef ("الرحمن", "العالمين", "مالك")
    val spokenExact = "بسم الله الرحمن الرحيم الحمد لله رب العالمين مالك يوم الدين"
    val fullRes = RecitationMatchHelper.matchTranscriptToPage(spokenExact, fatihaAyahs)
    assertEquals(setOf("1_1", "1_2", "1_4"), fullRes.matchedAyahKeys)
    assertTrue("Expected high accuracy, got ${fullRes.accuracyPercent}", fullRes.accuracyPercent >= 85)

    // Partial single-ayah recitation
    val partialRes = RecitationMatchHelper.matchTranscriptToPage("مالك يوم الدين", fatihaAyahs)
    assertTrue("Expected ayah 4 matched", "1_4" in partialRes.matchedAyahKeys)
    assertEquals("1_4", partialRes.bestAyahKey)
    assertTrue(partialRes.accuracyPercent >= 90)

    // Unrelated / empty text does not falsely verify ayahs
    val mismatch = RecitationMatchHelper.matchTranscriptToPage("سبحان الله وبحمده", fatihaAyahs)
    assertFalse("1_4" in mismatch.matchedAyahKeys)
    val empty = RecitationMatchHelper.matchTranscriptToPage("   ", fatihaAyahs)
    assertTrue(empty.matchedAyahKeys.isEmpty())
    assertEquals(0, empty.accuracyPercent)
  }

  @Test
  fun groupKhatmahRoomCodeAndJuzStateTransitionsAreValid() {
    repeat(10) {
      val generated = GroupKhatmahRepository.generateRoomCode(8)
      assertEquals(8, generated.length)
      assertTrue("Invalid generated code $generated", GroupKhatmahRepository.isValidRoomCode(generated))
    }

    assertEquals("RAMADAN26", GroupKhatmahRepository.normalizeRoomCode("  ramadan-26! "))
    assertTrue(GroupKhatmahRepository.isValidRoomCode("RAMADAN26"))
    assertFalse(GroupKhatmahRepository.isValidRoomCode("abc"))
    assertFalse(GroupKhatmahRepository.isValidRoomCode("BAD_CODE!"))

    // State machine: Claim -> Complete -> Release + non-owner guard
    val emptyMap = emptyMap<String, Map<String, Any>>()
    val claimRes = GroupKhatmahRepository.applyJuzTransition(
      currentMap = emptyMap,
      juzNumber = 5,
      action = JuzActionType.CLAIM,
      actorUid = "alice",
      actorName = "Amina",
      ownerId = "owner_1",
      nowMillis = 1000L,
    ).getOrThrow()
    assertEquals(0, claimRes.second)

    // Bob cannot steal Alice's claimed Juz 5
    val stealRes = GroupKhatmahRepository.applyJuzTransition(
      currentMap = claimRes.first,
      juzNumber = 5,
      action = JuzActionType.CLAIM,
      actorUid = "bob",
      actorName = "Bilal",
      ownerId = "owner_1",
      nowMillis = 2000L,
    )
    assertTrue(stealRes.isFailure)

    // Bob cannot release Alice's claimed Juz 5
    val unauthorizedRelease = GroupKhatmahRepository.applyJuzTransition(
      currentMap = claimRes.first,
      juzNumber = 5,
      action = JuzActionType.RELEASE,
      actorUid = "bob",
      actorName = "Bilal",
      ownerId = "owner_1",
      nowMillis = 2000L,
    )
    assertTrue(unauthorizedRelease.isFailure)

    // Alice completes Juz 5
    val completeRes = GroupKhatmahRepository.applyJuzTransition(
      currentMap = claimRes.first,
      juzNumber = 5,
      action = JuzActionType.COMPLETE,
      actorUid = "alice",
      actorName = "Amina",
      ownerId = "owner_1",
      nowMillis = 3000L,
    ).getOrThrow()
    assertEquals(1, completeRes.second)

    // Owner can release Juz 5 back to available
    val ownerRelease = GroupKhatmahRepository.applyJuzTransition(
      currentMap = completeRes.first,
      juzNumber = 5,
      action = JuzActionType.RELEASE,
      actorUid = "owner_1",
      actorName = "Organizer",
      ownerId = "owner_1",
      nowMillis = 4000L,
    ).getOrThrow()
    assertEquals(0, ownerRelease.second)
    assertFalse("5" in ownerRelease.first)
  }
}
