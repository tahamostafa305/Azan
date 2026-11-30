package com.taha.azanquran.data.local

import com.taha.azanquran.domain.prayer.SunnahFastType
import kotlinx.coroutines.flow.Flow

class FastingRepository(private val fastingDao: FastingDao) {

  fun observeFastingLogs(): Flow<List<FastingLogEntity>> =
    fastingDao.observeAllFastingLogs()

  suspend fun toggleFastingDay(
    dateKey: String,
    hijriDateLabel: String,
    fastType: SunnahFastType,
  ): Boolean {
    val existing = fastingDao.getFastingLogForDate(dateKey)
    return if (existing != null && existing.completed) {
      fastingDao.deleteFastingLog(dateKey)
      false
    } else {
      fastingDao.upsertFastingLog(
        FastingLogEntity(
          dateKey = dateKey,
          hijriDateLabel = hijriDateLabel,
          fastType = fastType.key,
          completed = true,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
      true
    }
  }

  suspend fun markFasted(
    dateKey: String,
    hijriDateLabel: String,
    fastType: SunnahFastType,
    notes: String = "",
  ) {
    fastingDao.upsertFastingLog(
      FastingLogEntity(
        dateKey = dateKey,
        hijriDateLabel = hijriDateLabel,
        fastType = fastType.key,
        completed = true,
        notes = notes,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun unmarkFasted(dateKey: String) {
    fastingDao.deleteFastingLog(dateKey)
  }
}
