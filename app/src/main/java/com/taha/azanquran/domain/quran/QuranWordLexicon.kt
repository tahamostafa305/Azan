package com.taha.azanquran.domain.quran

data class QuranAyahScope(
  val surahNumber: Int,
  val ayahRange: IntRange? = null,
) {
  fun matches(surah: Int, ayah: Int?): Boolean {
    if (surah != surahNumber) return false
    val range = ayahRange ?: return true
    return ayah != null && ayah in range
  }
}

data class QuranWordEntry(
  val wordAr: String,
  val rootAr: String,
  val meaningAr: String,
  val meaningEn: String,
  val scopes: List<QuranAyahScope> = emptyList(),
)

enum class AsbabEntryKind {
  ASBAB_AL_NUZUL,
  VIRTUE_OR_CONTEXT,
}

data class AsbabAlNuzulEntry(
  val surahNumber: Int,
  val ayahNumber: Int,
  val titleAr: String,
  val titleEn: String,
  val narrativeAr: String,
  val narrativeEn: String,
  val sourceAr: String,
  val sourceEn: String,
  val kind: AsbabEntryKind = AsbabEntryKind.ASBAB_AL_NUZUL,
)

/**
 * Curated offline Quranic Gharib / key-vocabulary lexicon and Asbab al-Nuzul (Occasions of
 * Revelation) reference. Works 100% offline with diacritic-insensitive Arabic normalization
 * and optional surah/ayah scoping for polysemous words.
 */
object QuranWordLexicon {

  private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
  private val PUNCTUATION_REGEX = Regex("[﴿﴾()\\[\\].,،؛:؟!«»\"'\\u200C\\u200D\\u06DD\\u06DE]")

  fun normalizeArabicWord(raw: String): String {
    if (raw.isBlank()) return ""
    val stripped = raw
      .replace(DIACRITICS_REGEX, "")
      .replace(PUNCTUATION_REGEX, "")
      .trim()
    val sb = StringBuilder(stripped.length)
    for (ch in stripped) {
      val mapped = when (ch) {
        'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
        'ى', 'ئ' -> 'ي'
        'ؤ' -> 'و'
        'ة' -> 'ه'
        else -> ch
      }
      sb.append(mapped)
    }
    return sb.toString()
  }

  val allWordEntries: List<QuranWordEntry> = listOf(
    // Al-Fatihah & Core Divine Attributes
    QuranWordEntry("الرحمن", "ر ح م", "ذو الرحمة الواسعة الشاملة لجميع الخلق في الدنيا", "The Most Gracious whose mercy encompasses all creation"),
    QuranWordEntry("الرحيم", "ر ح م", "ذو الرحمة الخاصة بالمؤمنين في الدنيا والآخرة", "The Especially Merciful to the believers"),
    QuranWordEntry("العالمين", "ع ل م", "كل ما سوى الله من الخلق كالملائكة والإنس والجن", "All worlds and everything that exists besides Allah"),
    QuranWordEntry("الصراط", "ص ر ط", "الطريق الواضح المستقيم الذي لا اعوجاج فيه وهو الإسلام", "The clear, straight path of Islam"),
    QuranWordEntry("المغضوب", "غ ض ب", "الذين عرفوا الحق وتركوه عناداً واستكباراً", "Those who knew the truth yet willfully rejected it", scopes = listOf(QuranAyahScope(1, 7..7))),
    QuranWordEntry("الضالين", "ض ل ل", "التائهين عن طريق الحق بغير علم أو هدى", "Those who strayed from the right path out of ignorance", scopes = listOf(QuranAyahScope(1, 7..7))),
    QuranWordEntry("القيوم", "ق و م", "القائم بنفسه المقيم لغيره، لا يحتاج لأحد وكل شيء قائم بأمره", "The Self-Subsisting Sustainer of all existence"),
    QuranWordEntry("سنة", "و س ن", "نعاس خفيف يسبق النوم، والله منزه عنه", "Drowsiness or light slumber that precedes sleep", scopes = listOf(QuranAyahScope(2, 255..255))),
    QuranWordEntry("يؤوده", "أ و د", "يثقله ويشق عليه ويتعبه", "Burdens Him, tires Him, or causes Him fatigue", scopes = listOf(QuranAyahScope(2, 255..255))),
    QuranWordEntry(
      wordAr = "الكرسي",
      rootAr = "ك ر س",
      meaningAr = "روي عن ابن عباس: موضع القدمين، وقيل: علمه، وقيل: عرشه، وهو عظيم يسع السماوات والأرض",
      meaningEn = "Narrated from Ibn Abbas as the place of the two Feet (Footstool); also explained as His Knowledge or His Throne, immense and encompassing the heavens and the earth",
      scopes = listOf(QuranAyahScope(2, 255..255)),
    ),
    QuranWordEntry("الصمد", "ص م د", "السيد الكامل الذي تقصده الخلائق كلها في حوائجها وهو غني عنها", "The Eternal Refuge upon whom all creation depends", scopes = listOf(QuranAyahScope(112, 2..2))),
    QuranWordEntry("كفوا", "ك ف أ", "نظيراً ومثيلاً ومكافئاً له سبحانه", "Equivalent, equal, or comparable", scopes = listOf(QuranAyahScope(112, 4..4))),
    // Al-Baqarah & Guidance
    QuranWordEntry(
      wordAr = "ريب",
      rootAr = "ر ي ب",
      meaningAr = "شك وارتياب، فالقرآن حق لا شك فيه",
      meaningEn = "Doubt or suspicion",
      scopes = listOf(
        QuranAyahScope(2, 2..2),
        QuranAyahScope(2, 23..23),
        QuranAyahScope(10, 37..37),
        QuranAyahScope(32, 2..2),
      ),
    ),
    QuranWordEntry("المتقين", "و ق ي", "الذين يجعلون بينهم وبين عذاب الله وقاية بطاعته واجتناب معاصيه", "The God-conscious who shield themselves through obedience"),
    QuranWordEntry(
      wordAr = "الغيب",
      rootAr = "غ ي ب",
      meaningAr = "كل ما غاب عن الحواس وأخبر الله به كالملائكة والجنة والبعث",
      meaningEn = "The Unseen realm beyond human perception",
      scopes = listOf(
        QuranAyahScope(2, 3..3),
        QuranAyahScope(6, 59..59),
        QuranAyahScope(6, 73..73),
        QuranAyahScope(27, 65..65),
        QuranAyahScope(35, 38..38),
        QuranAyahScope(67, 12..12),
      ),
    ),
    QuranWordEntry("المفلحون", "ف ل ح", "الفائزون بما طلبوا والناجون مما رهبوا", "The truly successful who attain salvation"),
    QuranWordEntry(
      wordAr = "ختم",
      rootAr = "خ ت م",
      meaningAr = "طبع وأغلق على قلوبهم بسبب عنادهم فلا ينفذ إليها الإيمان",
      meaningEn = "Sealed shut so guidance does not enter",
      scopes = listOf(
        QuranAyahScope(2, 7..7),
        QuranAyahScope(45, 23..23),
      ),
    ),
    QuranWordEntry("غشاوة", "غ ش و", "غطاء وستار يحجب البصر عن رؤية الحق", "A veil or covering obstructing sight", scopes = listOf(QuranAyahScope(2, 7..7), QuranAyahScope(45, 23..23))),
    QuranWordEntry("صم", "ص م م", "لا يسمعون الحق سماع قبول وانتفاع", "Deaf to accepting the truth", scopes = listOf(QuranAyahScope(2, 18..18), QuranAyahScope(2, 171..171))),
    QuranWordEntry("بكم", "ب ك م", "خرس لا ينطقون بالحق", "Mute, unable or unwilling to speak the truth", scopes = listOf(QuranAyahScope(2, 18..18), QuranAyahScope(2, 171..171))),
    QuranWordEntry("عمي", "ع م ي", "لا يبصرون طريق الهداية", "Blind to the path of guidance", scopes = listOf(QuranAyahScope(2, 18..18), QuranAyahScope(2, 171..171))),
    QuranWordEntry("صيب", "ص و ب", "مطر غزير نازل من السحاب", "A heavy rainstorm pouring from the clouds", scopes = listOf(QuranAyahScope(2, 19..19))),
    QuranWordEntry("أندادا", "ن د د", "أمثالاً ونظراء يُعبدون من دون الله", "Rivals or equals set up alongside Allah"),
    QuranWordEntry(
      wordAr = "البر",
      rootAr = "ب ر ر",
      meaningAr = "اسم جامع لكل أنواع الخير والطاعات والصدق",
      meaningEn = "Comprehensive righteousness, piety, and goodness",
      scopes = listOf(
        QuranAyahScope(2, 44..44),
        QuranAyahScope(2, 177..177),
        QuranAyahScope(2, 189..189),
        QuranAyahScope(3, 92..92),
        QuranAyahScope(5, 2..2),
        QuranAyahScope(58, 9..9),
      ),
    ),
    QuranWordEntry("الطاغوت", "ط غ ي", "كل ما تجاوز به العبد حده من معبود أو متبوع أو مطاع من دون الله", "False deities or anything worshipped/obeyed in transgression against Allah"),
    QuranWordEntry("العروة", "ع ر و", "السبب الوثيق والمقبض المتين الذي يُتمسك به، والمراد الإسلام والتوحيد", "The firm handhold/bond of Tawhid and Islam", scopes = listOf(QuranAyahScope(2, 256..256), QuranAyahScope(31, 22..22))),
    QuranWordEntry("انفصام", "ف ص م", "انقطاع وانكسار", "Breaking, snapping, or severing", scopes = listOf(QuranAyahScope(2, 256..256))),
    QuranWordEntry("المشركين", "ش ر ك", "الذين يجعلون مع الله شريكاً في العبادة", "Those who associate partners with Allah"),
    QuranWordEntry("الفرقان", "ف ر ق", "ما يفرق به بين الحق والباطل، وهو من أسماء القرآن", "The Criterion distinguishing truth from falsehood"),
    QuranWordEntry("التقوى", "و ق ي", "اتقاء عذاب الله بطاعته واجتناب معصيته", "Guarding oneself against Allah's punishment through obedience and avoiding disobedience"),
    QuranWordEntry("السكينة", "س ك ن", "الطمأنينة والوقار والثبات الذي ينزله الله على قلوب المؤمنين", "Tranquility, serenity, and steadfastness sent down by Allah"),
    QuranWordEntry("الوسيلة", "و س ل", "القربة والطاعة التي يتقرب بها العبد إلى الله", "Means of nearness to Allah through righteous deeds", scopes = listOf(QuranAyahScope(5, 35..35), QuranAyahScope(17, 57..57))),
    // Al-Kahf, Al-Mulk, Yasin & Narratives
    QuranWordEntry("عوجا", "ع و ج", "ميلاً وانحرافاً وتناقضاً، فالقرآن مستقيم لا عوج فيه", "Crookedness, deviation, or contradiction", scopes = listOf(QuranAyahScope(18, 1..1))),
    QuranWordEntry("قيما", "ق و م", "مستقيماً معتدلاً قائماً بمصالح العباد", "Straight, upright, and sound", scopes = listOf(QuranAyahScope(18, 2..2))),
    QuranWordEntry("باخع", "ب خ ع", "مهلك نفسك غماً وحزناً على إعراضهم", "Consuming or destroying oneself with grief", scopes = listOf(QuranAyahScope(18, 6..6), QuranAyahScope(26, 3..3))),
    QuranWordEntry(
      wordAr = "الرقيم",
      rootAr = "ر ق م",
      meaningAr = "قيل: اللوح المكتوب، وقيل اسم الوادي أو الجبل أو القرية، وتوقف ابن عباس في معناه",
      meaningEn = "Variously explained as an inscribed tablet, or the name of the valley, mountain, or village; Ibn Abbas withheld specifying its meaning",
      scopes = listOf(QuranAyahScope(18, 9..9)),
    ),
    QuranWordEntry("شططا", "ش ط ط", "قولاً جائراً بعيداً عن الحق والعدل", "An outrageous, extravagant falsehood far from truth", scopes = listOf(QuranAyahScope(18, 14..14), QuranAyahScope(72, 4..4))),
    QuranWordEntry("مرفقا", "ر ف ق", "ما يُرتفق ويُنتفع به في المعيشة", "Ease, comfort, and helpful provision", scopes = listOf(QuranAyahScope(18, 16..16))),
    QuranWordEntry("تبارك", "ب ر ك", "تعالى وتعاظم وكثرت بركاته وخيراته سبحانه", "Blessed, exalted, and abounding in goodness"),
    QuranWordEntry("تفاوت", "ف و ت", "خلل وتباين واضطراب في خلق السماوات", "Inconsistency, flaw, or disproportion", scopes = listOf(QuranAyahScope(67, 3..3))),
    QuranWordEntry("فطور", "ف ط ر", "شقوق وصدوع وخلل", "Cracks, rifts, or fissures", scopes = listOf(QuranAyahScope(67, 3..3))),
    QuranWordEntry("خاسئا", "خ س أ", "ذليلاً مبعداً عاجزاً عن إيجاد عيب", "Humbled, thwarted, unable to find any flaw", scopes = listOf(QuranAyahScope(67, 4..4))),
    QuranWordEntry("حسير", "ح س ر", "كليل متعب منقطع القوة", "Exhausted and fatigued", scopes = listOf(QuranAyahScope(67, 4..4))),
    QuranWordEntry("ذلولا", "ذ ل ل", "سهلة ممهدة منقادة للمشي والزراعة والسكن", "Subservient, manageable, and easy to traverse", scopes = listOf(QuranAyahScope(67, 15..15))),
    QuranWordEntry("مناكبها", "ن ك ب", "نواحيها وجوانبها وطرقها", "Its paths, slopes, and vast regions", scopes = listOf(QuranAyahScope(67, 15..15))),
    QuranWordEntry("غورا", "غ و ر", "غائراً ذاهباً في أعماق الأرض لا يُقدر على استخراجه", "Sunk deep underground beyond reach", scopes = listOf(QuranAyahScope(18, 41..41), QuranAyahScope(67, 30..30))),
    QuranWordEntry("معين", "ع ي ن", "ماء جارٍ ظاهر سهل التناول", "Flowing, accessible spring water", scopes = listOf(QuranAyahScope(23, 50..50), QuranAyahScope(67, 30..30))),
    // Juz Amma & Daily Surahs
    QuranWordEntry("الفلق", "ف ل ق", "الصبح الذي ينفلق عنه ظلام الليل", "The daybreak splitting open the darkness", scopes = listOf(QuranAyahScope(113, 1..1))),
    QuranWordEntry("غاسق", "غ س ق", "الليل إذا أظلم واشتد سواده", "The encroaching darkness of night", scopes = listOf(QuranAyahScope(113, 3..3))),
    QuranWordEntry("وقب", "و ق ب", "دخل وانتشر ظلامه في كل مكان", "Settles in and spreads completely", scopes = listOf(QuranAyahScope(113, 3..3))),
    QuranWordEntry("النفاثات", "ن ف ث", "السواحر اللاتي ينفخن في العقد بالسحر", "Blowers of incantations upon knots", scopes = listOf(QuranAyahScope(113, 4..4))),
    QuranWordEntry("العقد", "ع ق د", "الخيوط المعقودة التي يُسحر بها", "Tied knots used in sorcery", scopes = listOf(QuranAyahScope(113, 4..4))),
    QuranWordEntry("الوسواس", "و س و س", "الشيطان الذي يلقي حديث السوء في الصدور خفية", "The stealthy whisperer of evil", scopes = listOf(QuranAyahScope(114, 4..4))),
    QuranWordEntry("الخناس", "خ ن س", "الذي يتأخر وينقبض ويختفي عند ذكر الله", "The one who retreats and shrinks back when Allah is remembered", scopes = listOf(QuranAyahScope(114, 4..4))),
    QuranWordEntry("الكوثر", "ك ث ر", "الخير الكثير، ومنه نهر الكوثر في الجنة", "Abundant goodness and the river of Al-Kawthar in Paradise", scopes = listOf(QuranAyahScope(108, 1..1))),
    QuranWordEntry("الأبتر", "ب ت ر", "المنقطع الأثر والذكر والخير", "Cut off from legacy, memory, and blessing", scopes = listOf(QuranAyahScope(108, 3..3))),
    QuranWordEntry("مسد", "م س د", "حبل مفتول خشن من ليف", "Twisted coarse palm-fiber rope", scopes = listOf(QuranAyahScope(111, 5..5))),
    QuranWordEntry("الضحى", "ض ح و", "أول النهار عند ارتفاع الشمس وانتشار ضوئها", "The bright morning light after sunrise", scopes = listOf(QuranAyahScope(79, 29..29), QuranAyahScope(79, 46..46), QuranAyahScope(91, 1..1), QuranAyahScope(93, 1..1))),
    QuranWordEntry("سجى", "س ج و", "سكن واشتد ظلامه وهدأ فيه الخلق", "Grows still, calm, and dark", scopes = listOf(QuranAyahScope(93, 2..2))),
    QuranWordEntry("قلى", "ق ل ي", "أبغض وهجر، والله لم يبغض نبيه ﷺ", "Became displeased with or forsook", scopes = listOf(QuranAyahScope(93, 3..3))),
    QuranWordEntry("عائلا", "ع ي ل", "فقيراً ذا عيال فأغناه الله", "Poor and in need", scopes = listOf(QuranAyahScope(93, 8..8))),
    QuranWordEntry("تنهر", "ن ه ر", "تزجر وتقهر", "Repel harshly or scold", scopes = listOf(QuranAyahScope(93, 10..10))),
    QuranWordEntry("وزرك", "و ز ر", "الحمل الثقيل الذي يشق على الظهر", "Heavy burden weighing down the back", scopes = listOf(QuranAyahScope(94, 2..2))),
    QuranWordEntry("أنقض", "ن ق ض", "أثقل الظهر حتى كاد يسمع له صوت من ثقله", "Weighed heavily upon, nearly cracking", scopes = listOf(QuranAyahScope(94, 3..3))),
    QuranWordEntry("فانصب", "ن ص ب", "فاجتهد واتعب نفسك في العبادة والدعاء", "Strive diligently in worship and devotion", scopes = listOf(QuranAyahScope(94, 7..7))),
    QuranWordEntry("القدر", "ق د ر", "الشرف والعظمة والتقدير السنوي للأرزاق والآجال", "Decree, honor, and majesty", scopes = listOf(QuranAyahScope(97, 1..3))),
    QuranWordEntry("تضليل", "ض ل ل", "ضياع وخسارة وإبطال لكيدهم", "Ruin, astray, and complete futility", scopes = listOf(QuranAyahScope(105, 2..2))),
    QuranWordEntry("أبابيل", "مختلف فيه", "جماعات متتابعة متفرقة من الطير", "Flocks upon flocks in succession", scopes = listOf(QuranAyahScope(105, 3..3))),
    QuranWordEntry("سجيل", "س ج ل", "طين متحجر محرق كالحجارة", "Baked, petrified clay stones", scopes = listOf(QuranAyahScope(11, 82..82), QuranAyahScope(15, 74..74), QuranAyahScope(105, 4..4))),
    QuranWordEntry("عصف", "ع ص ف", "ورق الزرع اليابس المتفتت", "Chewed-up, withered straw or husks", scopes = listOf(QuranAyahScope(105, 5..5))),
    QuranWordEntry("إيلاف", "أ ل ف", "ألفة قريش واعتيادهم رحلتي الشتاء والصيف بأمن", "Accustomed security and familiarity", scopes = listOf(QuranAyahScope(106, 1..2))),
    QuranWordEntry("الماعون", "م ع ن", "ما يتعاطاه الناس بينهم من منافع بسيطة كالإناء والملح والماء", "small household items and everyday needs lent to others", scopes = listOf(QuranAyahScope(107, 7..7))),
    QuranWordEntry("القارعة", "ق ر ع", "الساعة التي تقرع القلوب بأهوالها", "The Striking Calamity that jolts hearts", scopes = listOf(QuranAyahScope(101, 1..3))),
    QuranWordEntry("العهن", "ع ه ن", "الصوف المصبوغ بألوان مختلفة", "Carded, dyed wool", scopes = listOf(QuranAyahScope(70, 9..9), QuranAyahScope(101, 5..5))),
    QuranWordEntry("المنفوش", "ن ف ش", "المتفرق المتطاير لخفته", "Fluffed and scattered apart", scopes = listOf(QuranAyahScope(101, 5..5))),
    QuranWordEntry("هاوية", "ه و ي", "اسم من أسماء جهنم يهوي فيها أصحابها على رؤوسهم", "The Abyss of Hellfire", scopes = listOf(QuranAyahScope(101, 9..9))),
    QuranWordEntry("العصر", "ع ص ر", "الدهر والزمان الذي تقع فيه أعمال العباد", "Time, the passing age", scopes = listOf(QuranAyahScope(103, 1..1))),
    QuranWordEntry("خسر", "خ س ر", "نقصان وهلاك وخسارة في الدنيا والآخرة", "Loss and ruin", scopes = listOf(QuranAyahScope(103, 2..2))),
  )

  private val wordsByNormalized: Map<String, List<QuranWordEntry>> =
    allWordEntries.groupBy { normalizeArabicWord(it.wordAr) }

  private val commonPrefixes = listOf("وال", "فال", "بال", "كال", "لل", "ال", "و", "ف", "ب", "ل", "ك")

  private fun matchesContext(entry: QuranWordEntry, surahNumber: Int?, ayahNumber: Int?): Boolean {
    if (entry.scopes.isEmpty()) return true
    if (surahNumber == null) return false
    return entry.scopes.any { it.matches(surahNumber, ayahNumber) }
  }

  private fun resolveNormalized(key: String, surahNumber: Int?, ayahNumber: Int?): QuranWordEntry? {
    val candidates = wordsByNormalized[key] ?: return null
    return candidates.firstOrNull { matchesContext(it, surahNumber, ayahNumber) }
  }

  fun lookupWord(
    rawWord: String,
    surahNumber: Int? = null,
    ayahNumber: Int? = null,
  ): QuranWordEntry? {
    val norm = normalizeArabicWord(rawWord)
    if (norm.length < 2) return null
    resolveNormalized(norm, surahNumber, ayahNumber)?.let { return it }
    for (prefix in commonPrefixes) {
      if (norm.startsWith(prefix) && norm.length - prefix.length >= 2) {
        val candidate = norm.removePrefix(prefix)
        resolveNormalized(candidate, surahNumber, ayahNumber)?.let { return it }
        resolveNormalized("ال$candidate", surahNumber, ayahNumber)?.let { return it }
      }
    }
    return null
  }

  /**
   * Scans an Arabic Ayah string and returns distinct matching words in order of appearance,
   * honoring optional surah/ayah context scoping for polysemous words.
   */
  fun extractKnownWords(
    arabicAyahText: String,
    surahNumber: Int? = null,
    ayahNumber: Int? = null,
  ): List<Pair<String, QuranWordEntry>> {
    if (arabicAyahText.isBlank()) return emptyList()
    val seen = LinkedHashSet<String>()
    val results = mutableListOf<Pair<String, QuranWordEntry>>()
    arabicAyahText.split(Regex("\\s+")).forEach { rawToken ->
      val entry = lookupWord(rawToken, surahNumber, ayahNumber) ?: return@forEach
      val key = normalizeArabicWord(entry.wordAr)
      if (seen.add(key)) {
        val cleanDisplay = rawToken.replace(PUNCTUATION_REGEX, "").trim()
        results += (cleanDisplay.ifBlank { entry.wordAr } to entry)
      }
    }
    return results
  }

  val allAsbabEntries: List<AsbabAlNuzulEntry> = listOf(
    AsbabAlNuzulEntry(
      surahNumber = 1,
      ayahNumber = 1,
      titleAr = "مكان النزول وسياق سورة الفاتحة",
      titleEn = "Place of Revelation & Context of Al-Fatihah",
      narrativeAr = "سورة مكية، أُمّ الكتاب وفاتحته، افتُتحت بالبسملة.",
      narrativeEn = "A Makkan surah, the Mother and Opening of the Book, beginning with the Basmalah.",
      sourceAr = "تفسير ابن كثير",
      sourceEn = "Tafsir Ibn Kathir",
      kind = AsbabEntryKind.VIRTUE_OR_CONTEXT,
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 115,
      titleAr = "الصلاة على الراحلة أو عند اشتباه القبلة",
      titleEn = "Praying While Traveling or When Qibla Is Uncertain",
      narrativeAr = "نزلت في صلاة النافلة للمسافر على راحلته حيثما توجهت به، وقيل في صحابة صلوا في ليلة مظلمة فاجتهدوا في القبلة ثم تبين لهم الصباح فأنزل الله «فأينما تولوا فثم وجه الله».",
      narrativeEn = "Revealed regarding voluntary prayers while traveling on a mount regardless of direction, and also narrated about Companions who prayed in darkness after striving to face the Qibla.",
      sourceAr = "صحيح مسلم • سنن الترمذي",
      sourceEn = "Sahih Muslim • Jami' at-Tirmidhi",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 144,
      titleAr = "تحويل القبلة إلى المسجد الحرام",
      titleEn = "Changing the Qibla to Al-Masjid al-Haram",
      narrativeAr = "كان النبي ﷺ يصلي نحو بيت المقدس ستة عشر أو سبعة عشر شهراً وكان يقلب وجهه في السماء شوقاً لتحويل القبلة إلى الكعبة، فأنزل الله الأمر بالتوجه شطر المسجد الحرام.",
      narrativeEn = "After praying toward Jerusalem for 16–17 months, the Prophet ﷺ repeatedly looked up to the sky hoping for the Qibla to turn toward the Kaaba, so Allah revealed the command to face Al-Masjid al-Haram.",
      sourceAr = "صحيح البخاري • صحيح مسلم",
      sourceEn = "Sahih al-Bukhari • Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 186,
      titleAr = "سؤال بعض الصحابة: أقريب ربنا فنناجيه؟",
      titleEn = "Is Our Lord Near That We May Whisper to Him?",
      narrativeAr = "سأل بعض الصحابة النبي ﷺ: أقريب ربنا فنناجيه أم بعيد فنناديه؟ فنزلت الآية «وإذا سألك عبادي عني فإني قريب أجيب دعوة الداع إذا دعان».",
      narrativeEn = "Some Companions asked the Prophet ﷺ: 'Is our Lord near so we may whisper to Him, or far so we must call out loudly?' Then this verse was revealed: 'When My servants ask you about Me, indeed I am near.'",
      sourceAr = "تفسير الجلالين • تفسير ابن كثير",
      sourceEn = "Tafsir al-Jalalayn • Tafsir Ibn Kathir",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 255,
      titleAr = "فضل آية الكرسي (أعظم آية في كتاب الله)",
      titleEn = "Virtue of Ayat al-Kursi (The Greatest Ayah)",
      narrativeAr = "ثبت في صحيح مسلم عن أُبيّ بن كعب رضي الله عنه أن النبي ﷺ سأله عن أعظم آية في كتاب الله فأجاب بآية الكرسي فهنّأه النبي ﷺ على علمه.",
      narrativeEn = "Recorded in Sahih Muslim from Ubayy ibn Ka'b that the Prophet ﷺ asked him which Ayah in the Book of Allah is greatest; he answered Ayat al-Kursi, and the Prophet ﷺ affirmed his knowledge.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
      kind = AsbabEntryKind.VIRTUE_OR_CONTEXT,
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 256,
      titleAr = "لا إكراه في الدين",
      titleEn = "No Compulsion in Religion",
      narrativeAr = "روي في سنن أبي داود (2682): كانت المرأة المقلات (التي لا يعيش لها ولد) تنذر إن عاش ولدها أن تهوّده، فلما أُجليت بنو النضير كان فيهم أبناء من الأنصار فنزلت «لا إكراه في الدين». وقيل (عند الطبري والواحدي): نزلت في رجل من الأنصار يُقال له الحصين كان له ابنان تنصّرا فأراد إكراههما على الإسلام.",
      narrativeEn = "Narrated in Sunan Abi Dawud (2682): a woman whose children did not survive would vow that if a child lived she would raise him among the Jews; when Banu an-Nadir were expelled, some sons of the Ansar were among them, so this verse was revealed. It was also said (al-Tabari and al-Wahidi) that it was revealed about al-Husayn of the Ansar and his two sons.",
      sourceAr = "سنن أبي داود (2682) • وتفسير الطبري والواحدي",
      sourceEn = "Sunan Abi Dawud (2682) • Tafsir al-Tabari & al-Wahidi",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 285,
      titleAr = "خواتيم سورة البقرة والرحمة بالمؤمنين",
      titleEn = "The Concluding Verses of Surah Al-Baqarah",
      narrativeAr = "لما نزلت «وإن تبدوا ما في أنفسكم أو تخفوه يحاسبكم به الله» اشتد ذلك على الصحابة وجثوا على الركب، فأنزل الله التخفيف والرحمة في خواتيم سورة البقرة.",
      narrativeEn = "When 2:284 caused deep concern among the Companions regarding fleeting inner thoughts, Allah revealed these concluding verses granting relief and affirming that no soul is burdened beyond its capacity.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 3,
      ayahNumber = 190,
      titleAr = "التفكر في خلق السماوات والأرض",
      titleEn = "Reflecting on the Creation of Heavens & Earth",
      narrativeAr = "روي عن ابن عباس بإسناد ضعيف (الواحدي): سألت قريش اليهود والنصارى عن آيات موسى وعيسى ثم طلبت من النبي ﷺ أن يجعل الصفا ذهباً، فنزلت الآية.",
      narrativeEn = "Narrated from Ibn Abbas with a weak chain (al-Wahidi): Quraysh asked Jews and Christians about the signs of Moses and Jesus, then asked the Prophet ﷺ to turn Mount Safa into gold, and this verse was revealed.",
      sourceAr = "أسباب النزول للواحدي (عن ابن عباس بإسناد ضعيف)",
      sourceEn = "Al-Wahidi (from Ibn Abbas, weak chain)",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 4,
      ayahNumber = 58,
      titleAr = "رد مفتاح الكعبة إلى عثمان بن طلحة",
      titleEn = "Returning the Key of the Kaaba to Uthman ibn Talhah",
      narrativeAr = "ذكر الواحدي والجلالين أنها نزلت في مفتاح الكعبة وعثمان بن طلحة يوم الفتح، واختلفت الروايات في التفاصيل.",
      narrativeEn = "Al-Wahidi and Tafsir al-Jalalayn mention that it was revealed regarding the key of the Kaaba and Uthman ibn Talhah on the Conquest of Makkah, with narrations differing on details.",
      sourceAr = "أسباب النزول للواحدي • تفسير الجلالين",
      sourceEn = "Al-Wahidi • Tafsir al-Jalalayn",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 5,
      ayahNumber = 3,
      titleAr = "إكمال الدين يوم عرفة في حجة الوداع",
      titleEn = "Perfection of the Religion on the Day of Arafah",
      narrativeAr = "نزلت «اليوم أكملت لكم دينكم وأتممت عليكم نعمتي» عشية يوم عرفة وكان يوم جمعة في حجة الوداع سنة عشر من الهجرة.",
      narrativeEn = "The declaration 'This day I have perfected for you your religion' was revealed on the afternoon of the Day of Arafah (a Friday) during the Farewell Pilgrimage in 10 AH.",
      sourceAr = "صحيح البخاري • صحيح مسلم",
      sourceEn = "Sahih al-Bukhari • Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 8,
      ayahNumber = 1,
      titleAr = "تقسيم الغنائم يوم بدر",
      titleEn = "Distribution of Spoils After the Battle of Badr",
      narrativeAr = "نزلت بعد غزوة بدر حين اختلف الصحابة في الغنائم بين من قاتلوا ومن حرسوا النبي ﷺ، فأمرهم الله بالتقوى وإصلاح ذات البين وجعل الأنفال لله والرسول.",
      narrativeEn = "Revealed after Badr when Companions differed over the spoils; Allah commanded Taqwa, mending bonds, and placing the distribution under the authority of Allah and His Messenger.",
      sourceAr = "مسند أحمد • تفسير ابن كثير",
      sourceEn = "Musnad Ahmad • Ibn Kathir",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 9,
      ayahNumber = 118,
      titleAr = "توبة الثلاثة الذين خُلِّفوا في تبوك",
      titleEn = "Acceptance of Repentance of the Three After Tabuk",
      narrativeAr = "نزلت في قبول توبة كعب بن مالك ومرارة بن الربيع وهلال بن أمية رضي الله عنهم بعد أن صدقوا النبي ﷺ في تخلفهم عن غزوة تبوك ومكثوا خمسين ليلة.",
      narrativeEn = "Revealed accepting the sincere repentance of Ka'b ibn Malik, Murarah ibn ar-Rabi', and Hilal ibn Umayyah after fifty days of steadfast truthfulness following the Expedition of Tabuk.",
      sourceAr = "صحيح البخاري • صحيح مسلم",
      sourceEn = "Sahih al-Bukhari • Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 17,
      ayahNumber = 85,
      titleAr = "سؤال بعض اليهود عن الروح في المدينة",
      titleEn = "Questioning About the Nature of the Soul (Ruh)",
      narrativeAr = "سأل بعض اليهود النبي ﷺ عن الروح في المدينة، فنزلت الآية «قل الروح من أمر ربي وما أوتيتم من العلم إلا قليلا».",
      narrativeEn = "Some Jews in Madinah asked the Prophet ﷺ about the soul (Ruh), so Allah revealed: 'Say, the soul is of the affair of my Lord, and mankind has been given only little knowledge.'",
      sourceAr = "صحيح البخاري (4721) عن ابن مسعود",
      sourceEn = "Sahih al-Bukhari (4721) from Ibn Mas'ud",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 18,
      ayahNumber = 10,
      titleAr = "سؤال قريش عن الفتية أصحاب الكهف",
      titleEn = "Quraysh's Inquiry About the Youths of the Cave",
      narrativeAr = "أرسلت قريش النضر بن الحارث وعقبة بن أبي معيط إلى أحبار المدينة فأشاروا عليهم بسؤال النبي ﷺ عن فتية ذهبوا في الدهر الأول، فنزلت سورة الكهف بقصتهم.",
      narrativeEn = "Quraysh sent envoys to scholars in Madinah who advised testing the Prophet ﷺ by asking about the youths of ancient times; Surah Al-Kahf was revealed with their complete story.",
      sourceAr = "سيرة ابن هشام • تفسير ابن كثير",
      sourceEn = "Sirah Ibn Hisham • Ibn Kathir",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 18,
      ayahNumber = 28,
      titleAr = "الوصية بصحبة الفقراء الصالحين",
      titleEn = "Keeping Company with the Righteous Poor",
      narrativeAr = "جاء عيينة بن حصن والأقرع بن حابس وطلبا من النبي ﷺ إبعاد الفقراء من مجلسه مثل بلال وصهيب وعمار وخباب، فنزلت الآية (وحديث ابن ماجه 4127 مذكور في سياق الآية 6:52 أيضاً).",
      narrativeEn = "Uyaynah ibn Hisn and al-Aqra' ibn Habis came and asked the Prophet ﷺ to dismiss the poor Companions such as Bilal, Suhayb, Ammar, and Khabbab from his gathering, so this verse was revealed (Ibn Majah 4127 is also cited in the context of 6:52).",
      sourceAr = "سنن ابن ماجه (4127) • أسباب النزول للواحدي",
      sourceEn = "Sunan Ibn Majah (4127) • Al-Wahidi",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 33,
      ayahNumber = 35,
      titleAr = "سؤال أم سلمة عن ذكر النساء في القرآن",
      titleEn = "Umm Salamah's Question About Women in the Quran",
      narrativeAr = "قالت أم سلمة رضي الله عنها: يا رسول الله ما لنا لا نُذكر في القرآن كما يُذكر الرجال؟ فأنزل الله «إن المسلمين والمسلمات والمؤمنين والمؤمنات...».",
      narrativeEn = "Umm Salamah asked why women were not explicitly addressed like men; Allah then revealed this verse affirming equal spiritual reward for believing men and believing women.",
      sourceAr = "سنن الترمذي • مسند أحمد",
      sourceEn = "Jami' at-Tirmidhi • Musnad Ahmad",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 49,
      ayahNumber = 11,
      titleAr = "النهي عن التنابز بالألقاب المكروهة",
      titleEn = "Prohibition of Offensive Nicknames",
      narrativeAr = "نزلت في الألقاب التي كانت في الجاهلية؛ كان لكل رجل من بني سلمة اسمان أو ثلاثة، فكان النبي ﷺ يناديهم باسم يكرهه فنزلت الآية.",
      narrativeEn = "Revealed concerning pre-Islamic nicknames; men of Banu Salimah had two or three names, and when the Prophet ﷺ called one by a name he disliked, this verse was revealed.",
      sourceAr = "سنن أبي داود (4962) عن أبي جبيرة بن الضحاك",
      sourceEn = "Sunan Abi Dawud (4962) from Abu Jubayrah ibn ad-Dahhak",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 58,
      ayahNumber = 1,
      titleAr = "شكوى خولة بنت ثعلبة في الظهار",
      titleEn = "Khawlah bint Tha'labah's Plea",
      narrativeAr = "جاءت خولة بنت ثعلبة تشتكي إلى النبي ﷺ ظهار زوجها أوس بن الصامت وتدعو الله، فقالت عائشة رضي الله عنها: «سبحان الذي وسع سمعه كل شيء»، فنزل صدر سورة المجادلة.",
      narrativeEn = "Khawlah bint Tha'labah complained to the Prophet ﷺ regarding her husband's Zihar; Aishah said: 'Glory be to the One whose hearing encompasses everything,' and the opening of Surah Al-Mujadila was revealed.",
      sourceAr = "صحيح البخاري (تعليقاً) • سنن ابن ماجه",
      sourceEn = "Sahih al-Bukhari (ta'liq) • Sunan Ibn Majah",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 80,
      ayahNumber = 1,
      titleAr = "قصة عبد الله بن أم مكتوم رضي الله عنه",
      titleEn = "The Story of Abdullah ibn Umm Maktum",
      narrativeAr = "بينما كان النبي ﷺ يدعو بعض كبراء قريش أقبل الصحابي الأعمى عبد الله بن أم مكتوم يسأل عن العلم، فانشغل عنه النبي ﷺ أملاً في إسلام أولئك، فعاتبه الله برفق في سورة عبس.",
      narrativeEn = "While the Prophet ﷺ was speaking with Quraysh leaders hoping they would accept Islam, the blind Companion Abdullah ibn Umm Maktum came seeking guidance; Allah gently reminded him to prioritize the sincere seeker.",
      sourceAr = "سنن الترمذي • تفسير ابن كثير",
      sourceEn = "Jami' at-Tirmidhi • Ibn Kathir",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 93,
      ayahNumber = 1,
      titleAr = "سبب نزول سورة الضحى",
      titleEn = "Occasion of Revelation of Surah Ad-Duha",
      narrativeAr = "اشتكى النبي ﷺ فلم يقم الليل ليلة أو ليلتين، فجاءته امرأة (قيل: زوجة أبي لهب) فقالت: ما أرى شيطانك إلا قد تركك، فنزلت سورة الضحى «ما ودعك ربك وما قلى».",
      narrativeEn = "The Prophet ﷺ felt unwell and did not stand for night prayer for a night or two; a woman (said to be Abu Lahab's wife) came and said: 'I see your companion has forsaken you,' so Surah Ad-Duha was revealed.",
      sourceAr = "صحيح البخاري (4950) عن جندب",
      sourceEn = "Sahih al-Bukhari (4950) from Jundub",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 94,
      ayahNumber = 1,
      titleAr = "سياق سورة الشرح",
      titleEn = "Context of Surah Ash-Sharh",
      narrativeAr = "سورة مكية في تسلية النبي ﷺ وتثبيته وتذكيره بنعم الله عليه.",
      narrativeEn = "A Makkan surah comforting and reassuring the Prophet ﷺ and reminding him of Allah's favors upon him.",
      sourceAr = "تفسير الطبري • تفسير ابن كثير",
      sourceEn = "Tafsir al-Tabari • Ibn Kathir",
      kind = AsbabEntryKind.VIRTUE_OR_CONTEXT,
    ),
    AsbabAlNuzulEntry(
      surahNumber = 96,
      ayahNumber = 1,
      titleAr = "أول ما نزل من القرآن في غار حراء",
      titleEn = "The Very First Revelation in Cave Hira",
      narrativeAr = "نزل جبريل عليه السلام على النبي ﷺ وهو يتحنّث في غار حراء فقال له: «اقرأ»، فكانت الآيات الخمس الأولى من سورة العلق فاتحة الوحي القرآني.",
      narrativeEn = "Angel Jibril appeared to the Prophet ﷺ in Cave Hira commanding 'Read!', making the first five verses of Surah Al-Alaq the very beginning of Quranic revelation.",
      sourceAr = "صحيح البخاري • صحيح مسلم",
      sourceEn = "Sahih al-Bukhari • Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 97,
      ayahNumber = 1,
      titleAr = "فضل ليلة القدر على ألف شهر",
      titleEn = "Virtue of Laylat al-Qadr Over a Thousand Months",
      narrativeAr = "روي في الموطأ (بلاغاً) أن النبي ﷺ أُري أعمار الناس قبله فكأنه تقاصر أعمار أمته، فأُعطي ليلة القدر. وروى مجاهد (الواحدي) قصة رجل من بني إسرائيل لبس السلاح ألف شهر. والأسانيد في ذلك ضعيفة أو بلاغ.",
      narrativeEn = "Narrated in al-Muwatta (as a balagh report) that the Prophet ﷺ was shown the lifespans of earlier peoples and felt his Ummah's lifespans were short, so he was granted Laylat al-Qadr. Mujahid (al-Wahidi) also narrated the story of a man from Banu Isra'il who bore arms for a thousand months. These chains are weak or disconnected (balagh).",
      sourceAr = "موطأ مالك (بلاغاً) • أسباب النزول للواحدي (أسانيد ضعيفة أو بلاغ)",
      sourceEn = "Muwatta Malik (balagh) • Al-Wahidi (weak/balagh chains)",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 108,
      ayahNumber = 1,
      titleAr = "الرد على من عيّر النبي ﷺ بالأبتر",
      titleEn = "Refuting Those Who Called the Prophet ﷺ Cut Off",
      narrativeAr = "لما توفي ابن النبي ﷺ قال العاص بن وائل: قد انقطع نسله فهو أبتر، فأنزل الله سورة الكوثر مبشراً نبيه بالخير الكثير وأن مبغضه هو المنقطع الذكر.",
      narrativeEn = "When the Prophet's ﷺ son passed away and Al-'As ibn Wa'il mocked him as 'cut off' without legacy, Allah revealed Surah Al-Kawthar promising him abundant goodness and eternal honor.",
      sourceAr = "تفسير ابن كثير • أسباب النزول للواحدي",
      sourceEn = "Tafsir Ibn Kathir • Al-Wahidi",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 109,
      ayahNumber = 1,
      titleAr = "المفاصلة التامة في العقيدة",
      titleEn = "Rejecting Compromise in Worship",
      narrativeAr = "عرض نفر من صناديد قريش على النبي ﷺ أن يعبدوا إلهه سنة ويعبد آلهتهم سنة، فأنزل الله سورة الكافرون قاطعةً كل مساومة في التوحيد.",
      narrativeEn = "When Quraysh leaders proposed a compromise — worshipping Allah for a year if the Prophet ﷺ worshipped their idols for a year — Allah revealed Surah Al-Kafirun decisively rejecting any compromise in Tawhid.",
      sourceAr = "تفسير الطبري • تفسير ابن كثير",
      sourceEn = "Tafsir al-Tabari • Ibn Kathir",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 110,
      ayahNumber = 1,
      titleAr = "البشارة بفتح مكة ودخول الناس في دين الله",
      titleEn = "Glad Tidings of the Conquest of Makkah",
      narrativeAr = "نزلت سورة النصر مبشرةً بفتح مكة وإقبال الناس أفواجاً على الإسلام، وفهم ابن عباس رضي الله عنه أنها إشارة لقرب تمام الرسالة وأمر بالتسبيح والاستغفار.",
      narrativeEn = "Revealed heralding the Conquest of Makkah and people entering Islam in multitudes; Ibn Abbas understood it also signaled the nearing completion of the Prophet's ﷺ mission.",
      sourceAr = "صحيح البخاري",
      sourceEn = "Sahih al-Bukhari",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 111,
      ayahNumber = 1,
      titleAr = "إيذاء أبي لهب عند جبل الصفا",
      titleEn = "Abu Lahab's Hostility at Mount Safa",
      narrativeAr = "لما صعد النبي ﷺ جبل الصفا ودعا قريشاً إلى التوحيد قال عمه أبو لهب: تباً لك ألهذا جمعتنا؟ فأنزل الله «تبت يدا أبي لهب وتب».",
      narrativeEn = "When the Prophet ﷺ stood on Mount Safa calling Quraysh to monotheism, his uncle Abu Lahab exclaimed 'Perish you! Did you gather us for this?' Allah then revealed Surah Al-Masad.",
      sourceAr = "صحيح البخاري • صحيح مسلم",
      sourceEn = "Sahih al-Bukhari • Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 112,
      ayahNumber = 1,
      titleAr = "سؤال المشركين: انسب لنا ربك",
      titleEn = "Describe Your Lord's Lineage to Us",
      narrativeAr = "سأل المشركون النبي ﷺ: انسب لنا ربك (رواية أُبي بن كعب عند أحمد والترمذي، وفي سندها خلاف ومرسلها أصح عند الترمذي).",
      narrativeEn = "The polytheists asked the Prophet ﷺ: 'Describe the lineage of your Lord to us' (narrated via Ubayy ibn Ka'b in Ahmad and at-Tirmidhi; its chain is debated and at-Tirmidhi graded the mursal form stronger).",
      sourceAr = "مسند أحمد • سنن الترمذي (في سنده خلاف ومرسله أصح عند الترمذي)",
      sourceEn = "Musnad Ahmad • Jami' at-Tirmidhi (chain debated; mursal graded stronger by at-Tirmidhi)",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 113,
      ayahNumber = 1,
      titleAr = "المعوذتان والرقية من الشرور والحسد",
      titleEn = "Al-Mu'awwidhatan: Seeking Refuge from Evil & Envy",
      narrativeAr = "نزلت سورة الفلق مع سورة الناس لتعليم النبي ﷺ وأمته الاستعاذة بالله وحده من كل شر وسحر وحسد ووسواس، وكانتا أحب ما يتعوذ به ﷺ.",
      narrativeEn = "Revealed alongside Surah An-Nas to teach the Prophet ﷺ and believers to seek refuge solely in Allah from darkness, sorcery, envy, and harm.",
      sourceAr = "صحيح مسلم • سنن النسائي",
      sourceEn = "Sahih Muslim • Sunan an-Nasa'i",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 114,
      ayahNumber = 1,
      titleAr = "الاستعاذة برب الناس من الوسواس الخناس",
      titleEn = "Seeking Refuge in the Lord of Mankind",
      narrativeAr = "نزلت سورة الناس مع سورة الفلق (المعوذتين) حصناً للمؤمن من وساوس شياطين الجن والإنس، وأمر النبي ﷺ بقراءتهما دبر كل صلاة وعند النوم.",
      narrativeEn = "Revealed together with Surah Al-Falaq as a spiritual shield against the whispers of devils among jinn and mankind, recommended after every prayer and before sleep.",
      sourceAr = "صحيح مسلم • سنن أبي داود",
      sourceEn = "Sahih Muslim • Sunan Abi Dawud",
    ),
  )

  private val asbabByKey: Map<Pair<Int, Int>, AsbabAlNuzulEntry> =
    allAsbabEntries.associateBy { it.surahNumber to it.ayahNumber }

  fun asbabAlNuzulFor(surahNumber: Int, ayahNumber: Int): AsbabAlNuzulEntry? =
    asbabByKey[surahNumber to ayahNumber]
}
