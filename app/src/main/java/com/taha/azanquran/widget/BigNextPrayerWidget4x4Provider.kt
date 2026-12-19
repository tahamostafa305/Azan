package com.taha.azanquran.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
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
          val (views, rawDelay) = buildRemoteViews(
            context = context,
            settings = settings,
            nowMillis = now,
            elapsedRealtimeMillis = elapsed,
            theme = theme,
            loggedPrayers = loggedPrayers,
          )
          if (rawDelay < minRawDelay) {
            minRawDelay = rawDelay
          }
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

    internal fun buildRemoteViews(
      context: Context,
      settings: UserAppSettings,
      nowMillis: Long,
      elapsedRealtimeMillis: Long,
      theme: CountdownWidgetTheme = CountdownWidgetTheme.EMERALD_GOLD,
      loggedPrayers: Set<PrayerName> = emptySet(),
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

      val resolvedFollow = if (theme == CountdownWidgetTheme.FOLLOW_SETTINGS) {
        CountdownWidgetThemeStore.resolveFollowSettingsPalette(
          WidgetStyleHelper.getSavedWidgetColor(context)
        )
      } else {
        null
      }
      val primaryTextColor = resolvedFollow?.primaryTextColor ?: theme.primaryTextColor
      val accentTextColor = resolvedFollow?.accentTextColor ?: theme.accentTextColor
      val secondaryTextColor = resolvedFollow?.secondaryTextColor ?: theme.secondaryTextColor
      val pillBackgroundResId = resolvedFollow?.pillBackgroundResId ?: theme.pillBackgroundResId

      val views = RemoteViews(context.packageName, R.layout.widget_big_next_prayer_4x4).apply {
        if (theme == CountdownWidgetTheme.FOLLOW_SETTINGS) {
          WidgetStyleHelper.applyWidgetBackground(context, this)
        } else {
          setInt(R.id.widget_container, "setBackgroundResource", theme.backgroundResId)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setColorStateList(R.id.widget_container, "setBackgroundTintList", null)
          }
        }
        setInt(R.id.big4x4_brand, "setBackgroundResource", pillBackgroundResId)
        setInt(R.id.big4x4_hero_pill, "setBackgroundResource", pillBackgroundResId)
        setOnClickPendingIntent(R.id.widget_container, launchPending)

        setTextViewText(R.id.big4x4_brand, strings.appName)
        setTextViewText(R.id.big4x4_city_hijri, cityHijri)
        setTextViewText(R.id.big4x4_next_prayer_label, strings.nextPrayer)
        setTextViewText(R.id.big4x4_next_prayer_name, strings.prayerLabel(nextEntry.prayer))
        setTextViewText(
          R.id.big4x4_next_prayer_time,
          PrayerTimeDisplayFormatter.format(nextEntry.formattedTime, settings.language),
        )
        setTextViewText(R.id.big4x4_starts_in, strings.startsIn)

        setTextColor(R.id.big4x4_brand, accentTextColor)
        setTextColor(R.id.big4x4_city_hijri, primaryTextColor)
        setTextColor(R.id.big4x4_next_prayer_label, secondaryTextColor)
        setTextColor(R.id.big4x4_next_prayer_name, primaryTextColor)
        setTextColor(R.id.big4x4_next_prayer_time, accentTextColor)
        setTextColor(R.id.big4x4_starts_in, secondaryTextColor)
        setTextColor(R.id.big4x4_countdown, accentTextColor)

        setChronometer(R.id.big4x4_countdown, snapshot.chronometerBaseElapsedRealtime, null, true)
        setChronometerCountDown(R.id.big4x4_countdown, true)

        fun fmtTime(prayer: PrayerName): String =
          PrayerTimeDisplayFormatter.format(byPrayer[prayer]?.formattedTime.orEmpty(), settings.language)

        val todayKey = todayDateKey(nowMillis)

        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_fajr,
          nameId = R.id.big4x4_fajr_name,
          timeId = R.id.big4x4_fajr_time,
          label = strings.prayerFajr,
          time = fmtTime(PrayerName.FAJR),
          isNext = nextEntry.prayer == PrayerName.FAJR,
          isLogged = PrayerName.FAJR in loggedPrayers,
          primaryTextColor = primaryTextColor,
          accentTextColor = accentTextColor,
          pillBackgroundResId = pillBackgroundResId,
          togglePendingIntent = togglePrayerPendingIntent(context, PrayerName.FAJR, todayKey),
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_dhuhr,
          nameId = R.id.big4x4_dhuhr_name,
          timeId = R.id.big4x4_dhuhr_time,
          label = strings.prayerDhuhr,
          time = fmtTime(PrayerName.DHUHR),
          isNext = nextEntry.prayer == PrayerName.DHUHR,
          isLogged = PrayerName.DHUHR in loggedPrayers,
          primaryTextColor = primaryTextColor,
          accentTextColor = accentTextColor,
          pillBackgroundResId = pillBackgroundResId,
          togglePendingIntent = togglePrayerPendingIntent(context, PrayerName.DHUHR, todayKey),
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_asr,
          nameId = R.id.big4x4_asr_name,
          timeId = R.id.big4x4_asr_time,
          label = strings.prayerAsr,
          time = fmtTime(PrayerName.ASR),
          isNext = nextEntry.prayer == PrayerName.ASR,
          isLogged = PrayerName.ASR in loggedPrayers,
          primaryTextColor = primaryTextColor,
          accentTextColor = accentTextColor,
          pillBackgroundResId = pillBackgroundResId,
          togglePendingIntent = togglePrayerPendingIntent(context, PrayerName.ASR, todayKey),
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_maghrib,
          nameId = R.id.big4x4_maghrib_name,
          timeId = R.id.big4x4_maghrib_time,
          label = strings.prayerMaghrib,
          time = fmtTime(PrayerName.MAGHRIB),
          isNext = nextEntry.prayer == PrayerName.MAGHRIB,
          isLogged = PrayerName.MAGHRIB in loggedPrayers,
          primaryTextColor = primaryTextColor,
          accentTextColor = accentTextColor,
          pillBackgroundResId = pillBackgroundResId,
          togglePendingIntent = togglePrayerPendingIntent(context, PrayerName.MAGHRIB, todayKey),
        )
        bindPrayerRow(
          views = this,
          rowId = R.id.big4x4_row_isha,
          nameId = R.id.big4x4_isha_name,
          timeId = R.id.big4x4_isha_time,
          label = strings.prayerIsha,
          time = fmtTime(PrayerName.ISHA),
          isNext = nextEntry.prayer == PrayerName.ISHA,
          isLogged = PrayerName.ISHA in loggedPrayers,
          primaryTextColor = primaryTextColor,
          accentTextColor = accentTextColor,
          pillBackgroundResId = pillBackgroundResId,
          togglePendingIntent = togglePrayerPendingIntent(context, PrayerName.ISHA, todayKey),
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
      isLogged: Boolean,
      primaryTextColor: Int,
      accentTextColor: Int,
      pillBackgroundResId: Int,
      togglePendingIntent: PendingIntent,
    ) {
      val displayLabel = if (isLogged) "$label ✓" else label
      views.setTextViewText(nameId, displayLabel)
      views.setTextViewText(timeId, time)
      val color = if (isNext) accentTextColor else primaryTextColor
      views.setTextColor(nameId, color)
      views.setTextColor(timeId, color)
      views.setInt(
        rowId,
        "setBackgroundResource",
        if (isNext) pillBackgroundResId else 0,
      )
      views.setOnClickPendingIntent(rowId, togglePendingIntent)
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
