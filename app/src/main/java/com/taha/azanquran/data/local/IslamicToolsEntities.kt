package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Tracks missed Fard prayers (Qada) and missed Ramadan fasts remaining to be made up.
 */
@Entity(tableName = "qada_progress")
data class QadaProgressEntity(
  @PrimaryKey
  val id: Int = 1,
  val fajrRemaining: Int = 0,
  val dhuhrRemaining: Int = 0,
  val asrRemaining: Int = 0,
  val maghribRemaining: Int = 0,
  val ishaRemaining: Int = 0,
  val witrRemaining: Int = 0,
  val fastsRemaining: Int = 0,
  val totalCompletedCount: Int = 0,
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val totalPrayersRemaining: Int
    get() = fajrRemaining + dhuhrRemaining + asrRemaining + maghribRemaining + ishaRemaining + witrRemaining
}

/**
 * User-saved local mosques with custom congregation Iqamah schedules.
 */
@Entity(tableName = "saved_mosques")
data class SavedMosqueEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0L,
  val name: String,
  val neighborhood: String = "",
  val fajrIqamah: String = "05:30",
  val dhuhrIqamah: String = "12:30",
  val asrIqamah: String = "15:45",
  val maghribIqamah: String = "17:45",
  val ishaIqamah: String = "19:30",
  val jumuahTime: String = "12:45",
  val isPrimary: Boolean = false,
  val latitude: Double? = null,
  val longitude: Double? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Personal Hijri calendar events & reminders authored by the user.
 */
@Entity(tableName = "custom_hijri_events")
data class CustomHijriEventEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0L,
  val title: String,
  val hijriMonth: Int, // 1..12
  val hijriDay: Int,   // 1..30
  val notes: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface IslamicToolsDao {
  @Query("SELECT * FROM qada_progress WHERE id = 1")
  fun observeQada(): Flow<QadaProgressEntity?>

  @Query("SELECT * FROM qada_progress WHERE id = 1")
  suspend fun getQadaOnce(): QadaProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQada(entity: QadaProgressEntity)

  @Query("SELECT * FROM saved_mosques ORDER BY isPrimary DESC, createdAtMillis DESC")
  fun observeSavedMosques(): Flow<List<SavedMosqueEntity>>

  @Query("SELECT * FROM saved_mosques ORDER BY isPrimary DESC, createdAtMillis DESC")
  suspend fun getSavedMosquesOnce(): List<SavedMosqueEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMosque(mosque: SavedMosqueEntity): Long

  @Query("DELETE FROM saved_mosques WHERE id = :id")
  suspend fun deleteMosque(id: Long)

  @Query("UPDATE saved_mosques SET isPrimary = 0")
  suspend fun clearPrimaryMosqueFlag()

  @Transaction
  suspend fun saveMosqueAtomic(mosque: SavedMosqueEntity): Long {
    if (mosque.isPrimary) {
      clearPrimaryMosqueFlag()
    }
    return upsertMosque(mosque)
  }

  @Query("SELECT * FROM custom_hijri_events ORDER BY hijriMonth ASC, hijriDay ASC")
  fun observeCustomEvents(): Flow<List<CustomHijriEventEntity>>

  @Query("SELECT * FROM custom_hijri_events ORDER BY hijriMonth ASC, hijriDay ASC")
  suspend fun getCustomEventsOnce(): List<CustomHijriEventEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomEvent(event: CustomHijriEventEntity): Long

  @Query("DELETE FROM custom_hijri_events WHERE id = :id")
  suspend fun deleteCustomEvent(id: Long)
}
