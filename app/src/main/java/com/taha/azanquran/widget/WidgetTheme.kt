package com.taha.azanquran.widget

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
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
  REDESIGN_NIGHT(
    key = "redesign_night",
    titleAr = "ليل طه أذان",
    titleEn = "Taha Azan Night",
    backgroundResId = R.drawable.widget_bg_redesign_night,
    primaryTextColor = 0xFFFCF7ED.toInt(),
    accentTextColor = 0xFFF0C07A.toInt(),
    secondaryTextColor = 0xFF8B94A6.toInt(),
    pillBackgroundResId = R.drawable.widget_chip_bg,
    previewSurfaceHex = 0xFF070A11,
    previewAccentHex = 0xFFF0C07A,
  ),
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
  ),
  MATERIAL_YOU(
    key = "material_you",
    titleAr = "ألوان النظام (Material You)",
    titleEn = "Material You (Dynamic)",
    backgroundResId = R.drawable.widget_bg_emerald,
    primaryTextColor = 0xFF162B24.toInt(),
    accentTextColor = 0xFF2F4578.toInt(),
    secondaryTextColor = 0xFF3D4F49.toInt(),
    pillBackgroundResId = R.drawable.widget_countdown_pill_light,
    previewSurfaceHex = 0xFFF1F0F7,
    previewAccentHex = 0xFF2F4578,
  );

  companion object {
    fun fromKey(key: String?): CountdownWidgetTheme =
      entries.firstOrNull { it.key == key } ?: REDESIGN_NIGHT
  }
}

data class ResolvedWidgetPalette(
  @param:ColorInt val primaryTextColor: Int,
  @param:ColorInt val accentTextColor: Int,
  @param:ColorInt val secondaryTextColor: Int,
  @param:DrawableRes val pillBackgroundResId: Int,
  @param:ColorInt val effectiveCardBackgroundArgb: Int,
  @param:ColorInt val effectivePillBackgroundArgb: Int,
  @param:ColorInt val heroTextColor: Int = primaryTextColor,
  @param:ColorInt val accentColor: Int = accentTextColor,
  @param:ColorInt val mutedColor: Int = secondaryTextColor,
  @param:ColorInt val trackColor: Int = 0x14FFFFFF,
  @param:ColorInt val chipBackgroundColor: Int = 0x14FFFFFF,
  @param:ColorInt val hairlineColor: Int = 0x1FFFFFFF,
)

object CountdownWidgetThemeStore {
  private const val PREFS_NAME = "widget_prefs"
  private const val DEFAULT_EMERALD_LIGHTEST_STOP = 0xFF291606.toInt()
  private const val DARK_PILL_OVERLAY_ARGB = 0xCC14110E.toInt()
  private const val LIGHT_PILL_FILL_ARGB = 0xFFE6D9BD.toInt()
  private const val MIN_CONTRAST_RATIO = 4.5

  private fun prefKey(appWidgetId: Int): String = "countdown_widget_theme_${appWidgetId}"

  /**
   * Computes high-contrast foreground and pill colors for [CountdownWidgetTheme.FOLLOW_SETTINGS]
   * against the actual [savedBackgroundArgb] (or the default emerald gradient when `null`),
   * guaranteeing at least 4.5:1 WCAG contrast for every text role on both the card and pill.
   */
  fun resolveFollowSettingsPalette(@ColorInt savedBackgroundArgb: Int?): ResolvedWidgetPalette {
    val cardBg = savedBackgroundArgb ?: DEFAULT_EMERALD_LIGHTEST_STOP
    return buildAccessiblePalette(cardBg = cardBg)
  }

  /**
   * Computes high-contrast foreground and pill colors for [CountdownWidgetTheme.MATERIAL_YOU]
   * from system dynamic colors on API 31+ (matching [isDark]), falling back to [CountdownWidgetTheme.EMERALD_GOLD]
   * on API < 31. Always guarantees at least 4.5:1 WCAG contrast on both the card and pill backgrounds.
   */
  fun resolveMaterialYouPalette(
    context: Context,
    isDark: Boolean = true,
  ): ResolvedWidgetPalette {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      val emeraldCardBg = CountdownWidgetTheme.EMERALD_GOLD.previewSurfaceHex.toInt()
      return ResolvedWidgetPalette(
        primaryTextColor = CountdownWidgetTheme.EMERALD_GOLD.primaryTextColor,
        accentTextColor = CountdownWidgetTheme.EMERALD_GOLD.accentTextColor,
        secondaryTextColor = CountdownWidgetTheme.EMERALD_GOLD.secondaryTextColor,
        pillBackgroundResId = CountdownWidgetTheme.EMERALD_GOLD.pillBackgroundResId,
        effectiveCardBackgroundArgb = emeraldCardBg,
        effectivePillBackgroundArgb = blendOver(DARK_PILL_OVERLAY_ARGB, emeraldCardBg),
      )
    }

    val defaultSurface = if (isDark) 0xFF1A1B20.toInt() else 0xFFF1F0F7.toInt()
    val defaultAccent = if (isDark) 0xFFB0C6FF.toInt() else 0xFF2F4578.toInt()
    val rawSurface = runCatching {
      ContextCompat.getColor(
        context,
        if (isDark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50,
      )
    }.getOrElse { defaultSurface }
    val rawAccent = runCatching {
      ContextCompat.getColor(
        context,
        if (isDark) android.R.color.system_accent1_200 else android.R.color.system_accent1_700,
      )
    }.getOrElse { defaultAccent }

    val cardBg = (0xFF shl 24) or (rawSurface and 0x00FFFFFF)
    val dynamicAccent = (0xFF shl 24) or (rawAccent and 0x00FFFFFF)
    return buildAccessiblePalette(cardBg = cardBg, preferredAccent = dynamicAccent)
  }

  internal fun resolveDynamicPaletteOrNull(
    context: Context,
    theme: CountdownWidgetTheme,
  ): ResolvedWidgetPalette? = when (theme) {
    CountdownWidgetTheme.FOLLOW_SETTINGS ->
      resolveFollowSettingsPalette(WidgetStyleHelper.getSavedWidgetColor(context))
    CountdownWidgetTheme.MATERIAL_YOU -> {
      val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
      resolveMaterialYouPalette(context, isDark = isDark)
    }
    else -> null
  }

  internal fun applyThemeBackground(
    context: Context,
    views: RemoteViews,
    theme: CountdownWidgetTheme,
    resolvedPalette: ResolvedWidgetPalette?,
  ) {
    when (theme) {
      CountdownWidgetTheme.FOLLOW_SETTINGS -> {
        WidgetStyleHelper.applyWidgetBackground(context, views)
      }
      CountdownWidgetTheme.MATERIAL_YOU -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && resolvedPalette != null) {
          views.setInt(R.id.widget_container, "setBackgroundResource", R.drawable.widget_bg_settings_custom)
          views.setColorStateList(
            R.id.widget_container,
            "setBackgroundTintList",
            ColorStateList.valueOf(resolvedPalette.effectiveCardBackgroundArgb),
          )
        } else {
          views.setInt(
            R.id.widget_container,
            "setBackgroundResource",
            CountdownWidgetTheme.EMERALD_GOLD.backgroundResId,
          )
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(R.id.widget_container, "setBackgroundTintList", null)
          }
        }
      }
      else -> {
        views.setInt(R.id.widget_container, "setBackgroundResource", theme.backgroundResId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          views.setColorStateList(R.id.widget_container, "setBackgroundTintList", null)
        }
      }
    }
  }

  private fun buildAccessiblePalette(
    @ColorInt cardBg: Int,
    @ColorInt preferredAccent: Int? = null,
  ): ResolvedWidgetPalette {
    val lightBg = isLightColor(cardBg)
    val pillResId = if (lightBg) R.drawable.widget_countdown_pill_light else R.drawable.widget_countdown_pill
    val pillBg = if (lightBg) LIGHT_PILL_FILL_ARGB else blendOver(DARK_PILL_OVERLAY_ARGB, cardBg)

    val primaryCandidates = if (lightBg) {
      listOf(0xFF162B24.toInt(), 0xFF0F172A.toInt(), 0xFF000000.toInt())
    } else {
      listOf(0xFFE2F0EC.toInt(), 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt())
    }
    val baseAccentCandidates = if (lightBg) {
      listOf(0xFF6E4700.toInt(), 0xFF5C3D00.toInt(), 0xFF0F172A.toInt(), 0xFF000000.toInt())
    } else {
      listOf(0xFFF5D77F.toInt(), 0xFFFDE68A.toInt(), 0xFFFFFFFF.toInt())
    }
    val accentCandidates = if (preferredAccent != null) {
      listOf(preferredAccent) + baseAccentCandidates
    } else {
      baseAccentCandidates
    }
    val secondaryCandidates = if (lightBg) {
      listOf(0xFF3D4F49.toInt(), 0xFF1F2937.toInt(), 0xFF000000.toInt())
    } else {
      listOf(0xFFA8A29E.toInt(), 0xFFD6D3D1.toInt(), 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt())
    }

    return ResolvedWidgetPalette(
      primaryTextColor = pickAccessibleColor(primaryCandidates, cardBg, pillBg),
      accentTextColor = pickAccessibleColor(accentCandidates, cardBg, pillBg),
      secondaryTextColor = pickAccessibleColor(secondaryCandidates, cardBg, pillBg),
      pillBackgroundResId = pillResId,
      effectiveCardBackgroundArgb = cardBg,
      effectivePillBackgroundArgb = pillBg,
    )
  }

  private fun pickAccessibleColor(
    candidates: List<Int>,
    cardBg: Int,
    pillBg: Int,
  ): Int {
    for (candidate in candidates) {
      if (
        contrastRatio(candidate, cardBg) >= MIN_CONTRAST_RATIO &&
        contrastRatio(candidate, pillBg) >= MIN_CONTRAST_RATIO
      ) {
        return candidate
      }
    }
    val white = 0xFFFFFFFF.toInt()
    val black = 0xFF000000.toInt()
    val whiteMin = min(contrastRatio(white, cardBg), contrastRatio(white, pillBg))
    val blackMin = min(contrastRatio(black, cardBg), contrastRatio(black, pillBg))
    return if (whiteMin >= blackMin) white else black
  }

  private fun blendOver(fgArgb: Int, bgArgb: Int): Int {
    val alpha = ((fgArgb ushr 24) and 0xFF) / 255.0
    val inv = 1.0 - alpha
    val r = (((fgArgb shr 16) and 0xFF) * alpha + ((bgArgb shr 16) and 0xFF) * inv).toInt().coerceIn(0, 255)
    val g = (((fgArgb shr 8) and 0xFF) * alpha + ((bgArgb shr 8) and 0xFF) * inv).toInt().coerceIn(0, 255)
    val b = ((fgArgb and 0xFF) * alpha + (bgArgb and 0xFF) * inv).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
  }

  fun getThemeForWidget(context: Context, appWidgetId: Int): CountdownWidgetTheme {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val savedKey = prefs.getString(prefKey(appWidgetId), null)
    if (savedKey != null) {
      return CountdownWidgetTheme.fromKey(savedKey)
    }
    return if (WidgetStyleHelper.getSavedWidgetColor(context) != null) {
      CountdownWidgetTheme.FOLLOW_SETTINGS
    } else {
      CountdownWidgetTheme.REDESIGN_NIGHT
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
