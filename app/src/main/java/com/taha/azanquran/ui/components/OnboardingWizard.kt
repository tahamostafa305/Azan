package com.taha.azanquran.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.notifications.DeviceCompatibilityHelper

/**
 * 3-step first-run onboarding wizard guiding new users through:
 * 1) Language & Theme
 * 2) Location (GPS or Quick-Pick City) + Auto-Recommended Calculation Method
 * 3) Notification & Exact Alarm Readiness
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizard(
  settings: UserAppSettings,
  isFetchingGps: Boolean,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemeMode) -> Unit,
  onRequestGpsWithRationale: () -> Unit,
  onSelectCityWithAutoMethod: (TravelerCity) -> Unit,
  onSelectCalculationMethod: (CalculationMethod) -> Unit,
  onRequestNotificationsWithRationale: () -> Unit,
  onCompleteOnboarding: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
  var step by rememberSaveable { mutableIntStateOf(0) }
  var resumeTick by remember { mutableIntStateOf(0) }
  val totalSteps = 3

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        resumeTick += 1
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val diagnostics = remember(step, settings.language, resumeTick) {
    DeviceCompatibilityHelper.inspectBatteryDiagnostics(context)
  }

  val featuredCities = remember {
    listOf("cairo", "port_said", "makkah", "madinah", "riyadh", "dubai", "istanbul", "london")
      .mapNotNull { id -> OfflineCities.all.firstOrNull { it.id == id } }
  }

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .testTag("onboarding_wizard_screen"),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
              MaterialTheme.colorScheme.background,
              MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
            ),
          ),
        )
        .safeDrawingPadding(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 14.dp),
      ) {
        // Top header bar: step progress + Skip button
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (isAr) "الخطوة ${step + 1} من $totalSteps" else "Step ${step + 1} of $totalSteps",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
          TextButton(
            onClick = onCompleteOnboarding,
            modifier = Modifier.testTag("onboarding_skip_button"),
          ) {
            Text(if (isAr) "تخطي" else "Skip")
          }
        }

        LinearProgressIndicator(
          progress = { (step + 1f) / totalSteps },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp)),
        )

        Spacer(Modifier.height(18.dp))

        // Main step body
        AnimatedContent(
          targetState = step,
          label = "onboarding_step_transition",
          modifier = Modifier.weight(1f),
        ) { currentStep ->
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            when (currentStep) {
              0 -> {
                OnboardingStepHeader(
                  icon = Icons.Rounded.Language,
                  title = if (isAr) "مرحباً بك في طه أذان" else "Welcome to Taha Azan",
                  subtitle = if (isAr) {
                    "اختر لغتك المفضلة ومظهر التطبيق لبدء تجربة عبادة هادئة ومنظمة."
                  } else {
                    "Choose your preferred language and appearance for a calm, distraction-free worship experience."
                  },
                )

                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = if (isAr) "اللغة" else "Language",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      AppLanguage.entries.forEach { lang ->
                        FilterChip(
                          selected = settings.language == lang,
                          onClick = { onSelectLanguage(lang) },
                          label = { Text(lang.nativeName) },
                          modifier = Modifier.testTag("onboarding_lang_${lang.code}"),
                        )
                      }
                    }
                  }
                }

                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                      Text(
                        text = if (isAr) "المظهر" else "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                          ThemeMode.SYSTEM -> if (isAr) "النظام" else "System"
                          ThemeMode.LIGHT -> if (isAr) "نهاري" else "Light"
                          ThemeMode.DARK -> if (isAr) "ليلي" else "Dark"
                        }
                        FilterChip(
                          selected = settings.themeMode == mode,
                          onClick = { onSelectTheme(mode) },
                          label = { Text(label) },
                          modifier = Modifier.weight(1f).testTag("onboarding_theme_${mode.key.lowercase()}"),
                        )
                      }
                    }
                  }
                }
              }

              1 -> {
                val recommendedMethod = CalculationMethod.recommendedForCountry(settings.activeCity.country)
                OnboardingStepHeader(
                  icon = Icons.Rounded.LocationOn,
                  title = if (isAr) "حدّد موقعك بدقة" else "Set Your Prayer Location",
                  subtitle = if (isAr) {
                    "سنضبط مواقيت الصلاة، اتجاه القبلة، وهيئة الحساب المناسبة لبلدك تلقائياً."
                  } else {
                    "We'll tailor prayer times, Qibla direction, and the recommended regional calculation method automatically."
                  },
                )

                Button(
                  onClick = onRequestGpsWithRationale,
                  enabled = !isFetchingGps,
                  modifier = Modifier.fillMaxWidth().testTag("onboarding_gps_button"),
                ) {
                  Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(
                    if (isFetchingGps) {
                      if (isAr) "جارٍ تحديد موقعك..." else "Detecting location..."
                    } else {
                      if (isAr) "تحديد موقعي تلقائياً عبر GPS" else "Detect My Location (GPS)"
                    },
                  )
                }

                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = if (isAr) "أو اختر مدينتك بسرعة:" else "Or quick-pick a city:",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      featuredCities.forEach { city ->
                        FilterChip(
                          selected = settings.activeCity.name.equals(city.name, ignoreCase = true),
                          onClick = { onSelectCityWithAutoMethod(city) },
                          label = { Text(city.name) },
                          modifier = Modifier.testTag("onboarding_city_${city.id}"),
                        )
                      }
                    }
                  }
                }

                Card(
                  shape = RoundedCornerShape(18.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Text(
                        text = if (isAr) {
                          "الموقع الحالي: ${settings.activeCity.name}, ${settings.activeCity.country}"
                        } else {
                          "Active City: ${settings.activeCity.name}, ${settings.activeCity.country}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Text(
                      text = if (isAr) {
                        "طريقة الحساب الموصى بها لمنطقتك: ${recommendedMethod.localizedName(settings.language)}"
                      } else {
                        "Recommended for your region: ${recommendedMethod.localizedName(settings.language)}"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (settings.calculationMethod != recommendedMethod) {
                      OutlinedButton(
                        onClick = { onSelectCalculationMethod(recommendedMethod) },
                        modifier = Modifier.testTag("onboarding_apply_recommended_method"),
                      ) {
                        Text(if (isAr) "تطبيق الطريقة الموصى بها" else "Apply Recommended Method")
                      }
                    }
                  }
                }
              }

              else -> {
                OnboardingStepHeader(
                  icon = Icons.Rounded.NotificationsActive,
                  title = if (isAr) "جاهزية الأذان والتنبيهات" else "Azan & Alert Readiness",
                  subtitle = if (isAr) {
                    "فعّل الإشعارات والمنبهات الدقيقة حتى لا يفوتك أذان أو إقامة حتى والشاشة مغلقة."
                  } else {
                    "Enable notifications and exact alarms so your Azan and Iqamah alerts arrive on time even when locked."
                  },
                )

                OnboardingReadinessCard(
                  title = if (isAr) "إشعارات الأذان والأذكار" else "Prayer & Athkar Notifications",
                  ready = diagnostics.areNotificationsEnabled,
                  actionLabel = if (isAr) "تفعيل الإشعارات" else "Allow Notifications",
                  tag = "onboarding_enable_notifications",
                  isAr = isAr,
                  onAction = onRequestNotificationsWithRationale,
                )

                OnboardingReadinessCard(
                  title = if (isAr) "المنبهات الدقيقة (Exact Alarms)" else "Exact Alarms (Android 12+)",
                  ready = diagnostics.canScheduleExactAlarms,
                  actionLabel = if (isAr) "فتح إعدادات المنبهات" else "Open Alarm Settings",
                  tag = "onboarding_exact_alarm_settings",
                  isAr = isAr,
                  onAction = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
                )

                OnboardingReadinessCard(
                  title = if (isAr) "تنبيه الأذان بملء الشاشة" else "Full-Screen Azan (Android 14+)",
                  ready = diagnostics.canUseFullScreenIntent,
                  actionLabel = if (isAr) "السماح بملء الشاشة" else "Allow Full-Screen",
                  tag = "onboarding_fullscreen_settings",
                  isAr = isAr,
                  onAction = { DeviceCompatibilityHelper.openFullScreenIntentSettings(context) },
                )

                OnboardingReadinessCard(
                  title = if (isAr) "استثناء البطارية (منع إيقاف الأذان)" else "Battery Exemption (Unrestricted Azan)",
                  ready = diagnostics.isIgnoringBatteryOptimizations,
                  actionLabel = if (isAr) "ضبط البطارية" else "Optimize Battery",
                  tag = "onboarding_battery_settings",
                  isAr = isAr,
                  onAction = { DeviceCompatibilityHelper.openOemPowerSettings(context) },
                )
              }
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        // Bottom navigation row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (step > 0) {
            OutlinedButton(
              onClick = { step -= 1 },
              modifier = Modifier.weight(1f).testTag("onboarding_back_button"),
            ) {
              Text(if (isAr) "السابق" else "Back")
            }
          }
          Button(
            onClick = {
              if (step < totalSteps - 1) {
                step += 1
              } else {
                onCompleteOnboarding()
              }
            },
            modifier = Modifier.weight(1.4f).testTag(
              if (step < totalSteps - 1) "onboarding_next_button" else "onboarding_finish_button",
            ),
          ) {
            Text(
              if (step < totalSteps - 1) {
                if (isAr) "التالي" else "Next"
              } else {
                if (isAr) "ابدأ استخدام طه أذان" else "Start Using Taha Azan"
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OnboardingStepHeader(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(64.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(32.dp),
        )
      }
    }
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun OnboardingReadinessCard(
  title: String,
  ready: Boolean,
  actionLabel: String,
  tag: String,
  isAr: Boolean,
  onAction: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (ready) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surfaceContainerLow
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.AlarmOn,
          contentDescription = null,
          tint = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        )
        Column {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = if (ready) {
              if (isAr) "مفعّل وجاهز" else "Ready"
            } else {
              if (isAr) "يُنصح بالتفعيل" else "Recommended"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (!ready) {
        OutlinedButton(
          onClick = onAction,
          modifier = Modifier.testTag(tag),
        ) {
          Text(actionLabel, style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}
