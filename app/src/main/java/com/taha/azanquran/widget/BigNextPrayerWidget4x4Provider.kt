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
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.WorshipLogEntity
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.PrayerTimeDisplayFormatter
import com.taha.azanquran.domain.worship.PrayerLogStatus
import com.taha.azanquran.domain.worship.PrayerLogStatusStore
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.screens.redesign.localizeCityNameArabic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val appContext = context.applicationContext
    when (action) {
      ACTION_TOGGLE_NEXT_PRAYER_LOGGED -> {
        val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY)
        val dateKey = intent.getStringExtra(EXTRA_DATE_KEY)
        val pendingResult: BroadcastReceiver.PendingResult? = goAsync()
        widgetScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              handleTogglePrayerLogged(appContext, prayerKey, dateKey)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }

      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_DATE_CHANGED -> {
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(ComponentName(appContext, BigNextPrayerWidget4x4Provider::class.java))
        if (ids.isEmpty()) return
        val pendingResult: BroadcastReceiver.PendingResult? = goAsync()
        widgetScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              updateWidgets(appContext, manager, ids)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }
    }
  }

  companion object {
    const val ACTION_PERIODIC_REFRESH = "com.taha.azanquran.widget.ACTION_BIG_4X4_PERIODIC_REFRESH"
    const val ACTION_TOGGLE_NEXT_PRAYER_LOGGED = "com.taha.azanquran.widget.ACTION_TOGGLE_NEXT_PRAYER_LOGGED"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_DATE_KEY = "extra_date_key"
    const val MIN_REFRESH_INTERVAL_MS: Long = 60_000L
    private const val LAUNCH_REQUEST_CODE = 7601
    private const val REFRESH_REQUEST_CODE = 7604
    private const val TOGGLE_LOG_REQUEST_CODE_BASE = 7610

    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val updateMutex = Mutex()
    private val toggleMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)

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
        val todayKey = todayDateKey(now)
        val loggedPrayers = withContext(Dispatchers.IO) {
          runCatching {
            val log = NoorAzanDatabase.getInstance(context).worshipDao().getWorshipLogForDate(todayKey)
            loggedPrayersFromEntity(log)
          }.getOrDefault(emptySet())
        }

        var minRawDelay = Long.MAX_VALUE
        val pairs = appWidgetIds.map { widgetId ->
          val theme = CountdownWidgetThemeStore.getThemeForWidget(context, widgetId)
          val options = appWidgetManager.getAppWidgetOptions(widgetId)
          val fallbackSize = WidgetResponsiveSizing.readSizeFromOptions(options, 250f, 300f)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizeMap = LinkedHashMap<android.util.SizeF, RemoteViews>()
            WidgetResponsiveSizing.RESPONSIVE_SIZES.forEach { sizeF ->
              val (sizedViews, rawDelay) = if (sizeF.height < WidgetResponsiveSizing.MEDIUM_HEIGHT_THRESHOLD_DP) {
                BigNextPrayerWidget4x2Provider.buildRemoteViews(
                  BigNextPrayerWidget4x2Provider.BuildRequest(
                    context = context,
                    settings = settings,
                    nowMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    theme = theme,
                    targetSize = sizeF,
                  ),
                )
              } else {
                buildRemoteViews(
                  context = context,
                  settings = settings,
                  nowMillis = now,
                  elapsedRealtimeMillis = elapsed,
                  theme = theme,
                  loggedPrayers = loggedPrayers,
                  targetWidthDp = sizeF.width,
                  targetHeightDp = sizeF.height,
                )
              }
              if (rawDelay < minRawDelay) minRawDelay = rawDelay
              sizeMap[sizeF] = sizedViews
            }
            widgetId to RemoteViews(sizeMap)
          } else {
            val (views, rawDelay) = buildRemoteViews(
              context = context,
              settings = settings,
              nowMillis = now,
              elapsedRealtimeMillis = elapsed,
              theme = theme,
              loggedPrayers = loggedPrayers,
              targetWidthDp = fallbackSize.width,
              targetHeightDp = fallbackSize.height,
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

    internal suspend fun handleTogglePrayerLogged(
      context: Context,
      prayerKey: String? = null,
      dateKey: String? = null,
    ) {
      val appContext = context.applicationContext
      val settings = SettingsRepository(appContext).settingsFlow.first()
      val now = System.currentTimeMillis()
      val elapsed = SystemClock.elapsedRealtime()
      val snapshot = WidgetPrayerCalculator.computeState(settings, now, elapsed)

      val targetPrayer = PrayerName.entries.firstOrNull {
        it.isFard && (it.key.equals(prayerKey, ignoreCase = true) || it.name.equals(prayerKey, ignoreCase = true))
      } ?: snapshot.nextPrayer.prayer.takeIf { it.isFard } ?: PrayerName.FAJR

      val targetDateKey = dateKey?.trim()?.takeIf { it.isNotEmpty() } ?: todayDateKey(now)
      togglePrayerInDatabaseAndStatusStore(appContext, targetDateKey, targetPrayer)

      val manager = AppWidgetManager.getInstance(appContext)
      val ids = manager.getAppWidgetIds(ComponentName(appContext, BigNextPrayerWidget4x4Provider::class.java))
      if (ids.isNotEmpty()) {
        updateWidgets(appContext, manager, ids)
      }
    }

    internal suspend fun togglePrayerInDatabaseAndStatusStore(
      context: Context,
      dateKey: String,
      prayer: PrayerName,
    ): Boolean {
      if (!prayer.isFard) return false
      val appContext = context.applicationContext
      return toggleMutex.withLock {
        withContext(Dispatchers.IO) {
          val dao = NoorAzanDatabase.getInstance(appContext).worshipDao()
          val current = dao.getWorshipLogForDate(dateKey) ?: WorshipLogEntity(dateKey = dateKey)
          val prevDone = when (prayer) {
            PrayerName.FAJR -> current.fajrDone
            PrayerName.DHUHR -> current.dhuhrDone
            PrayerName.ASR -> current.asrDone
            PrayerName.MAGHRIB -> current.maghribDone
            PrayerName.ISHA -> current.ishaDone
            PrayerName.SUNRISE -> false
          }
          val nextDone = !prevDone
          val nowMillis = System.currentTimeMillis()
          val updated = when (prayer) {
            PrayerName.FAJR -> current.copy(fajrDone = nextDone, updatedAtMillis = nowMillis)
            PrayerName.DHUHR -> current.copy(dhuhrDone = nextDone, updatedAtMillis = nowMillis)
            PrayerName.ASR -> current.copy(asrDone = nextDone, updatedAtMillis = nowMillis)
            PrayerName.MAGHRIB -> current.copy(maghribDone = nextDone, updatedAtMillis = nowMillis)
            PrayerName.ISHA -> current.copy(ishaDone = nextDone, updatedAtMillis = nowMillis)
            PrayerName.SUNRISE -> current
          }
          dao.upsertWorshipLog(updated)
          if (nextDone) {
            PrayerLogStatusStore.setStatus(appContext, dateKey, prayer, PrayerLogStatus.ON_TIME)
          } else {
            PrayerLogStatusStore.clearStatus(appContext, dateKey, prayer)
          }
          nextDone
        }
      }
    }

    private fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String =
      SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    private fun loggedPrayersFromEntity(entity: WorshipLogEntity?): Set<PrayerName> = buildSet {
      if (entity?.fajrDone == true) add(PrayerName.FAJR)
      if (entity?.dhuhrDone == true) add(PrayerName.DHUHR)
      if (entity?.asrDone == true) add(PrayerName.ASR)
      if (entity?.maghribDone == true) add(PrayerName.MAGHRIB)
      if (entity?.ishaDone == true) add(PrayerName.ISHA)
    }

    @Suppress("LongParameterList")
    internal fun buildRemoteViews(
      context: Context,
      settings: UserAppSettings,
      nowMillis: Long,
      elapsedRealtimeMillis: Long,
      theme: CountdownWidgetTheme = CountdownWidgetTheme.REDESIGN_NIGHT,
      loggedPrayers: Set<PrayerName> = emptySet(),
      targetWidthDp: Float = 250f,
      targetHeightDp: Float = 300f,
    ): Pair<RemoteViews, Long> {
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

      val displayCity = if (isAr) localizeCityNameArabic(schedule.cityName) else schedule.cityName
      val qiblaPrefix = if (isAr) "قبلة" else "Qibla"
      val cityWithBearing = "$displayCity • $qiblaPrefix ${schedule.qiblaBearingDegrees.toInt()}°"

      val resolvedDynamic = CountdownWidgetThemeStore.resolveDynamicPaletteOrNull(context, theme)
      val primaryTextColor = resolvedDynamic?.primaryTextColor ?: theme.primaryTextColor
      val accentTextColor = resolvedDynamic?.accentTextColor ?: theme.accentTextColor
      val secondaryTextColor = resolvedDynamic?.secondaryTextColor ?: theme.secondaryTextColor
      val pillBackgroundResId = resolvedDynamic?.pillBackgroundResId ?: theme.pillBackgroundResId
      val isLightBg = CountdownWidgetThemeStore.isLightColor(
        resolvedDynamic?.effectiveCardBackgroundArgb ?: theme.previewSurfaceHex.toInt(),
      )
      val trackColor = resolvedDynamic?.trackColor ?: if (isLightBg) 0x29162B24 else 0x338B94A6
      val progressValue = BigNextPrayerWidget4x2Provider.computeRingProgress(
        schedule.entries.map { it.epochMillis },
        nextEntry.epochMillis,
        nowMillis,
      )

      val views = RemoteViews(context.packageName, R.layout.widget_big_next_prayer_4x4).apply {
        CountdownWidgetThemeStore.applyThemeBackground(
          context = context,
          views = this,
          theme = theme,
          resolvedPalette = resolvedDynamic,
        )
        if (theme == CountdownWidgetTheme.REDESIGN_NIGHT) {
          setInt(R.id.widget_container, "setBackgroundResource", R.drawable.widget_bg_redesign_night_4x4)
        }
        setInt(R.id.big4x4_brand, "setBackgroundResource", pillBackgroundResId)
        setInt(R.id.big4x4_radio_row, "setBackgroundResource", pillBackgroundResId)
        setOnClickPendingIntent(R.id.widget_container, launchPending)
        setOnClickPendingIntent(R.id.big4x4_refresh, refreshIntent)
        setOnClickPendingIntent(R.id.big4x4_radio_row, QuranRadioWidgetProvider.togglePlayPendingIntent(context))

        setTextViewText(R.id.big4x4_brand, strings.appName)
        setTextViewText(R.id.big4x4_city_hijri, cityWithBearing)
        setInt(
          R.id.big4x4_city_hijri,
          "setGravity",
          (if (isAr) Gravity.RIGHT else Gravity.LEFT) or Gravity.CENTER_VERTICAL,
        )
        setTextViewText(R.id.big4x4_hijri, schedule.hijriDate)
        setTextViewText(
          R.id.big4x4_next_prayer_label,
          widgetString(context, R.string.widget_next_prayer_title, settings.language),
        )
        setTextViewText(R.id.big4x4_next_prayer_name, strings.prayerLabel(nextEntry.prayer))
        setTextViewText(
          R.id.big4x4_next_prayer_time,
          PrayerTimeDisplayFormatter.format(nextEntry.formattedTime, settings.language),
        )
        setTextViewText(
          R.id.big4x4_starts_in,
          widgetString(context, R.string.widget_remaining, settings.language),
        )
        setInt(R.id.big4x4_refresh, "setColorFilter", secondaryTextColor)

        setTextColor(R.id.big4x4_brand, accentTextColor)
        setTextColor(R.id.big4x4_city_hijri, primaryTextColor)
        setTextColor(R.id.big4x4_hijri, secondaryTextColor)
        setTextColor(R.id.big4x4_next_prayer_label, secondaryTextColor)
        setTextColor(R.id.big4x4_next_prayer_name, primaryTextColor)
        setTextColor(R.id.big4x4_next_prayer_time, accentTextColor)
        setTextColor(R.id.big4x4_starts_in, secondaryTextColor)
        setTextColor(R.id.big4x4_countdown, accentTextColor)

        WidgetRadioRowBinder.bind(
          context = context,
          views = this,
          language = settings.language,
          iconViewId = R.id.big4x4_radio_icon,
          stationViewId = R.id.big4x4_radio_station,
          playViewId = R.id.big4x4_radio_play,
          nextViewId = R.id.big4x4_radio_next,
          primaryTextColor = primaryTextColor,
          accentTextColor = accentTextColor,
          playIconTintColor = 0xFF070A11.toInt(),
        )

        setProgressBar(R.id.big4x4_ring_progress, 1000, progressValue, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          setColorStateList(
            R.id.big4x4_ring_progress,
            "setProgressTintList",
            ColorStateList.valueOf(accentTextColor),
          )
          setColorStateList(
            R.id.big4x4_ring_progress,
            "setProgressBackgroundTintList",
            ColorStateList.valueOf(trackColor),
          )
        }

        setChronometer(R.id.big4x4_countdown, snapshot.chronometerBaseElapsedRealtime, null, true)
        setChronometerCountDown(R.id.big4x4_countdown, true)

        fun fmtShortTime(prayer: PrayerName): String {
          val raw = PrayerTimeDisplayFormatter.format(byPrayer[prayer]?.formattedTime.orEmpty(), settings.language)
          return raw.substringBefore(" ").ifBlank { raw }
        }

        val todayKey = todayDateKey(nowMillis)
        val gridSlots = listOf(
          Triple(PrayerName.FAJR, R.id.big4x4_row_fajr, Triple(R.id.big4x4_fajr_time, R.id.big4x4_fajr_name, R.id.big4x4_fajr_indicator)),
          Triple(PrayerName.SUNRISE, R.id.big4x4_row_sunrise, Triple(R.id.big4x4_sunrise_time, R.id.big4x4_sunrise_name, R.id.big4x4_sunrise_indicator)),
          Triple(PrayerName.DHUHR, R.id.big4x4_row_dhuhr, Triple(R.id.big4x4_dhuhr_time, R.id.big4x4_dhuhr_name, R.id.big4x4_dhuhr_indicator)),
          Triple(PrayerName.ASR, R.id.big4x4_row_asr, Triple(R.id.big4x4_asr_time, R.id.big4x4_asr_name, R.id.big4x4_asr_indicator)),
          Triple(PrayerName.MAGHRIB, R.id.big4x4_row_maghrib, Triple(R.id.big4x4_maghrib_time, R.id.big4x4_maghrib_name, R.id.big4x4_maghrib_indicator)),
          Triple(PrayerName.ISHA, R.id.big4x4_row_isha, Triple(R.id.big4x4_isha_time, R.id.big4x4_isha_name, R.id.big4x4_isha_indicator)),
        )
        gridSlots.forEach { (prayer, rowId, ids) ->
          val entry = byPrayer[prayer]
          val isNext = nextEntry.prayer == prayer
          val isPast = entry != null && !isNext && entry.epochMillis <= nowMillis
          val isLogged = prayer in loggedPrayers
          val label = if (isLogged) "${strings.prayerLabel(prayer)} ✓" else strings.prayerLabel(prayer)
          setTextViewText(ids.first, fmtShortTime(prayer))
          setTextViewText(ids.second, label)
          setTextColor(ids.first, if (isNext) accentTextColor else primaryTextColor)
          setTextColor(ids.second, if (isNext) accentTextColor else secondaryTextColor)
          setViewVisibility(ids.third, if (isNext) View.VISIBLE else View.INVISIBLE)
          setFloat(rowId, "setAlpha", if (isPast) 0.45f else 1.0f)
          if (prayer.isFard) {
            setOnClickPendingIntent(rowId, togglePrayerPendingIntent(context, prayer, todayKey))
          }
        }
      }

      WidgetResponsiveSizing.applyTo4x4Views(
        views = views,
        spec = WidgetResponsiveSizing.computeSpec(targetWidthDp, targetHeightDp),
      )

      return views to snapshot.nextRefreshDelayMillis
    }

    private fun togglePrayerPendingIntent(
      context: Context,
      prayer: PrayerName,
      dateKey: String,
    ): PendingIntent {
      val intent = Intent(context, BigNextPrayerWidget4x4Provider::class.java).apply {
        action = ACTION_TOGGLE_NEXT_PRAYER_LOGGED
        putExtra(EXTRA_PRAYER_KEY, prayer.key)
        putExtra(EXTRA_DATE_KEY, dateKey)
      }
      return PendingIntent.getBroadcast(
        context,
        TOGGLE_LOG_REQUEST_CODE_BASE + prayer.ordinal,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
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
