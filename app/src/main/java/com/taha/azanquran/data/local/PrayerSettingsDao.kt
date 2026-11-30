package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerSettingsDao {
  @Query("SELECT * FROM prayer_settings WHERE id = 1")
  fun observePrayerSettings(): Flow<PrayerSettingsEntity?>

  @Query("SELECT * FROM prayer_settings WHERE id = 1")
  suspend fun getPrayerSettingsOnce(): PrayerSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPrayerSettings(settings: PrayerSettingsEntity)

  @Query("SELECT * FROM prayer_alarm_configs")
  fun observeAlarmConfigs(): Flow<List<PrayerAlarmConfigEntity>>

  @Query("SELECT * FROM prayer_alarm_configs")
  suspend fun getAlarmConfigsOnce(): List<PrayerAlarmConfigEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAlarmConfig(config: PrayerAlarmConfigEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAlarmConfigs(configs: List<PrayerAlarmConfigEntity>)
}
