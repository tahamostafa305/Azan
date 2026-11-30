package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WorshipDao {
  @Query("SELECT * FROM user_profiles WHERE id = :id LIMIT 1")
  fun observeProfile(id: String = UserProfileEntity.LOCAL_USER_ID): Flow<UserProfileEntity?>

  @Query("SELECT * FROM user_profiles WHERE id = :id LIMIT 1")
  suspend fun getProfileOnce(id: String = UserProfileEntity.LOCAL_USER_ID): UserProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: UserProfileEntity)

  @Query("UPDATE user_profiles SET displayName = :name, updatedAtMillis = :updatedAt WHERE id = :id")
  suspend fun updateDisplayName(
    name: String,
    updatedAt: Long = System.currentTimeMillis(),
    id: String = UserProfileEntity.LOCAL_USER_ID,
  )

  @Query("SELECT * FROM worship_logs ORDER BY dateKey DESC LIMIT 365")
  fun observeWorshipLogs(): Flow<List<WorshipLogEntity>>

  @Query("SELECT * FROM worship_logs ORDER BY dateKey DESC LIMIT :limit")
  suspend fun getRecentWorshipLogsOnce(limit: Int = 90): List<WorshipLogEntity>

  @Query("SELECT * FROM worship_logs WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getWorshipLogForDate(dateKey: String): WorshipLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorshipLog(log: WorshipLogEntity)

  @Transaction
  suspend fun upsertLogAndUpdateProfileAtomic(
    logEntity: WorshipLogEntity,
    deltaPrayers: Long,
    deltaDhikr: Long,
    streakDays: Long,
    badges: List<String>,
    quranPages: Long,
  ) {
    upsertWorshipLog(logEntity)
    val profile = getProfileOnce() ?: UserProfileEntity()
    val baseUpdated = profile.copy(
      totalPrayersLogged = (profile.totalPrayersLogged + deltaPrayers).coerceAtLeast(0L),
      totalDhikrCount = (profile.totalDhikrCount + deltaDhikr).coerceAtLeast(0L),
      streakDays = streakDays.coerceAtLeast(0L),
      unlockedBadgesCsv = badges.take(20).joinToString(","),
      updatedAtMillis = System.currentTimeMillis(),
    )
    val updatedProfile = if (quranPages > 0L) {
      updateStreak(baseUpdated, ayahsReadDelta = 0L)
    } else {
      baseUpdated
    }
    upsertProfile(updatedProfile)
  }

  @Transaction
  suspend fun recordQuranReadingAtomic(ayahsReadDelta: Long): UserProfileEntity {
    val existing = getProfileOnce() ?: UserProfileEntity()
    val streakUpdated = updateStreak(existing, ayahsReadDelta = ayahsReadDelta)
    val badges = streakUpdated.unlockedBadgesCsv
      .split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toMutableSet()
    if (streakUpdated.totalAyahsRead > 0L) badges.add("quran_reader")
    if (streakUpdated.totalAyahsRead > 1000L) badges.add("quran_lover")
    if (streakUpdated.readingStreak >= 7) badges.add("streak_7")
    val updated = streakUpdated.copy(unlockedBadgesCsv = badges.joinToString(","))
    upsertProfile(updated)
    return updated
  }
}
