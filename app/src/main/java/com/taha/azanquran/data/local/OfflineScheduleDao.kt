package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineScheduleDao {
  @Query(
    "SELECT * FROM offline_schedules WHERE cityId = :cityId AND methodKey = :methodKey AND asrKey = :asrKey ORDER BY dateKey ASC"
  )
  fun observeSchedulesForCity(
    cityId: String,
    methodKey: String,
    asrKey: String,
  ): Flow<List<OfflineScheduleEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSchedules(items: List<OfflineScheduleEntity>)

  @Query("DELETE FROM offline_schedules WHERE cityId = :cityId")
  suspend fun deleteSchedulesForCity(cityId: String)

  @Query("SELECT * FROM saved_cities ORDER BY lastSyncedMillis DESC")
  fun observeSavedCities(): Flow<List<SavedCityEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCity(city: SavedCityEntity)

  @Query("DELETE FROM saved_cities WHERE id = :cityId")
  suspend fun deleteCity(cityId: String)
}
