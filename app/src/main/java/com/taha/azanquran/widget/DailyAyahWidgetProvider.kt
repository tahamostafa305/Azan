package com.taha.azanquran.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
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

class DailyAyahWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pending = goAsync()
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

  // Custom widget actions are routed exclusively through non-exported WidgetActionReceiver.

  companion object {
    const val ACTION_CYCLE_AYAH = "com.taha.azanquran.widget.ACTION_CYCLE_AYAH"
    private const val PREFS_NAME = "yaqeen_daily_ayah_widget"
    private const val KEY_INDEX = "ayah_idx"
    private val widgetScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val updateMutex = Mutex()
    private val updateGeneration = AtomicLong(0L)

    private val curatedAyahs = listOf(
      Triple("أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", "Ar-Ra'd 13:28", "الرعد: ٢٨"),
      Triple("فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ", "Al-Baqarah 2:152", "البقرة: ١٥٢"),
      Triple("إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Ash-Sharh 94:6", "الشرح: ٦"),
      Triple("وَقُل رَّبِّ زِدْنِي عِلْمًا", "Taha 20:114", "طه: ١١٤"),
      Triple("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "Al-Baqarah 2:201", "البقرة: ٢٠١"),
      Triple("لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا", "Al-Baqarah 2:286", "البقرة: ٢٨٦"),
      Triple("وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ", "At-Talaq 65:3", "الطلاق: ٣"),
    )

    internal suspend fun cycleAyahAndRefresh(context: Context) {
      val appContext = context.applicationContext
      val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val nextIdx = (prefs.getInt(KEY_INDEX, 0) + 1) % curatedAyahs.size
      prefs.edit().putInt(KEY_INDEX, nextIdx).apply()
      val manager = AppWidgetManager.getInstance(appContext)
      val ids = manager.getAppWidgetIds(
        ComponentName(appContext, DailyAyahWidgetProvider::class.java)
      )
      if (ids.isNotEmpty()) {
        updateWidgets(appContext, manager, ids)
      }
    }

    fun requestUpdate(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, DailyAyahWidgetProvider::class.java))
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
      val (gen, builtViews) = updateMutex.withLock {
        val currentGen = updateGeneration.incrementAndGet()
        val settings = SettingsRepository(context).settingsFlow.first()
        val sharedViews = buildRemoteViews(context, settings, System.currentTimeMillis())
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
      nowMillis: Long,
    ): RemoteViews {
      val strings = stringsFor(settings.language)
      val isArabic = settings.language.code == "ar" || settings.language.code == "ur"
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val dayOffset = ((nowMillis / 86_400_000L).toInt() + prefs.getInt(KEY_INDEX, 0))
      val ayah = curatedAyahs[(dayOffset.mod(curatedAyahs.size))]
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(
        WidgetStyleHelper.getSavedWidgetColor(context)
      )

      val openQuranPending = PendingIntent.getActivity(
        context,
        7301,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra("extra_nav_destination", "quran")
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      val cyclePending = PendingIntent.getBroadcast(
        context,
        7302,
        Intent(context, WidgetActionReceiver::class.java).apply { action = ACTION_CYCLE_AYAH },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      return RemoteViews(context.packageName, R.layout.widget_daily_ayah).apply {
        WidgetStyleHelper.applyWidgetBackground(context, this)
        setTextViewText(
          R.id.ayah_widget_header,
          if (isArabic) "${strings.appName} • آية اليوم" else "${strings.appName} • Daily Ayah",
        )
        setTextViewText(R.id.ayah_widget_arabic, ayah.first)
        setTextViewText(R.id.ayah_widget_ref, if (isArabic) ayah.third else ayah.second)

        setTextColor(R.id.ayah_widget_header, palette.accentTextColor)
        setTextColor(R.id.ayah_widget_arabic, palette.primaryTextColor)
        setTextColor(R.id.ayah_widget_ref, palette.secondaryTextColor)

        setOnClickPendingIntent(R.id.widget_container, openQuranPending)
        setOnClickPendingIntent(R.id.ayah_widget_refresh, cyclePending)
      }
    }
  }
}
