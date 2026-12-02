package com.taha.azanquran.navigation

import android.net.Uri
import java.net.URI
import java.util.Locale

sealed class DeepLinkTarget {
  data object PrayerHome : DeepLinkTarget()
  data object Qibla : DeepLinkTarget()
  data class Athkar(val period: String? = null) : DeepLinkTarget()
  data class QuranSurah(val surahNumber: Int, val ayahNumber: Int? = null) : DeepLinkTarget()
  data object Khatmah : DeepLinkTarget()
  data object Settings : DeepLinkTarget()
}

object DeepLinkRouter {
  private const val SCHEME_CUSTOM = "taha"
  private const val SCHEME_HTTPS = "https"
  private const val WEB_HOST = "tahamostafa305.github.io"
  private val VALID_ATHKAR_PERIODS = setOf("morning", "evening")

  fun parse(uri: Uri?): DeepLinkTarget? = parse(uri?.toString())

  fun parse(rawUri: String?): DeepLinkTarget? {
    val trimmed = rawUri?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
    val host = parsed.host?.lowercase(Locale.ROOT).orEmpty()
    val rawSegments = parsed.path
      ?.split('/')
      ?.filter { it.isNotBlank() }
      .orEmpty()

    return when (scheme) {
      SCHEME_CUSTOM -> {
        if (host.isBlank()) return null
        resolveSection(section = host, args = rawSegments)
      }
      SCHEME_HTTPS -> {
        if (host != WEB_HOST) return null
        if (rawSegments.size < 3) return null
        if (!rawSegments[0].equals("Azan", ignoreCase = true)) return null
        if (!rawSegments[1].equals("open", ignoreCase = true)) return null
        val section = rawSegments[2].lowercase(Locale.ROOT)
        resolveSection(section = section, args = rawSegments.drop(3))
      }
      else -> null
    }
  }

  private fun resolveSection(section: String, args: List<String>): DeepLinkTarget? {
    return when (section) {
      "prayer", "prayers" -> DeepLinkTarget.PrayerHome
      "qibla" -> DeepLinkTarget.Qibla
      "athkar", "dhikr" -> {
        val period = args.firstOrNull()?.lowercase(Locale.ROOT)?.takeIf { it in VALID_ATHKAR_PERIODS }
        DeepLinkTarget.Athkar(period = period)
      }
      "khatmah" -> DeepLinkTarget.Khatmah
      "settings" -> DeepLinkTarget.Settings
      "quran" -> {
        if (args.isEmpty()) {
          DeepLinkTarget.QuranSurah(surahNumber = 0, ayahNumber = null)
        } else {
          val surah = args[0].toIntOrNull() ?: return null
          if (surah !in 1..114) return null
          val ayah = args.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
          DeepLinkTarget.QuranSurah(surahNumber = surah, ayahNumber = ayah)
        }
      }
      else -> null
    }
  }
}
