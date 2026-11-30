package com.taha.azanquran.domain.quran

import android.content.Context
import android.content.Intent
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.KhatmahPlanState
import kotlin.math.roundToInt

object KhatmahShareHelper {

  fun resolveJuzForPage(pageNumber: Int): QuranJuzInfo {
    val safePage = pageNumber.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    return QuranCatalog.juzIndex.lastOrNull { it.startPage <= safePage }
      ?: QuranCatalog.juzIndex.first()
  }

  fun buildShareText(
    khatmahPlan: KhatmahPlanState,
    language: AppLanguage,
  ): String {
    val currentPage = khatmahPlan.currentPage.coerceIn(1, khatmahPlan.totalMushafPages)
    val highestPage = khatmahPlan.highestPageReached.coerceIn(1, khatmahPlan.totalMushafPages)
    val juzInfo = resolveJuzForPage(currentPage)
    val progressPercent = ((highestPage * 100f) / khatmahPlan.totalMushafPages)
      .roundToInt()
      .coerceIn(0, 100)

    return when (language) {
      AppLanguage.AR -> buildString {
        appendLine("🌙 ختمة القرآن التشاركية — طه أذان وقرآن")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 الجزء الحالي: ${juzInfo.arabicName} (الجزء ${juzInfo.juzNumber} من 30)")
        appendLine("📄 الصفحة الحالية: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 نسبة تقدم الختمة: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} صفحة)")
        appendLine("🗓️ الورد اليومي: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} صفحة")
        appendLine("⏳ المتبقي لإتمام الختمة: ${khatmahPlan.daysRemaining} يوم")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 الختمات المكتملة: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("شاركنا الأجر وتابع وردك اليومي معنا تقبّل الله من الجميع 🤲")
      }

      AppLanguage.UR -> buildString {
        appendLine("🌙 اجتماعی ختمِ قرآن — طہ اذان و قرآن")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 موجودہ پارہ: ${juzInfo.arabicName} (پارہ ${juzInfo.juzNumber} / 30)")
        appendLine("📄 موجودہ صفحہ: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 ختمِ قرآن کی پیش رفت: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} صفحات)")
        appendLine("🗓️ آج کا ورد: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} صفحات")
        appendLine("⏳ تکمیل میں باقی دن: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 مکمل ختم: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("آئیے خاندان اور دوستوں کے ساتھ مل کر قرآنِ پاک مکمل کریں 🤲")
      }

      AppLanguage.TR -> buildString {
        appendLine("🌙 Aile & Dostlarla Kur'an Hatmi — Taha Azan & Quran")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 Mevcut Cüz: ${juzInfo.englishName} (${juzInfo.juzNumber} / 30)")
        appendLine("📄 Mevcut Sayfa: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 Hatim İlerlemesi: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} sayfa)")
        appendLine("🗓️ Günlük Vird: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} sayfa")
        appendLine("⏳ Kalan Gün: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 Tamamlanan Hatim: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("Ortak hatmimize katılın ve günlük cüzünüzü birlikte okuyun 🤲")
      }

      AppLanguage.ID -> buildString {
        appendLine("🌙 Khatam Al-Qur'an Bersama — Taha Azan & Quran")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 Juz Saat Ini: ${juzInfo.englishName} (Juz ${juzInfo.juzNumber} / 30)")
        appendLine("📄 Halaman Saat Ini: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 Progres Khatam: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} halaman)")
        appendLine("🗓️ Wird Hari Ini: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} halaman")
        appendLine("⏳ Sisa Hari: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 Khatam Selesai: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("Ayo gabung Khatam keluarga dan baca wirid harian bersama 🤲")
      }

      AppLanguage.MS -> buildString {
        appendLine("🌙 Khatam Al-Quran Keluarga — Taha Azan & Quran")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 Juz Semasa: ${juzInfo.englishName} (Juz ${juzInfo.juzNumber} / 30)")
        appendLine("📄 Halaman Semasa: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 Kemajuan Khatam: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} halaman)")
        appendLine("🗓️ Wirid Harian: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} halaman")
        appendLine("⏳ Baki Hari: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 Khatam Selesai: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("Sertai khatam bersama keluarga dan rakan kami hari ini 🤲")
      }

      AppLanguage.BN -> buildString {
        appendLine("🌙 পারিবারিক ও সম্মিলিত কুরআন খতম — ত্বহা আজান ও কুরআন")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 বর্তমান পারা: ${juzInfo.englishName} (পারা ${juzInfo.juzNumber} / ৩০)")
        appendLine("📄 বর্তমান পৃষ্ঠা: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 খতম অগ্রগতি: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} পৃষ্ঠা)")
        appendLine("🗓️ আজকের পাঠ: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} পৃষ্ঠা")
        appendLine("⏳ বাকি দিন: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 সম্পন্ন খতম: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("আমাদের সম্মিলিত খতমে যোগ দিন এবং প্রতিদিন একসাথে তিলাওয়াত করুন 🤲")
      }

      AppLanguage.FR -> buildString {
        appendLine("🌙 Khatmah du Coran en Groupe — Taha Azan & Quran")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 Juz actuel : ${juzInfo.englishName} (Juz ${juzInfo.juzNumber} / 30)")
        appendLine("📄 Page actuelle : $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 Progression : $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} pages)")
        appendLine("🗓️ Wird du jour : ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} pages")
        appendLine("⏳ Jours restants : ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 Khatmahs terminées : ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("Rejoignez notre Khatmah familiale et lisez votre Juz du jour ensemble 🤲")
      }

      AppLanguage.DE -> buildString {
        appendLine("🌙 Familien- & Gruppen-Khatam — Taha Azan & Quran")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 Aktueller Juz: ${juzInfo.englishName} (Juz ${juzInfo.juzNumber} / 30)")
        appendLine("📄 Aktuelle Seite: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 Fortschritt: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} Seiten)")
        appendLine("🗓️ Heutiger Wird: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} Seiten")
        appendLine("⏳ Verbleibende Tage: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 Abgeschlossene Khatams: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("Schließe dich unserem gemeinsamen Khatam an und lies täglich mit 🤲")
      }

      AppLanguage.ES -> buildString {
        appendLine("🌙 Jatam del Corán en Grupo — Taha Azan & Quran")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 Yuz actual: ${juzInfo.englishName} (Yuz ${juzInfo.juzNumber} / 30)")
        appendLine("📄 Página actual: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 Progreso: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} páginas)")
        appendLine("🗓️ Lectura diaria: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} páginas")
        appendLine("⏳ Días restantes: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 Jatams completados: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("Únete a nuestro Jatam familiar y lee tu parte diaria con nosotros 🤲")
      }

      AppLanguage.EN -> buildString {
        appendLine("🌙 Family & Friends Quran Khatmah — Taha Azan & Quran")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("📖 Current Juz: ${juzInfo.englishName} (Juz ${juzInfo.juzNumber} of 30)")
        appendLine("📄 Current Page: $currentPage / ${khatmahPlan.totalMushafPages}")
        appendLine("📊 Khatmah Progress: $progressPercent% ($highestPage / ${khatmahPlan.totalMushafPages} pages)")
        appendLine("🗓️ Daily Wird: ${khatmahPlan.todayPagesRead} / ${khatmahPlan.dailyGoalPages} pages")
        appendLine("⏳ Days Remaining: ${khatmahPlan.daysRemaining}")
        if (khatmahPlan.totalKhatmahsCompleted > 0) {
          appendLine("🏆 Completed Khatmahs: ${khatmahPlan.totalKhatmahsCompleted}")
        }
        appendLine()
        append("Join our shared Khatmah and read your daily Juz together 🤲")
      }
    }
  }

  fun shareKhatmahProgress(
    context: Context,
    khatmahPlan: KhatmahPlanState,
    language: AppLanguage,
    chooserTitle: String,
  ) {
    val text = buildShareText(khatmahPlan = khatmahPlan, language = language)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
      context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
  }
}
