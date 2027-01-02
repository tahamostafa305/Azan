package com.taha.azanquran.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage

class BigNextPrayerWidgetConfigActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setResult(RESULT_CANCELED)

    val appWidgetId = intent?.getIntExtra(
      AppWidgetManager.EXTRA_APPWIDGET_ID,
      AppWidgetManager.INVALID_APPWIDGET_ID,
    ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
      finish()
      return
    }

    val initialTheme = CountdownWidgetThemeStore.getThemeForWidget(this, appWidgetId)
    val savedWidgetColor = WidgetStyleHelper.getSavedWidgetColor(this)

    enableEdgeToEdge()
    setContent {
      val appSettings by remember {
        SettingsRepository(this@BigNextPrayerWidgetConfigActivity).settingsFlow
      }.collectAsState(initial = UserAppSettings())
      val isRtl = appSettings.language.isRtl
      val isArabic = appSettings.language == AppLanguage.AR

      val colorScheme = darkColorScheme(
        primary = Color(0xFFF5D77F),
        onPrimary = Color(0xFF0D1F1A),
        background = Color(0xFF081411),
        surface = Color(0xFF10221D),
        onBackground = Color(0xFFE2F0EC),
        onSurface = Color(0xFFE2F0EC),
      )

      MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(
          LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
          WidgetThemeConfigScreen(
            isArabic = isArabic,
            initialTheme = initialTheme,
            savedWidgetColorArgb = savedWidgetColor,
            onSave = { selectedTheme ->
              CountdownWidgetThemeStore.setThemeForWidget(this, appWidgetId, selectedTheme)
              BigNextPrayerWidget4x2Provider.updateAllWidgets(this)
              BigNextPrayerWidget4x3Provider.updateAllWidgets(this)
              BigNextPrayerWidget4x4Provider.updateAllWidgets(this)
              setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
              )
              finish()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun WidgetThemeConfigScreen(
  isArabic: Boolean,
  initialTheme: CountdownWidgetTheme,
  savedWidgetColorArgb: Int?,
  onSave: (CountdownWidgetTheme) -> Unit,
) {
  var selectedTheme by remember { mutableStateOf(initialTheme) }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = if (isArabic) "مظهر الودجت" else "Widget Theme",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = Color(0xFFF5D77F),
        )
        Text(
          text = if (isArabic) {
            "اختر الثيم اللوني المناسب لهذا الودجت بشكل مستقل"
          } else {
            "Choose a color theme independently for this countdown widget"
          },
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFA8C2B9),
        )

        Spacer(modifier = Modifier.height(4.dp))

        CountdownWidgetTheme.entries.forEach { theme ->
          ThemeOptionCard(
            theme = theme,
            savedWidgetColorArgb = savedWidgetColorArgb,
            isSelected = theme == selectedTheme,
            isArabic = isArabic,
            onClick = { selectedTheme = theme },
          )
        }

        Text(
          text = if (isArabic) {
            "خيار «حسب لون الإعدادات» يطبّق لون خلفية الودجت المختار في إعدادات التطبيق."
          } else {
            "\"Match App Settings Color\" applies the global widget background color chosen in Settings."
          },
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFF9FB5AD),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = { onSave(selectedTheme) },
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFFF5D77F),
          contentColor = Color(0xFF0D1F1A),
        ),
      ) {
        Text(
          text = if (isArabic) "حفظ وتطبيق" else "Save & Apply",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

internal data class WidgetPreviewColors(
  val cardSurfaceArgb: Int,
  val cardBorderArgb: Int,
  val pillBackgroundArgb: Int,
  val primaryTextArgb: Int,
  val accentTextArgb: Int,
  val secondaryTextArgb: Int,
  val swatchAccentArgb: Int,
)

internal fun resolveWidgetPreviewColors(
  theme: CountdownWidgetTheme,
  savedWidgetColorArgb: Int?,
  materialYouPalette: ResolvedWidgetPalette? = null,
): WidgetPreviewColors {
  if (theme == CountdownWidgetTheme.FOLLOW_SETTINGS) {
    val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(savedWidgetColorArgb)
    val isLight = CountdownWidgetThemeStore.isLightColor(palette.effectiveCardBackgroundArgb)
    val cardSurface = savedWidgetColorArgb ?: 0xFF14110E.toInt()
    val border = if (isLight) 0x990F4C3A.toInt() else 0x80F59E0B.toInt()
    return WidgetPreviewColors(
      cardSurfaceArgb = cardSurface,
      cardBorderArgb = border,
      pillBackgroundArgb = palette.effectivePillBackgroundArgb,
      primaryTextArgb = palette.primaryTextColor,
      accentTextArgb = palette.accentTextColor,
      secondaryTextArgb = palette.secondaryTextColor,
      swatchAccentArgb = palette.accentTextColor,
    )
  }

  if (theme == CountdownWidgetTheme.MATERIAL_YOU) {
    if (materialYouPalette != null) {
      val isLight = CountdownWidgetThemeStore.isLightColor(materialYouPalette.effectiveCardBackgroundArgb)
      val border = if (isLight) 0x990F4C3A.toInt() else 0x80F59E0B.toInt()
      return WidgetPreviewColors(
        cardSurfaceArgb = materialYouPalette.effectiveCardBackgroundArgb,
        cardBorderArgb = border,
        pillBackgroundArgb = materialYouPalette.effectivePillBackgroundArgb,
        primaryTextArgb = materialYouPalette.primaryTextColor,
        accentTextArgb = materialYouPalette.accentTextColor,
        secondaryTextArgb = materialYouPalette.secondaryTextColor,
        swatchAccentArgb = materialYouPalette.accentTextColor,
      )
    }
    val isLight = CountdownWidgetThemeStore.isLightColor(theme.previewSurfaceHex.toInt())
    return WidgetPreviewColors(
      cardSurfaceArgb = theme.previewSurfaceHex.toInt(),
      cardBorderArgb = if (isLight) 0x990F4C3A.toInt() else 0x80F59E0B.toInt(),
      pillBackgroundArgb = if (isLight) 0xFFE6D9BD.toInt() else 0xCC14110E.toInt(),
      primaryTextArgb = theme.primaryTextColor,
      accentTextArgb = theme.accentTextColor,
      secondaryTextArgb = theme.secondaryTextColor,
      swatchAccentArgb = theme.previewAccentHex.toInt(),
    )
  }

  val pillBg = when (theme) {
    CountdownWidgetTheme.WARM_PARCHMENT -> 0xFFE6D9BD.toInt()
    else -> 0xCC14110E.toInt()
  }
  val border = when (theme) {
    CountdownWidgetTheme.WARM_PARCHMENT -> 0x990F4C3A.toInt()
    CountdownWidgetTheme.MIDNIGHT_SAPPHIRE -> 0x80F5D77F.toInt()
    else -> 0x80F59E0B.toInt()
  }
  return WidgetPreviewColors(
    cardSurfaceArgb = theme.previewSurfaceHex.toInt(),
    cardBorderArgb = border,
    pillBackgroundArgb = pillBg,
    primaryTextArgb = theme.primaryTextColor,
    accentTextArgb = theme.accentTextColor,
    secondaryTextArgb = theme.secondaryTextColor,
    swatchAccentArgb = theme.previewAccentHex.toInt(),
  )
}

@Composable
private fun ThemeOptionCard(
  theme: CountdownWidgetTheme,
  savedWidgetColorArgb: Int?,
  isSelected: Boolean,
  isArabic: Boolean,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
    Configuration.UI_MODE_NIGHT_YES
  val materialYouPalette = remember(theme, isDark) {
    if (theme == CountdownWidgetTheme.MATERIAL_YOU) {
      CountdownWidgetThemeStore.resolveMaterialYouPalette(context, isDark)
    } else {
      null
    }
  }
  val preview = remember(theme, savedWidgetColorArgb, materialYouPalette) {
    resolveWidgetPreviewColors(theme, savedWidgetColorArgb, materialYouPalette)
  }
  val surfaceColor = Color(preview.cardSurfaceArgb)
  val cardBorderColor = Color(preview.cardBorderArgb)
  val pillBackgroundColor = Color(preview.pillBackgroundArgb)
  val accentColor = Color(preview.swatchAccentArgb)
  val accentTextColor = Color(preview.accentTextArgb)
  val primaryTextColor = Color(preview.primaryTextArgb)
  val secondaryTextColor = Color(preview.secondaryTextArgb)
  val borderColor = if (isSelected) Color(0xFFF5D77F) else Color(0x33E2F0EC)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    color = Color(0xFF10221D),
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Live color swatch preview
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(surfaceColor)
          .border(1.2.dp, cardBorderColor, RoundedCornerShape(16.dp))
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = if (isArabic) "الصلاة القادمة" else "Next Prayer",
            style = MaterialTheme.typography.labelSmall,
            color = secondaryTextColor,
          )
          Text(
            text = if (isArabic) "المغرب" else "Maghrib",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = primaryTextColor,
          )
        }

        Column(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(pillBackgroundColor)
            .border(1.dp, cardBorderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalAlignment = Alignment.End,
        ) {
          Text(
            text = "06:14",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accentTextColor,
          )
          Text(
            text = "01:24:15",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = accentTextColor,
          )
        }
      }

      // Labels & swatch dots
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
              modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(surfaceColor)
                .border(1.dp, Color(0x66FFFFFF), CircleShape),
            )
            Box(
              modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(accentColor)
                .border(1.dp, Color(0x66FFFFFF), CircleShape),
            )
          }

          Column {
            Text(
              text = if (isArabic) theme.titleAr else theme.titleEn,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = Color(0xFFE2F0EC),
            )
            Text(
              text = if (isArabic) theme.titleEn else theme.titleAr,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF9FB5AD),
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
          imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
          contentDescription = null,
          tint = if (isSelected) Color(0xFFF5D77F) else Color(0x66E2F0EC),
        )
      }
    }
  }
}
