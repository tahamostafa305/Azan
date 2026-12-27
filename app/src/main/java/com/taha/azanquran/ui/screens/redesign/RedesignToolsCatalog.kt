package com.taha.azanquran.ui.screens.redesign

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

enum class RedesignToolCategory(
  val key: String,
  val labelAr: String,
  val labelEn: String,
) {
  ALL("all", "الكل", "All"),
  WORSHIP("worship", "عبادة", "Worship"),
  KNOWLEDGE("knowledge", "علم", "Knowledge"),
  SERVICES("services", "خدمات", "Services"),
  DEVICE("device", "جهاز", "Device"),
  ;

  fun localizedLabel(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

enum class RedesignToolDestination {
  TASBEEH,
  PERSONAL_DUAS,
  QADA,
  IMSAKIYAH,
  PROFILE,
  QURAN_RADIO,
  ASMA,
  HADITH,
  WUDU_GUIDE,
  HAJJ_UMRAH,
  MOSQUE_FINDER,
  HALAL_FINDER,
  MOSQUE_DIRECTORY,
  ZAKAT,
  MONTHLY_CALENDAR,
  OFFLINE,
  GREETING_CARDS,
  VOICES,
  WIDGET,
  OPTIMIZATION_GUIDE,
  METHOD,
  LANGUAGE,
  THEME,
}

@Immutable
data class RedesignToolItem(
  val id: String,
  val titleAr: String,
  val subtitleAr: String,
  val icon: ImageVector,
  val category: RedesignToolCategory = RedesignToolCategory.WORSHIP,
  val badge: String? = null,
  val destination: RedesignToolDestination = RedesignToolDestination.TASBEEH,
  val testTag: String = "redesign_tool_$id",
  val titleEn: String = titleAr,
  val subtitleEn: String = subtitleAr,
) {
  fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
  fun localizedSubtitle(isArabic: Boolean): String = if (isArabic) subtitleAr else subtitleEn
}

/**
 * Single source of truth for all 23 tools inside the redesign Tools hub.
 * Qibla lives as a dedicated bottom-dock tab (RedesignDockTab.QIBLA), so 23 cards + Qibla tab
 * matches all 23 classic hub tools plus the Worship Profile screen.
 */
object RedesignToolsCatalog {
  val sectionOrder: List<RedesignToolCategory> = listOf(
    RedesignToolCategory.WORSHIP,
    RedesignToolCategory.KNOWLEDGE,
    RedesignToolCategory.SERVICES,
    RedesignToolCategory.DEVICE,
  )

  val items: List<RedesignToolItem> = listOf(
    // 1. Worship (5)
    RedesignToolItem(
      id = "tasbeeh",
      titleAr = "المسبحة",
      subtitleAr = "عداد التسبيح والأذكار اليومية",
      icon = Icons.Outlined.Adjust,
      category = RedesignToolCategory.WORSHIP,
      destination = RedesignToolDestination.TASBEEH,
      titleEn = "Tasbeeh",
      subtitleEn = "Daily dhikr & tasbeeh counter",
    ),
    RedesignToolItem(
      id = "personal_duas",
      titleAr = "الأدعية الشخصية",
      subtitleAr = "احفظ ورتّب أدعيتك المفضلة",
      icon = Icons.Outlined.VolunteerActivism,
      category = RedesignToolCategory.WORSHIP,
      destination = RedesignToolDestination.PERSONAL_DUAS,
      titleEn = "Personal Duas",
      subtitleEn = "Save & organize your own duas",
    ),
    RedesignToolItem(
      id = "qada",
      titleAr = "متابعة القضاء",
      subtitleAr = "حساب ومتابعة الفوائت والصيام",
      icon = Icons.Outlined.History,
      category = RedesignToolCategory.WORSHIP,
      destination = RedesignToolDestination.QADA,
      titleEn = "Qada Tracker",
      subtitleEn = "Track missed prayers & fasts",
    ),
    RedesignToolItem(
      id = "imsakiyah",
      titleAr = "الإمساكية",
      subtitleAr = "مواعيد السحور والإفطار والليل",
      icon = Icons.Outlined.NightsStay,
      category = RedesignToolCategory.WORSHIP,
      destination = RedesignToolDestination.IMSAKIYAH,
      titleEn = "Ramadan Imsakiyah",
      subtitleEn = "Suhoor, Iftar & night times",
    ),
    RedesignToolItem(
      id = "profile",
      titleAr = "ملف العبادة",
      subtitleAr = "المتابعة اليومية وسجل الالتزام",
      icon = Icons.Outlined.Person,
      category = RedesignToolCategory.WORSHIP,
      destination = RedesignToolDestination.PROFILE,
      titleEn = "Worship Profile",
      subtitleEn = "Daily tracking & streaks",
    ),

    // 2. Knowledge (5)
    RedesignToolItem(
      id = "quran_radio",
      titleAr = "إذاعة القرآن",
      subtitleAr = "بث مباشر لتلاوات القراء",
      icon = Icons.Outlined.Radio,
      category = RedesignToolCategory.KNOWLEDGE,
      destination = RedesignToolDestination.QURAN_RADIO,
      titleEn = "Quran Radio",
      subtitleEn = "Live Quran radio recitations",
    ),
    RedesignToolItem(
      id = "asma",
      titleAr = "الأسماء الحسنى",
      subtitleAr = "أسماء الله الحسنى ومعانيها",
      icon = Icons.Outlined.AutoAwesome,
      category = RedesignToolCategory.KNOWLEDGE,
      badge = "99",
      destination = RedesignToolDestination.ASMA,
      titleEn = "99 Names of Allah",
      subtitleEn = "Names with meanings & reflections",
    ),
    RedesignToolItem(
      id = "hadith",
      titleAr = "مكتبة الحديث",
      subtitleAr = "رياض الصالحين والأذكار",
      icon = Icons.AutoMirrored.Outlined.MenuBook,
      category = RedesignToolCategory.KNOWLEDGE,
      badge = "40",
      destination = RedesignToolDestination.HADITH,
      titleEn = "Hadith Library",
      subtitleEn = "Riyad as-Salihin & Adhkar",
    ),
    RedesignToolItem(
      id = "wudu_guide",
      titleAr = "الوضوء والصلاة",
      subtitleAr = "دليل مبسّط خطوة بخطوة",
      icon = Icons.Outlined.School,
      category = RedesignToolCategory.KNOWLEDGE,
      destination = RedesignToolDestination.WUDU_GUIDE,
      titleEn = "Wudu & Prayer",
      subtitleEn = "Step-by-step illustrated guide",
    ),
    RedesignToolItem(
      id = "hajj_umrah",
      titleAr = "الحج والعمرة",
      subtitleAr = "دليل المناسك والأدعية المأثورة",
      icon = Icons.Outlined.Explore,
      category = RedesignToolCategory.KNOWLEDGE,
      destination = RedesignToolDestination.HAJJ_UMRAH,
      titleEn = "Hajj & Umrah",
      subtitleEn = "Rituals, steps & key supplications",
    ),

    // 3. Services (7)
    RedesignToolItem(
      id = "mosque_finder",
      titleAr = "المساجد القريبة",
      subtitleAr = "أقرب المساجد حولك على الخريطة",
      icon = Icons.Outlined.Mosque,
      category = RedesignToolCategory.SERVICES,
      destination = RedesignToolDestination.MOSQUE_FINDER,
      titleEn = "Nearby Mosques",
      subtitleEn = "Discover nearby mosques on map",
    ),
    RedesignToolItem(
      id = "halal_finder",
      titleAr = "مطاعم حلال",
      subtitleAr = "أقرب المطاعم والمتاجر الحلال",
      icon = Icons.Outlined.Restaurant,
      category = RedesignToolCategory.SERVICES,
      destination = RedesignToolDestination.HALAL_FINDER,
      titleEn = "Halal Food",
      subtitleEn = "Find nearby halal restaurants",
    ),
    RedesignToolItem(
      id = "mosque_directory",
      titleAr = "إقامة المساجد",
      subtitleAr = "حفظ مواقيت إقامة مسجدك",
      icon = Icons.Outlined.Mosque,
      category = RedesignToolCategory.SERVICES,
      destination = RedesignToolDestination.MOSQUE_DIRECTORY,
      titleEn = "Mosque Iqamah",
      subtitleEn = "Manage local mosque iqamah times",
    ),
    RedesignToolItem(
      id = "zakat",
      titleAr = "حاسبة الزكاة",
      subtitleAr = "حاسبة زكاة المال والذهب",
      icon = Icons.Outlined.Calculate,
      category = RedesignToolCategory.SERVICES,
      destination = RedesignToolDestination.ZAKAT,
      titleEn = "Zakat Calculator",
      subtitleEn = "Cash, gold & silver calculator",
    ),
    RedesignToolItem(
      id = "monthly_calendar",
      titleAr = "التقويم",
      subtitleAr = "جدول مواقيت الشهر بالكامل",
      icon = Icons.Outlined.DateRange,
      category = RedesignToolCategory.SERVICES,
      destination = RedesignToolDestination.MONTHLY_CALENDAR,
      titleEn = "Monthly Calendar",
      subtitleEn = "Full monthly prayer timetable",
    ),
    RedesignToolItem(
      id = "offline",
      titleAr = "وضع السفر",
      subtitleAr = "حفظ 30 يوماً للمدن دون إنترنت",
      icon = Icons.Outlined.FlightTakeoff,
      category = RedesignToolCategory.SERVICES,
      destination = RedesignToolDestination.OFFLINE,
      titleEn = "Offline Travel",
      subtitleEn = "Cache 30-day offline city times",
    ),
    RedesignToolItem(
      id = "greeting_cards",
      titleAr = "بطاقات التهنئة",
      subtitleAr = "تصميم ومشاركة بطاقات إسلامية",
      icon = Icons.Outlined.CardGiftcard,
      category = RedesignToolCategory.SERVICES,
      destination = RedesignToolDestination.GREETING_CARDS,
      titleEn = "Greeting Cards",
      subtitleEn = "Create & share Islamic cards",
    ),

    // 4. Device (6)
    RedesignToolItem(
      id = "voices",
      titleAr = "أصوات المؤذنين",
      subtitleAr = "معاينة واختيار أصوات المؤذنين",
      icon = Icons.Outlined.GraphicEq,
      category = RedesignToolCategory.DEVICE,
      destination = RedesignToolDestination.VOICES,
      titleEn = "Adhan Voices",
      subtitleEn = "Preview & choose Adhan voices",
    ),
    RedesignToolItem(
      id = "widget",
      titleAr = "إضافة الودجت",
      subtitleAr = "تثبيت المواقيت على الشاشة الرئيسية",
      icon = Icons.Outlined.Widgets,
      category = RedesignToolCategory.DEVICE,
      destination = RedesignToolDestination.WIDGET,
      titleEn = "Add Widget",
      subtitleEn = "Pin prayer times to home screen",
    ),
    RedesignToolItem(
      id = "optimization_guide",
      titleAr = "ضمان عمل الأذان",
      subtitleAr = "ضمان عمل الأذان في الخلفية",
      icon = Icons.Outlined.Shield,
      category = RedesignToolCategory.DEVICE,
      destination = RedesignToolDestination.OPTIMIZATION_GUIDE,
      titleEn = "Azan Reliability",
      subtitleEn = "Ensure reliable Adhan alerts",
    ),
    RedesignToolItem(
      id = "method",
      titleAr = "الإعدادات",
      subtitleAr = "ضبط طريقة الحساب والإعدادات",
      icon = Icons.Outlined.Settings,
      category = RedesignToolCategory.DEVICE,
      destination = RedesignToolDestination.METHOD,
      titleEn = "Settings",
      subtitleEn = "Calculation method & preferences",
    ),
    RedesignToolItem(
      id = "language",
      titleAr = "اللغة",
      subtitleAr = "تغيير لغة واجهة التطبيق",
      icon = Icons.Outlined.Language,
      category = RedesignToolCategory.DEVICE,
      destination = RedesignToolDestination.LANGUAGE,
      titleEn = "Language",
      subtitleEn = "Switch app display language",
    ),
    RedesignToolItem(
      id = "theme",
      titleAr = "المظهر",
      subtitleAr = "التبديل السريع بين الفاتح والداكن",
      icon = Icons.Outlined.Brightness4,
      category = RedesignToolCategory.DEVICE,
      destination = RedesignToolDestination.THEME,
      titleEn = "Appearance",
      subtitleEn = "Quickly toggle light & dark mode",
    ),
  )

  fun destinationFor(id: String): RedesignToolDestination? =
    items.firstOrNull { it.id == id }?.destination

  fun filterTools(
    tools: List<RedesignToolItem>,
    category: RedesignToolCategory,
    query: String,
  ): List<RedesignToolItem> {
    val normalizedQuery = query.trim()
    return tools.filter { item ->
      val categoryMatches = category == RedesignToolCategory.ALL || item.category == category
      val queryMatches = normalizedQuery.isEmpty() ||
        item.titleAr.contains(normalizedQuery, ignoreCase = true) ||
        item.subtitleAr.contains(normalizedQuery, ignoreCase = true) ||
        item.titleEn.contains(normalizedQuery, ignoreCase = true) ||
        item.subtitleEn.contains(normalizedQuery, ignoreCase = true) ||
        (item.badge?.contains(normalizedQuery, ignoreCase = true) == true)
      categoryMatches && queryMatches
    }
  }

  @Suppress("LongParameterList")
  fun withDynamicBadges(
    tools: List<RedesignToolItem>,
    qadaRemaining: Int,
    savedMosquesCount: Int,
    methodBadge: String,
    languageBadge: String,
    themeBadge: String,
  ): List<RedesignToolItem> = tools.map { item ->
    when (item.id) {
      "qada" -> item.copy(badge = if (qadaRemaining > 0) qadaRemaining.toString() else null)
      "mosque_directory" -> item.copy(badge = if (savedMosquesCount > 0) savedMosquesCount.toString() else null)
      "method" -> item.copy(badge = methodBadge.takeIf { it.isNotBlank() })
      "language" -> item.copy(badge = languageBadge.takeIf { it.isNotBlank() })
      "theme" -> item.copy(badge = themeBadge.takeIf { it.isNotBlank() })
      else -> item
    }
  }
}
