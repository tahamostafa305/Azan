package com.taha.azanquran

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.KhatmahPlanState
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.quran.KhatmahShareHelper
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.MosqueQuietToggleResult
import com.taha.azanquran.notifications.SmartFajrChallengeHelper
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EnhancementsRound2Test {

  @Test
  fun smartFajrChallenge_requiresPuzzleOnlyForFajrWhenEnabled() {
    assertTrue(SmartFajrChallengeHelper.isChallengeRequired(PrayerName.FAJR, true))
    assertFalse(SmartFajrChallengeHelper.isChallengeRequired(PrayerName.FAJR, false))
    assertFalse(SmartFajrChallengeHelper.isChallengeRequired(PrayerName.DHUHR, true))
    assertFalse(SmartFajrChallengeHelper.isChallengeRequired(PrayerName.ISHA, true))
    assertFalse(SmartFajrChallengeHelper.isChallengeRequired(null, true))
  }

  @Test
  fun smartFajrChallenge_generatesValidMathPuzzleWithFourDistinctOptions() {
    val problem = SmartFajrChallengeHelper.generateMathProblem(Random(42))
    assertEquals(problem.first + problem.second, problem.answer)
    assertEquals(4, problem.options.size)
    assertEquals(4, problem.options.toSet().size)
    assertTrue(problem.options.contains(problem.answer))
    assertTrue(problem.questionLabel.contains("+"))
  }

  @Test
  fun khatmahShareHelper_resolvesJuzAndFormatsArabicAndEnglishMessages() {
    assertEquals(1, KhatmahShareHelper.resolveJuzForPage(1).juzNumber)
    assertEquals(2, KhatmahShareHelper.resolveJuzForPage(22).juzNumber)
    assertEquals(30, KhatmahShareHelper.resolveJuzForPage(604).juzNumber)

    val state = KhatmahPlanState(
      dailyGoalPages = 20,
      currentPage = 122,
      highestPageReached = 151,
      todayPagesRead = 12,
      totalKhatmahsCompleted = 2,
    )

    val arText = KhatmahShareHelper.buildShareText(state, AppLanguage.AR)
    assertTrue(arText.contains("الجزء 7"))
    assertTrue(arText.contains("122 / 604"))
    assertTrue(arText.contains("25%"))
    assertTrue(arText.contains("2"))

    val enText = KhatmahShareHelper.buildShareText(state, AppLanguage.EN)
    assertTrue(enText.contains("Juz 7"))
    assertTrue(enText.contains("122 / 604"))
    assertTrue(enText.contains("25%"))
    assertTrue(enText.contains("Completed Khatmahs: 2"))
  }

  @Test
  fun mosqueQuietMode_togglesOnWith30MinWindowAndRestoresOnSecondTap() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
    AutoSilentDndManager.restorePreviousRingerMode(context)

    val now = 1_700_000_000_000L
    val activateResult = AutoSilentDndManager.toggleMosqueQuietMode(
      context = context,
      durationMinutes = 30,
      nowMillis = now,
    )
    assertTrue(
      activateResult == MosqueQuietToggleResult.ACTIVATED_VIBRATE ||
        activateResult == MosqueQuietToggleResult.ACTIVATED_DND_SILENT,
    )

    val activeStatus = AutoSilentDndManager.getMosqueQuietStatus(context, now + 60_000L)
    assertTrue(activeStatus.isActive)
    assertEquals(29, activeStatus.remainingMinutes)

    val restoreResult = AutoSilentDndManager.toggleMosqueQuietMode(
      context = context,
      durationMinutes = 30,
      nowMillis = now + 60_000L,
    )
    assertEquals(MosqueQuietToggleResult.RESTORED_NORMAL, restoreResult)
    assertFalse(AutoSilentDndManager.getMosqueQuietStatus(context, now + 60_000L).isActive)
    assertEquals(AudioManager.RINGER_MODE_NORMAL, audioManager.ringerMode)
  }
}
