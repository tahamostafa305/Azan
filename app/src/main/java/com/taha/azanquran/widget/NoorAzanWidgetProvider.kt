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
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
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

class NoorAzanWidgetProvider : AppWidgetProvider() {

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
          updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId), newOptions)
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
      val ids = manager.getAppWidgetIds(ComponentName(context, NoorAzanWidgetProvider::class.java))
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
    const val ACTION_PERIODIC_REFRESH = "com.taha.azanquran.widget.ACTION_PERIODIC_REFRESH"
    const val ACTION_MANUAL_REFRESH = "com.taha.azanquran.widget.ACTION_MANUAL_REFRESH"
    private const val REFRESH_REQUEST_CODE = 7104

    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val updateMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)

    fun requestMainWidgetUpdate(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, NoorAzanWidgetProvider::class.java))
      if (ids.isNotEmpty()) {
        widgetScope.launch {
          updateWidgets(context, manager, ids)
        }
      }
    }

    fun requestUpdate(context: Context) {
      requestMainWidgetUpdate(context)
      CompactPrayerWidgetProvider.requestUpdate(context)
      BigNextPrayerWidget4x2Provider.updateAllWidgets(context)
      BigNextPrayerWidget4x3Provider.updateAllWidgets(context)
      BigNextPrayerWidget4x4Provider.updateAllWidgets(context)
      DailyAyahWidgetProvider.requestUpdate(context)
      QuranRadioWidgetProvider.requestUpdate(context)
    }

    internal suspend fun updateIfPresent(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, NoorAzanWidgetProvider::class.java))
      if (ids.isNotEmpty()) {
        updateWidgets(context, manager, ids)
      }
    }

    internal suspend fun updateWidgets(
      context: Context,
      manager: AppWidgetManager,
      appWidgetIds: IntArray,
      overrideOptions: Bundle? = null,
    ) {
      if (appWidgetIds.isEmpty()) return
      val (gen, builtViews, nextRefreshDelayMillis) = updateMutex.withLock {
        val currentGen = updateGeneration.incrementAndGet()
        val settings = SettingsRepository(context).settingsFlow.first()
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        var minRawDelay = Long.MAX_VALUE
        val pairs = appWidgetIds.map { widgetId ->
          val options = overrideOptions ?: manager.getAppWidgetOptions(widgetId)
          val resolvedSize = CountdownWidgetShared.resolveWidgetSize(options, CountdownWidgetSize.SIZE_4X4)
          val widthDp = CountdownWidgetShared.resolveEffectiveWidthDp(options, defaultWidthDp = 250)
          val theme = CountdownWidgetThemeStore.getThemeForWidget(context, widgetId)
          val (views, delay) = CountdownWidgetShared.buildViewsForSize(
            MultiSizeBuildRequest(
              context = context,
              settings = settings,
              nowMillis = now,
              elapsedRealtimeMillis = elapsed,
              theme = theme,
              resolvedSize = resolvedSize,
              effectiveWidthDp = widthDp,
            ),
          )
          if (delay < minRawDelay) minRawDelay = delay
          widgetId to views
        }
        val nextRefreshDelayMillis = if (minRawDelay == Long.MAX_VALUE) 60_000L else minRawDelay
        Triple(currentGen, pairs, nextRefreshDelayMillis)
      }

      withContext(Dispatchers.Main.immediate) {
        if (updateGeneration.get() == gen) {
          builtViews.forEach { (widgetId, views) ->
            manager.updateAppWidget(widgetId, views)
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
      minHeightDp: Int = 250,
    ): Pair<RemoteViews, Long> {
      val resolvedSize = when {
        minHeightDp >= CountdownWidgetShared.HEIGHT_4X4_THRESHOLD_DP -> CountdownWidgetSize.SIZE_4X4
        minHeightDp >= CountdownWidgetShared.HEIGHT_4X3_THRESHOLD_DP -> CountdownWidgetSize.SIZE_4X3
        else -> CountdownWidgetSize.SIZE_4X2
      }
      return CountdownWidgetShared.buildViewsForSize(
        MultiSizeBuildRequest(
          context = context,
          settings = settings,
          nowMillis = nowMillis,
          elapsedRealtimeMillis = elapsedRealtimeMillis,
          resolvedSize = resolvedSize,
        ),
      )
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
