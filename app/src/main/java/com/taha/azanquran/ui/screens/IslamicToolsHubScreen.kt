package com.taha.azanquran.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.R
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.localization.FastingEventsCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.OptimizationGuideCopy
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.localization.TasbeehCopy
import com.taha.azanquran.ui.components.AsmaUlHusnaBottomSheet
import com.taha.azanquran.ui.components.GreetingCardStudioBottomSheet
import com.taha.azanquran.ui.components.HajjUmrahGuideBottomSheet
import com.taha.azanquran.ui.components.MosqueDirectoryBottomSheet
import com.taha.azanquran.ui.components.PrayerVoicesStudioSheet
import com.taha.azanquran.ui.components.RamadanImsakiyahBottomSheet
import com.taha.azanquran.ui.components.TahaScrollToTopButton
import com.taha.azanquran.ui.components.ZakatCalculatorBottomSheet
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import com.taha.azanquran.widget.NoorAzanWidgetProvider
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private enum class ToolCategory(val key: String) {
  ALL("all"),
  WORSHIP("worship"),
  KNOWLEDGE("knowledge"),
  SERVICES("services"),
  DEVICE("device"),
}

@Immutable
private data class ToolTileItem(
  val id: String,
  val category: ToolCategory,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val testTag: String,
  val badge: String? = null,
  val accentTint: Color,
  val onClick: () -> Unit,
)

@Composable
fun IslamicToolsHubScreen(
  uiState: PrayerDashboardUiState,
  senderName: String = "",
  countdownTextFlow: StateFlow<String>? = null,
  onOpenQibla: () -> Unit = {},
  onOpenTasbeeh: () -> Unit = {},
  onOpenMonthlyCalendar: () -> Unit = {},
  onOpenOffline: () -> Unit = {},
  onOpenOptimizationGuide: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onOpenLanguage: () -> Unit = {},
  onQuickToggleTheme: () -> Unit = {},
  onApplySoundToAll: (AdhanSound, String) -> Unit = { _, _ -> },
  onFindNearbyMosques: () -> Unit = {},
  onFindNearbyHalal: () -> Unit = {},
  onOpenQuranRadio: () -> Unit = {},
  onOpenHadithLibrary: () -> Unit = {},
  onOpenPersonalDuas: () -> Unit = {},
  onOpenWuduPrayerGuide: () -> Unit = {},
  onOpenQadaTracker: () -> Unit = {},
  onSaveMosque: (SavedMosqueEntity) -> Unit = {},
  onDeleteMosque: (Long) -> Unit = {},
  onNotifyStatus: (String) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val palette = LocalTahaPaletteColors.current
  val lang = uiState.settings.language
  val isAr = lang == AppLanguage.AR || lang == AppLanguage.UR

  val guideCopy = remember(lang) { OptimizationGuideCopy.screenCopy(lang) }
  val tasbeehCopy = remember(lang) { TasbeehCopy.forLanguage(lang) }
  val fastingEventsCopy = remember(lang) { FastingEventsCopy.forLanguage(lang) }
  val plusCopy = remember(lang) { QuranPlusCopy.forLanguage(lang) }

  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(ToolCategory.ALL) }

  // Local bottom sheets owned by the Tools Hub
  var showVoicesSheet by remember { mutableStateOf(false) }
  var showZakatCalculator by remember { mutableStateOf(false) }
  var showAsmaUlHusna by remember { mutableStateOf(false) }
  var showImsakiyah by remember { mutableStateOf(false) }
  var showHajjUmrah by remember { mutableStateOf(false) }
  var showMosqueDirectory by remember { mutableStateOf(false) }
  var showGreetingStudio by remember { mutableStateOf(false) }

  val themeLabel = when (uiState.settings.themeMode) {
    ThemeMode.DARK -> strings.darkMode
    ThemeMode.LIGHT -> strings.lightMode
    ThemeMode.SYSTEM -> strings.systemTheme
  }
  val qiblaDegrees = uiState.schedule?.qiblaBearingDegrees?.toInt()
  val qadaRemaining = uiState.qadaProgress.totalPrayersRemaining

  val goldTint = palette.goldAccent
  val primaryTint = MaterialTheme.colorScheme.primary
  val tertiaryTint = MaterialTheme.colorScheme.tertiary
  val secondaryTint = MaterialTheme.colorScheme.secondary

  val allTools = listOf(
    // 1. Worship & Remembrance
    ToolTileItem(
      id = "tasbeeh",
      category = ToolCategory.WORSHIP,
      title = tasbeehCopy.quickChipLabel,
      subtitle = if (isAr) "عداد التسبيح والأذكار اليومية" else "Daily dhikr & tasbeeh counter",
      icon = Icons.Default.AutoAwesome,
      testTag = "quick_tasbeeh_chip",
      accentTint = goldTint,
      onClick = onOpenTasbeeh,
    ),
    ToolTileItem(
      id = "personal_duas",
      category = ToolCategory.WORSHIP,
      title = if (isAr) "أدعيتي الخاصة" else "Personal Duas",
      subtitle = if (isAr) "احفظ ورتّب أدعيتك المفضلة" else "Save & organize your own duas",
      icon = Icons.Default.VolunteerActivism,
      testTag = "quick_tool_personal_duas",
      accentTint = goldTint,
      onClick = onOpenPersonalDuas,
    ),
    ToolTileItem(
      id = "qada",
      category = ToolCategory.WORSHIP,
      title = if (isAr) "متابعة القضاء" else "Qada Tracker",
      subtitle = if (isAr) "حساب ومتابعة الفوائت والصيام" else "Track missed prayers & fasts",
      icon = Icons.Default.History,
      testTag = "quick_qada_chip",
      badge = if (qadaRemaining > 0) qadaRemaining.toString() else null,
      accentTint = goldTint,
      onClick = onOpenQadaTracker,
    ),
    ToolTileItem(
      id = "imsakiyah",
      category = ToolCategory.WORSHIP,
      title = if (isAr) "الإمساكية" else "Ramadan Imsakiyah",
      subtitle = if (isAr) "مواعيد السحور والإفطار والليل" else "Suhoor, Iftar & night times",
      icon = Icons.Default.NightsStay,
      testTag = "quick_imsakiyah_chip",
      accentTint = goldTint,
      onClick = { showImsakiyah = true },
    ),

    // 2. Knowledge & Quran
    ToolTileItem(
      id = "quran_radio",
      category = ToolCategory.KNOWLEDGE,
      title = if (isAr) "إذاعة القرآن" else "Quran Radio",
      subtitle = if (isAr) "بث مباشر لتلاوات القراء" else "Live Quran radio recitations",
      icon = Icons.Default.Radio,
      testTag = "quick_tool_radio",
      accentTint = primaryTint,
      onClick = onOpenQuranRadio,
    ),
    ToolTileItem(
      id = "asma",
      category = ToolCategory.KNOWLEDGE,
      title = if (isAr) "الأسماء الحسنى" else "99 Names of Allah",
      subtitle = if (isAr) "أسماء الله الحسنى ومعانيها" else "Names with meanings & reflections",
      icon = Icons.Default.AutoAwesome,
      testTag = "quick_asma_chip",
      badge = "99",
      accentTint = primaryTint,
      onClick = { showAsmaUlHusna = true },
    ),
    ToolTileItem(
      id = "hadith",
      category = ToolCategory.KNOWLEDGE,
      title = if (isAr) "الأربعون النووية" else "40 Nawawi Hadith",
      subtitle = if (isAr) "الأحاديث النبوية وشرحها" else "Essential Prophetic traditions",
      icon = Icons.AutoMirrored.Filled.MenuBook,
      testTag = "quick_tool_hadith",
      badge = "40",
      accentTint = primaryTint,
      onClick = onOpenHadithLibrary,
    ),
    ToolTileItem(
      id = "wudu_guide",
      category = ToolCategory.KNOWLEDGE,
      title = if (isAr) "الوضوء والصلاة" else "Wudu & Prayer",
      subtitle = if (isAr) "دليل مبسّط خطوة بخطوة" else "Step-by-step illustrated guide",
      icon = Icons.Default.School,
      testTag = "quick_tool_wudu_guide",
      accentTint = primaryTint,
      onClick = onOpenWuduPrayerGuide,
    ),
    ToolTileItem(
      id = "hajj_umrah",
      category = ToolCategory.KNOWLEDGE,
      title = if (isAr) "الحج والعمرة" else "Hajj & Umrah",
      subtitle = if (isAr) "دليل المناسك والأدعية المأثورة" else "Rituals, steps & key supplications",
      icon = Icons.Default.Explore,
      testTag = "quick_hajj_umrah_chip",
      accentTint = primaryTint,
      onClick = { showHajjUmrah = true },
    ),

    // 3. Services & Schedules
    ToolTileItem(
      id = "mosque_finder",
      category = ToolCategory.SERVICES,
      title = fastingEventsCopy.nearbyMosquesChip,
      subtitle = if (isAr) "أقرب المساجد حولك على الخريطة" else "Discover nearby mosques on map",
      icon = Icons.Default.Mosque,
      testTag = "quick_mosque_finder_chip",
      accentTint = tertiaryTint,
      onClick = onFindNearbyMosques,
    ),
    ToolTileItem(
      id = "halal_finder",
      category = ToolCategory.SERVICES,
      title = if (isAr) "مطاعم حلال" else "Halal Food",
      subtitle = if (isAr) "أقرب المطاعم والمتاجر الحلال" else "Find nearby halal restaurants",
      icon = Icons.Default.Restaurant,
      testTag = "quick_tool_halal_finder",
      accentTint = tertiaryTint,
      onClick = onFindNearbyHalal,
    ),
    ToolTileItem(
      id = "mosque_directory",
      category = ToolCategory.SERVICES,
      title = if (isAr) "إقامة المساجد" else "Mosque Iqamah",
      subtitle = if (isAr) "حفظ مواقيت إقامة مسجدك" else "Manage local mosque iqamah times",
      icon = Icons.Default.Mosque,
      testTag = "quick_mosque_directory_chip",
      badge = if (uiState.savedMosques.isNotEmpty()) uiState.savedMosques.size.toString() else null,
      accentTint = tertiaryTint,
      onClick = { showMosqueDirectory = true },
    ),
    ToolTileItem(
      id = "zakat",
      category = ToolCategory.SERVICES,
      title = plusCopy.zakatChipLabel,
      subtitle = if (isAr) "حاسبة زكاة المال والذهب" else "Cash, gold & silver calculator",
      icon = Icons.Default.Calculate,
      testTag = "quick_zakat_chip",
      accentTint = tertiaryTint,
      onClick = { showZakatCalculator = true },
    ),
    ToolTileItem(
      id = "monthly_calendar",
      category = ToolCategory.SERVICES,
      title = strings.monthlyCalendarChip,
      subtitle = if (isAr) "جدول مواقيت الشهر بالكامل" else "Full monthly prayer timetable",
      icon = Icons.Default.DateRange,
      testTag = "quick_monthly_calendar_chip",
      accentTint = tertiaryTint,
      onClick = onOpenMonthlyCalendar,
    ),
    ToolTileItem(
      id = "offline",
      category = ToolCategory.SERVICES,
      title = strings.navTravel,
      subtitle = if (isAr) "حفظ 30 يوماً للمدن دون إنترنت" else "Cache 30-day offline city times",
      icon = Icons.Default.FlightTakeoff,
      testTag = "quick_offline_chip",
      accentTint = tertiaryTint,
      onClick = onOpenOffline,
    ),
    ToolTileItem(
      id = "greeting_cards",
      category = ToolCategory.SERVICES,
      title = if (isAr) "بطاقات التهنئة" else "Greeting Cards",
      subtitle = if (isAr) "تصميم ومشاركة بطاقات إسلامية" else "Create & share Islamic cards",
      icon = Icons.Default.CardGiftcard,
      testTag = "quick_greeting_card_chip",
      accentTint = tertiaryTint,
      onClick = { showGreetingStudio = true },
    ),
    ToolTileItem(
      id = "qibla",
      category = ToolCategory.SERVICES,
      title = strings.qiblaDirection,
      subtitle = if (isAr) "بوصلة اتجاه الكعبة المشرفة" else "Live compass toward Makkah",
      icon = Icons.Default.Explore,
      testTag = "quick_qibla_chip",
      badge = qiblaDegrees?.let { "${it}°" },
      accentTint = tertiaryTint,
      onClick = onOpenQibla,
    ),

    // 4. Customization & Device
    ToolTileItem(
      id = "voices",
      category = ToolCategory.DEVICE,
      title = strings.prayerVoicesTitle,
      subtitle = if (isAr) "معاينة واختيار أصوات المؤذنين" else "Preview & choose Adhan voices",
      icon = Icons.Default.GraphicEq,
      testTag = "quick_voices_chip",
      accentTint = secondaryTint,
      onClick = { showVoicesSheet = true },
    ),
    ToolTileItem(
      id = "widget",
      category = ToolCategory.DEVICE,
      title = strings.addWidgetLabel,
      subtitle = if (isAr) "تثبيت المواقيت على الشاشة الرئيسية" else "Pin prayer times to home screen",
      icon = Icons.Default.Widgets,
      testTag = "quick_widget_chip",
      accentTint = secondaryTint,
      onClick = {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, NoorAzanWidgetProvider::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
          manager.requestPinAppWidget(provider, null, null)
          NoorAzanWidgetProvider.requestUpdate(context)
        } else {
          Toast.makeText(context, context.getString(R.string.widget_description), Toast.LENGTH_LONG).show()
        }
      },
    ),
    ToolTileItem(
      id = "optimization_guide",
      category = ToolCategory.DEVICE,
      title = guideCopy.chipLabel,
      subtitle = if (isAr) "ضمان عمل الأذان في الخلفية" else "Ensure reliable Adhan alerts",
      icon = Icons.Default.Shield,
      testTag = "quick_optimization_guide_chip",
      accentTint = secondaryTint,
      onClick = onOpenOptimizationGuide,
    ),
    ToolTileItem(
      id = "method",
      category = ToolCategory.DEVICE,
      title = strings.calculationMethod,
      subtitle = if (isAr) "ضبط طريقة الحساب والإعدادات" else "Calculation method & preferences",
      icon = Icons.Default.Tune,
      testTag = "quick_method_chip",
      badge = uiState.settings.calculationMethod.shortLocalizedName(uiState.settings.language),
      accentTint = secondaryTint,
      onClick = onOpenSettings,
    ),
    ToolTileItem(
      id = "language",
      category = ToolCategory.DEVICE,
      title = strings.languageLabel,
      subtitle = if (isAr) "تغيير لغة واجهة التطبيق" else "Switch app display language",
      icon = Icons.Default.Language,
      testTag = "quick_language_chip",
      badge = uiState.settings.language.nativeName,
      accentTint = secondaryTint,
      onClick = onOpenLanguage,
    ),
    ToolTileItem(
      id = "theme",
      category = ToolCategory.DEVICE,
      title = if (isAr) "المظهر" else "Appearance",
      subtitle = if (isAr) "التبديل السريع بين الفاتح والداكن" else "Quickly toggle light & dark mode",
      icon = Icons.Default.Brightness4,
      testTag = "quick_theme_chip",
      badge = themeLabel,
      accentTint = secondaryTint,
      onClick = onQuickToggleTheme,
    ),
  )

  val normalizedQuery = searchQuery.trim()
  val filteredTools = remember(allTools, selectedCategory, normalizedQuery) {
    allTools.filter { item ->
      val categoryMatches = selectedCategory == ToolCategory.ALL || item.category == selectedCategory
      val queryMatches = normalizedQuery.isEmpty() ||
        item.title.contains(normalizedQuery, ignoreCase = true) ||
        item.subtitle.contains(normalizedQuery, ignoreCase = true) ||
        (item.badge?.contains(normalizedQuery, ignoreCase = true) == true)
      categoryMatches && queryMatches
    }
  }

  val visibleCategories = remember(selectedCategory) {
    if (selectedCategory == ToolCategory.ALL) {
      listOf(
        ToolCategory.WORSHIP,
        ToolCategory.KNOWLEDGE,
        ToolCategory.SERVICES,
        ToolCategory.DEVICE,
      )
    } else {
      listOf(selectedCategory)
    }
  }

  val listState = rememberLazyListState()
  val scrollScope = rememberCoroutineScope()
  val showScrollToTop by remember(listState) {
    derivedStateOf { listState.firstVisibleItemIndex > 2 }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    val columnCount = when {
      maxWidth >= 860.dp -> 4
      maxWidth >= 560.dp -> 3
      else -> 2
    }

    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 1040.dp)
          .testTag("tools_hub_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Atmospheric header card
        item(key = "tools_header", contentType = "header") {
          ToolsHubHeroHeader(
            title = if (isAr) "الأدوات والمميزات" else "Islamic Tools Hub",
            subtitle = if (isAr) {
              "كل الخدمات والأدلة والأذكار الإسلامية منظمة في مكان واحد"
            } else {
              "All Islamic services, guides, and quick utilities in one organized place"
            },
            countBadge = if (isAr) "${allTools.size} ميزة" else "${allTools.size} Tools",
          )
        }

        // Quick Search bar
        item(key = "tools_search", contentType = "search") {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = if (isAr) "بحث في الأدوات" else "Search tools",
                tint = palette.goldAccent,
              )
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.testTag("tools_search_clear"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (isAr) "مسح البحث" else "Clear search",
                  )
                }
              }
            },
            placeholder = {
              Text(
                text = if (isAr) "ابحث عن ميزة (الزكاة، الإذاعة، المساجد...)" else "Search tools (Zakat, Radio, Mosques...)",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = palette.goldAccent,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tools_search_input"),
          )
        }

        // Category filter row
        item(key = "tools_category_filters", contentType = "filters") {
          val categories = remember { ToolCategory.entries }
          LazyRow(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tools_category_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(categories, key = { it.key }) { cat ->
              val isSelected = selectedCategory == cat
              FilterChip(
                selected = isSelected,
                onClick = { selectedCategory = cat },
                label = {
                  Text(
                    text = categoryLabel(cat, isAr),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = palette.goldAccent.copy(alpha = 0.18f),
                  selectedLabelColor = palette.goldAccent,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = isSelected,
                  selectedBorderColor = palette.goldAccent.copy(alpha = 0.7f),
                  borderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("tools_filter_${cat.key}"),
              )
            }
          }
        }

        if (filteredTools.isEmpty()) {
          item(key = "tools_empty", contentType = "empty") {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 32.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Search,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(34.dp),
                )
                Text(
                  text = if (isAr) "لا توجد نتائج مطابقة للبحث" else "No matching tools found",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = if (isAr) "جرّب كلمة أخرى أو امسح البحث لعرض جميع المميزات" else "Try another keyword or clear search to view all tools",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          visibleCategories.forEach { cat ->
            val itemsInCat = filteredTools.filter { it.category == cat }
            if (itemsInCat.isNotEmpty()) {
              item(key = "section_header_${cat.key}", contentType = "section_header") {
                ToolsSectionHeader(
                  title = categorySectionTitle(cat, isAr),
                  count = itemsInCat.size,
                  accentColor = categoryAccent(cat, goldTint, primaryTint, tertiaryTint, secondaryTint),
                )
              }
              val rows = itemsInCat.chunked(columnCount)
              items(
                items = rows,
                key = { row -> "row_${cat.key}_${row.first().id}" },
                contentType = { "tool_grid_row" },
              ) { rowItems ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  rowItems.forEach { item ->
                    ToolFeatureCard(
                      item = item,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  repeat(columnCount - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        item(key = "tools_bottom_spacer", contentType = "spacer") {
          Spacer(Modifier.height(16.dp))
        }
      }

      TahaScrollToTopButton(
        visible = showScrollToTop,
        onClick = { scrollScope.launch { listState.animateScrollToItem(0) } },
        contentDescription = strings.navTools,
        testTag = "tools_scroll_top_button",
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp),
      )
    }
  }

  // Local Modal Bottom Sheets triggered from the Tools Hub
  if (showVoicesSheet) {
    val activeDefaultSound = uiState.settings.reminderConfigs[PrayerName.FAJR]?.sound ?: AdhanSound.NASSER_QATAMI
    PrayerVoicesStudioSheet(
      activeDefaultSound = activeDefaultSound,
      onApplyToAll = { sound ->
        onApplySoundToAll(sound, "${strings.voicesAppliedAll}: ${strings.soundLabel(sound)}")
        showVoicesSheet = false
      },
      onDismiss = { showVoicesSheet = false },
    )
  }

  if (showZakatCalculator) {
    ZakatCalculatorBottomSheet(
      language = lang,
      onDismiss = { showZakatCalculator = false },
    )
  }

  if (showAsmaUlHusna) {
    AsmaUlHusnaBottomSheet(
      language = lang,
      onDismiss = { showAsmaUlHusna = false },
    )
  }

  if (showImsakiyah) {
    val liveCountdown = countdownTextFlow?.collectAsStateWithLifecycle()?.value ?: uiState.countdownText
    RamadanImsakiyahBottomSheet(
      settings = uiState.settings,
      nightMilestones = uiState.nightMilestones,
      nextPrayer = uiState.nextPrayer,
      countdownText = liveCountdown,
      currentHijriDate = uiState.currentHijriDate,
      onDismiss = { showImsakiyah = false },
    )
  }

  if (showHajjUmrah) {
    HajjUmrahGuideBottomSheet(
      language = lang,
      onDismiss = { showHajjUmrah = false },
    )
  }

  if (showMosqueDirectory) {
    MosqueDirectoryBottomSheet(
      mosques = uiState.savedMosques,
      language = lang,
      onSaveMosque = onSaveMosque,
      onDeleteMosque = onDeleteMosque,
      onFindNearbyOnMap = {
        showMosqueDirectory = false
        onFindNearbyMosques()
      },
      onDismiss = { showMosqueDirectory = false },
    )
  }

  if (showGreetingStudio) {
    GreetingCardStudioBottomSheet(
      language = lang,
      defaultSenderName = senderName,
      onCardShared = onNotifyStatus,
      onDismiss = { showGreetingStudio = false },
    )
  }
}

@Composable
private fun ToolsHubHeroHeader(
  title: String,
  subtitle: String,
  countBadge: String,
) {
  val palette = LocalTahaPaletteColors.current
  val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
  val primaryColor = MaterialTheme.colorScheme.primary
  val containerBrush = remember(isLight, palette, primaryColor) {
    if (isLight) {
      Brush.linearGradient(
        colors = listOf(
          palette.goldAccent.copy(alpha = 0.14f),
          primaryColor.copy(alpha = 0.08f),
        )
      )
    } else {
      Brush.linearGradient(
        colors = listOf(
          palette.heroGradient.first().copy(alpha = 0.95f),
          palette.heroGradient.last().copy(alpha = 0.92f),
        )
      )
    }
  }
  val titleColor = if (isLight) MaterialTheme.colorScheme.onSurface else Color(0xFFFAF7F2)
  val subtitleColor = if (isLight) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFD6CEC2)

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = if (isLight) 0.35f else 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("tools_hub_hero_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(containerBrush)
        .padding(horizontal = 18.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(palette.goldAccent.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.GridView,
          contentDescription = title,
          tint = palette.goldAccent,
          modifier = Modifier.size(26.dp),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = CircleShape,
            color = palette.goldAccent.copy(alpha = 0.18f),
            border = BorderStroke(0.8.dp, palette.goldAccent.copy(alpha = 0.5f)),
          ) {
            Text(
              text = countBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = palette.goldAccent,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = subtitleColor,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun ToolsSectionHeader(
  title: String,
  count: Int,
  accentColor: Color,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp, bottom = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(width = 4.dp, height = 18.dp)
          .clip(CircleShape)
          .background(accentColor),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }
    Surface(
      shape = CircleShape,
      color = accentColor.copy(alpha = 0.14f),
    ) {
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = accentColor,
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
      )
    }
  }
}

@Composable
private fun ToolFeatureCard(
  item: ToolTileItem,
  modifier: Modifier = Modifier,
) {
  val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
  val borderColor = if (isLight) {
    MaterialTheme.colorScheme.outlineVariant
  } else {
    item.accentTint.copy(alpha = 0.24f)
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = 1.dp,
    modifier = modifier
      .heightIn(min = 104.dp)
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = item.onClick)
      .testTag(item.testTag),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(item.accentTint.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = item.accentTint,
            modifier = Modifier.size(22.dp),
          )
        }

        if (!item.badge.isNullOrBlank()) {
          Surface(
            shape = CircleShape,
            color = item.accentTint.copy(alpha = 0.16f),
            border = BorderStroke(0.6.dp, item.accentTint.copy(alpha = 0.45f)),
          ) {
            Text(
              text = item.badge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = item.accentTint,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .widthIn(max = 86.dp)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = item.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private fun categoryLabel(category: ToolCategory, isAr: Boolean): String = when (category) {
  ToolCategory.ALL -> if (isAr) "الكل" else "All"
  ToolCategory.WORSHIP -> if (isAr) "العبادات" else "Worship"
  ToolCategory.KNOWLEDGE -> if (isAr) "المعرفة" else "Knowledge"
  ToolCategory.SERVICES -> if (isAr) "الخدمات" else "Services"
  ToolCategory.DEVICE -> if (isAr) "التخصيص" else "Device"
}

private fun categorySectionTitle(category: ToolCategory, isAr: Boolean): String = when (category) {
  ToolCategory.ALL -> if (isAr) "جميع الأدوات" else "All Tools"
  ToolCategory.WORSHIP -> if (isAr) "العبادات والأذكار" else "Worship & Remembrance"
  ToolCategory.KNOWLEDGE -> if (isAr) "المعرفة والقرآن" else "Knowledge & Guides"
  ToolCategory.SERVICES -> if (isAr) "الخدمات والمواقيت" else "Services & Schedules"
  ToolCategory.DEVICE -> if (isAr) "التخصيص والجهاز" else "Customization & Device"
}

private fun categoryAccent(
  category: ToolCategory,
  goldTint: Color,
  primaryTint: Color,
  tertiaryTint: Color,
  secondaryTint: Color,
): Color = when (category) {
  ToolCategory.ALL, ToolCategory.WORSHIP -> goldTint
  ToolCategory.KNOWLEDGE -> primaryTint
  ToolCategory.SERVICES -> tertiaryTint
  ToolCategory.DEVICE -> secondaryTint
}
