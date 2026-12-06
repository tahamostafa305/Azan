package com.taha.azanquran.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.graphics.toColorInt
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.stringsFor
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class BigNextPrayerWidget4x4Provider : AppWidgetProvider() {

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    cancelScheduledRefresh(context)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    val pendingResult: BroadcastReceiver.PendingResult? = goAsync()
    widgetScope.launch {
      try {
        withTimeoutOrNull(8_000L) {
          updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
        }
      } finally {
        pendingResult?.finish()
      }
    }
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pendingResult: BroadcastReceiver.PendingResult? = goAsync()
    widgetScope.launch {
      try {
        withTimeoutOrNull(8_000L) {
          updateWidgets(context, appWidgetManager, appWidgetIds)
        }
      } finally {
        pendingResult?.finish()
      }
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    val action = intent.action ?: return
    if (action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == Intent.ACTION_DATE_CHANGED ||
      action == Intent.ACTION_BOOT_COMPLETED
    ) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, BigNextPrayerWidget4x4Provider::class.java))
      if (ids.isEmpty()) return
      val pendingResult: BroadcastReceiver.PendingResult? = goAsync()
      widgetScope.launch {
        try {
          withTimeoutOrNull(8_000L) {
            updateWidgets(context, manager, ids)
          }
        } finally {
          pendingResult?.finish()
        }
      }
    }
  }

  companion object {
    const val ACTION_PERIODIC_REFRESH = "com.taha.azanquran.widget.ACTION_BIG_4X4_PERIODIC_REFRESH"
    const val MIN_REFRESH_INTERVAL_MS: Long = 60_000L
    private const val LAUNCH_REQUEST_CODE = 7601
    private const val REFRESH_REQUEST_CODE = 7604

    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val updateMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)
    private val COLOR_GOLD = "#F5D77F".toColorInt()
    private val COLOR_NORMAL = "#E2F0EC".toColorInt()

    fun clampRefreshDelayMillis(rawDelayMs: Long): Long =
      rawDelayMs.coerceAtLeast(MIN_REFRESH_INTERVAL_MS)

    fun updateAllWidgets(context: Context) {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val ids = manager.getAppWidgetIds(ComponentName(appContext, BigNextPrayerWidget4x4Provider::class.java))
      if (ids.isEmpty()) return
      widgetScope.launch {
        updateWidgets(appContext, manager, ids)
      }
    }

    internal suspend fun updateWidgets(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetIds: IntArray,
    ) {
      if (appWidgetIds.isEmpty()) return
      val (gen, builtViews, nextRefreshDelayMillis) = updateMutex.withLock {
        val currentGen = updateGeneration.incrementAndGet()
        val settings = SettingsRepository(context).settingsFlow.first()
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()

        val (views, rawDelay) = buildRemoteViews(context, settings, now, elapsed)
        val pairs = appWidgetIds.map { widgetId -> widgetId to views }
        Triple(currentGen, pairs, clampRefreshDelayMillis(rawDelay))
      }

      withContext(Dispatchers.Main.immediate) {
        if (updateGeneration.get() == gen) {
          builtViews.forEach { (widgetId, views) ->
            appWidgetManager.updateAppWidget(widgetId, views)
          }
        }
      }

      scheduleNextRefresh(context, nextRefreshDelayMillis)
    }

    internal fun buildRemoteViews(
      context: Context,
      settings: UserAppSettings,
      nowMillis: Long,
      elapsedRealtimeMillis: Long,
    ): Pair<RemoteViews, Long> {
      val strings = stringsFor(settings.language)
      val snapshot = WidgetPrayerCalculator.computeState(settings, nowMillis, elapsedRealtimeMillis)
      val schedule = snapshot.todaySchedule
      val nextEntry = snapshot.nextPrayer
      val byPrayer = schedule.entries.associateBy { it.prayer }

      val launchPending = PendingIntent.getActivity(
        context,
        LAUNCH_REQUEST_CODE,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val cityHijri = if (schedule.hijriDate.isNotBlank()) {
        "${schedule.cityName} • ${schedule.hijriDate}"
      } else {
        schedule.cityName
      }

      val views = RemoteViews(context.packageName, R.layout.widget_big_next_prayer_4x4).apply {
        WidgetStyleHelper.applyWidgetBackground(context, this)
        setOnClickPendingIntent(R.id.widget_container, launchPending)

        setTextViewText(R.id.big4x4_brand, strings.appName)
        setTextViewText(R.id.big4x4_city_hijri, cityHijri)
        setTextViewText(R.id.big4x4_next_prayer_label, strings.nextPrayer)
        setTextViewText(R.id.big4x4_next_prayer_name, strings.prayerLabel(nextEntry.prayer))
        setTextViewText(R.id.big4x4_next_prayer_time, nextEntry.formattedTime)
        setTextViewText(R.id.big4x4_starts_in, strings.startsIn)

        setChronometer(R.id.big4x4_countdown, snapshot.chronometerBaseElapsedRealtime, null, true)
        setChronometerCountDown(R.id.big4x4_countdown, true)

        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_fajr,
          nameId = R.id.big4x4_fajr_name,
          timeId = R.id.big4x4_fajr_time,
          label = strings.prayerFajr,
          time = byPrayer[PrayerName.FAJR]?.formattedTime.orEmpty(),
          isNext = nextEntry.prayer == PrayerName.FAJR,
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_dhuhr,
          nameId = R.id.big4x4_dhuhr_name,
          timeId = R.id.big4x4_dhuhr_time,
          label = strings.prayerDhuhr,
          time = byPrayer[PrayerName.DHUHR]?.formattedTime.orEmpty(),
          isNext = nextEntry.prayer == PrayerName.DHUHR,
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_asr,
          nameId = R.id.big4x4_asr_name,
          timeId = R.id.big4x4_asr_time,
          label = strings.prayerAsr,
          time = byPrayer[PrayerName.ASR]?.formattedTime.orEmpty(),
          isNext = nextEntry.prayer == PrayerName.ASR,
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_maghrib,
          nameId = R.id.big4x4_maghrib_name,
          timeId = R.id.big4x4_maghrib_time,
          label = strings.prayerMaghrib,
          time = byPrayer[PrayerName.MAGHRIB]?.formattedTime.orEmpty(),
          isNext = nextEntry.prayer == PrayerName.MAGHRIB,
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_isha,
          nameId = R.id.big4x4_isha_name,
          timeId = R.id.big4x4_isha_time,
          label = strings.prayerIsha,
          time = byPrayer[PrayerName.ISHA]?.formattedTime.orEmpty(),
          isNext = nextEntry.prayer == PrayerName.ISHA,
        )
      }

      return views to snapshot.nextRefreshDelayMillis
    }

    private fun bindPrayerRow(
      views: RemoteViews,
      rowId: Int,
      nameId: Int,
      timeId: Int,
      label: String,
      time: String,
      isNext: Boolean,
    ) {
      views.setTextViewText(nameId, label)
      views.setTextViewText(timeId, time)
      val color = if (isNext) COLOR_GOLD else COLOR_NORMAL
      views.setTextColor(nameId, color)
      views.setTextColor(timeId, color)
      views.setInt(
        rowId,
        "setBackgroundResource",
        if (isNext) R.drawable.widget_countdown_pill else 0,
      )
    }

    internal fun scheduleNextRefresh(context: Context, delayMillis: Long) {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      val pending = periodicRefreshPendingIntent(context)
      val triggerAt = SystemClock.elapsedRealtime() + clampRefreshDelayMillis(delayMillis)
      alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, triggerAt, pending)
    }

    internal fun cancelScheduledRefresh(context: Context) {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      alarmManager.cancel(periodicRefreshPendingIntent(context))
    }

    private fun periodicRefreshPendingIntent(context: Context): PendingIntent {
      val intent = Intent(context, WidgetActionReceiver::class.java).apply {
        action = ACTION_PERIODIC_REFRESH
      }
      return PendingIntent.getBroadcast(
        context,
        REFRESH_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    }
  }
}
