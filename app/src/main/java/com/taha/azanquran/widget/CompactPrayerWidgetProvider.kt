package com.taha.azanquran.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.prayer.PrayerTimeDisplayFormatter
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

class CompactPrayerWidgetProvider : AppWidgetProvider() {

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    cancelScheduledRefresh(context)
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pending: BroadcastReceiver.PendingResult? = goAsync()
    widgetScope.launch {
      try {
        withTimeoutOrNull(8_000L) {
          updateWidgets(context, appWidgetManager, appWidgetIds)
        }
      } finally {
        pending?.finish()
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
      val ids = manager.getAppWidgetIds(ComponentName(context, CompactPrayerWidgetProvider::class.java))
      if (ids.isEmpty()) return
      val pending: BroadcastReceiver.PendingResult? = goAsync()
      widgetScope.launch {
        try {
          withTimeoutOrNull(8_000L) {
            updateWidgets(context, manager, ids)
          }
        } finally {
          pending?.finish()
        }
      }
    }
  }

  companion object {
    const val ACTION_PERIODIC_REFRESH = "com.taha.azanquran.widget.ACTION_COMPACT_PERIODIC_REFRESH"
    private const val REFRESH_REQUEST_CODE = 7204
    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val updateMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)

    fun requestUpdate(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, CompactPrayerWidgetProvider::class.java))
      if (ids.isEmpty()) return
      widgetScope.launch {
        updateWidgets(context, manager, ids)
      }
    }

    suspend fun updateWidgets(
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
        val (sharedViews, nextRefreshDelayMillis) = buildRemoteViews(context, settings, now, elapsed)
        val pairs = appWidgetIds.map { widgetId -> widgetId to sharedViews }
        Triple(currentGen, pairs, nextRefreshDelayMillis)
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
      val state = WidgetPrayerCalculator.computeState(settings, nowMillis, elapsedRealtimeMillis)
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(
        WidgetStyleHelper.getSavedWidgetColor(context)
      )

      val launchPending = PendingIntent.getActivity(
        context,
        7201,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val views = RemoteViews(context.packageName, R.layout.widget_compact_prayer).apply {
        WidgetStyleHelper.applyWidgetBackground(context, this)
        setInt(R.id.compact_countdown_pill, "setBackgroundResource", palette.pillBackgroundResId)
        setTextViewText(R.id.compact_brand_city, "${strings.appName} • ${state.todaySchedule.cityName}")
        setTextViewText(R.id.compact_next_prayer, strings.prayerLabel(state.nextPrayer.prayer))
        setTextViewText(
          R.id.compact_next_time,
          PrayerTimeDisplayFormatter.format(state.nextPrayer.formattedTime, settings.language),
        )
        setTextViewText(R.id.compact_starts_in_label, strings.startsIn)

        setTextColor(R.id.compact_brand_city, palette.secondaryTextColor)
        setTextColor(R.id.compact_next_prayer, palette.primaryTextColor)
        setTextColor(R.id.compact_next_time, palette.accentTextColor)
        setTextColor(R.id.compact_starts_in_label, palette.secondaryTextColor)
        setTextColor(R.id.compact_countdown, palette.accentTextColor)

        setChronometer(R.id.compact_countdown, state.chronometerBaseElapsedRealtime, null, true)
        setChronometerCountDown(R.id.compact_countdown, true)
        setOnClickPendingIntent(R.id.widget_container, launchPending)
      }
      return views to state.nextRefreshDelayMillis
    }

    internal fun scheduleNextRefresh(context: Context, delayMillis: Long) {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      val pending = periodicRefreshPendingIntent(context)
      val triggerAt = SystemClock.elapsedRealtime() + delayMillis.coerceAtLeast(5_000L)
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
