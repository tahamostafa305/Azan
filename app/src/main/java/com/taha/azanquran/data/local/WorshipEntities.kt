package com.taha.azanquran.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
  @PrimaryKey val id: String = LOCAL_USER_ID,
  val displayName: String = DEFAULT_PROFILE_NAME,
  val preferredMethod: String = "MWL",
  val streakDays: Long = 0L,
  val totalPrayersLogged: Long = 0L,
  val totalDhikrCount: Long = 0L,
  val unlockedBadgesCsv: String = "first_step",
  val readingStreak: Int = 0,
  val lastReadingDate: Long = 0L,
  val totalAyahsRead: Long = 0L,
  val unlockedMedals: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  companion object {
    const val LOCAL_USER_ID = "local_user"
    const val DEFAULT_PROFILE_NAME = "Taha Azan"
  }
}

private const val ONE_DAY_MILLIS = 86_400_000L

/**
 * Updates the consecutive Quran reading streak and total Ayahs read on [UserProfileEntity].
 * - First reading session initializes streak to 1.
 * - Multiple sessions within the same calendar day keep the streak steady without double-counting.
 * - Sessions within 48 hours on the next day increment [UserProfileEntity.readingStreak].
 * - Longer gaps reset the streak to 1.
 */
fun updateStreak(
  profile: UserProfileEntity,
  ayahsReadDelta: Long = 0L,
  nowMillis: Long = System.currentTimeMillis(),
): UserProfileEntity {
  val elapsed = nowMillis - profile.lastReadingDate
  val newStreak = when {
    profile.lastReadingDate <= 0L -> 1
    elapsed in 0L until ONE_DAY_MILLIS -> profile.readingStreak.coerceAtLeast(1)
    elapsed in ONE_DAY_MILLIS until (ONE_DAY_MILLIS * 2L) -> profile.readingStreak + 1
    else -> 1
  }
  val newTotalAyahs = (profile.totalAyahsRead + ayahsReadDelta.coerceAtLeast(0L)).coerceAtLeast(0L)
  val medals = profile.unlockedMedals
    .split(",")
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .toMutableSet()
  if (newStreak >= 7) medals.add("week_reader")
  if (newTotalAyahs >= 200L) medals.add("first_juz")

  return profile.copy(
    readingStreak = newStreak,
    lastReadingDate = nowMillis,
    totalAyahsRead = newTotalAyahs,
    unlockedMedals = medals.joinToString(","),
    updatedAtMillis = nowMillis,
  )
}

@Entity(tableName = "worship_logs")
data class WorshipLogEntity(
  @PrimaryKey val dateKey: String,
  val fajrDone: Boolean = false,
  val dhuhrDone: Boolean = false,
  val asrDone: Boolean = false,
  val maghribDone: Boolean = false,
  val ishaDone: Boolean = false,
  val sunnahCount: Long = 0L,
  val dhikrCount: Long = 0L,
  val quranPages: Long = 0L,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)
