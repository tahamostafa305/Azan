package com.taha.azanquran.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.TasbeehHapticIntensity
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.TasbeehScreenCopy
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun TasbeehHeaderBar(
  copy: TasbeehScreenCopy,
  strings: AppStrings,
  todayDateKey: String,
  onBack: (() -> Unit)?,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (onBack != null) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("dhikr_screen_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = strings.cancel,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(Modifier.width(4.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = copy.title,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "${copy.subtitle} • $todayDateKey",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
internal fun AudioFeedbackToggleCard(
  copy: TasbeehScreenCopy,
  language: AppLanguage,
  audioFeedbackEnabled: Boolean,
  onToggle: (Boolean) -> Unit,
  hapticFeedbackEnabled: Boolean,
  onToggleHaptic: (Boolean) -> Unit,
  hapticIntensity: TasbeehHapticIntensity,
  onSelectHapticIntensity: (TasbeehHapticIntensity) -> Unit,
) {
  val hapticTitle = remember(language) {
    when (language) {
      AppLanguage.AR -> "الاهتزاز اللمسي مع كل تسبيحة"
      AppLanguage.UR -> "ہر تسبیح پر ہلکا وائبریشن"
      AppLanguage.TR -> "Dokunsal Titreşim Geri Bildirimi"
      AppLanguage.ID -> "Umpan Balik Getar (Haptik)"
      AppLanguage.MS -> "Maklum Balas Getaran (Haptik)"
      AppLanguage.BN -> "প্রতি তাসবিহে হ্যাপটিক কম্পন"
      AppLanguage.DE -> "Haptisches Feedback"
      AppLanguage.ES -> "Vibración háptica táctil"
      AppLanguage.FR -> "Retour haptique à chaque compte"
      AppLanguage.EN -> "Tactile Haptic Feedback"
    }
  }
  val hapticOnSummary = remember(language) {
    when (language) {
      AppLanguage.AR -> "نبضة لكل عدة + تنبيه مضاعف عند كل 33 تسبيحة"
      AppLanguage.UR -> "ہر گنتی پر نبض + 33 کے چکر پر دوہرا اشارہ"
      AppLanguage.TR -> "Her sayıda titreşim + 33'lük döngüde çift vuruş"
      AppLanguage.ID -> "Getar tiap hitungan + getar ganda tiap 33 siklus"
      AppLanguage.MS -> "Getaran setiap kiraan + getaran berganda setiap 33"
      AppLanguage.BN -> "প্রতি গণনায় মৃদু কম্পন + প্রতি ৩৩-এ দ্বিগুণ সংকেত"
      AppLanguage.DE -> "Impuls bei jedem Tippen + Doppelimpuls alle 33"
      AppLanguage.ES -> "Pulso en cada toque + doble pulso cada 33"
      AppLanguage.FR -> "Impulsion par compte + double vibration à 33"
      AppLanguage.EN -> "Pulse on each count + double pulse every 33"
    }
  }
  val hapticOffSummary = remember(language) {
    when (language) {
      AppLanguage.AR -> "متوقف"
      AppLanguage.UR -> "بند ہے"
      AppLanguage.TR -> "Kapalı"
      AppLanguage.ID -> "Nonaktif"
      AppLanguage.MS -> "Dimatikan"
      AppLanguage.BN -> "বন্ধ"
      AppLanguage.DE -> "Aus"
      AppLanguage.ES -> "Desactivado"
      AppLanguage.FR -> "Désactivé"
      AppLanguage.EN -> "Off"
    }
  }
  val intensityLabels = remember(language) {
    when (language) {
      AppLanguage.AR -> Triple("خفيف", "متوسط", "قوي")
      AppLanguage.UR -> Triple("ہلکا", "درمیانہ", "تیز")
      AppLanguage.TR -> Triple("Hafif", "Orta", "Güçlü")
      AppLanguage.ID -> Triple("Halus", "Sedang", "Kuat")
      AppLanguage.MS -> Triple("Lembut", "Sederhana", "Kuat")
      AppLanguage.BN -> Triple("হালকা", "মাঝারি", "তীব্র")
      AppLanguage.DE -> Triple("Sanft", "Mittel", "Stark")
      AppLanguage.ES -> Triple("Suave", "Medio", "Fuerte")
      AppLanguage.FR -> Triple("Doux", "Moyen", "Fort")
      AppLanguage.EN -> Triple("Soft", "Medium", "Strong")
    }
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("tasbeeh_audio_toggle_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (audioFeedbackEnabled || hapticFeedbackEnabled) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.52f)
      } else {
        MaterialTheme.colorScheme.surfaceContainer
      }
    ),
    border = BorderStroke(
      width = 1.dp,
      color = if (audioFeedbackEnabled || hapticFeedbackEnabled) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
      } else {
        MaterialTheme.colorScheme.outlineVariant
      }
    ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(
            role = Role.Switch,
            onClick = { onToggle(!audioFeedbackEnabled) },
          )
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = if (audioFeedbackEnabled) {
            MaterialTheme.colorScheme.secondary
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (audioFeedbackEnabled) {
                Icons.AutoMirrored.Filled.VolumeUp
              } else {
                Icons.AutoMirrored.Filled.VolumeOff
              },
              contentDescription = copy.audioFeedbackTitle,
              tint = if (audioFeedbackEnabled) {
                MaterialTheme.colorScheme.onSecondary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(19.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = copy.audioFeedbackTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (audioFeedbackEnabled) copy.audioOnSummary else copy.audioOffSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = audioFeedbackEnabled,
          onCheckedChange = onToggle,
          modifier = Modifier.testTag("tasbeeh_audio_toggle"),
        )
      }

      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(
            role = Role.Switch,
            onClick = { onToggleHaptic(!hapticFeedbackEnabled) },
          )
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = if (hapticFeedbackEnabled) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Vibration,
              contentDescription = hapticTitle,
              tint = if (hapticFeedbackEnabled) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(19.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = hapticTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (hapticFeedbackEnabled) hapticOnSummary else hapticOffSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = hapticFeedbackEnabled,
          onCheckedChange = onToggleHaptic,
          modifier = Modifier.testTag("tasbeeh_haptic_toggle"),
        )
      }

      if (hapticFeedbackEnabled) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val options = listOf(
            TasbeehHapticIntensity.SOFT to intensityLabels.first,
            TasbeehHapticIntensity.MEDIUM to intensityLabels.second,
            TasbeehHapticIntensity.STRONG to intensityLabels.third,
          )
          options.forEach { (level, label) ->
            FilterChip(
              selected = hapticIntensity == level,
              onClick = { onSelectHapticIntensity(level) },
              label = { Text(label, maxLines = 1) },
              modifier = Modifier
                .weight(1f)
                .testTag("tasbeeh_haptic_intensity_${level.key.lowercase()}"),
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun DigitalTasbeehTapCard(
  copy: TasbeehScreenCopy,
  strings: AppStrings,
  dhikrItems: List<DailyDhikrEntity>,
  activeEntry: DailyDhikrEntity?,
  onSelectPhrase: (DailyDhikrEntity) -> Unit,
  onTapIncrement: (DailyDhikrEntity, Int) -> Unit,
  onResetActive: (DailyDhikrEntity) -> Unit,
) {
  var tapPressed by remember { mutableStateOf(false) }
  val tapScale by animateFloatAsState(
    targetValue = if (tapPressed) 0.94f else 1f,
    animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
    finishedListener = { tapPressed = false },
    label = "tasbeehRingScale",
  )

  val targetCount = activeEntry?.targetCount?.coerceAtLeast(1) ?: 33
  val currentCount = activeEntry?.count ?: 0
  val isGoalReached = activeEntry != null && activeEntry.targetCount > 0 && currentCount >= activeEntry.targetCount
  val beadProgress = (currentCount % 33).let { mod ->
    if (currentCount > 0 && mod == 0) 1f else mod / 33f
  }
  val goalProgress = (currentCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
  val animatedSweep by animateFloatAsState(
    targetValue = if (isGoalReached) 1f else goalProgress,
    animationSpec = spring(),
    label = "tasbeehArcProgress",
  )
  val completedCycles = currentCount / 33
  val remaining = (targetCount - currentCount).coerceAtLeast(0)

  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val goldAccent = LocalTahaPaletteColors.current.goldAccent
  val amberGlow = Color(0xFFFCD34D)
  val amberDeep = Color(0xFFD97706)
  val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("tasbeeh_counter_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (dhikrItems.isNotEmpty()) {
        val phraseRowState = rememberLazyListState()
        LazyRow(
          state = phraseRowState,
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(dhikrItems, key = { it.phraseKey }, contentType = { "dhikr_phrase_chip" }) { item ->
            val selected = activeEntry?.phraseKey == item.phraseKey
            FilterChip(
              selected = selected,
              onClick = { onSelectPhrase(item) },
              label = {
                Text(
                  text = item.transliteration,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              leadingIcon = if (item.targetCount > 0 && item.count >= item.targetCount) {
                {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else null,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tasbeeh_phrase_chip_${item.phraseKey}"),
            )
          }
        }
      }

      if (activeEntry != null) {
        Text(
          text = activeEntry.arabicPhrase,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = ScheherazadeNewFontFamily,
            fontSize = 30.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("tasbeeh_active_arabic_phrase"),
        )
        Text(
          text = activeEntry.transliteration,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      // Interactive Circular Obsidian Tasbeeh Dial with Glowing Warm Amber Progress Ring
      Box(
        modifier = Modifier
          .size(204.dp)
          .scale(tapScale)
          .clip(CircleShape)
          .clickable(
            enabled = activeEntry != null,
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = true),
            role = Role.Button,
            onClick = {
              activeEntry?.let { entry ->
                tapPressed = true
                onTapIncrement(entry, 1)
              }
            },
          )
          .testTag("tasbeeh_main_tap_area"),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
          val strokePx = 13.dp.toPx()
          val arcDiameter = size.minDimension - strokePx
          val arcTopLeft = Offset(
            x = (size.width - arcDiameter) / 2f,
            y = (size.height - arcDiameter) / 2f,
          )
          val arcSize = Size(arcDiameter, arcDiameter)
          val center = Offset(size.width / 2f, size.height / 2f)

          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                Color(0x2EF59E0B),
                Color(0xFF14110E),
                Color(0xFF0A0908),
              ),
              center = center,
              radius = arcDiameter / 2f,
            ),
            radius = arcDiameter / 2f,
            center = center,
          )

          drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
          )

          drawArc(
            brush = Brush.sweepGradient(
              colors = if (isGoalReached) {
                listOf(amberDeep, goldAccent, amberGlow, goldAccent)
              } else {
                listOf(amberDeep, primaryColor, amberGlow, secondaryColor)
              },
            ),
            startAngle = -90f,
            sweepAngle = 360f * animatedSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
          )

          // 33 luminous amber bead markers around inner ring
          val radius = arcDiameter / 2f - 18.dp.toPx()
          val litBeads = (beadProgress * 33f).toInt().coerceIn(0, 33)
          for (i in 0 until 33) {
            val angleRad = (-90.0 + (i * (360.0 / 33.0))) * PI / 180.0
            val bx = center.x + (radius * cos(angleRad)).toFloat()
            val by = center.y + (radius * sin(angleRad)).toFloat()
            drawCircle(
              color = if (i < litBeads) amberGlow else trackColor,
              radius = if (i % 11 == 0) 3.4.dp.toPx() else 2.2.dp.toPx(),
              center = Offset(bx, by),
            )
          }
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "$currentCount",
            style = MaterialTheme.typography.displayLarge.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 46.sp,
            ),
            color = if (isGoalReached) amberGlow else Color(0xFFF59E0B),
            modifier = Modifier.testTag("tasbeeh_active_count"),
          )
          Text(
            text = "/ $targetCount",
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFA8A29E),
          )
          Spacer(Modifier.height(4.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.TouchApp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "${copy.cycleLabel} #${completedCycles + 1}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      AnimatedVisibility(visible = isGoalReached) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.testTag("tasbeeh_active_goal_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = copy.goalReachedBadge,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      Text(
        text = if (isGoalReached) copy.tapRingHint else "${copy.tapRingHint} • ${copy.remainingPattern(remaining)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("tasbeeh_active_remaining_text"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FilledTonalButton(
          onClick = {
            activeEntry?.let { onTapIncrement(it, 33) }
          },
          enabled = activeEntry != null,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("tasbeeh_active_inc33_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(copy.completeCycleButtonLabel)
        }
        OutlinedButton(
          onClick = {
            activeEntry?.let(onResetActive)
          },
          enabled = activeEntry != null && currentCount > 0,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("tasbeeh_active_reset_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = strings.resetCount, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(copy.resetActiveLabel)
        }
      }
    }
  }
}
