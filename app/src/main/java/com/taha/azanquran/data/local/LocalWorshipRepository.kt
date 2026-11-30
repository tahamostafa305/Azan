package com.taha.azanquran.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class UserProfile(
  val id: String = UserProfileEntity.LOCAL_USER_ID,
  val userId: String = UserProfileEntity.LOCAL_USER_ID,
  val displayName: String = UserProfileEntity.DEFAULT_PROFILE_NAME,
  val preferredMethod: String = "MWL",
  val streakDays: Long = 0L,
  val totalPrayersLogged: Long = 0L,
  val totalDhikrCount: Long = 0L,
  val unlockedBadges: List<String> = emptyList(),
  val readingStreak: Int = 0,
  val lastReadingDate: Long = 0L,
  val totalAyahsRead: Long = 0L,
  val unlockedMedals: List<String> = emptyList(),
)

data class WorshipLog(
  val id: String = "",
  val userId: String = UserProfileEntity.LOCAL_USER_ID,
  val dateKey: String = "",
  val fajrDone: Boolean = false,
  val dhuhrDone: Boolean = false,
  val asrDone: Boolean = false,
  val maghribDone: Boolean = false,
  val ishaDone: Boolean = false,
  val sunnahCount: Long = 0L,
  val dhikrCount: Long = 0L,
  val quranPages: Long = 0L,
) {
  fun completedFardCount(): Int =
    listOf(fajrDone, dhuhrDone, asrDone, maghribDone, ishaDone).count { it }
}

class LocalWorshipRepository(private val dao: WorshipDao) {

  val currentUserId: String = UserProfileEntity.LOCAL_USER_ID

  fun observeUserProfile(): Flow<UserProfile?> =
    dao.observeProfile().map { entity -> entity?.toDomain() }

  fun observeWorshipLogs(): Flow<List<WorshipLog>> =
    dao.observeWorshipLogs().map { list -> list.map { it.toDomain() } }

  suspend fun getUserProfileOnce(): UserProfile? =
    dao.getProfileOnce()?.toDomain()

  suspend fun getRecentWorshipLogsOnce(limit: Int = 365): List<WorshipLog> =
    dao.getRecentWorshipLogsOnce(limit).map { it.toDomain() }

  suspend fun getWorshipLogForDateOnce(dateKey: String): WorshipLog? =
    dao.getWorshipLogForDate(dateKey)?.toDomain()

  suspend fun ensureUserProfile(
    displayName: String = UserProfileEntity.DEFAULT_PROFILE_NAME,
    preferredMethod: String = "MWL",
  ): Result<UserProfile> {
    return try {
      val existing = dao.getProfileOnce()
      if (existing != null) {
        return Result.success(existing.toDomain())
      }
      val safeName = displayName.trim().ifBlank { UserProfileEntity.DEFAULT_PROFILE_NAME }.take(80)
      val entity = UserProfileEntity(
        id = UserProfileEntity.LOCAL_USER_ID,
        displayName = safeName,
        preferredMethod = preferredMethod,
        streakDays = 0L,
        totalPrayersLogged = 0L,
        totalDhikrCount = 0L,
        unlockedBadgesCsv = "first_step",
      )
      dao.upsertProfile(entity)
      Result.success(entity.toDomain())
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun updateDisplayName(newName: String): Result<Unit> {
    return try {
      val safeName = newName.trim().ifBlank { UserProfileEntity.DEFAULT_PROFILE_NAME }.take(80)
      val existing = dao.getProfileOnce()
      if (existing == null) {
        dao.upsertProfile(UserProfileEntity(displayName = safeName))
      } else {
        dao.updateDisplayName(safeName)
      }
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun upsertTodayLogAndStats(
    dateKey: String,
    fajrDone: Boolean,
    dhuhrDone: Boolean,
    asrDone: Boolean,
    maghribDone: Boolean,
    ishaDone: Boolean,
    sunnahCount: Long,
    dhikrCount: Long,
    quranPages: Long,
    deltaPrayers: Long,
    deltaDhikr: Long,
    streakDays: Long,
    badges: List<String>,
  ): Result<Unit> {
    return try {
      val logEntity = WorshipLogEntity(
        dateKey = dateKey,
        fajrDone = fajrDone,
        dhuhrDone = dhuhrDone,
        asrDone = asrDone,
        maghribDone = maghribDone,
        ishaDone = ishaDone,
        sunnahCount = sunnahCount.coerceIn(0L, 50L),
        dhikrCount = dhikrCount.coerceIn(0L, 100000L),
        quranPages = quranPages.coerceIn(0L, 604L),
        updatedAtMillis = System.currentTimeMillis(),
      )
      dao.upsertLogAndUpdateProfileAtomic(
        logEntity = logEntity,
        deltaPrayers = deltaPrayers,
        deltaDhikr = deltaDhikr,
        streakDays = streakDays,
        badges = badges,
        quranPages = quranPages,
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun recordQuranReadingProgress(ayahsReadDelta: Long = 0L): Result<UserProfile> {
    return try {
      val updated = dao.recordQuranReadingAtomic(ayahsReadDelta)
      Result.success(updated.toDomain())
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}

private fun UserProfileEntity.toDomain() = UserProfile(
  id = id,
  userId = id,
  displayName = displayName,
  preferredMethod = preferredMethod,
  streakDays = streakDays,
  totalPrayersLogged = totalPrayersLogged,
  totalDhikrCount = totalDhikrCount,
  unlockedBadges = unlockedBadgesCsv.split(",").filter { it.isNotBlank() },
  readingStreak = readingStreak,
  lastReadingDate = lastReadingDate,
  totalAyahsRead = totalAyahsRead,
  unlockedMedals = unlockedMedals.split(",").filter { it.isNotBlank() },
)

private fun WorshipLogEntity.toDomain() = WorshipLog(
  id = dateKey,
  userId = UserProfileEntity.LOCAL_USER_ID,
  dateKey = dateKey,
  fajrDone = fajrDone,
  dhuhrDone = dhuhrDone,
  asrDone = asrDone,
  maghribDone = maghribDone,
  ishaDone = ishaDone,
  sunnahCount = sunnahCount,
  dhikrCount = dhikrCount,
  quranPages = quranPages,
)
