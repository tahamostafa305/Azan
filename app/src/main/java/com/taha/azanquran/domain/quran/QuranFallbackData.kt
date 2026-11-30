package com.taha.azanquran.domain.quran

import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahContent
import com.taha.azanquran.domain.model.QuranSurahMeta

/**
 * Fallback Surah dataset for extreme asset-load failures.
 *
 * All Arabic Ayah strings in this file are verbatim copies from:
 * Tanzil Project — Quran Text (Uthmani, Version 1.1)
 * Copyright (C) 2007-2026 Tanzil Project
 * License: Creative Commons Attribution 3.0 (CC BY 3.0) — https://tanzil.net
 */
object QuranFallbackData {

  fun translationEditionFor(language: AppLanguage): String = when (language) {
    AppLanguage.EN -> "en.sahih"
    AppLanguage.AR -> "ar.muyassar"
    AppLanguage.TR -> "tr.diyanet"
    AppLanguage.ID -> "id.indonesian"
    AppLanguage.MS -> "ms.basmeih"
    AppLanguage.BN -> "bn.bengali"
    AppLanguage.FR -> "fr.hamidullah"
    AppLanguage.DE -> "de.aburida"
    AppLanguage.ES -> "es.cortes"
    AppLanguage.UR -> "ur.jalandhry"
  }

  val essentialSurahsMeta: List<QuranSurahMeta>
    get() = QuranCatalog.allSurahsMeta

  fun audioUrlFor(globalAyah: Int, reciter: QuranReciter): String {
    val bitrate = if (reciter == QuranReciter.ABDUL_BASIT) 192 else 128
    return "https://cdn.islamic.network/quran/audio/$bitrate/${reciter.editionId}/$globalAyah.mp3"
  }

  fun candidateAudioUrlsFor(globalAyah: Int, reciter: QuranReciter, primaryUrl: String? = null): List<String> {
    val bitrates = when (reciter) {
      QuranReciter.ABDUL_BASIT -> listOf(192, 64, 128)
      else -> listOf(128, 64, 192)
    }
    val candidates = linkedSetOf<String>()
    primaryUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }?.let {
      candidates.add(it)
    }
    bitrates.forEach { br ->
      candidates.add("https://cdn.islamic.network/quran/audio/$br/${reciter.editionId}/$globalAyah.mp3")
    }
    return candidates.toList()
  }

  fun offlineFallbackSurah(surahNumber: Int, reciter: QuranReciter): QuranSurahContent? {
    fun audio(globalAyah: Int) = audioUrlFor(globalAyah, reciter)
    val meta = QuranCatalog.surahByNumber(surahNumber) ?: return null

    return when (surahNumber) {
      1 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful.", audio(1), 1, 1),
          QuranAyah(2, 2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", "[All] praise is [due] to Allah, Lord of the worlds -", audio(2), 1, 1),
          QuranAyah(3, 3, "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "The Entirely Merciful, the Especially Merciful,", audio(3), 1, 1),
          QuranAyah(4, 4, "مَٰلِكِ يَوْمِ ٱلدِّينِ", "Sovereign of the Day of Recompense.", audio(4), 1, 1),
          QuranAyah(5, 5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help.", audio(5), 1, 1),
          QuranAyah(6, 6, "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", "Guide us to the straight path -", audio(6), 1, 1),
          QuranAyah(7, 7, "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.", audio(7), 1, 1),
        ),
      )
      103 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6177, 1, "وَٱلْعَصْرِ", "By time,", audio(6177), 30, 601),
          QuranAyah(6178, 2, "إِنَّ ٱلْإِنسَٰنَ لَفِى خُسْرٍ", "Indeed, mankind is in loss,", audio(6178), 30, 601),
          QuranAyah(6179, 3, "إِلَّا ٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّٰلِحَٰتِ وَتَوَاصَوْا۟ بِٱلْحَقِّ وَتَوَاصَوْا۟ بِٱلصَّبْرِ", "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience.", audio(6179), 30, 601),
        ),
      )
      105 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6189, 1, "أَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِأَصْحَٰبِ ٱلْفِيلِ", "Have you not considered how your Lord dealt with the companions of the elephant?", audio(6189), 30, 601),
          QuranAyah(6190, 2, "أَلَمْ يَجْعَلْ كَيْدَهُمْ فِى تَضْلِيلٍ", "Did He not make their plan into misguidance?", audio(6190), 30, 601),
          QuranAyah(6191, 3, "وَأَرْسَلَ عَلَيْهِمْ طَيْرًا أَبَابِيلَ", "And He sent against them birds in flocks,", audio(6191), 30, 601),
          QuranAyah(6192, 4, "تَرْمِيهِم بِحِجَارَةٍ مِّن سِجِّيلٍ", "Striking them with stones of hard clay,", audio(6192), 30, 601),
          QuranAyah(6193, 5, "فَجَعَلَهُمْ كَعَصْفٍ مَّأْكُولٍۭ", "And He made them like eaten straw.", audio(6193), 30, 601),
        ),
      )
      106 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6194, 1, "لِإِيلَٰفِ قُرَيْشٍ", "For the accustomed security of the Quraysh -", audio(6194), 30, 602),
          QuranAyah(6195, 2, "إِۦلَٰفِهِمْ رِحْلَةَ ٱلشِّتَآءِ وَٱلصَّيْفِ", "Their accustomed security [in] the caravan of winter and summer -", audio(6195), 30, 602),
          QuranAyah(6196, 3, "فَلْيَعْبُدُوا۟ رَبَّ هَٰذَا ٱلْبَيْتِ", "Let them worship the Lord of this House,", audio(6196), 30, 602),
          QuranAyah(6197, 4, "ٱلَّذِىٓ أَطْعَمَهُم مِّن جُوعٍ وَءَامَنَهُم مِّنْ خَوْفٍۭ", "Who has fed them, [saving them] from hunger and made them safe from fear.", audio(6197), 30, 602),
        ),
      )
      108 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6205, 1, "إِنَّآ أَعْطَيْنَٰكَ ٱلْكَوْثَرَ", "Indeed, We have granted you, [O Muhammad], al-Kawthar.", audio(6205), 30, 602),
          QuranAyah(6206, 2, "فَصَلِّ لِرَبِّكَ وَٱنْحَرْ", "So pray to your Lord and sacrifice [to Him alone].", audio(6206), 30, 602),
          QuranAyah(6207, 3, "إِنَّ شَانِئَكَ هُوَ ٱلْأَبْتَرُ", "Indeed, your enemy is the one cut off.", audio(6207), 30, 602),
        ),
      )
      109 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6208, 1, "قُلْ يَٰٓأَيُّهَا ٱلْكَٰفِرُونَ", "Say, \"O disbelievers,", audio(6208), 30, 603),
          QuranAyah(6209, 2, "لَآ أَعْبُدُ مَا تَعْبُدُونَ", "I do not worship what you worship.", audio(6209), 30, 603),
          QuranAyah(6210, 3, "وَلَآ أَنتُمْ عَٰبِدُونَ مَآ أَعْبُدُ", "Nor are you worshippers of what I worship.", audio(6210), 30, 603),
          QuranAyah(6211, 4, "وَلَآ أَنَا۠ عَابِدٌ مَّا عَبَدتُّمْ", "Nor will I be a worshipper of what you worship.", audio(6211), 30, 603),
          QuranAyah(6212, 5, "وَلَآ أَنتُمْ عَٰبِدُونَ مَآ أَعْبُدُ", "Nor will you be worshippers of what I worship.", audio(6212), 30, 603),
          QuranAyah(6213, 6, "لَكُمْ دِينُكُمْ وَلِىَ دِينِ", "For you is your religion, and for me is my religion.\"", audio(6213), 30, 603),
        ),
      )
      110 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6214, 1, "إِذَا جَآءَ نَصْرُ ٱللَّهِ وَٱلْفَتْحُ", "When the victory of Allah has come and the conquest,", audio(6214), 30, 603),
          QuranAyah(6215, 2, "وَرَأَيْتَ ٱلنَّاسَ يَدْخُلُونَ فِى دِينِ ٱللَّهِ أَفْوَاجًا", "And you see the people entering into the religion of Allah in multitudes,", audio(6215), 30, 603),
          QuranAyah(6216, 3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَٱسْتَغْفِرْهُ ۚ إِنَّهُۥ كَانَ تَوَّابًۢا", "Then exalt [Him] with praise of your Lord and ask forgiveness of Him. Indeed, He is ever Accepting of repentance.", audio(6216), 30, 603),
        ),
      )
      111 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6217, 1, "تَبَّتْ يَدَآ أَبِى لَهَبٍ وَتَبَّ", "May the hands of Abu Lahab be ruined, and ruined is he.", audio(6217), 30, 603),
          QuranAyah(6218, 2, "مَآ أَغْنَىٰ عَنْهُ مَالُهُۥ وَمَا كَسَبَ", "His wealth will not avail him or that which he gained.", audio(6218), 30, 603),
          QuranAyah(6219, 3, "سَيَصْلَىٰ نَارًا ذَاتَ لَهَبٍ", "He will [enter to] burn in a Fire of [blazing] flame", audio(6219), 30, 603),
          QuranAyah(6220, 4, "وَٱمْرَأَتُهُۥ حَمَّالَةَ ٱلْحَطَبِ", "And his wife [as well] - the carrier of firewood.", audio(6220), 30, 603),
          QuranAyah(6221, 5, "فِى جِيدِهَا حَبْلٌ مِّن مَّسَدٍۭ", "Around her neck is a rope of [twisted] fiber.", audio(6221), 30, 603),
        ),
      )
      112 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6222, 1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", "Say, \"He is Allah, [who is] One,", audio(6222), 30, 604),
          QuranAyah(6223, 2, "ٱللَّهُ ٱلصَّمَدُ", "Allah, the Eternal Refuge.", audio(6223), 30, 604),
          QuranAyah(6224, 3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,", audio(6224), 30, 604),
          QuranAyah(6225, 4, "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ", "Nor is there to Him any equivalent.\"", audio(6225), 30, 604),
        ),
      )
      113 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6226, 1, "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", "Say, \"I seek refuge in the Lord of daybreak", audio(6226), 30, 604),
          QuranAyah(6227, 2, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created", audio(6227), 30, 604),
          QuranAyah(6228, 3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles", audio(6228), 30, 604),
          QuranAyah(6229, 4, "وَمِن شَرِّ ٱلنَّفَّٰثَٰتِ فِى ٱلْعُقَدِ", "And from the evil of the blowers in knots", audio(6229), 30, 604),
          QuranAyah(6230, 5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.\"", audio(6230), 30, 604),
        ),
      )
      114 -> QuranSurahContent(
        meta = meta,
        reciter = reciter,
        translationEdition = "en.sahih",
        isOfflineCached = true,
        ayahs = listOf(
          QuranAyah(6231, 1, "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ", "Say, \"I seek refuge in the Lord of mankind,", audio(6231), 30, 604),
          QuranAyah(6232, 2, "مَلِكِ ٱلنَّاسِ", "The Sovereign of mankind.", audio(6232), 30, 604),
          QuranAyah(6233, 3, "إِلَٰهِ ٱلنَّاسِ", "The God of mankind,", audio(6233), 30, 604),
          QuranAyah(6234, 4, "مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ", "From the evil of the retreating whisperer -", audio(6234), 30, 604),
          QuranAyah(6235, 5, "ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ", "Who whispers [evil] into the breasts of mankind -", audio(6235), 30, 604),
          QuranAyah(6236, 6, "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ", "From among the jinn and mankind.\"", audio(6236), 30, 604),
        ),
      )
      else -> null
    }
  }
}
