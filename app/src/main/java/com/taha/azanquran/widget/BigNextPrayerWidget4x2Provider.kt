package com.taha.azanquran.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.PrayerTimeDisplayFormatter
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.screens.redesign.localizeCityNameArabic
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

class BigNextPrayerWidget4x2Provider : AppWidgetProvider() {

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
      action == Intent.ACTION_DATE_CHANGED
    ) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, BigNextPrayerWidget4x2Provider::class.java))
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
    const val ACTION_PERIODIC_REFRESH = "com.taha.azanquran.widget.ACTION_BIG_4X2_PERIODIC_REFRESH"
    const val MIN_REFRESH_INTERVAL_MS: Long = 60_000L
    private const val LAUNCH_REQUEST_CODE = 7501
    private const val REFRESH_REQUEST_CODE = 7504

    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val updateMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)

    fun clampRefreshDelayMillis(rawDelayMs: Long): Long =
      rawDelayMs.coerceAtLeast(MIN_REFRESH_INTERVAL_MS)

    fun updateAllWidgets(context: Context) {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val ids = manager.getAppWidgetIds(ComponentName(appContext, BigNextPrayerWidget4x2Provider::class.java))
      if (ids.isEmpty()) return
      widgetScope.launch {
        updateWidgets(appContext, manager, ids)
      }
    }

    internal data class BuildRequest(
      val context: Context,
      val settings: UserAppSettings,
      val nowMillis: Long,
      val elapsedRealtimeMillis: Long,
      val theme: CountdownWidgetTheme = CountdownWidgetTheme.REDESIGN_NIGHT,
      val targetSize: android.util.SizeF = android.util.SizeF(250f, 141f),
    )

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

        var minRawDelay = Long.MAX_VALUE
        val pairs = appWidgetIds.map { widgetId ->
          val theme = CountdownWidgetThemeStore.getThemeForWidget(context, widgetId)
          val options = appWidgetManager.getAppWidgetOptions(widgetId)
          val fallbackSize = WidgetResponsiveSizing.readSizeFromOptions(options, 250f, 141f)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizeMap = LinkedHashMap<android.util.SizeF, RemoteViews>()
            WidgetResponsiveSizing.RESPONSIVE_SIZES.forEach { sizeF ->
              val (sizedViews, rawDelay) = buildRemoteViews(
                BuildRequest(
                  context = context,
                  settings = settings,
                  nowMillis = now,
                  elapsedRealtimeMillis = elapsed,
                  theme = theme,
                  targetSize = sizeF,
                ),
              )
              if (rawDelay < minRawDelay) minRawDelay = rawDelay
              sizeMap[sizeF] = sizedViews
            }
            widgetId to RemoteViews(sizeMap)
          } else {
            val (views, rawDelay) = buildRemoteViews(
              BuildRequest(
                context = context,
                settings = settings,
                nowMillis = now,
                elapsedRealtimeMillis = elapsed,
                theme = theme,
                targetSize = fallbackSize,
              ),
            )
            if (rawDelay < minRawDelay) minRawDelay = rawDelay
            widgetId to views
          }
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
    ): Pair<RemoteViews, Long> = buildRemoteViews(
      BuildRequest(
        context = context,
        settings = settings,
        nowMillis = nowMillis,
        elapsedRealtimeMillis = elapsedRealtimeMillis,
        theme = theme,
      ),
    )

    internal fun buildRemoteViews(request: BuildRequest): Pair<RemoteViews, Long> {
      val context = request.context
      val settings = request.settings
      val nowMillis = request.nowMillis
      val elapsedRealtimeMillis = request.elapsedRealtimeMillis
      val theme = request.theme
      val targetSize = request.targetSize
      val strings = stringsFor(settings.language)
      val isAr = settings.language.isRtl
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

      val refreshIntent = PendingIntent.getBroadcast(
        context,
        REFRESH_REQUEST_CODE,
        Intent(context, WidgetActionReceiver::class.java).apply {
          action = NoorAzanWidgetProvider.ACTION_MANUAL_REFRESH
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val resolvedDynamic = CountdownWidgetThemeStore.resolveDynamicPaletteOrNull(context, theme)
      val primaryTextColor = resolvedDynamic?.primaryTextColor ?: theme.primaryTextColor
      val accentTextColor = resolvedDynamic?.accentTextColor ?: theme.accentTextColor
      val secondaryTextColor = resolvedDynamic?.secondaryTextColor ?: theme.secondaryTextColor
      val pillBackgroundResId = resolvedDynamic?.pillBackgroundResId ?: theme.pillBackgroundResId
      val isLightBg = CountdownWidgetThemeStore.isLightColor(
        resolvedDynamic?.effectiveCardBackgroundArgb ?: theme.previewSurfaceHex.toInt(),
      )
      val trackColor = resolvedDynamic?.trackColor ?: if (isLightBg) 0x29162B24 else 0x338B94A6

      val displayCity = if (isAr) localizeCityNameArabic(schedule.cityName) else schedule.cityName
      val qiblaPrefix = if (isAr) "قبلة" else "Qibla"
      val cityWithBearing = "$displayCity • $qiblaPrefix ${schedule.qiblaBearingDegrees.toInt()}°"
      val progressValue = computeRingProgress(schedule.entries.map { it.epochMillis }, nextEntry.epochMillis, nowMillis)

      fun fmtShortTime(prayer: PrayerName): String {
        val raw = PrayerTimeDisplayFormatter.format(byPrayer[prayer]?.formattedTime.orEmpty(), settings.language)
        return raw.substringBefore(" ").ifBlank { raw }
      }

      val views = RemoteViews(context.packageName, R.layout.widget_big_next_prayer_4x2).apply {
        CountdownWidgetThemeStore.applyThemeBackground(
          context = context,
          views = this,
          theme = theme,
          resolvedPalette = resolvedDynamic,
        )
        setInt(R.id.big4x2_brand, "setBackgroundResource", pillBackgroundResId)
        setInt(R.id.big4x2_radio_row, "setBackgroundResource", pillBackgroundResId)
        setOnClickPendingIntent(R.id.widget_container, launchPending)
        setOnClickPendingIntent(R.id.big4x2_refresh, refreshIntent)
        setOnClickPendingIntent(R.id.big4x2_radio_row, QuranRadioWidgetProvider.togglePlayPendingIntent(context))

        setTextViewText(R.id.big4x2_brand, strings.appName)
        setTextViewText(R.id.big4x2_city, cityWithBearing)
        setInt(
          R.id.big4x2_city,
          "setGravity",
          (if (isAr) Gravity.RIGHT else Gravity.LEFT) or Gravity.CENTER_VERTICAL,
        )
        setTextViewText(R.id.big4x2_hijri, schedule.hijriDate)
        setTextViewText(
          R.id.big4x2_next_prayer_label,
          widgetString(context, R.string.widget_next_prayer_title, settings.language),
        )
        setTextViewText(R.id.big4x2_next_prayer_name, strings.prayerLabel(nextEntry.prayer))
        setTextViewText(
          R.id.big4x2_next_prayer_time,
          PrayerTimeDisplayFormatter.format(nextEntry.formattedTime, settings.language),
        )
        setInt(R.id.big4x2_refresh, "setColorFilter", secondaryTextColor)

        setTextColor(R.id.big4x2_brand, accentTextColor)
        setTextColor(R.id.big4x2_city, primaryTextColor)
        setTextColor(R.id.big4x2_hijri, secondaryTextColor)
        setTextColor(R.id.big4x2_next_prayer_label, secondaryTextColor)
        setTextColor(R.id.big4x2_next_prayer_name, primaryTextColor)
        setTextColor(R.id.big4x2_next_prayer_time, accentTextColor)
        setTextColor(R.id.big4x2_starts_in, secondaryTextColor)
        setTextColor(R.id.big4x2_countdown, accentTextColor)

        WidgetRadioRowBinder.bind(
          context = context,
          views = this,
          language = settings.language,
          iconViewId = R.id.big4x2_radio_icon,
          stationViewId = R.id.big4x2_radio_station,
          playViewId = R.id.big4x2_radio_play,
          nextViewId = R.id.big4x2_radio_next,
          primaryTextColor = primaryTextColor,
          accentTextColor = accentTextColor,
        )

        setProgressBar(R.id.big4x2_ring_progress, 1000, progressValue, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          setColorStateList(
            R.id.big4x2_ring_progress,
            "setProgressTintList",
            ColorStateList.valueOf(accentTextColor),
          )
          setColorStateList(
            R.id.big4x2_ring_progress,
            "setProgressBackgroundTintList",
            ColorStateList.valueOf(trackColor),
          )
        }

        setChronometer(R.id.big4x2_countdown, snapshot.chronometerBaseElapsedRealtime, null, true)
        setChronometerCountDown(R.id.big4x2_countdown, true)

        val slots = listOf(
          Triple(PrayerName.FAJR, R.id.big4x2_slot_fajr, Triple(R.id.big4x2_fajr_time, R.id.big4x2_fajr_name, R.id.big4x2_fajr_indicator)),
          Triple(PrayerName.SUNRISE, R.id.big4x2_slot_sunrise, Triple(R.id.big4x2_sunrise_time, R.id.big4x2_sunrise_name, R.id.big4x2_sunrise_indicator)),
          Triple(PrayerName.DHUHR, R.id.big4x2_slot_dhuhr, Triple(R.id.big4x2_dhuhr_time, R.id.big4x2_dhuhr_name, R.id.big4x2_dhuhr_indicator)),
          Triple(PrayerName.ASR, R.id.big4x2_slot_asr, Triple(R.id.big4x2_asr_time, R.id.big4x2_asr_name, R.id.big4x2_asr_indicator)),
          Triple(PrayerName.MAGHRIB, R.id.big4x2_slot_maghrib, Triple(R.id.big4x2_maghrib_time, R.id.big4x2_maghrib_name, R.id.big4x2_maghrib_indicator)),
          Triple(PrayerName.ISHA, R.id.big4x2_slot_isha, Triple(R.id.big4x2_isha_time, R.id.big4x2_isha_name, R.id.big4x2_isha_indicator)),
        )
        slots.forEach { (prayer, slotId, ids) ->
          val entry = byPrayer[prayer]
          val isNext = nextEntry.prayer == prayer
          val isPast = entry != null && !isNext && entry.epochMillis <= nowMillis
          setTextViewText(ids.first, fmtShortTime(prayer))
          setTextViewText(ids.second, strings.prayerLabel(prayer))
          setTextColor(ids.first, if (isNext) accentTextColor else primaryTextColor)
          setTextColor(ids.second, if (isNext) accentTextColor else secondaryTextColor)
          setViewVisibility(ids.third, if (isNext) View.VISIBLE else View.INVISIBLE)
          setFloat(slotId, "setAlpha", if (isPast) 0.45f else 1.0f)
        }
      }

      WidgetResponsiveSizing.applyTo4x2Views(
        views = views,
        spec = WidgetResponsiveSizing.computeSpec(targetSize.width, targetSize.height),
      )

      return views to snapshot.nextRefreshDelayMillis
    }

    internal fun computeRingProgress(
      entryEpochs: List<Long>,
      nextEpochMillis: Long,
      nowMillis: Long,
    ): Int {
      val prevEpoch = entryEpochs.lastOrNull { it <= nowMillis } ?: (nextEpochMillis - 6L * 3600L * 1000L)
      val span = (nextEpochMillis - prevEpoch).coerceAtLeast(1L)
      val elapsed = (nowMillis - prevEpoch).coerceIn(0L, span)
      return ((elapsed.toFloat() / span.toFloat()) * 1000f).toInt().coerceIn(0, 1000)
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
