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

class BigNextPrayerWidget4x3Provider : AppWidgetProvider() {

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    cancelScheduledRefresh(context)
  }

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    super.onDeleted(context, appWidgetIds)
    appWidgetIds.forEach { CountdownWidgetThemeStore.clearThemeForWidget(context, it) }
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
      action == Intent.ACTION_DATE_CHANGED
    ) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, BigNextPrayerWidget4x3Provider::class.java))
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
    const val ACTION_PERIODIC_REFRESH = "com.taha.azanquran.widget.ACTION_BIG_4X3_PERIODIC_REFRESH"
    const val MIN_REFRESH_INTERVAL_MS: Long = 60_000L
    private const val REFRESH_REQUEST_CODE = 7554

    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> },
    )
    private val updateMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)

    fun clampRefreshDelayMillis(rawDelayMs: Long): Long =
      rawDelayMs.coerceAtLeast(MIN_REFRESH_INTERVAL_MS)

    fun updateAllWidgets(context: Context) {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val ids = manager.getAppWidgetIds(ComponentName(appContext, BigNextPrayerWidget4x3Provider::class.java))
      if (ids.isEmpty()) return
      widgetScope.launch {
        updateWidgets(appContext, manager, ids)
      }
    }

    internal suspend fun updateWidgets(
      context: Context,
      appWidgetManager: AppWidgetManager,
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
          val theme = CountdownWidgetThemeStore.getThemeForWidget(context, widgetId)
          val options = overrideOptions ?: appWidgetManager.getAppWidgetOptions(widgetId)
          val resolvedSize = CountdownWidgetShared.resolveWidgetSize(options, CountdownWidgetSize.SIZE_4X3)
          val widthDp = CountdownWidgetShared.resolveEffectiveWidthDp(options, defaultWidthDp = 250)
          val (views, rawDelay) = CountdownWidgetShared.buildViewsForSize(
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
          if (rawDelay < minRawDelay) minRawDelay = rawDelay
          widgetId to views
        }
        val effectiveRawDelay = if (minRawDelay == Long.MAX_VALUE) MIN_REFRESH_INTERVAL_MS else minRawDelay
        Triple(currentGen, pairs, clampRefreshDelayMillis(effectiveRawDelay))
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
      theme: CountdownWidgetTheme = CountdownWidgetTheme.REDESIGN_NIGHT,
    ): Pair<RemoteViews, Long> = CountdownWidgetShared.buildCompactRemoteViews(
      CompactBuildRequest(
        context = context,
        settings = settings,
        nowMillis = nowMillis,
        elapsedRealtimeMillis = elapsedRealtimeMillis,
        theme = theme,
        targetSize = CountdownWidgetSize.SIZE_4X3,
      ),
    )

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
