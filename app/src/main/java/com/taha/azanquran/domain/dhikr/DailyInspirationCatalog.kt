package com.taha.azanquran.domain.dhikr

enum class InspirationType {
  AYAH,
  HADITH,
}

data class DailyInspirationItem(
  val id: String,
  val type: InspirationType,
  val arabicText: String,
  val englishText: String,
  val sourceAr: String,
  val sourceEn: String,
)

object DailyInspirationCatalog {

  val items: List<DailyInspirationItem> = listOf(
    DailyInspirationItem(
      id = "ayah_01",
      type = InspirationType.AYAH,
      arabicText = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
      englishText = "Unquestionably, by the remembrance of Allah hearts are assured.",
      sourceAr = "سورة الرعد • آية ٢٨",
      sourceEn = "Surah Ar-Ra'd 13:28",
    ),
    DailyInspirationItem(
      id = "hadith_01",
      type = InspirationType.HADITH,
      arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
      englishText = "The best among you are those who learn the Quran and teach it.",
      sourceAr = "صحيح البخاري",
      sourceEn = "Sahih al-Bukhari",
    ),
    DailyInspirationItem(
      id = "ayah_02",
      type = InspirationType.AYAH,
      arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
      englishText = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
      sourceAr = "سورة الشرح • آية ٥-٦",
      sourceEn = "Surah Ash-Sharh 94:5-6",
    ),
    DailyInspirationItem(
      id = "hadith_02",
      type = InspirationType.HADITH,
      arabicText = "أَحَبُّ الْأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ",
      englishText = "The most beloved deeds to Allah are the most consistent, even if small.",
      sourceAr = "متفق عليه",
      sourceEn = "Sahih al-Bukhari & Muslim",
    ),
    DailyInspirationItem(
      id = "ayah_03",
      type = InspirationType.AYAH,
      arabicText = "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
      englishText = "And whoever relies upon Allah — then He is sufficient for him.",
      sourceAr = "سورة الطلاق • آية ٣",
      sourceEn = "Surah At-Talaq 65:3",
    ),
    DailyInspirationItem(
      id = "hadith_03",
      type = InspirationType.HADITH,
      arabicText = "كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ ثَقِيلَتَانِ فِي الْمِيزَانِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
      englishText = "Two words are light on the tongue, heavy on the scale: SubhanAllah wa bihamdihi, SubhanAllah al-Azim.",
      sourceAr = "متفق عليه",
      sourceEn = "Sahih al-Bukhari & Muslim",
    ),
    DailyInspirationItem(
      id = "ayah_04",
      type = InspirationType.AYAH,
      arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
      englishText = "Our Lord, give us in this world that which is good and in the Hereafter that which is good and protect us from the punishment of the Fire.",
      sourceAr = "سورة البقرة • آية ٢٠١",
      sourceEn = "Surah Al-Baqarah 2:201",
    ),
    DailyInspirationItem(
      id = "hadith_04",
      type = InspirationType.HADITH,
      arabicText = "مَنْ صَلَّى الْبَرْدَيْنِ دَخَلَ الْجَنَّةَ",
      englishText = "Whoever prays the two cool prayers (Fajr and Asr) will enter Paradise.",
      sourceAr = "متفق عليه",
      sourceEn = "Sahih al-Bukhari & Muslim",
    ),
    DailyInspirationItem(
      id = "ayah_05",
      type = InspirationType.AYAH,
      arabicText = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
      englishText = "Allah does not charge a soul except with that within its capacity.",
      sourceAr = "سورة البقرة • آية ٢٨٦",
      sourceEn = "Surah Al-Baqarah 2:286",
    ),
    DailyInspirationItem(
      id = "hadith_05",
      type = InspirationType.HADITH,
      arabicText = "الدُّعَاءُ هُوَ الْعِبَادَةُ",
      englishText = "Supplication is the essence of worship.",
      sourceAr = "سنن أبي داود والترمذي",
      sourceEn = "Sunan Abi Dawud & At-Tirmidhi",
    ),
    DailyInspirationItem(
      id = "ayah_06",
      type = InspirationType.AYAH,
      arabicText = "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ",
      englishText = "So remember Me; I will remember you. And be grateful to Me and do not deny Me.",
      sourceAr = "سورة البقرة • آية ١٥٢",
      sourceEn = "Surah Al-Baqarah 2:152",
    ),
    DailyInspirationItem(
      id = "hadith_06",
      type = InspirationType.HADITH,
      arabicText = "الطُّهُورُ شَطْرُ الْإِيمَانِ، وَالْحَمْدُ لِلَّهِ تَمْلَأُ الْمِيزَانَ",
      englishText = "Purity is half of faith, and Alhamdulillah fills the scale.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
    ),
    DailyInspirationItem(
      id = "ayah_07",
      type = InspirationType.AYAH,
      arabicText = "إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
      englishText = "Indeed, Allah is with the patient.",
      sourceAr = "سورة البقرة • آية ١٥٣",
      sourceEn = "Surah Al-Baqarah 2:153",
    ),
    DailyInspirationItem(
      id = "hadith_07",
      type = InspirationType.HADITH,
      arabicText = "تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ",
      englishText = "Your smile in the face of your brother is an act of charity.",
      sourceAr = "جامع الترمذي",
      sourceEn = "Jami at-Tirmidhi",
    ),
    DailyInspirationItem(
      id = "ayah_08",
      type = InspirationType.AYAH,
      arabicText = "وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ",
      englishText = "And when My servants ask you concerning Me — indeed I am near. I respond to the invocation of the supplicant when he calls upon Me.",
      sourceAr = "سورة البقرة • آية ١٨٦",
      sourceEn = "Surah Al-Baqarah 2:186",
    ),
    DailyInspirationItem(
      id = "hadith_08",
      type = InspirationType.HADITH,
      arabicText = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ",
      englishText = "Whoever takes a path seeking knowledge, Allah will make easy for him a path to Paradise.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
    ),
    DailyInspirationItem(
      id = "ayah_09",
      type = InspirationType.AYAH,
      arabicText = "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ",
      englishText = "And your Lord is going to give you, and you will be satisfied.",
      sourceAr = "سورة الضحى • آية ٥",
      sourceEn = "Surah Ad-Duha 93:5",
    ),
    DailyInspirationItem(
      id = "hadith_09",
      type = InspirationType.HADITH,
      arabicText = "أَقْرَبُ مَا يَكُونُ الْعَبْدُ مِنْ رَبِّهِ وَهُوَ سَاجِدٌ فَأَكْثِرُوا الدُّعَاءَ",
      englishText = "The closest a servant comes to his Lord is when he is prostrating, so increase in supplication.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
    ),
    DailyInspirationItem(
      id = "ayah_10",
      type = InspirationType.AYAH,
      arabicText = "وَقُل رَّبِّ زِدْنِي عِلْمًا",
      englishText = "And say: My Lord, increase me in knowledge.",
      sourceAr = "سورة طه • آية ١١٤",
      sourceEn = "Surah Taha 20:114",
    ),
    DailyInspirationItem(
      id = "hadith_10",
      type = InspirationType.HADITH,
      arabicText = "مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْرًا",
      englishText = "Whoever sends blessings upon me once, Allah will send blessings upon him tenfold.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
    ),
    DailyInspirationItem(
      id = "ayah_11",
      type = InspirationType.AYAH,
      arabicText = "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ",
      englishText = "My Lord, make me an establisher of prayer, and from my descendants. Our Lord, and accept my supplication.",
      sourceAr = "سورة إبراهيم • آية ٤٠",
      sourceEn = "Surah Ibrahim 14:40",
    ),
  )

  fun byIndex(index: Int): DailyInspirationItem {
    val safeIdx = Math.floorMod(index, items.size)
    return items[safeIdx]
  }

  fun forDayOfYear(dayOfYear: Int): DailyInspirationItem =
    byIndex((dayOfYear - 1).coerceAtLeast(0))
}
