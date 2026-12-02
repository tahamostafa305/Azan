package com.taha.azanquran.domain.quran

data class QuranWordEntry(
  val wordAr: String,
  val rootAr: String,
  val meaningAr: String,
  val meaningEn: String,
)

data class AsbabAlNuzulEntry(
  val surahNumber: Int,
  val ayahNumber: Int,
  val titleAr: String,
  val titleEn: String,
  val narrativeAr: String,
  val narrativeEn: String,
  val sourceAr: String,
  val sourceEn: String,
)

/**
 * Curated offline Quranic Gharib / key-vocabulary lexicon and Asbab al-Nuzul (Occasions of
 * Revelation) reference. Works 100% offline with diacritic-insensitive Arabic normalization.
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
    QuranWordEntry("المغضوب", "غ ض ب", "الذين عرفوا الحق وتركوه عناداً واستكباراً", "Those who knew the truth yet willfully rejected it"),
    QuranWordEntry("الضالين", "ض ل ل", "التائهين عن طريق الحق بغير علم أو هدى", "Those who strayed from the right path out of ignorance"),
    QuranWordEntry("القيوم", "ق و م", "القائم بنفسه المقيم لغيره، لا يحتاج لأحد وكل شيء قائم بأمره", "The Self-Subsisting Sustainer of all existence"),
    QuranWordEntry("سنة", "و س ن", "نعاس خفيف يسبق النوم، والله منزه عنه", "Drowsiness or light slumber that precedes sleep"),
    QuranWordEntry("يؤوده", "أ و د", "يثقله ويشق عليه ويتعبه", "Burdens Him, tires Him, or causes Him fatigue"),
    QuranWordEntry("الكرسي", "ك ر س", "موضع قدمي الرب جل جلاله، وهو مخلوق عظيم وسع السماوات والأرض", "The Footstool/Kursi of Allah, encompassing the heavens and the earth"),
    QuranWordEntry("الصمد", "ص م د", "السيد الكامل الذي تقصده الخلائق كلها في حوائجها وهو غني عنها", "The Eternal Refuge upon whom all creation depends"),
    QuranWordEntry("كفوا", "ك ف أ", "نظيراً ومثيلاً ومكافئاً له سبحانه", "Equivalent, equal, or comparable"),
    // Al-Baqarah & Guidance
    QuranWordEntry("ريب", "ر ي ب", "شك وارتياب، فالقرآن حق لا شك فيه", "Doubt or suspicion"),
    QuranWordEntry("المتقين", "و ق ي", "الذين يجعلون بينهم وبين عذاب الله وقاية بطاعته واجتناب معاصيه", "The God-conscious who shield themselves through obedience"),
    QuranWordEntry("الغيب", "غ ي ب", "كل ما غاب عن الحواس وأخبر الله به كالملائكة والجنة والبعث", "The Unseen realm beyond human perception"),
    QuranWordEntry("المفلحون", "ف ل ح", "الفائزون بما طلبوا والناجون مما رهبوا", "The truly successful who attain salvation"),
    QuranWordEntry("ختم", "خ ت م", "طبع وأغلق على قلوبهم بسبب عنادهم فلا ينفذ إليها الإيمان", "Sealed shut so guidance does not enter"),
    QuranWordEntry("غشاوة", "غ ش و", "غطاء وستار يحجب البصر عن رؤية الحق", "A veil or covering obstructing sight"),
    QuranWordEntry("صم", "ص م م", "لا يسمعون الحق سماع قبول وانتفاع", "Deaf to accepting the truth"),
    QuranWordEntry("بكم", "ب ك م", "خرس لا ينطقون بالحق", "Mute, unable or unwilling to speak the truth"),
    QuranWordEntry("عمي", "ع م ي", "لا يبصرون طريق الهداية", "Blind to the path of guidance"),
    QuranWordEntry("صيب", "ص و ب", "مطر غزير نازل من السحاب", "A heavy rainstorm pouring from the clouds"),
    QuranWordEntry("أندادا", "ن د د", "أمثالاً ونظراء يُعبدون من دون الله", "Rivals or equals set up alongside Allah"),
    QuranWordEntry("البر", "ب ر ر", "اسم جامع لكل أنواع الخير والطاعات والصدق", "Comprehensive righteousness, piety, and goodness"),
    QuranWordEntry("الطاغوت", "ط غ ي", "كل ما تجاوز به العبد حده من معبود أو متبوع أو مطاع من دون الله", "False deities or anything worshipped/obeyed in transgression against Allah"),
    QuranWordEntry("العروة", "ع ر و", "السبب الوثيق والمقبض المتين الذي يُتمسك به، والمراد الإسلام والتوحيد", "The firm handhold/bond of Tawhid and Islam"),
    QuranWordEntry("انفصام", "ف ص م", "انقطاع وانكسار", "Breaking, snapping, or severing"),
    QuranWordEntry("المشركين", "ش ر ك", "الذين يجعلون مع الله شريكاً في العبادة", "Those who associate partners with Allah"),
    QuranWordEntry("الفرقان", "ف ر ق", "ما يفرق به بين الحق والباطل، وهو من أسماء القرآن", "The Criterion distinguishing truth from falsehood"),
    QuranWordEntry("التقوى", "و ق ي", "الخوف من الجليل والعمل بالتنزيل والاستعداد ليوم الرحيل", "Mindfulness of Allah and protective righteousness"),
    QuranWordEntry("السكينة", "س ك ن", "الطمأنينة والوقار والثبات الذي ينزله الله على قلوب المؤمنين", "Tranquility, serenity, and steadfastness sent down by Allah"),
    QuranWordEntry("الوسيلة", "و س ل", "القربة والطاعة التي يتقرب بها العبد إلى الله", "Means of nearness to Allah through righteous deeds"),
    // Al-Kahf, Al-Mulk, Yasin & Narratives
    QuranWordEntry("عوجا", "ع و ج", "ميلاً وانحرافاً وتناقضاً، فالقرآن مستقيم لا عوج فيه", "Crookedness, deviation, or contradiction"),
    QuranWordEntry("قيما", "ق و م", "مستقيماً معتدلاً قائماً بمصالح العباد", "Straight, upright, and sound"),
    QuranWordEntry("باخع", "ب خ ع", "مهلك نفسك غماً وحزناً على إعراضهم", "Consuming or destroying oneself with grief"),
    QuranWordEntry("الرقيم", "ر ق م", "اللوح المكتوب فيه أسماء أصحاب الكهف وقصتهم", "The inscribed tablet bearing the names of the Companions of the Cave"),
    QuranWordEntry("شططا", "ش ط ط", "قولاً جائراً بعيداً عن الحق والعدل", "An outrageous, extravagant falsehood far from truth"),
    QuranWordEntry("مرفقا", "ر ف ق", "ما يُرتفق ويُنتفع به في المعيشة", "Ease, comfort, and helpful provision"),
    QuranWordEntry("تبارك", "ب ر ك", "تعالى وتعاظم وكثرت بركاته وخيراته سبحانه", "Blessed, exalted, and abounding in goodness"),
    QuranWordEntry("تفاوت", "ف و ت", "خلل وتباين واضطراب في خلق السماوات", "Inconsistency, flaw, or disproportion"),
    QuranWordEntry("فطور", "ف ط ر", "شقوق وصدوع وخلل", "Cracks, rifts, or fissures"),
    QuranWordEntry("خاسئا", "خ س أ", "ذليلاً مبعداً عاجزاً عن إيجاد عيب", "Humbled, thwarted, unable to find any flaw"),
    QuranWordEntry("حسير", "ح س ر", "كليل متعب منقطع القوة", "Exhausted and fatigued"),
    QuranWordEntry("ذلولا", "ذ ل ل", "سهلة ممهدة منقادة للمشي والزراعة والسكن", "Subservient, manageable, and easy to traverse"),
    QuranWordEntry("مناكبها", "ن ك ب", "نواحيها وجوانبها وطرقها", "Its paths, slopes, and vast regions"),
    QuranWordEntry("غورا", "غ و ر", "غائراً ذاهباً في أعماق الأرض لا يُقدر على استخراجه", "Sunk deep underground beyond reach"),
    QuranWordEntry("معين", "ع ي ن", "ماء جارٍ ظاهر سهل التناول", "Flowing, accessible spring water"),
    // Juz Amma & Daily Surahs
    QuranWordEntry("الفلق", "ف ل ق", "الصبح الذي ينفلق عنه ظلام الليل", "The daybreak splitting open the darkness"),
    QuranWordEntry("غاسق", "غ س ق", "الليل إذا أظلم واشتد سواده", "The encroaching darkness of night"),
    QuranWordEntry("وقب", "و ق ب", "دخل وانتشر ظلامه في كل مكان", "Settles in and spreads completely"),
    QuranWordEntry("النفاثات", "ن ف ث", "السواحر اللاتي ينفخن في العقد بالسحر", "Blowers of incantations upon knots"),
    QuranWordEntry("العقد", "ع ق د", "الخيوط المعقودة التي يُسحر بها", "Tied knots used in sorcery"),
    QuranWordEntry("الوسواس", "و س و س", "الشيطان الذي يلقي حديث السوء في الصدور خفية", "The stealthy whisperer of evil"),
    QuranWordEntry("الخناس", "خ ن س", "الذي يتأخر وينقبض ويختفي عند ذكر الله", "The one who retreats and shrinks back when Allah is remembered"),
    QuranWordEntry("الكوثر", "ك ث ر", "الخير الكثير، ومنه نهر الكوثر في الجنة", "Abundant goodness and the river of Al-Kawthar in Paradise"),
    QuranWordEntry("الأبتر", "ب ت ر", "المنقطع الأثر والذكر والخير", "Cut off from legacy, memory, and blessing"),
    QuranWordEntry("مسد", "م س د", "حبل مفتول خشن من ليف", "Twisted coarse palm-fiber rope"),
    QuranWordEntry("الضحى", "ض ح و", "أول النهار عند ارتفاع الشمس وانتشار ضوئها", "The bright morning light after sunrise"),
    QuranWordEntry("سجى", "س ج و", "سكن واشتد ظلامه وهدأ فيه الخلق", "Grows still, calm, and dark"),
    QuranWordEntry("قلى", "ق ل ي", "أبغض وهجر، والله لم يبغض نبيه ﷺ", "Became displeased with or forsook"),
    QuranWordEntry("عائلا", "ع ي ل", "فقيراً ذا عيال فأغناه الله", "Poor and in need"),
    QuranWordEntry("تنهار", "ن ه ر", "تزجر وتغلظ في القول", "Repel harshly or scold"),
    QuranWordEntry("وزرك", "و ز ر", "الحمل الثقيل الذي يشق على الظهر", "Heavy burden weighing down the back"),
    QuranWordEntry("أنقض", "ن ق ض", "أثقل الظهر حتى كاد يسمع له صوت من ثقله", "Weighed heavily upon, nearly cracking"),
    QuranWordEntry("فانصب", "ن ص ب", "فاجتهد واتعب نفسك في العبادة والدعاء", "Strive diligently in worship and devotion"),
    QuranWordEntry("القدر", "ق د ر", "الشرف والعظمة والتقدير السنوي للأرزاق والآجال", "Decree, honor, and majesty"),
    QuranWordEntry("تضليل", "ض ل ل", "ضياع وخسارة وإبطال لكيدهم", "Ruin, astray, and complete futility"),
    QuranWordEntry("أبابيل", "أ ب ل", "جماعات متتابعة متفرقة من الطير", "Flocks upon flocks in succession"),
    QuranWordEntry("سجيل", "س ج ل", "طين متحجر محرق كالحجارة", "Baked, petrified clay stones"),
    QuranWordEntry("عصف", "ع ص ف", "ورق الزرع اليابس المتفتت", "Chewed-up, withered straw or husks"),
    QuranWordEntry("إيلاف", "أ ل ف", "ألفة قريش واعتيادهم رحلتي الشتاء والصيف بأمن", "Accustomed security and familiarity"),
    QuranWordEntry("الماعون", "م ع ن", "ما يتعاطاه الناس بينهم من منافع بسيطة كالإناء والملح والماء", "Small everyday acts of kindness and neighborly assistance"),
    QuranWordEntry("القارعة", "ق ر ع", "الساعة التي تقرع القلوب بأهوالها", "The Striking Calamity that jolts hearts"),
    QuranWordEntry("العهن", "ع ه ن", "الصوف المصبوغ بألوان مختلفة", "Carded, dyed wool"),
    QuranWordEntry("المنفوش", "ن ف ش", "المتفرق المتطاير لخفته", "Fluffed and scattered apart"),
    QuranWordEntry("هاوية", "ه و ي", "اسم من أسماء جهنم يهوي فيها أصحابها على رؤوسهم", "The Abyss of Hellfire"),
    QuranWordEntry("العصر", "ع ص ر", "الدهر والزمان الذي تقع فيه أعمال العباد", "Time, the passing age"),
    QuranWordEntry("خسر", "خ س ر", "نقصان وهلاك وخسارة في الدنيا والآخرة", "Loss and ruin"),
  )

  private val wordsByNormalized: Map<String, QuranWordEntry> =
    allWordEntries.associateBy { normalizeArabicWord(it.wordAr) }

  private val commonPrefixes = listOf("وال", "فال", "بال", "كال", "لل", "ال", "و", "ف", "ب", "ل", "ك")

  fun lookupWord(rawWord: String): QuranWordEntry? {
    val norm = normalizeArabicWord(rawWord)
    if (norm.length < 2) return null
    wordsByNormalized[norm]?.let { return it }
    for (prefix in commonPrefixes) {
      if (norm.startsWith(prefix) && norm.length - prefix.length >= 2) {
        val candidate = norm.removePrefix(prefix)
        wordsByNormalized[candidate]?.let { return it }
        wordsByNormalized["ال$candidate"]?.let { return it }
      }
    }
    return null
  }

  /**
   * Scans an Arabic Ayah string and returns distinct matching words in order of appearance.
   */
  fun extractKnownWords(arabicAyahText: String): List<Pair<String, QuranWordEntry>> {
    if (arabicAyahText.isBlank()) return emptyList()
    val seen = LinkedHashSet<String>()
    val results = mutableListOf<Pair<String, QuranWordEntry>>()
    arabicAyahText.split(Regex("\\s+")).forEach { rawToken ->
      val entry = lookupWord(rawToken) ?: return@forEach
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
      titleAr = "نزول فاتحة الكتاب والسبع المثاني",
      titleEn = "Revelation of Al-Fatihah (The Opening)",
      narrativeAr = "أُنزلَت سورة الفاتحة بمكة كاملةً في أوائل البعثة لتكون أمَّ الكتاب وركناً في كل صلاة، وافتُتِحت بالبسملة تعليماً للأمة البدء باسم الله.",
      narrativeEn = "Revealed completely in Makkah early in the Prophethood as the Mother of the Book and the opening pillar of every prayer, beginning with the Basmalah.",
      sourceAr = "تفسير ابن كثير • أسباب النزول للواحدي",
      sourceEn = "Tafsir Ibn Kathir • Al-Wahidi",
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
      titleAr = "سؤال الأعرابي: أقريب ربنا فنناجيه؟",
      titleEn = "Is Our Lord Near That We May Whisper to Him?",
      narrativeAr = "جاء أعرابي إلى النبي ﷺ فقال: أقريب ربنا فنناجيه أم بعيد فنناديه؟ فسكت النبي ﷺ فأنزل الله «وإذا سألك عبادي عني فإني قريب أجيب دعوة الداع إذا دعان».",
      narrativeEn = "A Bedouin asked the Prophet ﷺ: 'Is our Lord near so we may whisper to Him, or far so we must call out loudly?' Allah then revealed: 'When My servants ask you about Me, indeed I am near.'",
      sourceAr = "تفسير الطبري • تفسير ابن كثير",
      sourceEn = "Tafsir al-Tabari • Ibn Kathir",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 255,
      titleAr = "أعظم آية في كتاب الله (آية الكرسي)",
      titleEn = "The Greatest Ayah in the Quran (Ayat al-Kursi)",
      narrativeAr = "نزلت في المدينة لتقرر كمال التوحيد وقيومية الله وعلمه المحيط، وقد سأل النبي ﷺ أُبيَّ بن كعب عن أعظم آية في كتاب الله فأجاب بآية الكرسي فهنّأه النبي ﷺ على علمه.",
      narrativeEn = "Revealed in Madinah establishing Allah's absolute oneness and sovereignty. The Prophet ﷺ confirmed to Ubayy ibn Ka'b that it is the greatest Ayah in the entire Book of Allah.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 2,
      ayahNumber = 256,
      titleAr = "لا إكراه في الدين",
      titleEn = "No Compulsion in Religion",
      narrativeAr = "نزلت في رجل من الأنصار يُقال له الحصين كان له ابنان تنصّرا قبل الإسلام، فأراد أن يكرههما على الإسلام، فأنزل الله «لا إكراه في الدين قد تبين الرشد من الغي».",
      narrativeEn = "Revealed concerning an Ansari father (Al-Husayn) whose two sons had embraced Christianity before Islam; when he wished to compel them to enter Islam, Allah revealed: 'There shall be no compulsion in religion.'",
      sourceAr = "سنن أبي داود • تفسير الطبري",
      sourceEn = "Sunan Abi Dawud • Tafsir al-Tabari",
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
      narrativeAr = "روي أن قريشاً سألت اليهود عن آيات موسى وعيسى ثم طلبوا من النبي ﷺ أن يجعل الصفا ذهباً، فنزلت الآية تدعوهم للتفكر في أعظم الآيات: خلق السماوات والأرض واختلاف الليل والنهار.",
      narrativeEn = "When Quraysh demanded miraculous material signs like turning Mount Safa into gold, this verse was revealed directing minds to the greatest signs: creation of the heavens, earth, and alternation of night and day.",
      sourceAr = "تفسير ابن كثير • أسباب النزول للواحدي",
      sourceEn = "Tafsir Ibn Kathir • Al-Wahidi",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 4,
      ayahNumber = 58,
      titleAr = "رد مفتاح الكعبة إلى عثمان بن طلحة",
      titleEn = "Returning the Key of the Kaaba to Uthman ibn Talhah",
      narrativeAr = "نزلت يوم فتح مكة حين أخذ النبي ﷺ مفتاح الكعبة من عثمان بن طلحة ثم أمره الله برد الأمانة إلى أهلها فأعاد المفتاح إليه وقال: «خذوها خالدة تالدة».",
      narrativeEn = "Revealed on the Conquest of Makkah when the Prophet ﷺ took the key of the Kaaba from Uthman ibn Talhah; Allah commanded returning trusts to their rightful holders, so he handed it back permanently.",
      sourceAr = "تفسير الطبري • تفسير ابن كثير",
      sourceEn = "Tafsir al-Tabari • Ibn Kathir",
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
      titleAr = "السؤال عن حقيقة الروح",
      titleEn = "Questioning About the Nature of the Soul (Ruh)",
      narrativeAr = "سألت قريش (وبعض أحبار اليهود) النبي ﷺ عن الروح امتحاناً له، فأنزل الله «قل الروح من أمر ربي وما أوتيتم من العلم إلا قليلا».",
      narrativeEn = "When asked about the nature of the soul (Ruh) as a test of prophethood, Allah revealed: 'Say, the soul is of the affair of my Lord, and mankind has been given only little knowledge.'",
      sourceAr = "صحيح البخاري • صحيح مسلم",
      sourceEn = "Sahih al-Bukhari • Sahih Muslim",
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
      narrativeAr = "طلب بعض أشراف قريش من النبي ﷺ إبعاد فقراء الصحابة مثل بلال وصهيب وسلمان ليجلسوا إليه، فأنزل الله الأمر بالصبر مع الذين يدعون ربهم بالغداة والعشي.",
      narrativeEn = "When Quraysh nobles asked the Prophet ﷺ to dismiss poor Companions such as Bilal, Suhayb, and Salman so they might sit with him, Allah commanded him to remain patiently with those who call upon their Lord morning and evening.",
      sourceAr = "تفسير الطبري • تفسير ابن كثير",
      sourceEn = "Tafsir al-Tabari • Ibn Kathir",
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
      titleAr = "النهي عن السخرية والتنابز بالألقاب",
      titleEn = "Prohibition of Mockery & Offensive Nicknames",
      narrativeAr = "نزلت في النهي عن استهزاء بعض الناس بضعفاء المسلمين وعن التعيير بالألقاب المكروهة التي كانت شائعة في الجاهلية.",
      narrativeEn = "Revealed forbidding believers from mocking one another or calling each other by demeaning nicknames inherited from pre-Islamic customs.",
      sourceAr = "سنن أبي داود • سنن الترمذي",
      sourceEn = "Sunan Abi Dawud • Jami' at-Tirmidhi",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 58,
      ayahNumber = 1,
      titleAr = "شكوى خولة بنت ثعلبة في الظهار",
      titleEn = "Khawlah bint Tha'labah's Plea",
      narrativeAr = "جاءت خولة بنت ثعلبة تشتكي إلى النبي ﷺ ظهار زوجها أوس بن الصامت وتدعو الله، فسمع الله قولها من فوق سبع سماوات وأنزل صدر سورة المجادلة.",
      narrativeEn = "Khawlah bint Tha'labah pleaded with the Prophet ﷺ regarding her husband's unjust oath of Zihar; Allah heard her plea from above the seven heavens and revealed the opening of Surah Al-Mujadila.",
      sourceAr = "صحيح البخاري (تعليقاً) • سنن أبي داود",
      sourceEn = "Sahih al-Bukhari • Sunan Abi Dawud",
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
      titleAr = "فتور الوحي وتسلية النبي ﷺ",
      titleEn = "Pause in Revelation & Reassurance to the Prophet ﷺ",
      narrativeAr = "انقطع الوحي عن النبي ﷺ أياماً فحزن وقالت امرأة من قريش: ما أرى شيطانك إلا قد تركك، فأنزل الله سورة الضحى «ما ودعك ربك وما قلى» تثبيتاً وتكريماً له ﷺ.",
      narrativeEn = "When revelation paused briefly and detractors claimed his Lord had forsaken him, Allah revealed Surah Ad-Duha reassuring the Prophet ﷺ: 'Your Lord has not taken leave of you, nor has He detested you.'",
      sourceAr = "صحيح البخاري • صحيح مسلم",
      sourceEn = "Sahih al-Bukhari • Sahih Muslim",
    ),
    AsbabAlNuzulEntry(
      surahNumber = 94,
      ayahNumber = 1,
      titleAr = "تسلية النبي ﷺ وتثبيته باليسرين",
      titleEn = "Comforting the Prophet ﷺ With Twin Ease",
      narrativeAr = "نزلت في مكة تسليةً للنبي ﷺ بعد أذى المشركين، مذكّرةً بنعمة شرح الصدر ورفع الذكر وبأن مع كل عسر يسرين.",
      narrativeEn = "Revealed in Makkah to uplift the Prophet ﷺ amid persecution, reminding him of the expansion of his chest, elevation of his mention, and the promise that with every hardship comes ease.",
      sourceAr = "تفسير الطبري • تفسير ابن كثير",
      sourceEn = "Tafsir al-Tabari • Ibn Kathir",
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
      narrativeAr = "أُريَ النبي ﷺ أعمار الأمم السابقة فتقاصر أعمار أمته عن بلوغ مثل أعمالهم، فأعطاه الله ليلة القدر خيراً من ألف شهر.",
      narrativeEn = "When the Prophet ﷺ saw the shorter lifespans of his Ummah compared to earlier nations, Allah gifted this Ummah Laylat al-Qadr — better than a thousand months of worship.",
      sourceAr = "موطأ مالك • تفسير ابن كثير",
      sourceEn = "Muwatta Malik • Ibn Kathir",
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
      narrativeAr = "قال المشركون للنبي ﷺ: يا محمد انسب لنا ربك! فأنزل الله سورة الإخلاص جامعةً لصفات التوحيد الخالص وتنزيه الله عن الشبيه والولد.",
      narrativeEn = "The polytheists asked the Prophet ﷺ: 'Describe the lineage of your Lord to us.' Allah revealed Surah Al-Ikhlas defining pure monotheism and His absolute uniqueness.",
      sourceAr = "سنن الترمذي • مسند أحمد",
      sourceEn = "Jami' at-Tirmidhi • Musnad Ahmad",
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
