package com.taha.azanquran.domain.dhikr

import com.taha.azanquran.domain.model.AppLanguage

enum class HisnCategory(val key: String) {
  MORNING_EVENING("morning_evening"),
  AFTER_PRAYER("after_prayer"),
  ADHAN_FOOD("adhan_food"),
  TRAVEL("travel"),
  ANXIETY_SORROW("anxiety_sorrow"),
  ISTIKHARAH("istikharah"),
  RUQYAH_PROTECTION("ruqyah_protection"),
  RAIN_WIND("rain_wind"),
  HOME_MOSQUE("home_mosque"),
  SLEEP_WAKING("sleep_waking");

  fun label(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> when (this) {
      MORNING_EVENING -> "الصباح والمساء"
      AFTER_PRAYER -> "بعد الصلاة المفروضة"
      ADHAN_FOOD -> "الأذان والطعام"
      TRAVEL -> "أدعية السفر"
      ANXIETY_SORROW -> "الهم والحزن والكرب"
      ISTIKHARAH -> "الاستخارة والحاجة"
      RUQYAH_PROTECTION -> "الرقية والتحصين"
      RAIN_WIND -> "المطر والريح والرعد"
      HOME_MOSQUE -> "المنزل والمسجد"
      SLEEP_WAKING -> "النوم والاستيقاظ"
    }
    AppLanguage.UR -> when (this) {
      MORNING_EVENING -> "صبح و شام"
      AFTER_PRAYER -> "نماز کے بعد"
      ADHAN_FOOD -> "اذان اور کھانا"
      TRAVEL -> "سفر کی دعائیں"
      ANXIETY_SORROW -> "غم و پریشانی"
      ISTIKHARAH -> "استخارہ و حاجت"
      RUQYAH_PROTECTION -> "رقیہ و حفاظت"
      RAIN_WIND -> "بارش اور آندھی"
      HOME_MOSQUE -> "گھر اور مسجد"
      SLEEP_WAKING -> "سونا اور جاگنا"
    }
    AppLanguage.TR -> when (this) {
      MORNING_EVENING -> "Sabah & Akşam"
      AFTER_PRAYER -> "Namaz Sonrası"
      ADHAN_FOOD -> "Ezan & Yemek"
      TRAVEL -> "Yolculuk Duaları"
      ANXIETY_SORROW -> "Sıkıntı ve Üzüntü"
      ISTIKHARAH -> "İstihare Duası"
      RUQYAH_PROTECTION -> "Rukye ve Korunma"
      RAIN_WIND -> "Yağmur ve Rüzgar"
      HOME_MOSQUE -> "Ev ve Mescid"
      SLEEP_WAKING -> "Uyku ve Uyanış"
    }
    AppLanguage.ID -> when (this) {
      MORNING_EVENING -> "Pagi & Petang"
      AFTER_PRAYER -> "Setelah Sholat"
      ADHAN_FOOD -> "Adzan & Makan"
      TRAVEL -> "Doa Safar"
      ANXIETY_SORROW -> "Gelisah & Duka"
      ISTIKHARAH -> "Doa Istikharah"
      RUQYAH_PROTECTION -> "Ruqyah & Perlindungan"
      RAIN_WIND -> "Hujan & Angin"
      HOME_MOSQUE -> "Rumah & Masjid"
      SLEEP_WAKING -> "Tidur & Bangun"
    }
    AppLanguage.FR -> when (this) {
      MORNING_EVENING -> "Matin & Soir"
      AFTER_PRAYER -> "Après la Prière"
      ADHAN_FOOD -> "Adhan & Repas"
      TRAVEL -> "Voyage"
      ANXIETY_SORROW -> "Souci & Tristesse"
      ISTIKHARAH -> "Istikhara"
      RUQYAH_PROTECTION -> "Roqya & Protection"
      RAIN_WIND -> "Pluie & Vent"
      HOME_MOSQUE -> "Maison & Mosquée"
      SLEEP_WAKING -> "Sommeil & Réveil"
    }
    AppLanguage.MS -> when (this) {
      MORNING_EVENING -> "Pagi & Petang"
      AFTER_PRAYER -> "Selepas Solat"
      ADHAN_FOOD -> "Azan & Makan"
      TRAVEL -> "Doa Musafir"
      ANXIETY_SORROW -> "Resah & Dukacita"
      ISTIKHARAH -> "Doa Istikharah"
      RUQYAH_PROTECTION -> "Ruqyah & Perlindungan"
      RAIN_WIND -> "Hujan & Angin"
      HOME_MOSQUE -> "Rumah & Masjid"
      SLEEP_WAKING -> "Tidur & Bangun"
    }
    AppLanguage.BN -> when (this) {
      MORNING_EVENING -> "সকাল ও সন্ধ্যা"
      AFTER_PRAYER -> "নামাজের পর"
      ADHAN_FOOD -> "আজান ও খাবার"
      TRAVEL -> "সফরের দোয়া"
      ANXIETY_SORROW -> "উদ্বেগ ও দুঃখ"
      ISTIKHARAH -> "ইস্তিখারা"
      RUQYAH_PROTECTION -> "রুকইয়াহ ও সুরক্ষা"
      RAIN_WIND -> "বৃষ্টি ও ঝড়"
      HOME_MOSQUE -> "বাড়ি ও মসজিদ"
      SLEEP_WAKING -> "ঘুম ও জাগরণ"
    }
    AppLanguage.DE -> when (this) {
      MORNING_EVENING -> "Morgen & Abend"
      AFTER_PRAYER -> "Nach dem Gebet"
      ADHAN_FOOD -> "Adhan & Essen"
      TRAVEL -> "Reisegebete"
      ANXIETY_SORROW -> "Sorge & Kummer"
      ISTIKHARAH -> "Istikhara"
      RUQYAH_PROTECTION -> "Ruqya & Schutz"
      RAIN_WIND -> "Regen & Wind"
      HOME_MOSQUE -> "Haus & Moschee"
      SLEEP_WAKING -> "Schlaf & Aufwachen"
    }
    AppLanguage.ES -> when (this) {
      MORNING_EVENING -> "Mañana y Tarde"
      AFTER_PRAYER -> "Tras la Oración"
      ADHAN_FOOD -> "Adhan y Comida"
      TRAVEL -> "Viaje"
      ANXIETY_SORROW -> "Ansiedad y Tristeza"
      ISTIKHARAH -> "Istikhara"
      RUQYAH_PROTECTION -> "Ruqya y Protección"
      RAIN_WIND -> "Lluvia y Viento"
      HOME_MOSQUE -> "Casa y Mezquita"
      SLEEP_WAKING -> "Sueño y Despertar"
    }
    AppLanguage.EN -> when (this) {
      MORNING_EVENING -> "Morning & Evening"
      AFTER_PRAYER -> "After Prayer"
      ADHAN_FOOD -> "Adhan & Meals"
      TRAVEL -> "Travel"
      ANXIETY_SORROW -> "Anxiety & Sorrow"
      ISTIKHARAH -> "Istikharah"
      RUQYAH_PROTECTION -> "Ruqyah & Protection"
      RAIN_WIND -> "Rain & Wind"
      HOME_MOSQUE -> "Home & Mosque"
      SLEEP_WAKING -> "Sleep & Waking"
    }
  }
}

enum class HisnTimeOfDay {
  BOTH,
  MORNING_ONLY,
  EVENING_ONLY,
}

data class HisnSupplication(
  val id: String,
  val category: HisnCategory,
  val titleAr: String,
  val titleEn: String,
  val arabicText: String,
  val translationEn: String,
  val reference: String,
  val repetition: String = "1x",
  val timeOfDay: HisnTimeOfDay = HisnTimeOfDay.BOTH,
) {
  val targetCountInt: Int
    get() = Regex("\\d+").find(repetition)?.value?.toIntOrNull()?.coerceAtLeast(1) ?: 1
}

object HisnAlMuslimCatalog {

  val supplications: List<HisnSupplication> = listOf(
    // Morning & Evening
    HisnSupplication(
      id = "me_1",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "أذكار الصباح - أصبحنا وأصبح الملك لله",
      titleEn = "Morning Praise & Sovereignty",
      arabicText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ.",
      translationEn = "We have reached the morning and at this very time all sovereignty belongs to Allah, and all praise is for Allah.",
      reference = "صحيح مسلم (2723)",
      repetition = "1x",
      timeOfDay = HisnTimeOfDay.MORNING_ONLY,
    ),
    HisnSupplication(
      id = "me_4",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "أذكار المساء - أمسينا وأمسى الملك لله",
      titleEn = "Evening Praise & Refuge",
      arabicText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ.",
      translationEn = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah.",
      reference = "صحيح مسلم (2723)",
      repetition = "1x",
      timeOfDay = HisnTimeOfDay.EVENING_ONLY,
    ),
    HisnSupplication(
      id = "me_kursi",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "آية الكرسي",
      titleEn = "Ayat al-Kursi (Al-Baqarah: 255)",
      arabicText = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ ۚ لَا تَأْخُذُهُۥ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُۥ مَا فِى ٱلسَّمَٰوَٰتِ وَمَا فِى ٱلْأَرْضِ ۗ مَن ذَا ٱلَّذِى يَشْفَعُ عِندَهُۥٓ إِلَّا بِإِذْنِهِۦ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَىْءٍ مِّنْ عِلْمِهِۦٓ إِلَّا بِمَا شَآءَ ۚ وَسِعَ كُرْسِيُّهُ ٱلسَّمَٰوَٰتِ وَٱلْأَرْضَ ۖ وَلَا يَـُٔودُهُۥ حِفْظُهُمَا ۚ وَهُوَ ٱلْعَلِىُّ ٱلْعَظِيمُ",
      translationEn = "Allah - there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep...",
      reference = "سورة البقرة: 255 — المستدرك للحاكم (1/562)",
      repetition = "1x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),
    HisnSupplication(
      id = "me_ikhlas",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "سورة الإخلاص",
      titleEn = "Surah Al-Ikhlas",
      arabicText = "قُلْ هُوَ ٱللَّهُ أَحَدٌ ۝ ٱللَّهُ ٱلصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ",
      translationEn = "Say, He is Allah, [who is] One, Allah, the Eternal Refuge. He neither begets nor is born, nor is there to Him any equivalent.",
      reference = "سورة الإخلاص (112) — أبو داود (5082) والترمذي (3575)",
      repetition = "3x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),
    HisnSupplication(
      id = "me_falaq",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "سورة الفلق",
      titleEn = "Surah Al-Falaq",
      arabicText = "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ ٱلنَّفَّٰثَٰتِ فِى ٱلْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
      translationEn = "Say, I seek refuge in the Lord of daybreak from the evil of that which He created...",
      reference = "سورة الفلق (113) — أبو داود (5082) والترمذي (3575)",
      repetition = "3x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),
    HisnSupplication(
      id = "me_nas",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "سورة الناس",
      titleEn = "Surah An-Nas",
      arabicText = "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ ۝ مَلِكِ ٱلنَّاسِ ۝ إِلَٰهِ ٱلنَّاسِ ۝ مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ ۝ ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ ۝ مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ",
      translationEn = "Say, I seek refuge in the Lord of mankind, the Sovereign of mankind, the God of mankind...",
      reference = "سورة الناس (114) — أبو داود (5082) والترمذي (3575)",
      repetition = "3x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),
    HisnSupplication(
      id = "me_2",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "سيد الاستغفار",
      titleEn = "Master Supplication for Forgiveness",
      arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَىٰ عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
      translationEn = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant...",
      reference = "صحيح البخاري (6306)",
      repetition = "1x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),
    HisnSupplication(
      id = "me_3",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "الحفظ بسم الله",
      titleEn = "Protection by Allah's Name",
      arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
      translationEn = "In the Name of Allah with Whose Name there is protection against every kind of harm in the earth or in heaven.",
      reference = "أبو داود (5088) والترمذي (3388)",
      repetition = "3x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),
    HisnSupplication(
      id = "me_rida",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "الرضا بالله رباً وبالإسلام ديناً",
      titleEn = "Contentment with Allah, Islam & Prophet Muhammad",
      arabicText = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.",
      translationEn = "I am pleased with Allah as my Lord, with Islam as my religion, and with Muhammad (peace be upon him) as my Prophet.",
      reference = "أبو داود (5072)",
      repetition = "3x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),
    HisnSupplication(
      id = "me_tasbih100",
      category = HisnCategory.MORNING_EVENING,
      titleAr = "سبحان الله وبحمده",
      titleEn = "Glorification and Praise of Allah",
      arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
      translationEn = "Glory be to Allah and praise be to Him.",
      reference = "صحيح مسلم (2692)",
      repetition = "100x",
      timeOfDay = HisnTimeOfDay.BOTH,
    ),

    // Travel
    HisnSupplication(
      id = "tr_1",
      category = HisnCategory.TRAVEL,
      titleAr = "دعاء السفر والركوب",
      titleEn = "Supplication When Beginning a Journey",
      arabicText = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَىٰ رَبِّنَا لَمُنقَلِبُونَ، اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَٰذَا الْبِرَّ وَالتَّقْوَىٰ، وَمِنَ الْعَمَلِ مَا تَرْضَىٰ، اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَٰذَا وَاطْوِ عَنَّا بُعْدَهُ.",
      translationEn = "Glory to Him Who has subjected this to us, and we could never have it by our efforts. O Allah, we ask You on this journey for righteousness, piety, and deeds pleasing to You.",
      reference = "صحيح مسلم",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "tr_2",
      category = HisnCategory.TRAVEL,
      titleAr = "دعاء الرجوع من السفر",
      titleEn = "Upon Returning from Travel",
      arabicText = "آيِبُونَ تَائِبُونَ عَابِدُونَ لِرَبِّنَا حَامِدُونَ.",
      translationEn = "We return, repentant, worshipping, and praising our Lord.",
      reference = "متفق عليه",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "tr_3",
      category = HisnCategory.TRAVEL,
      titleAr = "دعاء المسافر للمقيم",
      titleEn = "Traveler's Farewell for Residents",
      arabicText = "أَسْتَوْدِعُكُمُ اللَّهَ الَّذِي لَا تَضِيعُ وَدَائِعُهُ.",
      translationEn = "I entrust you to Allah, Whose trusts are never lost.",
      reference = "أحمد وابن ماجه",
      repetition = "1x",
    ),

    // Anxiety & Sorrow
    HisnSupplication(
      id = "ax_1",
      category = HisnCategory.ANXIETY_SORROW,
      titleAr = "دعاء الهم والحزن",
      titleEn = "For Anxiety and Sorrow",
      arabicText = "اللَّهُمَّ إِنِّي عَبْدُكَ، ابْنُ عَبْدِكَ، ابْنُ أَمَتِكَ، نَاصِيَتِي بِيَدِكَ، مَاضٍ فِيَّ حُكْمُكَ، عَدْلٌ فِيَّ قَضَاؤُكَ، أَسْأَلُكَ بِكُلِّ اسْمٍ هُوَ لَكَ سَمَّيْتَ بِهِ نَفْسَكَ أَوْ أَنْزَلْتَهُ فِي كِتَابِكَ أَوْ عَلَّمْتَهُ أَحَدًا مِنْ خَلْقِكَ أَوِ اسْتَأْثَرْتَ بِهِ فِي عِلْمِ الْغَيْبِ عِنْدَكَ، أَنْ تَجْعَلَ الْقُرْآنَ رَبِيعَ قَلْبِي، وَنُورَ صَدْرِي، وَجَلَاءَ حُزْنِي، وَذَهَابَ هَمِّي.",
      translationEn = "O Allah, I am Your servant... make the Quran the spring of my heart, the light of my chest, the banisher of my sadness, and the reliever of my distress.",
      reference = "مسند أحمد",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "ax_2",
      category = HisnCategory.ANXIETY_SORROW,
      titleAr = "دعاء الكرب الشديد",
      titleEn = "At Times of Severe Distress",
      arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَٰهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لَا إِلَٰهَ إِلَّا اللَّهُ رَبُّ السَّمَاوَاتِ وَرَبُّ الْأَرْضِ وَرَبُّ الْعَرْشِ الْكَرِيمِ.",
      translationEn = "None has the right to be worshipped except Allah, the Mighty, the Forbearing. None has the right to be worshipped except Allah, Lord of the Mighty Throne.",
      reference = "متفق عليه",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "ax_3",
      category = HisnCategory.ANXIETY_SORROW,
      titleAr = "دعاء يونس عليه السلام",
      titleEn = "Prayer of Prophet Yunus in Distress",
      arabicText = "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",
      translationEn = "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.",
      reference = "الترمذي",
      repetition = "3x",
    ),

    // Istikharah
    HisnSupplication(
      id = "is_1",
      category = HisnCategory.ISTIKHARAH,
      titleAr = "دعاء صلاة الاستخارة",
      titleEn = "Salat Al-Istikharah Guidance Du'aa",
      arabicText = "اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ بِعِلْمِكَ، وَأَسْتَقْدِرُكَ بِقُدْرَتِكَ، وَأَسْأَلُكَ مِنْ فَضْلِكَ الْعَظِيمِ، فَإِنَّكَ تَقْدِرُ وَلَا أَقْدِرُ، وَتَعْلَمُ وَلَا أَعْلَمُ، وَأَنْتَ عَلَّامُ الْغُيُوبِ. اللَّهُمَّ إِنْ كُنْتَ تَعْلَمُ أَنَّ هَٰذَا الْأَمْرَ خَيْرٌ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاقْدُرْهُ لِي وَيَسِّرْهُ لِي ثُمَّ بَارِكْ لِي فِيهِ، وَإِنْ كُنْتَ تَعْلَمُ أَنَّ هَٰذَا الْأَمْرَ شَرٌّ لِي فَاصْرِفْهُ عَنِّي وَاصْرِفْنِي عَنْهُ وَاقْدُرْ لِيَ الْخَيْرَ حَيْثُ كَانَ ثُمَّ أَرْضِنِي بِهِ.",
      translationEn = "O Allah, I seek Your guidance through Your knowledge, and I seek ability through Your power, and I ask You of Your great bounty...",
      reference = "صحيح البخاري",
      repetition = "1x",
    ),

    // Ruqyah & Protection
    HisnSupplication(
      id = "rq_1",
      category = HisnCategory.RUQYAH_PROTECTION,
      titleAr = "الرقية النبوية للمريض",
      titleEn = "Prophetic Ruqyah for Healing",
      arabicText = "أَذْهِبِ الْبَأْسَ رَبَّ النَّاسِ، اشْفِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.",
      translationEn = "Remove the hardship, O Lord of mankind, and heal, for You are the Healer. There is no healing except Your healing—a healing that leaves no illness behind.",
      reference = "متفق عليه",
      repetition = "3x",
    ),
    HisnSupplication(
      id = "rq_2",
      category = HisnCategory.RUQYAH_PROTECTION,
      titleAr = "التحصين بكلمات الله التامات",
      titleEn = "Seeking Refuge in Allah's Perfect Words",
      arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ، أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ.",
      translationEn = "I seek refuge in the perfect words of Allah from every evil He created, and from every devil, poisonous creature, and envious eye.",
      reference = "صحيح البخاري ومسلم",
      repetition = "3x",
    ),
    HisnSupplication(
      id = "rq_3",
      category = HisnCategory.RUQYAH_PROTECTION,
      titleAr = "رقية جبريل عليه السلام",
      titleEn = "Ruqyah of Angel Jibril",
      arabicText = "بِسْمِ اللَّهِ أَرْقِيكَ، مِنْ كُلِّ شَيْءٍ يُؤْذِيكَ، مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ، اللَّهُ يَشْفِيكَ، بِسْمِ اللَّهِ أَرْقِيكَ.",
      translationEn = "In the Name of Allah I perform Ruqyah for you from everything that harms you, from every soul or envious eye; may Allah heal you.",
      reference = "صحيح مسلم",
      repetition = "3x",
    ),

    // Rain & Wind
    HisnSupplication(
      id = "rw_1",
      category = HisnCategory.RAIN_WIND,
      titleAr = "الدعاء عند نزول المطر",
      titleEn = "When Rain Falls",
      arabicText = "اللَّهُمَّ صَيِّبًا نَافِعًا.",
      translationEn = "O Allah, make it a beneficial downpour.",
      reference = "صحيح البخاري",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "rw_2",
      category = HisnCategory.RAIN_WIND,
      titleAr = "الدعاء عند هبوب الريح",
      titleEn = "When Wind Blows",
      arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا، وَخَيْرَ مَا فِيهَا، وَخَيْرَ مَا أُرْسِلَتْ بِهِ، وَأَعُوذُ بِكَ مِنْ شَرِّهَا، وَشَرِّ مَا فِيهَا، وَشَرِّ مَا أُرْسِلَتْ بِهِ.",
      translationEn = "O Allah, I ask You for the good of it, the good within it, and the good with which it was sent, and I seek refuge in You from its evil.",
      reference = "صحيح مسلم",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "rw_3",
      category = HisnCategory.RAIN_WIND,
      titleAr = "الدعاء عند سماع الرعد",
      titleEn = "Upon Hearing Thunder",
      arabicText = "سُبْحَانَ الَّذِي يُسَبِّحُ الرَّعْدُ بِحَمْدِهِ وَالْمَلَائِكَةُ مِنْ خِيفَتِهِ.",
      translationEn = "Glory be to Him Whom the thunder glorifies with His praise, and the angels out of awe of Him.",
      reference = "الموطأ",
      repetition = "1x",
    ),

    // Home & Mosque
    HisnSupplication(
      id = "hm_1",
      category = HisnCategory.HOME_MOSQUE,
      titleAr = "دعاء الخروج من المنزل",
      titleEn = "Leaving the Home",
      arabicText = "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.",
      translationEn = "In the Name of Allah, I place my trust in Allah, and there is no power nor strength except through Allah.",
      reference = "أبو داود والترمذي",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "hm_2",
      category = HisnCategory.HOME_MOSQUE,
      titleAr = "دعاء دخول المسجد",
      titleEn = "Entering the Mosque",
      arabicText = "بِسْمِ اللَّهِ، وَالصَّلَاةُ وَالسَّلَامُ عَلَىٰ رَسُولِ اللَّهِ، اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ.",
      translationEn = "In the Name of Allah, and peace and blessings be upon the Messenger of Allah. O Allah, open for me the gates of Your mercy.",
      reference = "صحيح مسلم",
      repetition = "1x",
    ),

    // Sleep & Waking
    HisnSupplication(
      id = "sw_1",
      category = HisnCategory.SLEEP_WAKING,
      titleAr = "دعاء النوم",
      titleEn = "Before Going to Sleep",
      arabicText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
      translationEn = "In Your Name, O Allah, I die and I live.",
      reference = "صحيح البخاري",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "sw_2",
      category = HisnCategory.SLEEP_WAKING,
      titleAr = "دعاء الاستيقاظ من النوم",
      titleEn = "Upon Waking Up",
      arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
      translationEn = "All praise is for Allah Who gave us life after having taken it from us, and unto Him is the resurrection.",
      reference = "صحيح البخاري",
      repetition = "1x",
    ),

    // After Obligatory Prayer
    HisnSupplication(
      id = "ap_1",
      category = HisnCategory.AFTER_PRAYER,
      titleAr = "الاستغفار والسلام بعد الصلاة",
      titleEn = "Seeking Forgiveness & Peace After Salam",
      arabicText = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
      translationEn = "I seek Allah's forgiveness (three times). O Allah, You are Peace and from You comes peace; blessed are You, O Possessor of majesty and honor.",
      reference = "صحيح مسلم",
      repetition = "3x",
    ),
    HisnSupplication(
      id = "ap_2",
      category = HisnCategory.AFTER_PRAYER,
      titleAr = "التهليل بعد السلام",
      titleEn = "Declaring Allah's Oneness After Prayer",
      arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ وَلَا مُعْطِيَ لِمَا مَنَعْتَ وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",
      translationEn = "None is worthy of worship except Allah alone without partner; to Him belongs dominion and praise and He is able to do all things. No one can withhold what You give or give what You withhold.",
      reference = "متفق عليه",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "ap_3",
      category = HisnCategory.AFTER_PRAYER,
      titleAr = "التسبيح والتحميد والتكبير",
      titleEn = "SubhanAllah, Alhamdulillah, Allahu Akbar (33x)",
      arabicText = "سُبْحَانَ اللَّهِ (33) • الْحَمْدُ لِلَّهِ (33) • اللَّهُ أَكْبَرُ (33) • وَتَمَامُ الْمِائَةِ: لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ.",
      translationEn = "Glorify Allah 33 times, praise Him 33 times, magnify Him 33 times, and complete the hundred with the declaration of His oneness.",
      reference = "صحيح مسلم",
      repetition = "33x",
    ),
    HisnSupplication(
      id = "ap_4",
      category = HisnCategory.AFTER_PRAYER,
      titleAr = "آية الكرسي دبر كل صلاة",
      titleEn = "Ayat al-Kursi After Every Obligatory Prayer",
      arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.",
      translationEn = "Reciting Ayat al-Kursi after each obligatory prayer is a means of constant protection and blessing.",
      reference = "النسائي (صحيح)",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "ap_5",
      category = HisnCategory.AFTER_PRAYER,
      titleAr = "اللهم أعني على ذكرك وشكرك",
      titleEn = "Asking Help for Remembrance & Gratitude",
      arabicText = "اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.",
      translationEn = "O Allah, help me to remember You, thank You, and worship You with excellence.",
      reference = "أبو داود والنسائي",
      repetition = "1x",
    ),

    // Adhan & Meals
    HisnSupplication(
      id = "af_1",
      category = HisnCategory.ADHAN_FOOD,
      titleAr = "الدعاء بعد سماع الأذان",
      titleEn = "Supplication After Hearing the Adhan",
      arabicText = "اللَّهُمَّ رَبَّ هَٰذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ.",
      translationEn = "O Allah, Lord of this perfect call and established prayer, grant Muhammad the highest station and honor, and raise him to the praised position You promised him.",
      reference = "صحيح البخاري",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "af_2",
      category = HisnCategory.ADHAN_FOOD,
      titleAr = "دعاء قبل الطعام",
      titleEn = "Before Eating",
      arabicText = "بِسْمِ اللَّهِ، وَإِنْ نَسِيَ فِي أَوَّلِهِ فَلْيَقُلْ: بِسْمِ اللَّهِ فِي أَوَّلِهِ وَآخِرِهِ.",
      translationEn = "In the Name of Allah. And if one forgets at the start, say: In the Name of Allah at its beginning and its end.",
      reference = "أبو داود والترمذي",
      repetition = "1x",
    ),
    HisnSupplication(
      id = "af_3",
      category = HisnCategory.ADHAN_FOOD,
      titleAr = "دعاء الفراغ من الطعام",
      titleEn = "After Finishing a Meal",
      arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَٰذَا، وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.",
      translationEn = "All praise is for Allah Who fed me this and provided it for me without any power or strength of my own.",
      reference = "الترمذي وأبو داود",
      repetition = "1x",
    ),
  )

  fun forCategory(category: HisnCategory): List<HisnSupplication> =
    supplications.filter { it.category == category }

  fun morningItems(): List<HisnSupplication> =
    supplications.filter {
      it.category == HisnCategory.MORNING_EVENING && it.timeOfDay != HisnTimeOfDay.EVENING_ONLY
    }

  fun eveningItems(): List<HisnSupplication> =
    supplications.filter {
      it.category == HisnCategory.MORNING_EVENING && it.timeOfDay != HisnTimeOfDay.MORNING_ONLY
    }
}
