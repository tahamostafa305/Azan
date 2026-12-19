package com.taha.azanquran.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalWorshipRepositoryTest {

  private lateinit var db: NoorAzanDatabase
  private lateinit var repository: LocalWorshipRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = LocalWorshipRepository(db.worshipDao())
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun ensureUserProfile_defaultsToTaha_and_updatesLogs() = runBlocking {
    val profile = repository.ensureUserProfile().getOrThrow()
    assertEquals("Taha Azan", profile.displayName)

    repository.upsertTodayLogAndStats(
      dateKey = "2026-11-14",
      fajrDone = true,
      dhuhrDone = true,
      asrDone = false,
      maghribDone = false,
      ishaDone = false,
      sunnahCount = 2L,
      dhikrCount = 33L,
      quranPages = 4L,
      deltaPrayers = 2L,
      deltaDhikr = 33L,
      streakDays = 1L,
      badges = listOf("first_step", "dawn_guardian"),
    ).getOrThrow()

    val updatedProfile = repository.observeUserProfile().first()
    assertEquals(2L, updatedProfile?.totalPrayersLogged)
    assertEquals(33L, updatedProfile?.totalDhikrCount)

    val logs = repository.observeWorshipLogs().first()
    assertEquals(1, logs.size)
    assertTrue(logs.first().fajrDone)
  }

  @Test
  fun worshipViewModel_serializesConcurrentTogglesAndTasbihIncrements() = runBlocking {
    repository.ensureUserProfile().getOrThrow()
    val viewModel = com.taha.azanquran.ui.viewmodel.WorshipViewModel(
      repository = repository,
      initialMethod = "egypt",
    )
    val dateKey = viewModel.todayDateKey()

    // Trigger rapid concurrent mutations without awaiting between calls
    viewModel.togglePrayerForDate(dateKey, com.taha.azanquran.domain.model.PrayerName.FAJR)
    viewModel.togglePrayerForDate(dateKey, com.taha.azanquran.domain.model.PrayerName.DHUHR)
    viewModel.togglePrayerForDate(dateKey, com.taha.azanquran.domain.model.PrayerName.ASR)
    repeat(5) {
      viewModel.incrementTasbih(3)
    }

    var settled = false
    repeat(60) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      val profile = repository.getUserProfileOnce()
      val log = repository.getWorshipLogForDateOnce(dateKey)
      if (profile?.totalPrayersLogged == 3L &&
        profile.totalDhikrCount == 15L &&
        log?.fajrDone == true &&
        log.dhuhrDone == true &&
        log.asrDone == true &&
        log.dhikrCount == 15L
      ) {
        settled = true
        return@repeat
      }
      kotlinx.coroutines.delay(25L)
    }

    assertTrue("Expected concurrent WorshipViewModel mutations to preserve all prayer and dhikr updates", settled)
    viewModel.refreshCurrentDate()
    assertEquals(dateKey, viewModel.currentDateKey.value)
  }
}
