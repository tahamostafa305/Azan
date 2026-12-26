@file:Suppress("MatchingDeclarationName")

package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.ui.components.RedesignCircleBackButton
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignToggleSwitch
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignType

@Immutable
data class RedesignSettingsUiState(
  val methodLabel: String,
  val hijriCalendarLabel: String,
  val adjustmentLabel: String,
  val azanEnabled: Boolean,
  val preReminderLabel: String,
  val azanSoundLabel: String,
  val skyBackgroundLabel: String,
  val darkModeEnabled: Boolean,
  val numeralsLabel: String,
  val mushafFontSizeLabel: String,
  val morningAthkarLabel: String,
  val eveningAthkarLabel: String,
  val versionName: String = BuildConfig.VERSION_NAME,
)

@Suppress("LongParameterList")
@Composable
fun RedesignSettingsScreen(
  state: RedesignSettingsUiState,
  onBack: () -> Unit,
  onMethodClick: () -> Unit,
  onHijriCalendarClick: () -> Unit,
  onAdjustmentClick: () -> Unit,
  onAzanToggle: (Boolean) -> Unit,
  onPreReminderClick: () -> Unit,
  onAzanSoundClick: () -> Unit,
  onSkyBackgroundClick: () -> Unit,
  onDarkModeToggle: (Boolean) -> Unit,
  onNumeralsClick: () -> Unit,
  onMushafFontSizeClick: () -> Unit,
  onMorningAthkarClick: () -> Unit,
  onEveningAthkarClick: () -> Unit,
  modifier: Modifier = Modifier,
  useNewUi: Boolean = true,
  onUseNewUiToggle: ((Boolean) -> Unit)? = null,
) {
  val resolvedVersion = state.versionName.ifBlank { BuildConfig.VERSION_NAME }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .background(RedesignColors.backgroundBrush)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(
          horizontal = RedesignDimens.screenPadHorizontal,
          vertical = RedesignDimens.sp10,
        ),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RedesignCircleBackButton(onClick = onBack)
        Spacer(Modifier.width(RedesignDimens.sp10))
        Text(
          text = "الإعدادات",
          style = RedesignType.h1,
          maxLines = 1,
        )
      }
      Spacer(Modifier.height(RedesignDimens.sp2))
      Text(
        text = "اضبط المواقيت والأذان والمظهر",
        style = RedesignType.h1Subtitle,
        maxLines = 1,
      )

      Spacer(Modifier.height(RedesignDimens.sp6))

      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceEvenly,
      ) {

      SettingsGroupHeader(title = "الصلاة والأذان")
      SettingsValueRow(
        title = "طريقة الحساب",
        value = state.methodLabel,
        onClick = onMethodClick,
      )
      SettingsValueRow(
        title = "التقويم الهجري",
        value = state.hijriCalendarLabel,
        onClick = onHijriCalendarClick,
      )
      SettingsValueRow(
        title = "تعديل المواقيت",
        value = state.adjustmentLabel,
        onClick = onAdjustmentClick,
      )
      SettingsToggleRow(
        title = "تنبيه الأذان",
        checked = state.azanEnabled,
        onCheckedChange = onAzanToggle,
      )
      SettingsValueRow(
        title = "التنبيه المسبق",
        value = state.preReminderLabel,
        onClick = onPreReminderClick,
      )
      SettingsValueRow(
        title = "صوت الأذان",
        value = state.azanSoundLabel,
        onClick = onAzanSoundClick,
      )

      SettingsGroupHeader(title = "المظهر")
      SettingsValueRow(
        title = "خلفية السماء",
        value = state.skyBackgroundLabel,
        onClick = onSkyBackgroundClick,
      )
      SettingsToggleRow(
        title = "الوضع الداكن",
        checked = state.darkModeEnabled,
        onCheckedChange = onDarkModeToggle,
      )
      SettingsValueRow(
        title = "الأرقام",
        value = state.numeralsLabel,
        onClick = onNumeralsClick,
      )
      SettingsToggleRow(
        title = "الواجهة الجديدة (أوقفها للقديمة)",
        checked = useNewUi,
        onCheckedChange = { enabled -> onUseNewUiToggle?.invoke(enabled) },
      )

      SettingsGroupHeader(title = "القرآن والأذكار")
      SettingsValueRow(
        title = "حجم خط المصحف",
        value = state.mushafFontSizeLabel,
        onClick = onMushafFontSizeClick,
      )
      SettingsValueRow(
        title = "أذكار الصباح",
        value = state.morningAthkarLabel,
        onClick = onMorningAthkarClick,
      )
        SettingsValueRow(
          title = "أذكار المساء",
          value = state.eveningAthkarLabel,
          onClick = onEveningAthkarClick,
        )
      }

      Spacer(Modifier.height(RedesignDimens.sp9))

      Text(
        text = "طه أذان • الإصدار $resolvedVersion",
        style = RedesignType.versionFooter,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = RedesignDimens.sp4),
      )
    }
  }
}

@Composable
private fun SettingsGroupHeader(title: String) {
  Spacer(Modifier.height(RedesignDimens.sp10))
  Text(
    text = title,
    style = RedesignType.settingsGroup,
    maxLines = 1,
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = RedesignDimens.sp3),
  )
}

@Composable
private fun SettingsValueRow(
  title: String,
  value: String,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = RedesignDimens.sp7),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = RedesignType.settingsRowTitle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(RedesignDimens.sp9))
      Text(
        text = value,
        style = RedesignType.settingsRowValue,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.width(RedesignDimens.sp6))
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
        contentDescription = null,
        tint = RedesignColors.textFaintest,
        modifier = Modifier.size(14.dp),
      )
    }
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = RedesignColors.borderHairline,
    )
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) },
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = RedesignDimens.sp7),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = RedesignType.settingsRowTitle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(RedesignDimens.sp9))
      RedesignToggleSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
      )
    }
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = RedesignColors.borderHairline,
    )
  }
}
