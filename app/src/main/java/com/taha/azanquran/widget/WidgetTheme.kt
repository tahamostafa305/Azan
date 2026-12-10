package com.taha.azanquran.widget

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import com.taha.azanquran.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class CountdownWidgetTheme(
  val key: String,
  val titleAr: String,
  val titleEn: String,
  @param:DrawableRes val backgroundResId: Int,
  @param:ColorInt val primaryTextColor: Int,
  @param:ColorInt val accentTextColor: Int,
  @param:ColorInt val secondaryTextColor: Int,
  @param:DrawableRes val pillBackgroundResId: Int,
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
    pillBackgroundResId = R.drawable.widget_countdown_pill,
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
    pillBackgroundResId = R.drawable.widget_countdown_pill,
    previewSurfaceHex = 0xFF0F1E3A,
    previewAccentHex = 0xFFF5D77F,
  ),
  WARM_PARCHMENT(
    key = "warm_parchment",
    titleAr = "ورق المصحف",
    titleEn = "Warm Parchment",
    backgroundResId = R.drawable.widget_bg_theme_warm_parchment,
    primaryTextColor = 0xFF162B24.toInt(),
    accentTextColor = 0xFF6E4700.toInt(),
    secondaryTextColor = 0xFF3D4F49.toInt(),
    pillBackgroundResId = R.drawable.widget_countdown_pill_light,
    previewSurfaceHex = 0xFFF3E9D2,
    previewAccentHex = 0xFF0F4C3A,
  ),
  FOLLOW_SETTINGS(
    key = "follow_settings",
    titleAr = "حسب لون الإعدادات",
    titleEn = "Match App Settings Color",
    backgroundResId = R.drawable.widget_bg_emerald,
    primaryTextColor = 0xFFE2F0EC.toInt(),
    accentTextColor = 0xFFF5D77F.toInt(),
    secondaryTextColor = 0xFFA8A29E.toInt(),
    pillBackgroundResId = R.drawable.widget_countdown_pill,
    previewSurfaceHex = 0xFF1E293B,
    previewAccentHex = 0xFFF5D77F,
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
    if (savedKey != null) {
      return CountdownWidgetTheme.fromKey(savedKey)
    }
    return if (WidgetStyleHelper.getSavedWidgetColor(context) != null) {
      CountdownWidgetTheme.FOLLOW_SETTINGS
    } else {
      CountdownWidgetTheme.EMERALD_GOLD
    }
  }

  fun setThemeForWidget(context: Context, appWidgetId: Int, theme: CountdownWidgetTheme) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(prefKey(appWidgetId), theme.key).apply()
  }

  fun clearThemeForWidget(context: Context, appWidgetId: Int) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().remove(prefKey(appWidgetId)).apply()
  }

  /**
   * Computes the WCAG 2.1 contrast ratio between two opaque ARGB colors (range `1.0` to `21.0`).
   */
  fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
    val l1 = relativeLuminance(fgArgb)
    val l2 = relativeLuminance(bgArgb)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
  }

  /**
   * Returns `true` when [argb] is a light background color that should pair with dark foreground text.
   */
  fun isLightColor(argb: Int): Boolean = relativeLuminance(argb) > 0.20

  private fun relativeLuminance(argb: Int): Double {
    val r = linearizeChannel(((argb shr 16) and 0xFF) / 255.0)
    val g = linearizeChannel(((argb shr 8) and 0xFF) / 255.0)
    val b = linearizeChannel((argb and 0xFF) / 255.0)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
  }

  private fun linearizeChannel(channel: Double): Double =
    if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}
