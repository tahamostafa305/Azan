package com.taha.azanquran.widget

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import com.taha.azanquran.R

enum class CountdownWidgetTheme(
  val key: String,
  val titleAr: String,
  val titleEn: String,
  @DrawableRes val backgroundResId: Int,
  @ColorInt val primaryTextColor: Int,
  @ColorInt val accentTextColor: Int,
  @ColorInt val secondaryTextColor: Int,
  val previewSurfaceHex: Long,
  val previewAccentHex: Long,
) {
  EMERALD_GOLD(
    key = "emerald_gold",
    titleAr = "زمردي وذهبي",
    titleEn = "Emerald & Gold",
    backgroundResId = R.drawable.widget_bg_theme_emerald_gold,
    primaryTextColor = 0xFFE2F0EC.toInt(),
    accentTextColor = 0xFFF5D77F.toInt(),
    secondaryTextColor = 0xFFA8A29E.toInt(),
    previewSurfaceHex = 0xFF0D1F1A,
    previewAccentHex = 0xFFF5D77F,
  ),
  MIDNIGHT_SAPPHIRE(
    key = "midnight_sapphire",
    titleAr = "ليلي ياقوتي",
    titleEn = "Midnight Sapphire",
    backgroundResId = R.drawable.widget_bg_theme_midnight_sapphire,
    primaryTextColor = 0xFFE6EEF9.toInt(),
    accentTextColor = 0xFFF5D77F.toInt(),
    secondaryTextColor = 0xFF9FB3D1.toInt(),
    previewSurfaceHex = 0xFF0F1E3A,
    previewAccentHex = 0xFFF5D77F,
  ),
  WARM_PARCHMENT(
    key = "warm_parchment",
    titleAr = "ورق المصحف",
    titleEn = "Warm Parchment",
    backgroundResId = R.drawable.widget_bg_theme_warm_parchment,
    primaryTextColor = 0xFF162B24.toInt(),
    accentTextColor = 0xFF9A6700.toInt(),
    secondaryTextColor = 0xFF4B5E57.toInt(),
    previewSurfaceHex = 0xFFF3E9D2,
    previewAccentHex = 0xFF0F4C3A,
  );

  companion object {
    fun fromKey(key: String?): CountdownWidgetTheme =
      entries.firstOrNull { it.key == key } ?: EMERALD_GOLD
  }
}

object CountdownWidgetThemeStore {
  private const val PREFS_NAME = "widget_prefs"

  private fun prefKey(appWidgetId: Int): String = "countdown_widget_theme_${appWidgetId}"

  fun getThemeForWidget(context: Context, appWidgetId: Int): CountdownWidgetTheme {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val savedKey = prefs.getString(prefKey(appWidgetId), null)
    return CountdownWidgetTheme.fromKey(savedKey)
  }

  fun setThemeForWidget(context: Context, appWidgetId: Int, theme: CountdownWidgetTheme) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(prefKey(appWidgetId), theme.key).apply()
  }

  fun clearThemeForWidget(context: Context, appWidgetId: Int) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().remove(prefKey(appWidgetId)).apply()
  }
}
