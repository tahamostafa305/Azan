package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.wear.SmartwatchBridgeManager
import com.taha.azanquran.wear.SmartwatchEnvironmentSnapshot
import com.taha.azanquran.wear.UniversalWatchSyncResult
import com.taha.azanquran.wear.WearOsSyncStatus
import kotlinx.coroutines.launch

private data class SmartwatchCopy(
  val title: String,
  val subtitle: String,
  val statusConnectedWear: String,
  val statusCompanionReady: String,
  val statusUniversalReady: String,
  val mirrorToggleTitle: String,
  val mirrorToggleSubtitle: String,
  val forceAllTitle: String,
  val forceAllSubtitle: String,
  val syncNowButton: String,
  val syncingLabel: String,
  val companionsHeader: String,
  val guideHeader: String,
  val guideStep1: String,
  val guideStep2: String,
  val closeLabel: String,
)

private fun smartwatchCopyFor(language: AppLanguage): SmartwatchCopy = when (language) {
  AppLanguage.AR -> SmartwatchCopy(
    title = "الساعات الذكية و Wear OS",
    subtitle = "متوافق مع Wear OS و Samsung و Huawei و Amazfit و Xiaomi و Garmin وأي ساعة متصلة بالهاتف",
    statusConnectedWear = "ساعة Wear OS متصلة مباشرة:",
    statusCompanionReady = "تطبيق الساعة الذكية المكتشف:",
    statusUniversalReady = "وضع الإشعارات الذكي جاهز لأي ساعة متصلة بالبلوتوث",
    mirrorToggleTitle = "إرسال بطاقة المواقيت وتنبيه الأذان للساعة",
    mirrorToggleSubtitle = "يرسل إشعارات غير مستمرة تقبلها جميع الساعات بدلاً من إخفائها",
    forceAllTitle = "الإرسال الدائم لأي ساعة (حتى لو غير معروفة)",
    forceAllSubtitle = "فعّله إذا كانت ساعتك تستخدم تطبيقاً عاماً مثل FitPro أو Oraimo أو غيره",
    syncNowButton = "مزامنة المواقيت مع الساعة الآن",
    syncingLabel = "جاري المزامنة...",
    companionsHeader = "تطبيقات الساعات المثبتة على جهازك:",
    guideHeader = "لضمان وصول الأذان والمواقيت إلى أي ساعة:",
    guideStep1 = "1) افتح تطبيق ساعتك (Wearable / Huawei Health / Zepp / Mi Fitness) وفعل الإشعارات لتطبيق طه أذان.",
    guideStep2 = "2) اضغط «مزامنة المواقيت مع الساعة الآن» لإرسال جدول اليوم وتحديث الساعة فوراً.",
    closeLabel = "إغلاق",
  )
  AppLanguage.UR -> SmartwatchCopy(
    title = "اسمارٹ واچ اور Wear OS",
    subtitle = "Wear OS، سام سنگ، ہواوے، Amazfit، شیاومی، گارمن اور کسی بھی منسلک گھڑی کے ساتھ کام کرتا ہے",
    statusConnectedWear = "Wear OS گھڑی منسلک ہے:",
    statusCompanionReady = "دستیاب واچ کمپینئن ایپ:",
    statusUniversalReady = "کسی بھی بلوٹوتھ اسمارٹ واچ کے لیے یونیورسل واچ موڈ تیار ہے",
    mirrorToggleTitle = "نماز شیڈول اور اذان واچ پر بھیجیں",
    mirrorToggleSubtitle = "ہر اسمارٹ واچ کی مطابقت کے لیے معیاری نوٹیفیکیشنز استعمال کرتا ہے",
    forceAllTitle = "ہر اسمارٹ واچ کے لیے ہمیشہ ارسال کریں",
    forceAllSubtitle = "اگر آپ کی گھڑی عام ایپ استعمال کرتی ہے تو اسے آن کریں",
    syncNowButton = "ابھی گھڑی کے ساتھ ہم آہنگ کریں",
    syncingLabel = "ہم آہنگ ہو رہا ہے...",
    companionsHeader = "آپ کے فون میں انسٹال واچ ایپس:",
    guideHeader = "فوری سیٹ اپ رہنما:",
    guideStep1 = "1) اپنی گھڑی کی ایپ میں Taha Azan ایپ کی اطلاعات فعال کریں۔",
    guideStep2 = "2) آج کا پورا شیڈول گھڑی پر بھیجنے کے لیے بٹن دبائیں۔",
    closeLabel = "بند کریں",
  )
  AppLanguage.TR -> SmartwatchCopy(
    title = "Akıllı Saatler ve Wear OS",
    subtitle = "Wear OS, Samsung, Huawei, Amazfit, Xiaomi, Garmin ve bağlı tüm saatlerle çalışır",
    statusConnectedWear = "Bağlı Wear OS Saati:",
    statusCompanionReady = "Algılanan Saat Uygulaması:",
    statusUniversalReady = "Herhangi bir Bluetooth akıllı saat için evrensel saat modu hazır",
    mirrorToggleTitle = "Namaz Vakitlerini ve Ezanı Saate Yansıt",
    mirrorToggleSubtitle = "Tüm saat markalarının gösterdiği kalıcı olmayan bildirimleri kullanır",
    forceAllTitle = "Her Saate Her Zaman Gönder",
    forceAllSubtitle = "Saat uygulamanız otomatik algılanmazsa bu seçeneği açın",
    syncNowButton = "Saatle Şimdi Eşitle",
    syncingLabel = "Eşitleniyor...",
    companionsHeader = "Yüklü Saat Uygulamaları:",
    guideHeader = "Hızlı Kurulum İpucu:",
    guideStep1 = "1) Saat uygulamanızda (Galaxy Wearable, Huawei Health, Zepp, Mi Fitness) Taha Azan bildirimlerini açın.",
    guideStep2 = "2) Bugünün vakitlerini saat ekranına göndermek için Eşitle'ye dokunun.",
    closeLabel = "Kapat",
  )
  else -> SmartwatchCopy(
    title = "Smartwatches & Wear OS",
    subtitle = "Works with Wear OS, Samsung, Huawei, Amazfit, Xiaomi, Garmin, and any paired smartwatch",
    statusConnectedWear = "Connected Wear OS Watch:",
    statusCompanionReady = "Detected Watch Companion:",
    statusUniversalReady = "Universal Watch Notification Mode ready for any Bluetooth smartwatch",
    mirrorToggleTitle = "Mirror Prayer Card & Azan to Watch",
    mirrorToggleSubtitle = "Uses non-ongoing bridged alerts accepted by all third-party watch companions",
    forceAllTitle = "Always Mirror for Any Watch",
    forceAllSubtitle = "Enable this if your watch uses a generic companion app (FitPro, Oraimo, etc.)",
    syncNowButton = "Sync Prayer Times to Watch Now",
    syncingLabel = "Syncing...",
    companionsHeader = "Installed Watch Companion Apps:",
    guideHeader = "Quick Setup for Any Smartwatch:",
    guideStep1 = "1) In your watch app (Galaxy Wearable, Huawei Health, Zepp, Mi Fitness), enable notifications for Taha Azan.",
    guideStep2 = "2) Tap Sync Now to push today's prayer card and keep Azan watch alerts active.",
    closeLabel = "Close",
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartwatchBridgeSheet(
  settings: UserAppSettings,
  onMirrorToggle: (Boolean) -> Unit,
  onForceAllToggle: (Boolean) -> Unit,
  onSyncAllResult: ((String) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
  val copy = remember(settings.language) { smartwatchCopyFor(settings.language) }
  var environment by remember { mutableStateOf(SmartwatchEnvironmentSnapshot()) }
  var isSyncing by remember { mutableStateOf(false) }
  var syncResultText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    environment = SmartwatchBridgeManager.detectEnvironment(context)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 16.dp)
        .navigationBarsPadding()
        .testTag("smartwatch_bridge_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          Icons.Default.Watch,
          contentDescription = copy.title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            copy.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            copy.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (environment.hasAnyDetectedWatch) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
          },
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = if (environment.hasAnyDetectedWatch) {
              Icons.Default.BluetoothConnected
            } else {
              Icons.Default.NotificationsActive
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column(modifier = Modifier.weight(1f)) {
            val header = when {
              environment.hasWearOsNodes -> copy.statusConnectedWear
              environment.hasCompanionApps -> copy.statusCompanionReady
              else -> copy.statusUniversalReady
            }
            Text(
              header,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            if (environment.hasAnyDetectedWatch) {
              Text(
                environment.primarySummaryLabel(settings.language),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            copy.mirrorToggleTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          )
          Text(
            copy.mirrorToggleSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.smartwatchMirrorEnabled,
          onCheckedChange = onMirrorToggle,
          modifier = Modifier.testTag("settings_smartwatch_mirror_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            copy.forceAllTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          )
          Text(
            copy.forceAllSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.smartwatchForceAllWatches,
          onCheckedChange = onForceAllToggle,
          modifier = Modifier.testTag("settings_smartwatch_force_all_switch"),
        )
      }

      Button(
        onClick = {
          if (isSyncing) return@Button
          isSyncing = true
          scope.launch {
            try {
              val result = SmartwatchBridgeManager.syncAllConnectedSmartwatches(
                context = context,
                settings = settings,
                pushWatchCard = true,
              )
              environment = SmartwatchBridgeManager.detectEnvironment(context)
              val msg = formatSyncMessage(result, isAr, settings.language)
              syncResultText = msg
              onSyncAllResult?.invoke(msg)
            } finally {
              isSyncing = false
            }
          }
        },
        enabled = !isSyncing,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("smartwatch_sync_now_button"),
      ) {
        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (isSyncing) copy.syncingLabel else copy.syncNowButton)
      }

      if (!syncResultText.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("smartwatch_sync_result_banner"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Default.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              syncResultText.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      if (environment.installedCompanions.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            copy.companionsHeader,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            environment.installedCompanions.forEachIndexed { index, companion ->
              OutlinedButton(
                onClick = {
                  SmartwatchBridgeManager.openCompanionApp(context, companion.packageName)
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("smartwatch_open_companion_$index"),
              ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) companion.brandLabelAr else companion.brandLabelEn)
              }
            }
          }
        }
      }

      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            copy.guideHeader,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
          )
          Text(copy.guideStep1, style = MaterialTheme.typography.bodySmall)
          Text(copy.guideStep2, style = MaterialTheme.typography.bodySmall)
        }
      }

      TextButton(
        onClick = onDismiss,
        modifier = Modifier
          .align(Alignment.End)
          .minimumInteractiveComponentSize()
          .testTag("smartwatch_sheet_close_button"),
      ) {
        Text(copy.closeLabel)
      }
      Spacer(Modifier.height(4.dp))
    }
  }
}

private fun formatSyncMessage(
  result: UniversalWatchSyncResult,
  isAr: Boolean,
  language: AppLanguage,
): String = when (result) {
  is UniversalWatchSyncResult.NotificationPermissionMissing -> if (isAr) {
    "يرجى السماح بإشعارات التطبيق أولاً لتتمكن ساعتك الذكية من استلام مواقيت الصلاة"
  } else {
    "Grant notification permission first so your smartwatch can receive prayer alerts"
  }
  is UniversalWatchSyncResult.SyncedAll -> {
    val label = result.environment.primarySummaryLabel(language)
    when {
      result.wearStatus is WearOsSyncStatus.SyncedToWatch && result.notificationBridged -> if (isAr) {
        "تمت مزامنة ساعة Wear OS ($label) وإرسال بطاقة المواقيت للساعة بنجاح"
      } else {
        "Synced Wear OS ($label) and pushed watch schedule card"
      }
      result.wearStatus is WearOsSyncStatus.SyncedToWatch -> if (isAr) {
        "تمت مزامنة المواقيت مع ساعة Wear OS ($label) بنجاح"
      } else {
        "Synced today's prayer schedule with Wear OS ($label)"
      }
      result.notificationBridged && result.environment.hasAnyDetectedWatch -> if (isAr) {
        "تم إرسال بطاقة المواقيت إلى ساعتك ($label) بنجاح"
      } else {
        "Pushed prayer schedule card to your watch ($label)"
      }
      result.notificationBridged -> if (isAr) {
        "تم إرسال بطاقة المواقيت عبر إشعار الساعة الشامل — ستظهر على أي ساعة متصلة بالهاتف"
      } else {
        "Pushed universal watch schedule card — visible on any paired smartwatch"
      }
      else -> if (isAr) {
        "تم تجهيز بيانات المواقيت للمزامنة التلقائية مع ساعتك فور الاتصال"
      } else {
        "Prayer schedule prepared for automatic smartwatch delivery"
      }
    }
  }
}
