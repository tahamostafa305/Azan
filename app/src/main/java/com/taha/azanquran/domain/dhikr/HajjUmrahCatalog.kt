package com.taha.azanquran.domain.dhikr

data class RitualStep(
  val stepNumber: Int,
  val titleEn: String,
  val titleAr: String,
  val summaryEn: String,
  val summaryAr: String,
  val duaArabic: String = "",
)

object HajjUmrahCatalog {

  const val TALBIYAH_ARABIC =
    "لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لَا شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لَا شَرِيكَ لَكَ"

  val umrahSteps: List<RitualStep> = listOf(
    RitualStep(
      stepNumber = 1,
      titleEn = "Ihram at the Miqat",
      titleAr = "الإحرام من الميقات",
      summaryEn = "Perform Ghusl, wear Ihram garments, make the intention (Niyyah) for Umrah, and recite the Talbiyah.",
      summaryAr = "الاغتسال ولبس ملابس الإحرام وعقد نية العمرة والإكثار من التلبية.",
      duaArabic = "لَبَّيْكَ اللَّهُمَّ عُمْرَةً • $TALBIYAH_ARABIC",
    ),
    RitualStep(
      stepNumber = 2,
      titleEn = "Tawaf (7 Circuits)",
      titleAr = "الطواف سبعة أشواط",
      summaryEn = "Start at the Black Stone (Hajar al-Aswad), keep the Kaaba to your left, and complete 7 counter-clockwise circuits.",
      summaryAr = "البدء من الحجر الأسود وجعل الكعبة عن اليسار وإتمام سبعة أشواط مع الذكر والدعاء.",
      duaArabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
    ),
    RitualStep(
      stepNumber = 3,
      titleEn = "Prayer at Maqam Ibrahim & Zamzam",
      titleAr = "صلاة ركعتين خلف المقام وماء زمزم",
      summaryEn = "Pray 2 Rak'ahs behind Maqam Ibrahim reciting Al-Kafirun and Al-Ikhlas, then drink Zamzam water with Dua.",
      summaryAr = "صلاة ركعتين خلف مقام إبراهيم ثم الشرب من ماء زمزم والدعاء بخيري الدنيا والآخرة.",
      duaArabic = "وَاتَّخِذُوا مِن مَّقَامِ إِبْرَاهِيمَ مُصَلًّى",
    ),
    RitualStep(
      stepNumber = 4,
      titleEn = "Sa'i Between Safa & Marwah (7 Laps)",
      titleAr = "السعي بين الصفا والمروة سبعة أشواط",
      summaryEn = "Begin at Safa facing the Qibla, walk 7 laps ending at Marwah (Safa→Marwah is 1, Marwah→Safa is 2).",
      summaryAr = "البدء من الصفا والانتهاء بالمروة سبعة أشواط (الذهاب شوط والعودة شوط).",
      duaArabic = "إِنَّ الصَّفَا وَالْمَرْوَةَ مِن شَعَائِرِ اللَّهِ • لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
    ),
    RitualStep(
      stepNumber = 5,
      titleEn = "Halq or Taqsir (Exit Ihram)",
      titleAr = "الحلق أو التقصير والتحلل",
      summaryEn = "Men shave (Halq) or trim hair (Taqsir); women trim a fingertip's length. Your Umrah is complete.",
      summaryAr = "يحلق الرجل أو يقصر وتقصر المرأة قدر أنملة، وبذلك تتم العمرة وتتحلل من الإحرام.",
    ),
  )

  val hajjMilestones: List<RitualStep> = listOf(
    RitualStep(
      stepNumber = 1,
      titleEn = "8th Dhul-Hijjah • Day of Tarwiyah (Mina)",
      titleAr = "اليوم الثامن (التروية) • التوجه إلى منى",
      summaryEn = "Enter Ihram for Hajj, travel to Mina, and pray Dhuhr, Asr, Maghrib, Isha, and Fajr (shortened, not combined).",
      summaryAr = "الإحرام بالحج والتوجه إلى منى وصلاة الظهر والعصر والمغرب والعشاء والفجر قصراً بلا جمع.",
      duaArabic = TALBIYAH_ARABIC,
    ),
    RitualStep(
      stepNumber = 2,
      titleEn = "9th Dhul-Hijjah • Standing at Arafat & Muzdalifah",
      titleAr = "اليوم التاسع (عرفة) • الوقوف بعرفة والمبيت بمزدلفة",
      summaryEn = "Combine Dhuhr & Asr at Arafat, stand in heartfelt Dua until sunset, then proceed to Muzdalifah to combine Maghrib & Isha.",
      summaryAr = "الوقوف بعرفة والدعاء حتى الغروب ثم الإفاضة إلى مزدلفة وصلاة المغرب والعشاء جمعاً والمبيت بها.",
      duaArabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
    ),
    RitualStep(
      stepNumber = 3,
      titleEn = "10th Dhul-Hijjah • Eid Day (Jamrah, Sacrifice, Shave, Tawaf al-Ifadah)",
      titleAr = "اليوم العاشر (يوم النحر) • الرمي والهدي والحلق وطواف الإفاضة",
      summaryEn = "Stone Jamrat al-Aqabah (7 pebbles), offer sacrifice, shave/trim hair (first Tahallul), and perform Tawaf al-Ifadah + Sa'i.",
      summaryAr = "رمي جمرة العقبة بسبع حصيات ثم الذبح ثم الحلق أو التقصير ثم طواف الإفاضة والسعي.",
    ),
    RitualStep(
      stepNumber = 4,
      titleEn = "11th–13th Dhul-Hijjah • Days of Tashreeq & Farewell Tawaf",
      titleAr = "أيام التشريق (١١–١٣) • الرمي وطواف الوداع",
      summaryEn = "Stay in Mina, stone all 3 Jamarat after Dhuhr each day, and conclude with Tawaf al-Wada before departing Makkah.",
      summaryAr = "المبيت بمنى ورمي الجمرات الثلاث بعد الزوال وأداء طواف الوداع قبل مغادرة مكة.",
    ),
  )

  val jumuahSunnahChecklist: List<Pair<String, String>> = listOf(
    "Perform Ghusl (ritual bath) & wear clean attire" to "الاغتسال ولبس أحسن الثياب والتطيب",
    "Read Surah Al-Kahf (pages 293–304)" to "قراءة سورة الكهف (صفحة ٢٩٣–٣٠٤)",
    "Send abundant Salawat upon the Prophet ﷺ" to "الإكثار من الصلاة على النبي ﷺ",
    "Go early to Jumu'ah prayer & listen attentively to the Khutbah" to "التبكير لصلاة الجمعة والإنصات للخطبة",
    "Seek the Hour of Acceptance before Maghrib" to "تحري ساعة الاستجابة آخر ساعة قبل المغرب",
  )
}
