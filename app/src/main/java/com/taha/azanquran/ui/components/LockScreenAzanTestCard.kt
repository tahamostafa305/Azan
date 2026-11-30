package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import com.taha.azanquran.notifications.OemManufacturerGroup
import com.taha.azanquran.notifications.PrayerNotificationService
import kotlinx.coroutines.delay

/**
 * Interactive 10-second lock-screen Azan reliability test card + one-tap OEM battery whitelist
 * shortcuts for Samsung, Xiaomi, Oppo, Vivo, Huawei, and OnePlus.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockScreenAzanTestCard(
  language: AppLanguage,
  settings: UserAppSettings? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isArabic = language == AppLanguage.AR
  var scheduledTargetMillis by remember { mutableLongStateOf(0L) }
  var secondsLeft by remember { mutableIntStateOf(0) }

  LaunchedEffect(scheduledTargetMillis) {
    if (scheduledTargetMillis <= 0L) {
      secondsLeft = 0
      return@LaunchedEffect
    }
    while (true) {
      val remaining = ((scheduledTargetMillis - System.currentTimeMillis() + 999L) / 1_000L).toInt()
      if (remaining <= 0) {
        secondsLeft = 0
        scheduledTargetMillis = 0L
        break
      }
      secondsLeft = remaining
      delay(250L)
    }
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("lockscreen_azan_test_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Default.LockClock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "اختبار الأذان على شاشة القفل (10 ثوانٍ)" else "Test Lock-Screen Azan (10s)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (isArabic) {
              "يجدول منبهاً دقيقاً بعد 10 ثوانٍ عبر نفس مسار الأذان الحقيقي للتحقق من عمله والشاشة مغلقة."
            } else {
              "Schedules a real exact alarm 10 seconds ahead through the live Azan & full-screen pipeline."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (secondsLeft > 0) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (isArabic) {
                "أغلق شاشة الهاتف الآن! سيصدح الأذان التجريبي خلال $secondsLeft ث"
              } else {
                "Lock your screen immediately! Test Azan rings in ${secondsLeft}s"
              },
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = {
                PrayerNotificationService.cancelLockScreenTestAzan(context)
                scheduledTargetMillis = 0L
                secondsLeft = 0
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cancel_lockscreen_azan_test_button"),
            ) {
              Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isArabic) "إلغاء" else "Cancel")
            }
          }
        }
      } else {
        Button(
          onClick = {
            scheduledTargetMillis = PrayerNotificationService.scheduleLockScreenTestAzan(
              context = context,
              delaySeconds = 10,
              settings = settings,
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("test_lockscreen_azan_10s_button"),
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isArabic) "بدء اختبار الأذان (10 ثوانٍ) — أغلق الشاشة" else "Test Lock-Screen Azan (10s)",
          )
        }
      }

      Text(
        text = if (isArabic) {
          "اختصارات استثناء البطارية حسب الشركة المصنّعة:"
        } else {
          "Quick OEM battery whitelist shortcuts:"
        },
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      val oemShortcuts = remember {
        listOf(
          "Samsung" to OemManufacturerGroup.SAMSUNG,
          "Xiaomi" to OemManufacturerGroup.XIAOMI,
          "Oppo" to OemManufacturerGroup.OPPO_REALME_ONEPLUS,
          "Vivo" to OemManufacturerGroup.VIVO,
          "Huawei" to OemManufacturerGroup.HUAWEI_HONOR,
          "OnePlus" to OemManufacturerGroup.OPPO_REALME_ONEPLUS,
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        oemShortcuts.forEach { (brandName, group) ->
          AssistChip(
            onClick = { DeviceCompatibilityHelper.openOemPowerSettings(context, group) },
            label = { Text(brandName) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.BatteryChargingFull,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("oem_whitelist_${brandName.lowercase()}_chip"),
          )
        }
      }
    }
  }
}
