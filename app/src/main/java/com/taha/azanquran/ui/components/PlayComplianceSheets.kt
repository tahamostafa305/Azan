package com.taha.azanquran.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.quran.BundledQuranStore

enum class PermissionRationaleType {
  LOCATION,
  CAMERA_AR,
  NOTIFICATIONS,
}

/**
 * Play-Store compliant pre-permission rationale dialog explaining why a sensitive
 * Android permission is requested before launching the system permission prompt.
 */
@Composable
fun PermissionRationaleDialog(
  type: PermissionRationaleType,
  language: AppLanguage,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val icon = when (type) {
    PermissionRationaleType.LOCATION -> Icons.Rounded.LocationOn
    PermissionRationaleType.CAMERA_AR -> Icons.Rounded.CameraAlt
    PermissionRationaleType.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
  }
  val title = when (type) {
    PermissionRationaleType.LOCATION ->
      if (isAr) "إذن الموقع الجغرافي" else "Location Permission"
    PermissionRationaleType.CAMERA_AR ->
      if (isAr) "إذن الكاميرا للقبلة بالواقع المعزز" else "Camera Permission for AR Qibla"
    PermissionRationaleType.NOTIFICATIONS ->
      if (isAr) "إذن الإشعارات وتنبيهات الأذان" else "Notification Permission"
  }
  val body = when (type) {
    PermissionRationaleType.LOCATION ->
      if (isAr) {
        "يستخدم تطبيق طه أذان موقعك لحساب مواقيت الصلاة بدقة، وتحديد اتجاه القبلة، وإظهار المساجد القريبة. تبقى إحداثياتك محفوظة على جهازك فقط ولا تتم مشاركتها مع أي طرف خارجي للإعلانات."
      } else {
        "Taha Azan uses your location to calculate accurate prayer times, compute the Qibla direction, and find nearby mosques. Your coordinates remain on your device and are never shared with ad networks."
      }
    PermissionRationaleType.CAMERA_AR ->
      if (isAr) {
        "يتم استخدام الكاميرا فقط لعرض مؤشر اتجاه القبلة بالواقع المعزز (AR) فوق المشهد المباشر. لا يقوم التطبيق بتسجيل أو حفظ أو رفع أي صور أو مقاطع فيديو."
      } else {
        "The camera is used strictly to overlay the live AR Qibla direction arrow. Taha Azan never records, saves, or uploads photos or video."
      }
    PermissionRationaleType.NOTIFICATIONS ->
      if (isAr) {
        "يسمح إذن الإشعارات بتشغيل تنبيهات الأذان، وتذكير ما قبل الصلاة، والإقامة، وأذكار الصباح والمساء، وآية اليوم في أوقاتها الدقيقة."
      } else {
        "Notifications allow Taha Azan to deliver Azan alerts, pre-prayer reminders, Iqamah calls, Morning & Evening Athkar, and daily inspiration on time."
      }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("permission_rationale_dialog"),
    icon = {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(30.dp),
      )
    },
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        modifier = Modifier.testTag("permission_rationale_confirm"),
      ) {
        Text(if (isAr) "متابعة" else "Continue")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("permission_rationale_dismiss"),
      ) {
        Text(if (isAr) "ليس الآن" else "Not Now")
      }
    },
  )
}

/**
 * Play Store readiness sheet containing App Version, Privacy Policy summary,
 * Rate on Google Play, Share Taha, and Support / Feedback actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAndPrivacyBottomSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("about_privacy_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(12.dp).size(26.dp),
          )
        }
        Column {
          Text(
            text = if (isAr) "طه أذان" else "Taha Azan",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (isAr) {
              "الإصدار ${BuildConfig.VERSION_NAME} (بناء ${BuildConfig.VERSION_CODE}) • خالٍ من الإعلانات"
            } else {
              "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Ad-Free"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // Quick Play Store Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { PlayComplianceActions.openPlayStoreListing(context) },
          modifier = Modifier.weight(1f).testTag("about_rate_app_button"),
        ) {
          Icon(Icons.Rounded.StarRate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "قيّم التطبيق" else "Rate App")
        }
        FilledTonalButton(
          onClick = { PlayComplianceActions.shareApp(context, isAr) },
          modifier = Modifier.weight(1f).testTag("about_share_app_button"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "مشاركة طه أذان" else "Share App")
        }
      }

      HorizontalDivider()

      // Privacy Policy Section
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.PrivacyTip,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
        )
        Text(
          text = if (isAr) "سياسة الخصوصية وأمان البيانات" else "Privacy Policy & Data Safety",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PrivacyBullet(
            title = if (isAr) "1. يعمل محلياً دون تتبع" else "1. Offline-First & Zero Ads",
            body = if (isAr) {
              "جميع مواقيت الصلاة، الأذكار، القرآن الكريم، وسجل عباداتك محفوظة محلياً على جهازك. لا يحتوي طه أذان على أي إعلانات أو مكتبات تتبع تجارية."
            } else {
              "Prayer schedules, Athkar, Quran bookmarks, and worship logs are stored locally on your device. Taha Azan contains zero ads and zero third-party ad trackers."
            },
          )
          PrivacyBullet(
            title = if (isAr) "2. الأذونات الحساسة" else "2. Sensitive Permissions",
            body = if (isAr) {
              "• الموقع (GPS): لحساب مواقيت الصلاة واتجاه القبلة والمساجد القريبة فقط.\n• الكاميرا: لعرض القبلة بالواقع المعزز (AR) دون أي تصوير أو حفظ.\n• الإشعارات والمنبهات الدقيقة: لتنبيهك بوقت الأذان والإقامة بدقة."
            } else {
              "• Location (GPS): Used strictly for prayer times, Qibla bearing, and nearby mosque search.\n• Camera: Used only for live AR Qibla overlay; nothing is recorded or saved.\n• Notifications & Exact Alarms: Used exclusively for scheduled Azan and reminder alerts."
            },
          )
          PrivacyBullet(
            title = if (isAr) "3. النسخ الاحتياطي السحابي الاختياري" else "3. Optional Cloud Backup",
            body = if (isAr) {
              "عند اختيارك تسجيل الدخول بحساب Google، تُحفظ نسخة مشفرة من إعداداتك وسجلاتك وعلامات القرآن تحت حسابك الشخصي فقط في قاعدة بيانات Firebase، ولا يمكن لأي مستخدم آخر الوصول إليها."
            } else {
              "If you optionally sign in with Google, your settings, worship logs, and Quran bookmarks are synced exclusively to your private owner-only Firebase Firestore backup."
            },
          )
          PrivacyBullet(
            title = if (isAr) "4. التحليلات وتقارير الأعطال (اختيارية ومعطّلة افتراضياً)" else "4. Optional Analytics & Crash Reports (Off by Default)",
            body = if (isAr) {
              "تحليلات الاستخدام (Firebase Analytics) وتقارير الأعطال التقنية (Firebase Crashlytics) معطّلتان تماماً افتراضياً ولا يتم جمع أي بيانات قبل تفعيلك لكل خيار بشكل منفصل من الإعدادات، ولا يتم إرسال أي بيانات شخصية أو نصوص مستخدم."
            } else {
              "Both Firebase Analytics and Firebase Crashlytics are disabled by default. Nothing is collected unless you explicitly opt in via separate toggles in Settings, and no personal data or user text is ever attached."
            },
          )
          PrivacyBullet(
            title = if (isAr) "5. حذف الحساب والبيانات" else "5. Account & Data Deletion",
            body = if (isAr) {
              "يمكنك حذف حسابك وجميع بياناتك السحابية نهائياً في أي وقت من داخل التطبيق عبر: حسابي ← النسخ الاحتياطي السحابي ← حذف الحساب والبيانات السحابية، أو عبر صفحة الحذف على الويب."
            } else {
              "You can permanently delete your linked account and all cloud backup data anytime in-app via Profile → Cloud Backup & Sync → Delete Account & Cloud Data, or via our web deletion page."
            },
          )
          PrivacyBullet(
            title = if (isAr) "6. مصادر البيانات الشبكية (بدون تتبع)" else "6. Runtime Network Sources (No Tracking)",
            body = if (isAr) {
              "عند استخدامك للميزات الشبكية الاختيارية، يتصل طه أذان عبر HTTPS بهذه المصادر العامة فقط دون إرسال بيانات شخصية أو معرفات إعلانية:\n• cdn.islamic.network — تلاوات القرآن الكريم الصوتية\n• android.quran.com — صور صفحات مصحف المدينة المنورة\n• backup.qurango.net و *.radiojar.com و radio.garden — البث المباشر لإذاعات القرآن الكريم\n• server.arcgisonline.com و tile.openstreetmap.org و *.basemaps.cartocdn.com — خرائط المساجد القريبة (بما في ذلك خرائط Carto Voyager الاحتياطية)\n• overpass-api.de و overpass.private.coffee و maps.mail.ru — البحث عن المساجد القريبة من موقعك عند الطلب\n• nominatim.openstreetmap.org و photon.komoot.io و geocode.arcgis.com — البحث الاحتياطي عن المساجد والترميز الجغرافي\n• api.github.com و github.com ومضيفات ملفات githubusercontent.com (objects.githubusercontent.com و release-assets.githubusercontent.com) — فحص وتحميل تحديثات التطبيق وقراءة فهرس حزم أصوات المؤذنين وتحميل ملفاتها\n• cdn.jsdelivr.net — مجموعة أحاديث رياض الصالحين (AhmedBaset/hadith-json) وتفاسير اللغات (spa5k/tafsir_api)\n• api.alquran.cloud — ترجمات القرآن الكريم والتفسير الميسر وتفسير الجلالين\n• api.quran.com — معاني كلمات القرآن كلمة بكلمة"
            } else {
              "When you use optional online features, Taha Azan connects over HTTPS only to these public sources without personal data or ad identifiers:\n• cdn.islamic.network — Quran recitation audio\n• android.quran.com — Madina Mushaf page images\n• backup.qurango.net, *.radiojar.com & radio.garden — Live Quran radio streams\n• server.arcgisonline.com, tile.openstreetmap.org & *.basemaps.cartocdn.com — Map tiles (including Carto Voyager failover)\n• overpass-api.de, overpass.private.coffee & maps.mail.ru — Nearby mosques lookup\n• nominatim.openstreetmap.org, photon.komoot.io & geocode.arcgis.com — Geocoding & nearby mosque search fallbacks\n• api.github.com, github.com & githubusercontent.com asset hosts (objects.githubusercontent.com & release-assets.githubusercontent.com) — App update checks/downloads & downloadable muezzin sound pack manifest and audio files\n• cdn.jsdelivr.net — Riyad as-Salihin hadith dataset (AhmedBaset/hadith-json) & multi-language tafsir (spa5k/tafsir_api)\n• api.alquran.cloud — Quran translations, Tafsir Al-Muyassar & Al-Jalalayn\n• api.quran.com — Word-by-Word Quran meanings"
            },
          )
        }
      }

      // Quran Text Source & License Attribution (Tanzil Project CC BY 3.0)
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("about_quran_source_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = if (isAr) "مصدر نص القرآن الكريم" else "Holy Quran Text Source",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (isAr) {
              "النص القرآني بالرسم العثماني (الإصدار 1.1) مأخوذ نصًا دون تعديل من مشروع تنزيل (${BundledQuranStore.QURAN_SOURCE_NAME} - ${BundledQuranStore.QURAN_SOURCE_URL}) بترخيص المشاع الإبداعي ${BundledQuranStore.QURAN_SOURCE_LICENSE}. ${BundledQuranStore.QURAN_SOURCE_COPYRIGHT}."
            } else {
              "Quran text (${BundledQuranStore.QURAN_SOURCE_EDITION}) is included verbatim from ${BundledQuranStore.QURAN_SOURCE_NAME} (${BundledQuranStore.QURAN_SOURCE_URL}) under ${BundledQuranStore.QURAN_SOURCE_LICENSE}. ${BundledQuranStore.QURAN_SOURCE_COPYRIGHT}."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = if (isAr) {
          "مصادر البيانات والإسناد: الترجمات والتفسير عبر api.alquran.cloud و spa5k/tafsir_api (cdn.jsdelivr.net)، معاني الكلمات عبر api.quran.com، رياض الصالحين عبر AhmedBaset/hadith-json (cdn.jsdelivr.net)، التلاوات عبر cdn.islamic.network، صفحات المصحف عبر android.quran.com، إذاعة القرآن عبر backup.qurango.net و *.radiojar.com و radio.garden، الخرائط والترميز الجغرافي والمساجد القريبة عبر server.arcgisonline.com و tile.openstreetmap.org و *.basemaps.cartocdn.com و overpass-api.de و overpass.private.coffee و maps.mail.ru و nominatim.openstreetmap.org و photon.komoot.io و geocode.arcgis.com، والتحديثات وحزم المؤذنين عبر api.github.com و github.com و githubusercontent.com (objects.githubusercontent.com و release-assets.githubusercontent.com)."
        } else {
          "Data sources & attribution: Translations & Tafsir via api.alquran.cloud & spa5k/tafsir_api (cdn.jsdelivr.net), Word-by-Word meanings via api.quran.com, Riyad as-Salihin via AhmedBaset/hadith-json (cdn.jsdelivr.net), Quran audio via cdn.islamic.network, Mushaf pages via android.quran.com, Quran radio via backup.qurango.net, *.radiojar.com & radio.garden, maps/mosques/geocoding via server.arcgisonline.com, tile.openstreetmap.org, *.basemaps.cartocdn.com, overpass-api.de, overpass.private.coffee, maps.mail.ru, nominatim.openstreetmap.org, photon.komoot.io & geocode.arcgis.com, and updates/sound packs via api.github.com, github.com & githubusercontent.com (objects.githubusercontent.com & release-assets.githubusercontent.com)."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp)
          .testTag("about_tafsir_attribution"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            val url = if (isAr) {
              PlayComplianceActions.PRIVACY_POLICY_URL
            } else {
              "${PlayComplianceActions.PRIVACY_POLICY_URL}?lang=en"
            }
            PlayComplianceActions.openWebUrl(context, url)
          },
          modifier = Modifier.weight(1f).testTag("about_privacy_web_button"),
        ) {
          Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "سياسة الخصوصية" else "Privacy Web")
        }
        OutlinedButton(
          onClick = {
            val url = if (isAr) {
              PlayComplianceActions.DELETE_ACCOUNT_URL
            } else {
              "${PlayComplianceActions.DELETE_ACCOUNT_URL}?lang=en"
            }
            PlayComplianceActions.openWebUrl(context, url)
          },
          modifier = Modifier.weight(1f).testTag("about_delete_account_web_button"),
        ) {
          Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "حذف الحساب" else "Delete Data")
        }
      }

      OutlinedButton(
        onClick = { PlayComplianceActions.contactSupport(context, isAr) },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("about_contact_support_button"),
      ) {
        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          if (isAr) {
            "تواصل مع الدعم: ${PlayComplianceActions.SUPPORT_EMAIL}"
          } else {
            "Contact Support: ${PlayComplianceActions.SUPPORT_EMAIL}"
          },
        )
      }

      TextButton(
        onClick = onDismiss,
        modifier = Modifier.align(Alignment.End).testTag("about_privacy_close_button"),
      ) {
        Text(if (isAr) "إغلاق" else "Close")
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun PrivacyBullet(
  title: String,
  body: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

object PlayComplianceActions {

  const val PRIVACY_POLICY_URL = "https://tahamostafa305.github.io/Azan/privacy.html"
  const val DELETE_ACCOUNT_URL = "https://tahamostafa305.github.io/Azan/delete-account.html"
  const val SUPPORT_EMAIL = "tahaquran.support@gmail.com"

  fun contactSupport(context: Context, isArabic: Boolean): Boolean {
    val subject = android.net.Uri.encode(
      if (isArabic) "دعم تطبيق طه أذان" else "Taha Azan Support",
    )
    val intent = Intent(
      Intent.ACTION_SENDTO,
      "mailto:$SUPPORT_EMAIL?subject=$subject".toUri(),
    ).apply {
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(intent); true }.getOrDefault(false)
  }

  fun openWebUrl(context: Context, url: String): Boolean {
    val webIntent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(webIntent); true }.getOrDefault(false)
  }

  fun openPlayStoreListing(context: Context): Boolean {
    val pkg = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, "market://details?id=$pkg".toUri()).apply {
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val webIntent = Intent(
      Intent.ACTION_VIEW,
      "https://play.google.com/store/apps/details?id=$pkg".toUri(),
    ).apply {
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(marketIntent); true }
      .getOrElse { runCatching { context.startActivity(webIntent); true }.getOrDefault(false) }
  }

  fun shareApp(context: Context, isArabic: Boolean): Boolean {
    val pkg = context.packageName
    val link = "https://play.google.com/store/apps/details?id=$pkg"
    val message = if (isArabic) {
      "جرّب تطبيق طه أذان لمواقيت الصلاة، الأذان، القرآن الكريم، الأذكار، والقبلة:\n$link"
    } else {
      "Try Taha Azan — Ad-free Prayer Times, Azan, Quran, Athkar & Qibla companion:\n$link"
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, message)
    }
    val chooser = Intent.createChooser(
      intent,
      if (isArabic) "مشاركة تطبيق طه أذان" else "Share Taha Azan",
    ).apply {
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(chooser); true }.getOrDefault(false)
  }
}
