package com.taha.azanquran.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.audio.QuranRadioPlayer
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
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.TasbeehHapticIntensity
import com.taha.azanquran.audio.TasbeehSoundPlayer
import com.taha.azanquran.audio.rememberTasbeehHapticEngine
import com.taha.azanquran.audio.rememberTasbeehSoundPlayer
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.DhikrDailyHistoryRow
import com.taha.azanquran.domain.dhikr.HisnAlMuslimCatalog
import com.taha.azanquran.domain.dhikr.HisnCategory
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.EnhancementScreenCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.localization.TasbeehCopy
import com.taha.azanquran.localization.TasbeehScreenCopy
import com.taha.azanquran.ui.components.AddCustomDhikrDialog
import com.taha.azanquran.ui.components.DhikrGoalsHistoryCopy
import com.taha.azanquran.ui.components.EditDhikrGoalDialog
import com.taha.azanquran.ui.components.MultiPaneLayout
import com.taha.azanquran.ui.components.TasbeehProgressOverTimeCard
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DailyDhikrScreen(
  dhikrItems: List<DailyDhikrEntity>,
  todayTotal: Int,
  todayDateKey: String,
  onIncrement: (DailyDhikrEntity, Int) -> Unit,
  onReset: (DailyDhikrEntity) -> Unit,
  onBack: (() -> Unit)? = null,
  audioFeedbackEnabled: Boolean = true,
  onToggleAudioFeedback: (Boolean) -> Unit = {},
  hapticFeedbackEnabled: Boolean = true,
  onToggleHapticFeedback: (Boolean) -> Unit = {},
  hapticIntensity: String = "MEDIUM",
  onSelectHapticIntensity: (String) -> Unit = {},
  language: AppLanguage = AppLanguage.EN,
  initialAthkarPeriod: String? = null,
  onConsumeInitialAthkarPeriod: () -> Unit = {},
  dailyDhikrGoal: Int = 266,
  dhikrHistory: List<DhikrDailyHistoryRow> = emptyList(),
  onUpdateOverallGoal: ((Int) -> Unit)? = null,
  onUpdatePhraseTarget: ((DailyDhikrEntity, Int) -> Unit)? = null,
  onAddCustomDhikr: ((String, String, Int) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val copy = remember(language) { TasbeehCopy.forLanguage(language) }
  val goalsCopy = remember(language) { DhikrGoalsHistoryCopy.forLanguage(language) }
  val enhancementCopy = remember(language) { EnhancementCopy.forLanguage(language) }
  val haptic = LocalHapticFeedback.current
  val hapticEngine = rememberTasbeehHapticEngine()
  val view = LocalView.current
  val resolvedHapticIntensity = remember(hapticIntensity) { TasbeehHapticIntensity.fromKey(hapticIntensity) }
  val soundPlayer = rememberTasbeehSoundPlayer()

  var showEditOverallGoalDialog by remember { mutableStateOf(false) }
  var editingPhraseEntry by remember { mutableStateOf<DailyDhikrEntity?>(null) }
  var showAddCustomDialog by remember { mutableStateOf(false) }
  var cardToExport by remember { mutableStateOf<com.taha.azanquran.notifications.ShareCardContent?>(null) }

  var selectedAthkarPeriod by rememberSaveable {
    mutableStateOf(if (initialAthkarPeriod == "EVENING") "EVENING" else "MORNING")
  }
  LaunchedEffect(initialAthkarPeriod) {
    if (initialAthkarPeriod == "MORNING" || initialAthkarPeriod == "EVENING") {
      selectedAthkarPeriod = initialAthkarPeriod
      onConsumeInitialAthkarPeriod()
    }
  }

  var selectedHisnCategory by rememberSaveable { mutableStateOf(HisnCategory.MORNING_EVENING) }
  var hisnSearchQuery by rememberSaveable { mutableStateOf("") }
  val hisnContext = androidx.compose.ui.platform.LocalContext.current
  val hisnDailyDateKey = remember {
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
  }
  val hisnPrefs = remember(hisnContext) {
    hisnContext.applicationContext.getSharedPreferences("taha_hisn_daily_progress", android.content.Context.MODE_PRIVATE)
  }
  val hisnTapProgress = remember(hisnDailyDateKey) {
    mutableStateMapOf<String, Int>().apply {
      val savedDate = hisnPrefs.getString("date_key", null)
      if (savedDate == hisnDailyDateKey) {
        hisnPrefs.all.forEach { (k, v) ->
          if (k.startsWith("count_") && v is Int) {
            put(k.removePrefix("count_"), v)
          }
        }
      }
    }
  }
  val persistHisnCount: (String, Int) -> Unit = { id, value ->
    hisnTapProgress[id] = value
    hisnPrefs.edit()
      .putString("date_key", hisnDailyDateKey)
      .putInt("count_$id", value)
      .apply()
  }
  val filteredHisnSupplications = remember(selectedHisnCategory, hisnSearchQuery, selectedAthkarPeriod) {
    val q = hisnSearchQuery.trim()
    if (q.isNotEmpty()) {
      HisnAlMuslimCatalog.supplications.filter { item ->
        item.arabicText.contains(q) ||
          item.titleAr.contains(q) ||
          item.titleEn.contains(q, ignoreCase = true) ||
          item.translationEn.contains(q, ignoreCase = true)
      }
    } else if (selectedHisnCategory == HisnCategory.MORNING_EVENING) {
      if (selectedAthkarPeriod == "EVENING") {
        HisnAlMuslimCatalog.eveningItems()
      } else {
        HisnAlMuslimCatalog.morningItems()
      }
    } else {
      HisnAlMuslimCatalog.forCategory(selectedHisnCategory)
    }
  }

  var selectedPhraseKey by rememberSaveable { mutableStateOf<String?>(null) }
  val activeEntry = remember(dhikrItems, selectedPhraseKey) {
    dhikrItems.firstOrNull { it.phraseKey == selectedPhraseKey } ?: dhikrItems.firstOrNull()
  }

  val completedTargets = remember(dhikrItems) {
    dhikrItems.count { it.targetCount > 0 && it.count >= it.targetCount }
  }
  val totalTargets = dhikrItems.size.coerceAtLeast(1)
  val overallProgress = remember(dhikrItems) {
    val totalGoalSum = dhikrItems.sumOf { it.targetCount }.coerceAtLeast(1)
    (dhikrItems.sumOf { minOf(it.count, it.targetCount) }.toFloat() / totalGoalSum.toFloat())
      .coerceIn(0f, 1f)
  }

  val triggerIncrement: (DailyDhikrEntity, Int) -> Unit = { entry, delta ->
    val nextCount = entry.count + delta
    val goalJustReached = entry.targetCount > 0 &&
      entry.count < entry.targetCount &&
      nextCount >= entry.targetCount
    val cycleMilestoneHit = delta > 0 && nextCount > 0 &&
      ((nextCount / 33) > (entry.count / 33))

    if (hapticFeedbackEnabled) {
      when {
        goalJustReached -> {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          hapticEngine.performGoalCompleted(resolvedHapticIntensity, view)
        }
        cycleMilestoneHit -> {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          hapticEngine.performCycleMilestone(resolvedHapticIntensity, view)
        }
        else -> {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          hapticEngine.performCountTap(resolvedHapticIntensity, view)
        }
      }
    }

    if (audioFeedbackEnabled) {
      if (goalJustReached) {
        soundPlayer.playGoalCompletedChime()
      } else {
        soundPlayer.playTapClick()
      }
    }
    onIncrement(entry, delta)
  }

  val triggerReset: (DailyDhikrEntity) -> Unit = { entry ->
    if (hapticFeedbackEnabled) {
      hapticEngine.performResetTick(view)
    }
    onReset(entry)
  }

  MultiPaneLayout(
    modifier = modifier.fillMaxSize(),
    maxTwoPaneWidth = 1140.dp,
    maxSingleColumnWidth = 680.dp,
    primaryWeight = 0.48f,
    secondaryWeight = 0.52f,
    showPaneDivider = true,
    header = {
      TasbeehHeaderBar(
        copy = copy,
        strings = strings,
        todayDateKey = todayDateKey,
        onBack = onBack,
      )
    },
    primaryPane = { paneModifier ->
      Column(
        modifier = paneModifier
          .verticalScroll(rememberScrollState())
          .testTag("tasbeeh_counter_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AudioFeedbackToggleCard(
          copy = copy,
          language = language,
          audioFeedbackEnabled = audioFeedbackEnabled,
          onToggle = { enabled ->
            if (hapticFeedbackEnabled) {
              hapticEngine.performCountTap(resolvedHapticIntensity, view)
            }
            if (enabled) {
              soundPlayer.playTapClick()
            }
            onToggleAudioFeedback(enabled)
          },
          hapticFeedbackEnabled = hapticFeedbackEnabled,
          onToggleHaptic = { enabled ->
            if (enabled) {
              hapticEngine.performCountTap(resolvedHapticIntensity, view)
            }
            onToggleHapticFeedback(enabled)
          },
          hapticIntensity = resolvedHapticIntensity,
          onSelectHapticIntensity = { intensity ->
            hapticEngine.performCountTap(intensity, view)
            onSelectHapticIntensity(intensity.key)
          },
        )
        DigitalTasbeehTapCard(
          copy = copy,
          strings = strings,
          dhikrItems = dhikrItems,
          activeEntry = activeEntry,
          onSelectPhrase = { selectedPhraseKey = it.phraseKey },
          onTapIncrement = { entry, delta -> triggerIncrement(entry, delta) },
          onResetActive = { entry -> triggerReset(entry) },
        )
        Spacer(Modifier.height(12.dp))
      }
    },
    secondaryPane = { paneModifier ->
      val goalsPaneListState = rememberLazyListState()
      LazyColumn(
        state = goalsPaneListState,
        modifier = paneModifier.testTag("tasbeeh_goals_pane"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "dhikr_summary", contentType = "summary") {
          DailyDhikrSummaryCard(
            copy = copy,
            strings = strings,
            todayTotal = todayTotal,
            dailyGoal = dailyDhikrGoal,
            completedTargets = completedTargets,
            totalTargets = totalTargets,
            overallProgress = (todayTotal.toFloat() / dailyDhikrGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
              .coerceAtLeast(overallProgress),
            editGoalLabel = goalsCopy.editDailyGoalLabel,
            onEditGoal = onUpdateOverallGoal?.let { { showEditOverallGoalDialog = true } },
          )
        }
        item(key = "dhikr_goals_header", contentType = "section_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = copy.dailyGoalsHeader,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
            if (onAddCustomDhikr != null) {
              AssistChip(
                onClick = { showAddCustomDialog = true },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(goalsCopy.addCustomDhikrLabel) },
                modifier = Modifier.testTag("dhikr_add_custom_button"),
              )
            }
          }
        }
        items(dhikrItems, key = { it.id }, contentType = { "dhikr_goal" }) { entry ->
          DhikrGoalItemCard(
            entry = entry,
            strings = strings,
            isSelectedActive = activeEntry?.phraseKey == entry.phraseKey,
            onSelectActive = { selectedPhraseKey = entry.phraseKey },
            onIncrement = { delta -> triggerIncrement(entry, delta) },
            onReset = { onReset(entry) },
            editTargetContentDesc = goalsCopy.editTargetContentDesc,
            onEditTarget = onUpdatePhraseTarget?.let { { editingPhraseEntry = entry } },
            onExportAsCard = {
              cardToExport = com.taha.azanquran.notifications.ShareCardContent(
                arabicText = entry.arabicPhrase,
                translationText = entry.transliteration,
                referenceLabel = if (language == AppLanguage.AR) "ذكر يومي" else "Daily Dhikr",
                badgeTitle = if (language == AppLanguage.AR) "أذكار المسلم" else "Daily Remembrance",
              )
            },
          )
        }
        item(key = "dhikr_history_chart", contentType = "history") {
          TasbeehProgressOverTimeCard(
            historyRows = dhikrHistory,
            todayDateKey = todayDateKey,
            todayTotal = todayTotal,
            dailyGoal = dailyDhikrGoal,
            language = language,
          )
        }
        item(key = "athkar_daily_guide", contentType = "athkar_guide_header") {
          AthkarDailyGuideHeaderCard(
            copy = enhancementCopy,
            language = language,
            selectedPeriod = selectedAthkarPeriod,
            onSelectPeriod = { selectedAthkarPeriod = it },
            selectedCategory = selectedHisnCategory,
            onSelectCategory = { selectedHisnCategory = it },
            searchQuery = hisnSearchQuery,
            onSearchQueryChange = { hisnSearchQuery = it },
          )
        }
        items(
          items = filteredHisnSupplications,
          key = { "hisn_${it.id}" },
          contentType = { "hisn_supplication" },
        ) { supplication ->
          val currentDone = hisnTapProgress[supplication.id] ?: 0
          HisnSupplicationItemCard(
            supplication = supplication,
            language = language,
            currentDone = currentDone,
            onTapCount = {
              val targetCount = supplication.targetCountInt
              if (currentDone < targetCount) {
                persistHisnCount(supplication.id, currentDone + 1)
              }
            },
            onResetCount = { persistHisnCount(supplication.id, 0) },
            onExportAsCard = {
              cardToExport = com.taha.azanquran.notifications.ShareCardContent(
                arabicText = supplication.arabicText,
                translationText = supplication.translationEn,
                referenceLabel = supplication.reference,
                badgeTitle = if (language == AppLanguage.AR) supplication.titleAr else supplication.titleEn,
              )
            },
          )
        }
      }
    },
    singleColumnContent = { singleModifier ->
      val singleListState = rememberLazyListState()
      val scrollScope = rememberCoroutineScope()
      val showScrollToTop by remember(singleListState) {
        derivedStateOf { singleListState.firstVisibleItemIndex > 2 }
      }
      Box(modifier = singleModifier) {
        LazyColumn(
          state = singleListState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("daily_dhikr_screen_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item(key = "tasbeeh_header", contentType = "header") {
          TasbeehHeaderBar(
            copy = copy,
            strings = strings,
            todayDateKey = todayDateKey,
            onBack = onBack,
          )
        }

        item(key = "audio_haptic_toggle", contentType = "toggles") {
          AudioFeedbackToggleCard(
            copy = copy,
            language = language,
            audioFeedbackEnabled = audioFeedbackEnabled,
            onToggle = { enabled ->
              if (hapticFeedbackEnabled) {
                hapticEngine.performCountTap(resolvedHapticIntensity, view)
              }
              if (enabled) {
                soundPlayer.playTapClick()
              }
              onToggleAudioFeedback(enabled)
            },
            hapticFeedbackEnabled = hapticFeedbackEnabled,
            onToggleHaptic = { enabled ->
              if (enabled) {
                hapticEngine.performCountTap(resolvedHapticIntensity, view)
              }
              onToggleHapticFeedback(enabled)
            },
            hapticIntensity = resolvedHapticIntensity,
            onSelectHapticIntensity = { intensity ->
              hapticEngine.performCountTap(intensity, view)
              onSelectHapticIntensity(intensity.key)
            },
          )
        }

        item(key = "tasbeeh_tap_card", contentType = "tap_card") {
          DigitalTasbeehTapCard(
            copy = copy,
            strings = strings,
            dhikrItems = dhikrItems,
            activeEntry = activeEntry,
            onSelectPhrase = { selectedPhraseKey = it.phraseKey },
            onTapIncrement = { entry, delta -> triggerIncrement(entry, delta) },
            onResetActive = { entry -> triggerReset(entry) },
          )
        }

        item(key = "dhikr_summary", contentType = "summary") {
          DailyDhikrSummaryCard(
            copy = copy,
            strings = strings,
            todayTotal = todayTotal,
            dailyGoal = dailyDhikrGoal,
            completedTargets = completedTargets,
            totalTargets = totalTargets,
            overallProgress = (todayTotal.toFloat() / dailyDhikrGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
              .coerceAtLeast(overallProgress),
            editGoalLabel = goalsCopy.editDailyGoalLabel,
            onEditGoal = onUpdateOverallGoal?.let { { showEditOverallGoalDialog = true } },
          )
        }

        item(key = "dhikr_history_chart", contentType = "history") {
          TasbeehProgressOverTimeCard(
            historyRows = dhikrHistory,
            todayDateKey = todayDateKey,
            todayTotal = todayTotal,
            dailyGoal = dailyDhikrGoal,
            language = language,
          )
        }

        item(key = "dhikr_goals_header", contentType = "section_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = copy.dailyGoalsHeader,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
            if (onAddCustomDhikr != null) {
              AssistChip(
                onClick = { showAddCustomDialog = true },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(goalsCopy.addCustomDhikrLabel) },
                modifier = Modifier.testTag("dhikr_add_custom_button"),
              )
            }
          }
        }

        items(dhikrItems, key = { it.id }, contentType = { "dhikr_goal" }) { entry ->
          DhikrGoalItemCard(
            entry = entry,
            strings = strings,
            isSelectedActive = activeEntry?.phraseKey == entry.phraseKey,
            onSelectActive = { selectedPhraseKey = entry.phraseKey },
            onIncrement = { delta -> triggerIncrement(entry, delta) },
            onReset = { onReset(entry) },
            editTargetContentDesc = goalsCopy.editTargetContentDesc,
            onEditTarget = onUpdatePhraseTarget?.let { { editingPhraseEntry = entry } },
            onExportAsCard = {
              cardToExport = com.taha.azanquran.notifications.ShareCardContent(
                arabicText = entry.arabicPhrase,
                translationText = entry.transliteration,
                referenceLabel = if (language == AppLanguage.AR) "ذكر يومي" else "Daily Dhikr",
                badgeTitle = if (language == AppLanguage.AR) "أذكار المسلم" else "Daily Remembrance",
              )
            },
          )
        }

        item(key = "athkar_daily_guide", contentType = "athkar_guide_header") {
          AthkarDailyGuideHeaderCard(
            copy = enhancementCopy,
            language = language,
            selectedPeriod = selectedAthkarPeriod,
            onSelectPeriod = { selectedAthkarPeriod = it },
            selectedCategory = selectedHisnCategory,
            onSelectCategory = { selectedHisnCategory = it },
            searchQuery = hisnSearchQuery,
            onSearchQueryChange = { hisnSearchQuery = it },
          )
        }

        items(
          items = filteredHisnSupplications,
          key = { "hisn_${it.id}" },
          contentType = { "hisn_supplication" },
        ) { supplication ->
          val currentDone = hisnTapProgress[supplication.id] ?: 0
          HisnSupplicationItemCard(
            supplication = supplication,
            language = language,
            currentDone = currentDone,
            onTapCount = {
              val targetCount = supplication.targetCountInt
              if (currentDone < targetCount) {
                persistHisnCount(supplication.id, currentDone + 1)
              }
            },
            onResetCount = { persistHisnCount(supplication.id, 0) },
            onExportAsCard = {
              cardToExport = com.taha.azanquran.notifications.ShareCardContent(
                arabicText = supplication.arabicText,
                translationText = supplication.translationEn,
                referenceLabel = supplication.reference,
                badgeTitle = if (language == AppLanguage.AR) supplication.titleAr else supplication.titleEn,
              )
            },
          )
        }

        item(key = "dhikr_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(20.dp)) }
        }
        com.taha.azanquran.ui.components.TahaScrollToTopButton(
          visible = showScrollToTop,
          onClick = { scrollScope.launch { singleListState.animateScrollToItem(0) } },
          contentDescription = copy.title,
          testTag = "dhikr_scroll_top_button",
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp),
        )
      }
    },
  )

  if (showEditOverallGoalDialog && onUpdateOverallGoal != null) {
    EditDhikrGoalDialog(
      title = goalsCopy.editGoalDialogTitle,
      currentGoal = dailyDhikrGoal,
      presets = listOf(100, 266, 300, 500, 1000),
      language = language,
      onSave = onUpdateOverallGoal,
      onDismiss = { showEditOverallGoalDialog = false },
    )
  }

  editingPhraseEntry?.let { entry ->
    if (onUpdatePhraseTarget != null) {
      EditDhikrGoalDialog(
        title = goalsCopy.editGoalDialogTitle,
        subtitle = "${entry.arabicPhrase} • ${entry.transliteration}",
        currentGoal = entry.targetCount,
        presets = listOf(33, 50, 100, 200, 300),
        language = language,
        onSave = { newTarget -> onUpdatePhraseTarget(entry, newTarget) },
        onDismiss = { editingPhraseEntry = null },
      )
    }
  }

  if (showAddCustomDialog && onAddCustomDhikr != null) {
    AddCustomDhikrDialog(
      language = language,
      onAdd = onAddCustomDhikr,
      onDismiss = { showAddCustomDialog = false },
    )
  }

  cardToExport?.let { shareContent ->
    com.taha.azanquran.ui.components.ShareCardDesignerSheet(
      content = shareContent,
      language = language,
      onDismiss = { cardToExport = null },
    )
  }
}
