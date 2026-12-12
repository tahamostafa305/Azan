package com.taha.azanquran.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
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

/**
 * Dedicated Home Screen Widget for live Quran Radio (إذاعة القرآن الكريم),
 * enabling direct one-tap play/pause, station switching, and stop controls.
 */
class QuranRadioWidgetProvider : AppWidgetProvider() {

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

  companion object {
    const val ACTION_TOGGLE_PLAY = "com.taha.azanquran.widget.ACTION_RADIO_TOGGLE_PLAY"
    const val ACTION_PREV_STATION = "com.taha.azanquran.widget.ACTION_RADIO_PREV_STATION"
    const val ACTION_NEXT_STATION = "com.taha.azanquran.widget.ACTION_RADIO_NEXT_STATION"
    const val ACTION_STOP_RADIO = "com.taha.azanquran.widget.ACTION_RADIO_STOP"

    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val updateMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)

    fun togglePlayPendingIntent(context: Context, requestCode: Int = 7401): PendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, WidgetActionReceiver::class.java).apply { action = ACTION_TOGGLE_PLAY },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    fun prevStationPendingIntent(context: Context, requestCode: Int = 7402): PendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, WidgetActionReceiver::class.java).apply { action = ACTION_PREV_STATION },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    fun nextStationPendingIntent(context: Context, requestCode: Int = 7403): PendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, WidgetActionReceiver::class.java).apply { action = ACTION_NEXT_STATION },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    fun stopRadioPendingIntent(context: Context, requestCode: Int = 7404): PendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, WidgetActionReceiver::class.java).apply { action = ACTION_STOP_RADIO },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    fun requestUpdate(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, QuranRadioWidgetProvider::class.java))
      if (ids.isEmpty()) return
      widgetScope.launch {
        updateWidgets(context, manager, ids)
      }
    }

    internal suspend fun updateWidgets(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetIds: IntArray,
    ) {
      if (appWidgetIds.isEmpty()) return
      val (gen, builtViews) = updateMutex.withLock {
        val currentGen = updateGeneration.incrementAndGet()
        val settings = SettingsRepository(context).settingsFlow.first()
        val sharedViews = buildRemoteViews(context, settings)
        val pairs = appWidgetIds.map { widgetId -> widgetId to sharedViews }
        currentGen to pairs
      }

      withContext(Dispatchers.Main.immediate) {
        if (updateGeneration.get() == gen) {
          builtViews.forEach { (widgetId, views) ->
            appWidgetManager.updateAppWidget(widgetId, views)
          }
        }
      }
    }

    internal fun buildRemoteViews(
      context: Context,
      settings: UserAppSettings,
    ): RemoteViews {
      val strings = stringsFor(settings.language)
      val isArabic = settings.language.code == "ar" || settings.language.code == "ur"
      val radioState = QuranRadioPlayer.state.value
      val station = radioState.currentStation ?: QuranRadioPlayer.getPersistedStation(context)
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(
        WidgetStyleHelper.getSavedWidgetColor(context)
      )

      val openAppPending = PendingIntent.getActivity(
        context,
        7400,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra("extra_nav_destination", "quran")
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val statusLabel = when {
        radioState.isBuffering -> if (isArabic) "جاري الاتصال..." else "Connecting..."
        radioState.isPlaying -> if (isArabic) "● بث مباشر" else "● LIVE"
        radioState.isOfflineError -> if (isArabic) "غير متصل" else "Offline"
        radioState.errorMessage != null -> if (isArabic) "أعد المحاولة" else "Retry"
        else -> if (isArabic) "جاهز" else "Ready"
      }

      val brandLabel = if (isArabic) "${strings.appName} • إذاعة القرآن" else "${strings.appName} • Quran Radio"
      val stationTitle = if (isArabic) station.nameAr else station.nameEn
      val stationSubtitle = when {
        radioState.isOfflineError -> if (isArabic) "تحقق من اتصال الإنترنت" else "Check internet connection"
        else -> if (isArabic) station.subtitleAr else station.subtitleEn
      }
      val playIconRes = if (radioState.isPlaying || radioState.isBuffering) {
        R.drawable.ic_widget_pause
      } else {
        R.drawable.ic_widget_play
      }

      return RemoteViews(context.packageName, R.layout.widget_quran_radio).apply {
        WidgetStyleHelper.applyWidgetBackground(context, this)
        setInt(R.id.radio_widget_status, "setBackgroundResource", palette.pillBackgroundResId)
        setTextViewText(R.id.radio_widget_brand, brandLabel)
        setTextViewText(R.id.radio_widget_status, statusLabel)
        setTextViewText(R.id.radio_widget_station_name, stationTitle)
        setTextViewText(R.id.radio_widget_station_subtitle, stationSubtitle)
        setImageViewResource(R.id.radio_widget_play_btn, playIconRes)

        setTextColor(R.id.radio_widget_brand, palette.accentTextColor)
        setTextColor(R.id.radio_widget_status, palette.accentTextColor)
        setTextColor(R.id.radio_widget_station_name, palette.primaryTextColor)
        setTextColor(R.id.radio_widget_station_subtitle, palette.secondaryTextColor)

        setOnClickPendingIntent(R.id.widget_container, openAppPending)
        setOnClickPendingIntent(R.id.radio_widget_info_container, openAppPending)
        setOnClickPendingIntent(R.id.radio_widget_play_btn, togglePlayPendingIntent(context))
        setOnClickPendingIntent(R.id.radio_widget_prev_btn, prevStationPendingIntent(context))
        setOnClickPendingIntent(R.id.radio_widget_next_btn, nextStationPendingIntent(context))
        setOnClickPendingIntent(R.id.radio_widget_stop_btn, stopRadioPendingIntent(context))
      }
    }
  }
}
