package com.taha.azanquran.domain.quran

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pixel bounding box of a single horizontal line segment belonging to an Ayah
 * on a 1024x1656 authentic Madina Mushaf page image.
 */
data class MadinaAyahLineRect(
  val pageNumber: Int,
  val surahNumber: Int,
  val ayahNumber: Int,
  val minX: Int,
  val minY: Int,
  val maxX: Int,
  val maxY: Int,
)

/**
 * 100% offline repository of exact per-line Ayah bounding boxes for all 604 Madina Mushaf pages
 * (6,236 Ayahs, 13,766 line segments) loaded lazily from `assets/madina_ayah_bounds.bin` (~188 KB).
 *
 * Powers real-time synchronized Ayah highlighting during recitation and direct touch hit-testing
 * on the authentic Madina Mushaf page images.
 */
object MadinaAyahBoundsRepository {

  const val ASSET_PATH: String = "madina_ayah_bounds.bin"
  const val DEFAULT_REF_WIDTH: Float = 1024f
  const val DEFAULT_REF_HEIGHT: Float = 1656f

  private val loadLock = Any()

  @Volatile
  private var cachedByPage: Map<Int, List<MadinaAyahLineRect>>? = null

  @Volatile
  private var refWidthPx: Float = DEFAULT_REF_WIDTH

  @Volatile
  private var refHeightPx: Float = DEFAULT_REF_HEIGHT

  fun referenceWidth(): Float = refWidthPx
  fun referenceHeight(): Float = refHeightPx

  fun getCachedPageBounds(pageNumber: Int): List<MadinaAyahLineRect>? =
    cachedByPage?.get(pageNumber)

  suspend fun loadPageBounds(
    context: Context,
    pageNumber: Int,
  ): List<MadinaAyahLineRect> {
    cachedByPage?.let { return it[pageNumber].orEmpty() }
    return withContext(Dispatchers.IO) {
      ensureLoaded(context.applicationContext)[pageNumber].orEmpty()
    }
  }

  private fun ensureLoaded(appContext: Context): Map<Int, List<MadinaAyahLineRect>> {
    cachedByPage?.let { return it }
    synchronized(loadLock) {
      cachedByPage?.let { return it }
      val parsed = runCatching {
        appContext.assets.open(ASSET_PATH).use { stream ->
          parseBinaryBounds(stream.readBytes())
        }
      }.getOrDefault(ParsedBounds(DEFAULT_REF_WIDTH, DEFAULT_REF_HEIGHT, emptyMap()))
      refWidthPx = parsed.refWidth
      refHeightPx = parsed.refHeight
      cachedByPage = parsed.byPage
      return parsed.byPage
    }
  }

  internal data class ParsedBounds(
    val refWidth: Float,
    val refHeight: Float,
    val byPage: Map<Int, List<MadinaAyahLineRect>>,
  )

  internal fun parseBinaryBounds(bytes: ByteArray): ParsedBounds {
    if (bytes.size < 12) {
      return ParsedBounds(DEFAULT_REF_WIDTH, DEFAULT_REF_HEIGHT, emptyMap())
    }
    DataInputStream(ByteArrayInputStream(bytes)).use { input ->
      val m0 = input.readByte().toInt().toChar()
      val m1 = input.readByte().toInt().toChar()
      val m2 = input.readByte().toInt().toChar()
      val m3 = input.readByte().toInt().toChar()
      if (m0 != 'M' || m1 != 'A' || m2 != 'B' || m3 != '1') {
        return ParsedBounds(DEFAULT_REF_WIDTH, DEFAULT_REF_HEIGHT, emptyMap())
      }
      val refW = input.readUnsignedShort().coerceAtLeast(1).toFloat()
      val refH = input.readUnsignedShort().coerceAtLeast(1).toFloat()
      val count = input.readInt().coerceIn(0, 100_000)
      val byPage = HashMap<Int, MutableList<MadinaAyahLineRect>>(604)
      for (i in 0 until count) {
        val page = input.readUnsignedShort()
        val sura = input.readUnsignedShort()
        val ayah = input.readUnsignedShort()
        val minX = input.readUnsignedShort()
        val minY = input.readUnsignedShort()
        val maxX = input.readUnsignedShort()
        val maxY = input.readUnsignedShort()
        byPage.getOrPut(page) { ArrayList(24) }.add(
          MadinaAyahLineRect(
            pageNumber = page,
            surahNumber = sura,
            ayahNumber = ayah,
            minX = minX,
            minY = minY,
            maxX = maxX,
            maxY = maxY,
          )
        )
      }
      return ParsedBounds(refW, refH, byPage)
    }
  }

  /**
   * Finds the `(surahNumber, ayahNumber)` under a normalized point `(normX, normY)` in `[0f..1f]`
   * relative to the Madina Mushaf page image bounds.
   */
  fun findAyahAtNormalizedPoint(
    pageRects: List<MadinaAyahLineRect>,
    normX: Float,
    normY: Float,
    refWidth: Float = refWidthPx,
    refHeight: Float = refHeightPx,
  ): Pair<Int, Int>? {
    if (pageRects.isEmpty() || normX !in 0f..1f || normY !in 0f..1f) return null
    val px = normX * refWidth
    val py = normY * refHeight
    val padX = 12f
    val padY = 14f

    // Exact hit first
    pageRects.firstOrNull { r ->
      px >= r.minX && px <= r.maxX && py >= r.minY && py <= r.maxY
    }?.let { return it.surahNumber to it.ayahNumber }

    // Tolerant hit within slight padding around diacritics/inter-line spacing
    var bestMatch: MadinaAyahLineRect? = null
    var bestDistSq = Float.MAX_VALUE
    for (r in pageRects) {
      if (px >= r.minX - padX && px <= r.maxX + padX && py >= r.minY - padY && py <= r.maxY + padY) {
        val clampedX = px.coerceIn(r.minX.toFloat(), r.maxX.toFloat())
        val clampedY = py.coerceIn(r.minY.toFloat(), r.maxY.toFloat())
        val dx = px - clampedX
        val dy = py - clampedY
        val distSq = dx * dx + dy * dy
        if (distSq < bestDistSq) {
          bestDistSq = distSq
          bestMatch = r
        }
      }
    }
    return bestMatch?.let { it.surahNumber to it.ayahNumber }
  }

  /**
   * Authentic King Fahd Madina Mushaf Arabic ordinal Juz header text (e.g., `الجُزْءُ الأَوَّلُ`).
   */
  fun arabicJuzOrdinalName(juzNumber: Int): String = when (juzNumber) {
    1 -> "الجُزْءُ الأَوَّلُ"
    2 -> "الجُزْءُ الثَّانِي"
    3 -> "الجُزْءُ الثَّالِثُ"
    4 -> "الجُزْءُ الرَّابِعُ"
    5 -> "الجُزْءُ الخَامِسُ"
    6 -> "الجُزْءُ السَّادِسُ"
    7 -> "الجُزْءُ السَّابِعُ"
    8 -> "الجُزْءُ الثَّامِنُ"
    9 -> "الجُزْءُ التَّاسِعُ"
    10 -> "الجُزْءُ العَاشِرُ"
    11 -> "الجُزْءُ الحَادِيَ عَشَرَ"
    12 -> "الجُزْءُ الثَّانِيَ عَشَرَ"
    13 -> "الجُزْءُ الثَّالِثَ عَشَرَ"
    14 -> "الجُزْءُ الرَّابِعَ عَشَرَ"
    15 -> "الجُزْءُ الخَامِسَ عَشَرَ"
    16 -> "الجُزْءُ السَّادِسَ عَشَرَ"
    17 -> "الجُزْءُ السَّابِعَ عَشَرَ"
    18 -> "الجُزْءُ الثَّامِنَ عَشَرَ"
    19 -> "الجُزْءُ التَّاسِعَ عَشَرَ"
    20 -> "الجُزْءُ العِشْرُونَ"
    21 -> "الجُزْءُ الحَادِي وَالعِشْرُونَ"
    22 -> "الجُزْءُ الثَّانِي وَالعِشْرُونَ"
    23 -> "الجُزْءُ الثَّالِثُ وَالعِشْرُونَ"
    24 -> "الجُزْءُ الرَّابِعُ وَالعِشْرُونَ"
    25 -> "الجُزْءُ الخَامِسُ وَالعِشْرُونَ"
    26 -> "الجُزْءُ السَّادِسُ وَالعِشْرُونَ"
    27 -> "الجُزْءُ السَّابِعُ وَالعِشْرُونَ"
    28 -> "الجُزْءُ الثَّامِنُ وَالعِشْرُونَ"
    29 -> "الجُزْءُ التَّاسِعُ وَالعِشْرُونَ"
    30 -> "الجُزْءُ الثَّلاثُونَ"
    else -> "الجُزْءُ ${QuranCatalog.toArabicIndicDigits(juzNumber)}"
  }
}
