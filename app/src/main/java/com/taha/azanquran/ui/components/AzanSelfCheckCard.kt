package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.notifications.BatteryOptimizationDiagnostics
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import com.taha.azanquran.notifications.OemManufacturerGroup

private val SelfCheckHealthyGreen = Color(0xFF2E7D32)

/**
 * Interactive "فحص الأذان" (Azan Self-Check) card for Settings.
 * Checks the 4 core Android 14/15 & OEM reliability prerequisites and provides
 * direct shortcuts + brand-specific autostart/background guidance.
 */
@Composable
fun AzanSelfCheckCard(
  diagnostics: BatteryOptimizationDiagnostics,
  isRtl: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val passedCoreChecks = listOf(
    diagnostics.canScheduleExactAlarms,
    diagnostics.areNotificationsEnabled,
    diagnostics.isIgnoringBatteryOptimizations,
    diagnostics.canUseFullScreenIntent,
  ).count { it }

  val oemGroup = diagnostics.oemGroup
  val oemSteps = DeviceCompatibilityHelper.oemAutostartSteps(oemGroup, isArabic = isRtl)
  val oemLabel = oemGroupDisplayLabel(oemGroup, isRtl = isRtl)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("azan_self_check_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
    border = BorderStroke(
      width = 1.dp,
      color = if (passedCoreChecks == 4) {
        SelfCheckHealthyGreen.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
      },
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.VerifiedUser,
            contentDescription = null,
            tint = if (passedCoreChecks == 4) SelfCheckHealthyGreen else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = if (isRtl) "فحص الأذان" else "Azan Self-Check",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = if (passedCoreChecks == 4) {
            SelfCheckHealthyGreen.copy(alpha = 0.14f)
          } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
          },
        ) {
          Text(
            text = "$passedCoreChecks/4",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (passedCoreChecks == 4) SelfCheckHealthyGreen else MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      // 1. Exact Alarm Permission
      SelfCheckItemRow(
        isReady = diagnostics.canScheduleExactAlarms,
        title = if (isRtl) "إذن المنبه الدقيق (Exact Alarm)" else "Exact Alarm Permission",
        description = if (isRtl) {
          if (diagnostics.canScheduleExactAlarms) {
            "مفعّل — يسمح بجدولة الأذان في وقته الدقيق على أندرويد 14 و15."
          } else {
            "غير مفعّل — فعّله لتقليل تأخر الأذان على أندرويد 12 وما بعده."
          }
        } else {
          if (diagnostics.canScheduleExactAlarms) {
            "Enabled — allows scheduling Adhan alerts at exact prayer times."
          } else {
            "Disabled — enable this to reduce Adhan delays on Android 12+."
          }
        },
        actionLabel = if (isRtl) {
          if (diagnostics.canScheduleExactAlarms) "مراجعة" else "تفعيل"
        } else {
          if (diagnostics.canScheduleExactAlarms) "Review" else "Enable"
        },
        onAction = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
        testTag = "self_check_exact_alarm_row",
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

      // 2. Notifications Enabled
      SelfCheckItemRow(
        isReady = diagnostics.areNotificationsEnabled,
        title = if (isRtl) "تفعيل الإشعارات" else "Notifications Enabled",
        description = if (isRtl) {
          if (diagnostics.areNotificationsEnabled) {
            "مفعّلة — يمكن للتطبيق عرض تنبيهات الأذان والإقامة."
          } else {
            "معطّلة — لن تظهر تنبيهات الأذان حتى يتم السماح بالإشعارات."
          }
        } else {
          if (diagnostics.areNotificationsEnabled) {
            "Enabled — the app can display Adhan and Iqamah notifications."
          } else {
            "Disabled — Adhan alerts cannot appear until notifications are allowed."
          }
        },
        actionLabel = if (isRtl) {
          if (diagnostics.areNotificationsEnabled) "مراجعة" else "تفعيل"
        } else {
          if (diagnostics.areNotificationsEnabled) "Review" else "Enable"
        },
        onAction = { DeviceCompatibilityHelper.openNotificationSettings(context) },
        testTag = "self_check_notifications_row",
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

      // 3. Battery Optimization Ignored
      SelfCheckItemRow(
        isReady = diagnostics.isIgnoringBatteryOptimizations,
        title = if (isRtl) "الاستثناء من تحسين البطارية" else "Battery Optimization Ignored",
        description = if (isRtl) {
          if (diagnostics.isIgnoringBatteryOptimizations) {
            "مستثنى — يقلّل من إيقاف النظام للتطبيق في الخلفية."
          } else {
            "مقيّد — اختر «غير مقيد / بدون قيود» لتحسين وصول الأذان عند قفل الشاشة."
          }
        } else {
          if (diagnostics.isIgnoringBatteryOptimizations) {
            "Exempt — reduces background throttling by the system."
          } else {
            "Restricted — choose Unrestricted to help Adhan fire while the screen is locked."
          }
        },
        actionLabel = if (isRtl) {
          if (diagnostics.isIgnoringBatteryOptimizations) "مراجعة" else "استثناء"
        } else {
          if (diagnostics.isIgnoringBatteryOptimizations) "Review" else "Allow"
        },
        onAction = { DeviceCompatibilityHelper.openBatteryOptimizationSettings(context) },
        testTag = "self_check_battery_row",
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

      // 4. Full-Screen Intent Allowed
      SelfCheckItemRow(
        isReady = diagnostics.canUseFullScreenIntent,
        title = if (isRtl) "إذن شاشة الأذان الكاملة" else "Full-Screen Intent Allowed",
        description = if (isRtl) {
          if (diagnostics.canUseFullScreenIntent) {
            "مسموح — يتيح عرض شاشة الأذان على شاشة القفل (أندرويد 14/15)."
          } else {
            "غير مسموح — قد يقفلها أندرويد 14/15 بعد التحديث؛ فعّلها لظهور شاشة الأذان على شاشة القفل."
          }
        } else {
          if (diagnostics.canUseFullScreenIntent) {
            "Allowed — lets the full-screen Adhan appear on the lock screen (Android 14/15)."
          } else {
            "Not allowed — enable to show full-screen Adhan on Android 14/15 lock screens."
          }
        },
        actionLabel = if (isRtl) {
          if (diagnostics.canUseFullScreenIntent) "مراجعة" else "تفعيل"
        } else {
          if (diagnostics.canUseFullScreenIntent) "Review" else "Enable"
        },
        onAction = { DeviceCompatibilityHelper.openFullScreenIntentSettings(context) },
        testTag = "self_check_fullscreen_row",
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

      // 5. Azan playback foreground service status & Autostart / Unrestricted battery note
      val serviceActive = com.taha.azanquran.notifications.AzanPlaybackForegroundService.isActivePlayback
      SelfCheckItemRow(
        isReady = true,
        title = if (isRtl) "خدمة تشغيل الأذان وإيقافه" else "Adhan Playback Service",
        description = if (isRtl) {
          if (serviceActive) {
            "الخدمة شغالة الآن وقت الأذان (mediaPlayback) مع زر إيقاف وزرارَي الصوت."
          } else {
            "جاهزة وتعمل تلقائياً وقت الأذان. لازم تسمح بالتشغيل التلقائي وتجعل البطارية «بدون قيود»."
          }
        } else {
          if (serviceActive) {
            "Active now (mediaPlayback) with Stop button and volume-key stop."
          } else {
            "Ready and runs automatically during Adhan. Enable Autostart and set Battery to Unrestricted."
          }
        },
        actionLabel = if (isRtl) "إعداد" else "Open",
        onAction = { DeviceCompatibilityHelper.openBatteryOptimizationSettings(context) },
        testTag = "self_check_playback_service_row",
      )

      // Honest reliability note (never claims absolute guarantee)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
              .size(18.dp)
              .padding(top = 2.dp),
          )
          Text(
            text = if (isRtl) {
              "تساعد هذه الإعدادات في تحسين وصول الأذان، ولا يمكن ضمانها بشكل مطلق بسبب قيود النظام وتوفير الطاقة"
            } else {
              "These settings help improve Adhan delivery on Android 14/15 and OEM devices, though delivery cannot be guaranteed absolutely due to system and power-saving restrictions."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }

      // OEM Autostart & Background Guidance Block
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.PhonelinkSetup,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isRtl) {
              "إرشادات التشغيل التلقائي • $oemLabel"
            } else {
              "Autostart & Background Guide • $oemLabel"
            },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
          )
        }

        oemSteps.forEachIndexed { index, step ->
          Text(
            text = "${index + 1}. $step",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        FilledTonalButton(
          onClick = { DeviceCompatibilityHelper.openOemPowerSettings(context, oemGroup) },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("self_check_oem_autostart_btn"),
        ) {
          Icon(
            imageVector = Icons.Default.PhonelinkSetup,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isRtl) {
              "فتح إعدادات التشغيل التلقائي والبطارية ($oemLabel)"
            } else {
              "Open $oemLabel Autostart & Power Settings"
            },
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun SelfCheckItemRow(
  isReady: Boolean,
  title: String,
  description: String,
  actionLabel: String,
  onAction: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = if (isReady) Icons.Default.CheckCircle else Icons.Default.Cancel,
      contentDescription = null,
      tint = if (isReady) SelfCheckHealthyGreen else MaterialTheme.colorScheme.error,
      modifier = Modifier.size(22.dp),
    )
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    OutlinedButton(
      onClick = onAction,
      modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
      Text(text = actionLabel, maxLines = 1)
    }
  }
}

private fun oemGroupDisplayLabel(
  group: OemManufacturerGroup,
  isRtl: Boolean,
): String = when (group) {
  OemManufacturerGroup.XIAOMI -> if (isRtl) "شاومي / ريدمي / بوكو" else "Xiaomi / Redmi / POCO"
  OemManufacturerGroup.OPPO_REALME_ONEPLUS -> if (isRtl) "أوبو / ريلمي / ون بلس" else "Oppo / Realme / OnePlus"
  OemManufacturerGroup.VIVO -> if (isRtl) "فيفو / iQOO" else "Vivo / iQOO"
  OemManufacturerGroup.SAMSUNG -> if (isRtl) "سامسونج" else "Samsung"
  OemManufacturerGroup.HUAWEI_HONOR -> if (isRtl) "هواوي / هونر" else "Huawei / Honor"
  OemManufacturerGroup.GENERIC -> if (isRtl) "إعدادات أندرويد" else "Android Device"
}
