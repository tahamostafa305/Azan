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
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.PrayerName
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
    ): Pair<RemoteViews, Long> {
      val strings = stringsFor(settings.language)
      val snapshot = WidgetPrayerCalculator.computeState(settings, nowMillis, elapsedRealtimeMillis)
      val schedule = snapshot.todaySchedule
      val nextEntry = snapshot.nextPrayer
      val byPrayer = schedule.entries.associateBy { it.prayer }

      val launchIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val refreshIntent = PendingIntent.getBroadcast(
        context,
        1,
        Intent(context, WidgetActionReceiver::class.java).apply {
          action = ACTION_MANUAL_REFRESH
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val savedColor = WidgetStyleHelper.getSavedWidgetColor(context)
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(savedColor)
      val isLightBg = CountdownWidgetThemeStore.isLightColor(palette.effectiveCardBackgroundArgb)
      val radioStripBgRes = if (isLightBg) {
        R.drawable.widget_countdown_pill_light
      } else {
        R.drawable.widget_radio_strip_bg
      }

      val views = RemoteViews(context.packageName, R.layout.widget_noor_azan).apply {
        WidgetStyleHelper.applyWidgetBackground(context, this)
        setInt(R.id.widget_title, "setBackgroundResource", palette.pillBackgroundResId)
        setInt(R.id.widget_countdown_pill, "setBackgroundResource", palette.pillBackgroundResId)
        setInt(R.id.widget_radio_strip, "setBackgroundResource", radioStripBgRes)
        setOnClickPendingIntent(R.id.widget_container, launchIntent)
        setOnClickPendingIntent(R.id.widget_refresh_button, refreshIntent)

        setTextViewText(R.id.widget_title, strings.appName)
        setTextViewText(R.id.widget_city, "${schedule.cityName} • ${schedule.qiblaBearingDegrees.toInt()}°")
        setTextViewText(R.id.widget_hijri, schedule.hijriDate)
        setTextViewText(
          R.id.widget_next_prayer_label,
          "${strings.nextPrayer} • ${strings.prayerLabel(nextEntry.prayer)}"
        )
        setTextViewText(
          R.id.widget_next_prayer_time,
          PrayerTimeDisplayFormatter.format(nextEntry.formattedTime, settings.language),
        )
        setTextViewText(R.id.widget_starts_in_label, strings.startsIn)

        setTextColor(R.id.widget_title, palette.accentTextColor)
        setTextColor(R.id.widget_city, palette.primaryTextColor)
        setTextColor(R.id.widget_hijri, palette.secondaryTextColor)
        setTextColor(R.id.widget_next_prayer_label, palette.secondaryTextColor)
        setTextColor(R.id.widget_next_prayer_time, palette.accentTextColor)
        setTextColor(R.id.widget_starts_in_label, palette.secondaryTextColor)
        setTextColor(R.id.widget_countdown, palette.accentTextColor)
        setTextColor(R.id.widget_progress_percent, palette.accentTextColor)

        // Live second-by-second countdown Chronometer synced to next prayer timestamp
        setChronometer(R.id.widget_countdown, snapshot.chronometerBaseElapsedRealtime, null, true)
        setChronometerCountDown(R.id.widget_countdown, true)
        setProgressBar(R.id.widget_prayer_progress, 100, snapshot.progressPercent, false)
        setTextViewText(R.id.widget_progress_percent, "${snapshot.progressPercent}%")

        fun fmtTime(prayer: PrayerName): String =
          PrayerTimeDisplayFormatter.format(byPrayer[prayer]?.formattedTime.orEmpty(), settings.language)

        bindPrayerColumn(this, R.id.widget_fajr, strings.prayerFajr, fmtTime(PrayerName.FAJR), nextEntry.prayer == PrayerName.FAJR, palette)
        bindPrayerColumn(this, R.id.widget_sunrise, strings.prayerSunrise, fmtTime(PrayerName.SUNRISE), false, palette)
        bindPrayerColumn(this, R.id.widget_dhuhr, strings.prayerDhuhr, fmtTime(PrayerName.DHUHR), nextEntry.prayer == PrayerName.DHUHR, palette)
        bindPrayerColumn(this, R.id.widget_asr, strings.prayerAsr, fmtTime(PrayerName.ASR), nextEntry.prayer == PrayerName.ASR, palette)
        bindPrayerColumn(this, R.id.widget_maghrib, strings.prayerMaghrib, fmtTime(PrayerName.MAGHRIB), nextEntry.prayer == PrayerName.MAGHRIB, palette)
        bindPrayerColumn(this, R.id.widget_isha, strings.prayerIsha, fmtTime(PrayerName.ISHA), nextEntry.prayer == PrayerName.ISHA, palette)

        // Live Quran Radio quick control strip
        val isArabic = settings.language.code == "ar" || settings.language.code == "ur"
        val radioState = QuranRadioPlayer.state.value
        val station = radioState.currentStation ?: QuranRadioPlayer.getPersistedStation(context)
        val stationLabel = if (isArabic) station.nameAr else station.nameEn
        val livePrefix = when {
          radioState.isBuffering -> if (isArabic) "جاري الاتصال • " else "Connecting • "
          radioState.isPlaying -> if (isArabic) "● مباشر • " else "● LIVE • "
          else -> ""
        }
        setTextViewText(R.id.widget_radio_station, "$livePrefix$stationLabel")
        setTextColor(R.id.widget_radio_station, palette.primaryTextColor)
        setImageViewResource(
          R.id.widget_radio_play_btn,
          if (radioState.isPlaying || radioState.isBuffering) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        setOnClickPendingIntent(
          R.id.widget_radio_play_btn,
          QuranRadioWidgetProvider.togglePlayPendingIntent(context, requestCode = 7411),
        )
        setOnClickPendingIntent(
          R.id.widget_radio_next_btn,
          QuranRadioWidgetProvider.nextStationPendingIntent(context, requestCode = 7412),
        )
      }
      return views to snapshot.nextRefreshDelayMillis
    }

    private fun bindPrayerColumn(
      views: RemoteViews,
      viewId: Int,
      label: String,
      time: String,
      isNext: Boolean,
      palette: ResolvedWidgetPalette,
    ) {
      views.setTextViewText(viewId, "$label\n$time")
      views.setTextColor(viewId, if (isNext) palette.accentTextColor else palette.primaryTextColor)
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
