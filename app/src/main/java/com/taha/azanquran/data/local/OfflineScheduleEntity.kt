package com.taha.azanquran.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "offline_schedules")
data class OfflineScheduleEntity(
  @PrimaryKey val key: String, // "{cityId}_{dateKey}_{methodKey}_{asrKey}"
  val cityId: String,
  val cityName: String,
  val country: String,
  val dateKey: String,
  val hijriDate: String,
  val gregorianDate: String,
  val methodKey: String,
  val asrKey: String,
  val fajrTime: String,
  val sunriseTime: String,
  val dhuhrTime: String,
  val asrTime: String,
  val maghribTime: String,
  val ishaTime: String,
  val qiblaBearing: Double,
  val cachedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_cities")
data class SavedCityEntity(
  @PrimaryKey val id: String,
  val name: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneId: String,
  val lastSyncedMillis: Long = System.currentTimeMillis(),
)
