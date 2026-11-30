package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class DhikrDailyHistoryRow(
  val dateKey: String,
  val totalCount: Int,
  val totalTarget: Int,
  val completedGoals: Int,
  val totalGoals: Int,
)

@Dao
interface DailyDhikrDao {
  @Query("SELECT * FROM daily_dhikr_counts WHERE dateKey = :dateKey ORDER BY sortOrder ASC")
  fun observeDailyDhikr(dateKey: String): Flow<List<DailyDhikrEntity>>

  @Query("SELECT COALESCE(SUM(count), 0) FROM daily_dhikr_counts WHERE dateKey = :dateKey")
  fun observeDailyTotal(dateKey: String): Flow<Int>

  @Query(
    """
    SELECT dateKey,
           COALESCE(SUM(count), 0) AS totalCount,
           COALESCE(SUM(targetCount), 0) AS totalTarget,
           SUM(CASE WHEN targetCount > 0 AND count >= targetCount THEN 1 ELSE 0 END) AS completedGoals,
           COUNT(*) AS totalGoals
    FROM daily_dhikr_counts
    GROUP BY dateKey
    ORDER BY dateKey DESC
    LIMIT :limit
    """
  )
  fun observeDailyHistory(limit: Int = 30): Flow<List<DhikrDailyHistoryRow>>

  @Query("SELECT * FROM daily_dhikr_counts WHERE dateKey = :dateKey ORDER BY sortOrder ASC")
  suspend fun getForDateOnce(dateKey: String): List<DailyDhikrEntity>

  @Query("SELECT * FROM daily_dhikr_counts ORDER BY dateKey DESC, sortOrder ASC")
  suspend fun getAllOnce(): List<DailyDhikrEntity>

  @Query("SELECT * FROM daily_dhikr_counts WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): DailyDhikrEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertDefaults(entries: List<DailyDhikrEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDhikr(entry: DailyDhikrEntity)

  @Query("UPDATE daily_dhikr_counts SET count = count + :delta, updatedAtMillis = :updatedAt WHERE id = :id")
  suspend fun incrementCount(
    id: String,
    delta: Int = 1,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query("UPDATE daily_dhikr_counts SET targetCount = :newTarget, updatedAtMillis = :updatedAt WHERE id = :id")
  suspend fun updateTargetCount(
    id: String,
    newTarget: Int,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query("UPDATE daily_dhikr_counts SET count = 0, updatedAtMillis = :updatedAt WHERE id = :id")
  suspend fun resetCount(
    id: String,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query("DELETE FROM daily_dhikr_counts WHERE id = :id")
  suspend fun deleteById(id: String)
}
