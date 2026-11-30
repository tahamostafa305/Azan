package com.taha.azanquran.domain.quran

data class SajdahPosition(
  val index: Int,
  val surahNumber: Int,
  val ayahNumber: Int,
  val pageNumber: Int,
  val juzNumber: Int,
  val surahArabicName: String,
  val surahEnglishName: String,
  val arabicExcerpt: String,
  val isShukrOrDifference: Boolean = false,
)

data class KhatmDuaaSection(
  val id: Int,
  val arabicText: String,
  val englishMeaning: String,
)

object QuranSpecialData {

  const val TOTAL_SAJDAS = 15

  /**
   * Canonical 15 Sajdah Tilawah positions aligned 1:1 with bundled Uthmani Mushaf data.
   */
  val sajdahPositions: List<SajdahPosition> = listOf(
    SajdahPosition(
      index = 1,
      surahNumber = 7,
      ayahNumber = 206,
      pageNumber = 176,
      juzNumber = 9,
      surahArabicName = "سُورَةُ الأَعْرَافِ",
      surahEnglishName = "Al-A'raaf",
      arabicExcerpt = "إِنَّ ٱلَّذِينَ عِندَ رَبِّكَ لَا يَسْتَكْبِرُونَ عَنْ عِبَادَتِهِۦ وَيُسَبِّحُونَهُۥ وَلَهُۥ يَسْجُدُونَ ۩",
    ),
    SajdahPosition(
      index = 2,
      surahNumber = 13,
      ayahNumber = 15,
      pageNumber = 251,
      juzNumber = 13,
      surahArabicName = "سُورَةُ الرَّعْدِ",
      surahEnglishName = "Ar-Ra'd",
      arabicExcerpt = "وَلِلَّهِ يَسْجُدُ مَن فِى ٱلسَّمَٰوَٰتِ وَٱلْأَرْضِ طَوْعًا وَكَرْهًا ۩",
    ),
    SajdahPosition(
      index = 3,
      surahNumber = 16,
      ayahNumber = 50,
      pageNumber = 272,
      juzNumber = 14,
      surahArabicName = "سُورَةُ النَّحْلِ",
      surahEnglishName = "An-Nahl",
      arabicExcerpt = "يَخَافُونَ رَبَّهُم مِّن فَوْقِهِمْ وَيَفْعَلُونَ مَا يُؤْمَرُونَ ۩",
    ),
    SajdahPosition(
      index = 4,
      surahNumber = 17,
      ayahNumber = 109,
      pageNumber = 293,
      juzNumber = 15,
      surahArabicName = "سُورَةُ الإِسْرَاءِ",
      surahEnglishName = "Al-Israa",
      arabicExcerpt = "وَيَخِرُّونَ لِلْأَذْقَانِ يَبْكُونَ وَيَزِيدُهُمْ خُشُوعًا ۩",
    ),
    SajdahPosition(
      index = 5,
      surahNumber = 19,
      ayahNumber = 58,
      pageNumber = 309,
      juzNumber = 16,
      surahArabicName = "سُورَةُ مَرْيَمَ",
      surahEnglishName = "Maryam",
      arabicExcerpt = "إِذَا تُتْلَىٰ عَلَيْهِمْ ءَايَٰتُ ٱلرَّحْمَٰنِ خَرُّوا۟ سُجَّدًا وَبُكِيًّا ۩",
    ),
    SajdahPosition(
      index = 6,
      surahNumber = 22,
      ayahNumber = 18,
      pageNumber = 334,
      juzNumber = 17,
      surahArabicName = "سُورَةُ الحَجِّ",
      surahEnglishName = "Al-Hajj",
      arabicExcerpt = "أَلَمْ تَرَ أَنَّ ٱللَّهَ يَسْجُدُ لَهُۥ مَن فِى ٱلسَّمَٰوَٰتِ وَمَن فِى ٱلْأَرْضِ ۩",
    ),
    SajdahPosition(
      index = 7,
      surahNumber = 22,
      ayahNumber = 77,
      pageNumber = 341,
      juzNumber = 17,
      surahArabicName = "سُورَةُ الحَجِّ",
      surahEnglishName = "Al-Hajj",
      arabicExcerpt = "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ ٱرْكَعُوا۟ وَٱسْجُدُوا۟ وَٱعْبُدُوا۟ رَبَّكُمْ ۩",
    ),
    SajdahPosition(
      index = 8,
      surahNumber = 25,
      ayahNumber = 60,
      pageNumber = 365,
      juzNumber = 19,
      surahArabicName = "سُورَةُ الفُرْقَانِ",
      surahEnglishName = "Al-Furqaan",
      arabicExcerpt = "وَإِذَا قِيلَ لَهُمُ ٱسْجُدُوا۟ لِلرَّحْمَٰنِ قَالُوا۟ وَمَا ٱلرَّحْمَٰنُ ۩",
    ),
    SajdahPosition(
      index = 9,
      surahNumber = 27,
      ayahNumber = 26,
      pageNumber = 379,
      juzNumber = 19,
      surahArabicName = "سُورَةُ النَّمْلِ",
      surahEnglishName = "An-Naml",
      arabicExcerpt = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ رَبُّ ٱلْعَرْشِ ٱلْعَظِيمِ ۩",
    ),
    SajdahPosition(
      index = 10,
      surahNumber = 32,
      ayahNumber = 15,
      pageNumber = 416,
      juzNumber = 21,
      surahArabicName = "سُورَةُ السَّجْدَةِ",
      surahEnglishName = "As-Sajda",
      arabicExcerpt = "خَرُّوا۟ سُجَّدًا وَسَبَّحُوا۟ بِحَمْدِ رَبِّهِمْ وَهُمْ لَا يَسْتَكْبِرُونَ ۩",
    ),
    SajdahPosition(
      index = 11,
      surahNumber = 38,
      ayahNumber = 24,
      pageNumber = 454,
      juzNumber = 23,
      surahArabicName = "سُورَةُ صٓ",
      surahEnglishName = "Saad",
      arabicExcerpt = "وَظَنَّ دَاوُۥدُ أَنَّمَا فَتَنَّٰهُ فَٱسْتَغْفَرَ رَبَّهُۥ وَخَرَّ رَاكِعًا وَأَنَابَ ۩",
      isShukrOrDifference = true,
    ),
    SajdahPosition(
      index = 12,
      surahNumber = 41,
      ayahNumber = 38,
      pageNumber = 480,
      juzNumber = 24,
      surahArabicName = "سُورَةُ فُصِّلَتْ",
      surahEnglishName = "Fussilat",
      arabicExcerpt = "فَٱلَّذِينَ عِندَ رَبِّكَ يُسَبِّحُونَ لَهُۥ بِٱلَّيْلِ وَٱلنَّهَارِ وَهُمْ لَا يَسْـَٔمُونَ ۩",
    ),
    SajdahPosition(
      index = 13,
      surahNumber = 53,
      ayahNumber = 62,
      pageNumber = 528,
      juzNumber = 27,
      surahArabicName = "سُورَةُ النَّجْمِ",
      surahEnglishName = "An-Najm",
      arabicExcerpt = "فَٱسْجُدُوا۟ لِلَّهِ وَٱعْبُدُوا۟ ۩",
    ),
    SajdahPosition(
      index = 14,
      surahNumber = 84,
      ayahNumber = 21,
      pageNumber = 589,
      juzNumber = 30,
      surahArabicName = "سُورَةُ الانْشِقَاقِ",
      surahEnglishName = "Al-Inshiqaaq",
      arabicExcerpt = "وَإِذَا قُرِئَ عَلَيْهِمُ ٱلْقُرْءَانُ لَا يَسْجُدُونَ ۩",
    ),
    SajdahPosition(
      index = 15,
      surahNumber = 96,
      ayahNumber = 19,
      pageNumber = 597,
      juzNumber = 30,
      surahArabicName = "سُورَةُ العَلَقِ",
      surahEnglishName = "Al-Alaq",
      arabicExcerpt = "كَلَّا لَا تُطِعْهُ وَٱسْجُدْ وَٱقْتَرِب ۩",
    ),
  )

  private val sajdahLookup: Map<Pair<Int, Int>, SajdahPosition> =
    sajdahPositions.associateBy { it.surahNumber to it.ayahNumber }

  fun isSajdahAyah(surahNumber: Int, ayahNumber: Int): Boolean =
    sajdahLookup.containsKey(surahNumber to ayahNumber)

  fun findSajdah(surahNumber: Int, ayahNumber: Int): SajdahPosition? =
    sajdahLookup[surahNumber to ayahNumber]

  /**
   * Authentic Du'aa Khatm Al-Quran (دعاء ختم القرآن الكريم).
   */
  val duaaKhatmAlQuran: List<KhatmDuaaSection> = listOf(
    KhatmDuaaSection(
      id = 1,
      arabicText = "صَدَقَ اللَّهُ الْعَظِيمُ، وَبَلَّغَ رَسُولُهُ النَّبِيُّ الْكَرِيمُ، وَنَحْنُ عَلَى ذَلِكَ مِنَ الشَّاهِدِينَ. اللَّهُمَّ ارْحَمْنَا بِالْقُرْآنِ وَاجْعَلْهُ لَنَا إِمَامًا وَنُورًا وَهُدًى وَرَحْمَةً.",
      englishMeaning = "Allah the Almighty has spoken the truth, and His noble Messenger has conveyed it. O Allah, have mercy on us through the Quran and make it for us a guide, a light, a direction, and a mercy.",
    ),
    KhatmDuaaSection(
      id = 2,
      arabicText = "اللَّهُمَّ ذَكِّرْنَا مِنْهُ مَا نَسِينَا، وَعَلِّمْنَا مِنْهُ مَا جَهِلْنَا، وَارْزُقْنَا تِلَاوَتَهُ آنَاءَ اللَّيْلِ وَأَطْرَافَ النَّهَارِ، وَاجْعَلْهُ لَنَا حُجَّةً يَا رَبَّ الْعَالَمِينَ.",
      englishMeaning = "O Allah, remind us of what we have forgotten from it, teach us what we do not know from it, grant us its recitation in the hours of the night and the ends of the day, and make it a proof for us, O Lord of all worlds.",
    ),
    KhatmDuaaSection(
      id = 3,
      arabicText = "اللَّهُمَّ أَصْلِحْ لَنَا دِينَنَا الَّذِي هُوَ عِصْمَةُ أَمْرِنَا، وَأَصْلِحْ لَنَا دُنْيَانَا الَّتِي فِيهَا مَعَاشُنَا، وَأَصْلِحْ لَنَا آخِرَتَنَا الَّتِي فِيهَا مَعَادُنَا، وَاجْعَلِ الْحَيَاةَ زِيَادَةً لَنَا فِي كُلِّ خَيْرٍ، وَاجْعَلِ الْمَوْتَ رَاحَةً لَنَا مِنْ كُلِّ شَرٍّ.",
      englishMeaning = "O Allah, set right for us our religion which safeguards our affairs, set right our world in which we live, and set right our Hereafter to which we return; make life an increase in every good and death a relief from every evil.",
    ),
    KhatmDuaaSection(
      id = 4,
      arabicText = "اللَّهُمَّ اجْعَلْ خَيْرَ أَعْمَارِنَا أَوَاخِرَهَا، وَخَيْرَ أَعْمَالِنَا خَوَاتِمَهَا، وَخَيْرَ أَيَّامِنَا يَوْمَ نَلْقَاكَ فِيهِ. اللَّهُمَّ إِنَّا نَسْأَلُكَ عِيشَةً هَنِيَّةً، وَمِيتَةً سَوِيَّةً، وَمَرَدًّا غَيْرَ مُخْزٍ وَلَا فَاضِحٍ.",
      englishMeaning = "O Allah, make the best of our lives their end, the best of our deeds their conclusion, and the best of our days the Day we meet You.",
    ),
    KhatmDuaaSection(
      id = 5,
      arabicText = "اللَّهُمَّ لَا تَدَعْ لَنَا ذَنْبًا إِلَّا غَفَرْتَهُ، وَلَا هَمًّا إِلَّا فَرَّجْتَهُ، وَلَا دَيْنًا إِلَّا قَضَيْتَهُ، وَلَا مَرِيضًا إِلَّا شَفَيْتَهُ، وَلَا حَاجَةً مِنْ حَوَائِجِ الدُّنْيَا وَالْآخِرَةِ إِلَّا قَضَيْتَهَا يَا أَرْحَمَ الرَّاحِمِينَ.",
      englishMeaning = "O Allah, leave no sin unforgiven, no worry unrelieved, no debt unpaid, no sick person unhealed, and no righteous need of this world or the Hereafter unfulfilled, O Most Merciful of the merciful.",
    ),
    KhatmDuaaSection(
      id = 6,
      arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ، وَصَلَّى اللَّهُ عَلَى نَبِيِّنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ وَسَلَّمَ تَسْلِيمًا كَثِيرًا.",
      englishMeaning = "Our Lord, grant us good in this world and good in the Hereafter, and protect us from the torment of the Fire. May peace and blessings be upon our Prophet Muhammad, his family, and his companions.",
    ),
  )

  fun formatFullDuaaForSharing(): String = buildString {
    appendLine("دعاء ختم القرآن الكريم")
    appendLine()
    duaaKhatmAlQuran.forEach { section ->
      appendLine(section.arabicText)
      appendLine()
    }
  }.trim()
}
