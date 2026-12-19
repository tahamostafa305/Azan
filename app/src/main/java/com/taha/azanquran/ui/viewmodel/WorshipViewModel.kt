package com.taha.azanquran.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.DailyDhikrRepository
import com.taha.azanquran.data.local.DhikrDailyHistoryRow
import com.taha.azanquran.data.local.LocalWorshipRepository
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.UserProfile
import com.taha.azanquran.data.local.UserProfileEntity
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.model.AchievementBadge
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.worship.PrayerStreakCalculator
import com.taha.azanquran.domain.worship.PrayerStreakSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class WorshipViewModel(
  private val repository: LocalWorshipRepository,
  private val initialMethod: String,
  private val dailyDhikrRepository: DailyDhikrRepository? = null,
  private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {

  private val mutationMutex = Mutex()
  private val _todayDateKey = MutableStateFlow(todayDateKey())
  val currentDateKey: StateFlow<String> = _todayDateKey.asStateFlow()

  val exemptionPauseEnabled: StateFlow<Boolean> =
    (settingsRepository?.settingsFlow?.map { it.prayerExemptionPauseEnabled }
      ?: kotlinx.coroutines.flow.flowOf(false))
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

  val currentUserId: String = repository.currentUserId

  private val _actionError = MutableStateFlow<String?>(null)
  val actionError: StateFlow<String?> = _actionError.asStateFlow()

  private val _localTasbihSession = MutableStateFlow(0)
  val localTasbihSession: StateFlow<Int> = _localTasbihSession.asStateFlow()

  val dailyDhikrList: StateFlow<List<DailyDhikrEntity>> =
    _todayDateKey.flatMapLatest { dateKey ->
      dailyDhikrRepository?.observeDailyDhikr(dateKey) ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val dailyDhikrTotal: StateFlow<Int> =
    _todayDateKey.flatMapLatest { dateKey ->
      dailyDhikrRepository?.observeDailyTotal(dateKey) ?: kotlinx.coroutines.flow.flowOf(0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

  val dailyDhikrGoal: StateFlow<Int> =
    (settingsRepository?.settingsFlow?.map { it.dailyDhikrGoal }
      ?: kotlinx.coroutines.flow.flowOf(266))
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 266)

  val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile()
    .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
    .catch { error ->
      Log.w(TAG, "Error observing profile", error)
      emit(UiState.Error(error.message ?: "Failed to load profile"))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val logsState: StateFlow<UiState<List<WorshipLog>>> = repository.observeWorshipLogs()
    .map<List<WorshipLog>, UiState<List<WorshipLog>>> { UiState.Success(it) }
    .catch { error ->
      Log.w(TAG, "Error observing worship logs", error)
      emit(UiState.Error(error.message ?: "Failed to load worship logs"))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val prayerStreakSummary: StateFlow<PrayerStreakSummary> = combine(
    logsState,
    _todayDateKey,
    settingsRepository?.settingsFlow ?: kotlinx.coroutines.flow.flowOf(UserAppSettings()),
  ) { logsUi, todayKey, settings ->
    val logs = (logsUi as? UiState.Success)?.data.orEmpty()
    PrayerStreakCalculator.compute(
      logs = logs,
      todayDateKey = todayKey,
      excusedDateKeys = settings.excusedDateKeys,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PrayerStreakSummary())

  val dailyDhikrHistory: StateFlow<List<DhikrDailyHistoryRow>> = combine(
    dailyDhikrRepository?.observeDailyHistory(30) ?: kotlinx.coroutines.flow.flowOf(emptyList()),
    logsState,
    dailyDhikrGoal,
  ) { dhikrRows, logsUi, overallGoal ->
    val byDate = LinkedHashMap<String, DhikrDailyHistoryRow>()
    dhikrRows.forEach { row -> byDate[row.dateKey] = row }
    val logs = (logsUi as? UiState.Success)?.data.orEmpty()
    logs.forEach { log ->
      val logDhikr = log.dhikrCount.toInt().coerceAtLeast(0)
      val existing = byDate[log.dateKey]
      if (existing == null && logDhikr > 0) {
        byDate[log.dateKey] = DhikrDailyHistoryRow(
          dateKey = log.dateKey,
          totalCount = logDhikr,
          totalTarget = overallGoal,
          completedGoals = if (logDhikr >= overallGoal) 1 else 0,
          totalGoals = 1,
        )
      } else if (existing != null && logDhikr > existing.totalCount) {
        byDate[log.dateKey] = existing.copy(totalCount = logDhikr)
      }
    }
    byDate.values.sortedByDescending { it.dateKey }.take(30)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val badgesState: StateFlow<List<AchievementBadge>> = combine(
    profileState,
    logsState,
    _todayDateKey,
  ) { profUi, logsUi, todayKey ->
    val prof = (profUi as? UiState.Success)?.data
    val logs = (logsUi as? UiState.Success)?.data.orEmpty()
    val unlocked = prof?.unlockedBadges.orEmpty().toSet()
    val totalPrayers = prof?.totalPrayersLogged ?: 0L
    val totalDhikr = prof?.totalDhikrCount ?: 0L
    val streak = prof?.streakDays ?: 0L
    val todayLog = logs.firstOrNull { it.dateKey == todayKey }

    listOf(
      AchievementBadge(
        id = "first_step",
        titleKey = "First Step",
        descKey = "Joined Taha Azan & began your prayer log",
        unlocked = "first_step" in unlocked || totalPrayers >= 1,
      ),
      AchievementBadge(
        id = "dawn_guardian",
        titleKey = "Dawn Guardian",
        descKey = "Completed Fajr prayer",
        unlocked = "dawn_guardian" in unlocked || todayLog?.fajrDone == true || logs.any { it.fajrDone },
      ),
      AchievementBadge(
        id = "five_pillars_day",
        titleKey = "Full Day of Light",
        descKey = "Logged all 5 daily prayers in one day",
        unlocked = "five_pillars_day" in unlocked || logs.any { it.completedFardCount() == 5 },
      ),
      AchievementBadge(
        id = "tasbih_100",
        titleKey = "Remembrance 100",
        descKey = "Completed 100 Tasbih dhikr glorifications",
        unlocked = "tasbih_100" in unlocked || totalDhikr >= 100,
      ),
      AchievementBadge(
        id = "streak_7",
        titleKey = "7-Day Steadfast",
        descKey = "Maintained a 7-day prayer streak",
        unlocked = "streak_7" in unlocked || streak >= 7,
      ),
      AchievementBadge(
        id = "quran_reader",
        titleKey = "Companion of the Qur'an",
        descKey = "Logged Qur'an reading pages",
        unlocked = "quran_reader" in unlocked || logs.any { it.quranPages > 0 },
      ),
      AchievementBadge(
        id = "quran_lover",
        titleKey = "Qur'an Lover",
        descKey = "Read over 1,000 Ayahs of the Noble Qur'an",
        unlocked = "quran_lover" in unlocked || (prof?.totalAyahsRead ?: 0L) > 1000L,
      ),
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  init {
    viewModelScope.launch(Dispatchers.IO) {
      val initialKey = todayDateKey()
      _todayDateKey.value = initialKey
      repository.ensureUserProfile(UserProfileEntity.DEFAULT_PROFILE_NAME, initialMethod)
      dailyDhikrRepository?.ensureDateSeeded(initialKey)
    }
    if (settingsRepository != null) {
      viewModelScope.launch(Dispatchers.IO) {
        combine(
          settingsRepository.settingsFlow,
          _todayDateKey,
        ) { settings, todayKey ->
          Triple(settings.prayerExemptionPauseEnabled, todayKey !in settings.excusedDateKeys, todayKey)
        }.collect { (paused, missingToday, todayKey) ->
          if (paused && missingToday) {
            settingsRepository.markDateExcused(todayKey)
          }
        }
      }
    }
  }

  fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun refreshCurrentDate() {
    val latest = todayDateKey()
    if (_todayDateKey.value != latest) {
      _todayDateKey.value = latest
      viewModelScope.launch(Dispatchers.IO) {
        dailyDhikrRepository?.ensureDateSeeded(latest)
      }
    }
  }

  fun updateDisplayName(newName: String) {
    viewModelScope.launch {
      val res = repository.updateDisplayName(newName)
      if (res.isFailure) {
        _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update name"
      }
    }
  }

  fun setExemptionPauseEnabled(enabled: Boolean) {
    val repo = settingsRepository ?: return
    viewModelScope.launch {
      repo.setPrayerExemptionPauseEnabled(enabled)
    }
  }

  fun togglePrayer(prayer: PrayerName) {
    togglePrayerForDate(todayDateKey(), prayer)
  }

  fun togglePrayerForDate(dateKey: String, prayer: PrayerName) {
    if (!prayer.isFard) return
    viewModelScope.launch {
      mutationMutex.withLock {
        val current = repository.getWorshipLogForDateOnce(dateKey) ?: WorshipLog(dateKey = dateKey)
        val prevDone = when (prayer) {
          PrayerName.FAJR -> current.fajrDone
          PrayerName.DHUHR -> current.dhuhrDone
          PrayerName.ASR -> current.asrDone
          PrayerName.MAGHRIB -> current.maghribDone
          PrayerName.ISHA -> current.ishaDone
          PrayerName.SUNRISE -> false
        }
        val nextDone = !prevDone
        val updated = when (prayer) {
          PrayerName.FAJR -> current.copy(fajrDone = nextDone)
          PrayerName.DHUHR -> current.copy(dhuhrDone = nextDone)
          PrayerName.ASR -> current.copy(asrDone = nextDone)
          PrayerName.MAGHRIB -> current.copy(maghribDone = nextDone)
          PrayerName.ISHA -> current.copy(ishaDone = nextDone)
          PrayerName.SUNRISE -> current
        }
        val delta = if (nextDone) 1L else -1L
        saveWorshipUpdateLocked(updated, deltaPrayers = delta, deltaDhikr = 0L)
      }
    }
  }

  fun markAllPrayersForDate(dateKey: String) {
    viewModelScope.launch {
      mutationMutex.withLock {
        val current = repository.getWorshipLogForDateOnce(dateKey) ?: WorshipLog(dateKey = dateKey)
        val prevCount = current.completedFardCount()
        val markDone = prevCount < 5
        val updated = current.copy(
          fajrDone = markDone,
          dhuhrDone = markDone,
          asrDone = markDone,
          maghribDone = markDone,
          ishaDone = markDone,
        )
        val delta = (updated.completedFardCount() - prevCount).toLong()
        saveWorshipUpdateLocked(updated, deltaPrayers = delta, deltaDhikr = 0L)
      }
    }
  }

  fun incrementTasbih(amount: Int = 1) {
    if (amount == 0) return
    _localTasbihSession.value += amount
    val dateKey = todayDateKey()
    refreshCurrentDate()
    viewModelScope.launch {
      mutationMutex.withLock {
        val current = repository.getWorshipLogForDateOnce(dateKey) ?: WorshipLog(dateKey = dateKey)
        val updated = current.copy(dhikrCount = (current.dhikrCount + amount).coerceAtLeast(0L))
        saveWorshipUpdateLocked(updated, deltaPrayers = 0L, deltaDhikr = amount.toLong())
      }
    }
  }

  fun resetLocalTasbihSession() {
    _localTasbihSession.value = 0
  }

  fun incrementDailyDhikr(entry: DailyDhikrEntity, delta: Int = 1) {
    if (delta <= 0) return
    val dateKey = entry.dateKey.ifBlank { todayDateKey() }
    refreshCurrentDate()
    viewModelScope.launch {
      mutationMutex.withLock {
        val res = dailyDhikrRepository?.increment(entry, delta)
        if (res != null && res.isFailure) {
          _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update dhikr"
          return@withLock
        }
        val current = repository.getWorshipLogForDateOnce(dateKey) ?: WorshipLog(dateKey = dateKey)
        val updated = current.copy(dhikrCount = current.dhikrCount + delta)
        saveWorshipUpdateLocked(updated, deltaPrayers = 0L, deltaDhikr = delta.toLong())
      }
    }
  }

  fun resetDailyDhikr(entry: DailyDhikrEntity) {
    viewModelScope.launch {
      val res = dailyDhikrRepository?.reset(entry)
      if (res != null && res.isFailure) {
        _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to reset dhikr"
      }
    }
  }

  fun updateDailyDhikrTarget(entry: DailyDhikrEntity, newTarget: Int) {
    viewModelScope.launch {
      val res = dailyDhikrRepository?.updateTarget(entry, newTarget)
      if (res != null && res.isFailure) {
        _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update dhikr goal"
      }
    }
  }

  fun addCustomDailyDhikr(arabicPhrase: String, transliteration: String, targetCount: Int) {
    val dateKey = todayDateKey()
    refreshCurrentDate()
    viewModelScope.launch {
      val res = dailyDhikrRepository?.addCustomDhikr(
        dateKey = dateKey,
        arabicPhrase = arabicPhrase,
        transliteration = transliteration,
        targetCount = targetCount,
      )
      if (res != null && res.isFailure) {
        _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add dhikr"
      }
    }
  }

  fun deleteDailyDhikr(entry: DailyDhikrEntity) {
    viewModelScope.launch {
      val res = dailyDhikrRepository?.delete(entry)
      if (res != null && res.isFailure) {
        _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to remove dhikr"
      }
    }
  }

  fun setDailyDhikrGoal(goal: Int) {
    val repo = settingsRepository ?: return
    viewModelScope.launch {
      repo.setDailyDhikrGoal(goal)
    }
  }

  fun adjustQuranPages(delta: Long) {
    val dateKey = todayDateKey()
    refreshCurrentDate()
    viewModelScope.launch {
      mutationMutex.withLock {
        val current = repository.getWorshipLogForDateOnce(dateKey) ?: WorshipLog(dateKey = dateKey)
        val updated = current.copy(quranPages = (current.quranPages + delta).coerceIn(0L, 604L))
        saveWorshipUpdateLocked(updated, deltaPrayers = 0L, deltaDhikr = 0L)
      }
    }
  }

  fun adjustSunnah(delta: Long) {
    val dateKey = todayDateKey()
    refreshCurrentDate()
    viewModelScope.launch {
      mutationMutex.withLock {
        val current = repository.getWorshipLogForDateOnce(dateKey) ?: WorshipLog(dateKey = dateKey)
        val updated = current.copy(sunnahCount = (current.sunnahCount + delta).coerceIn(0L, 50L))
        saveWorshipUpdateLocked(updated, deltaPrayers = 0L, deltaDhikr = 0L)
      }
    }
  }

  private suspend fun saveWorshipUpdateLocked(
    updated: WorshipLog,
    deltaPrayers: Long,
    deltaDhikr: Long,
  ) {
    val prof = repository.getUserProfileOnce()
    val allLogs = repository.getRecentWorshipLogsOnce(365)
    val newTotalDhikr = ((prof?.totalDhikrCount ?: 0L) + deltaDhikr).coerceAtLeast(0L)

    val mergedLogs = allLogs.filterNot { it.dateKey == updated.dateKey } + updated
    val streak = computeConsecutivePrayerStreak(mergedLogs, todayDateKey())

    val badges = buildSet {
      addAll(prof?.unlockedBadges.orEmpty())
      add("first_step")
      if (updated.fajrDone) add("dawn_guardian")
      if (updated.completedFardCount() == 5) add("five_pillars_day")
      if (newTotalDhikr >= 100L) add("tasbih_100")
      if (streak >= 7L) add("streak_7")
      if (updated.quranPages > 0L) add("quran_reader")
    }.toList()

    val res = repository.upsertTodayLogAndStats(
      dateKey = updated.dateKey,
      fajrDone = updated.fajrDone,
      dhuhrDone = updated.dhuhrDone,
      asrDone = updated.asrDone,
      maghribDone = updated.maghribDone,
      ishaDone = updated.ishaDone,
      sunnahCount = updated.sunnahCount,
      dhikrCount = updated.dhikrCount,
      quranPages = updated.quranPages,
      deltaPrayers = deltaPrayers,
      deltaDhikr = deltaDhikr,
      streakDays = streak,
      badges = badges,
    )
    if (res.isFailure) {
      _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save worship update"
    }
  }

  internal fun computeConsecutivePrayerStreak(
    logs: List<WorshipLog>,
    referenceDateKey: String,
  ): Long {
    val activeJdns = logs.mapNotNull { log ->
      if (log.completedFardCount() > 0) parseDateKeyToJdn(log.dateKey) else null
    }.toHashSet()
    if (activeJdns.isEmpty()) return 0L

    val refJdn = parseDateKeyToJdn(referenceDateKey) ?: return 0L
    var cursor = when {
      refJdn in activeJdns -> refJdn
      (refJdn - 1) in activeJdns -> refJdn - 1
      else -> return 0L
    }
    var consecutive = 0L
    while (cursor in activeJdns) {
      consecutive++
      cursor--
    }
    return consecutive
  }

  private fun parseDateKeyToJdn(dateKey: String): Int? {
    val parts = dateKey.trim().split("-")
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (month !in 1..12 || day !in 1..31) return null
    return HijriDateConverter.gregorianToJdn(year, month, day)
  }

  /**
   * Evaluates reading milestones on [UserProfileEntity] and unlocks new achievement badges
   * such as `"quran_lover"` when [UserProfileEntity.totalAyahsRead] exceeds 1,000 Ayahs.
   */
  fun checkAndUnlockBadges(profile: UserProfileEntity): UserProfileEntity {
    val badges = profile.unlockedBadgesCsv
      .split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toMutableList()
    if (profile.totalAyahsRead > 1000L && !badges.contains("quran_lover")) {
      badges.add("quran_lover")
    }
    if (profile.readingStreak >= 7 && !badges.contains("streak_7")) {
      badges.add("streak_7")
    }
    if (profile.totalAyahsRead > 0L && !badges.contains("quran_reader")) {
      badges.add("quran_reader")
    }
    return profile.copy(unlockedBadgesCsv = badges.joinToString(","))
  }

  fun recordQuranReading(ayahsReadDelta: Long) {
    if (ayahsReadDelta <= 0L) return
    viewModelScope.launch {
      val res = repository.recordQuranReadingProgress(ayahsReadDelta)
      if (res.isFailure) {
        _actionError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update reading progress"
      }
    }
  }

  fun clearError() {
    _actionError.value = null
  }

  private companion object {
    const val TAG = "WorshipVM"
  }
}
