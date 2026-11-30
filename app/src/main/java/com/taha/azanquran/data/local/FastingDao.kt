package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FastingDao {
  @Query("SELECT * FROM fasting_logs ORDER BY dateKey DESC")
  fun observeAllFastingLogs(): Flow<List<FastingLogEntity>>

  @Query("SELECT * FROM fasting_logs WHERE dateKey = :dateKey LIMIT 1")
  fun observeFastingLogForDate(dateKey: String): Flow<FastingLogEntity?>

  @Query("SELECT * FROM fasting_logs WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getFastingLogForDate(dateKey: String): FastingLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFastingLog(log: FastingLogEntity)

  @Query("DELETE FROM fasting_logs WHERE dateKey = :dateKey")
  suspend fun deleteFastingLog(dateKey: String)
}
