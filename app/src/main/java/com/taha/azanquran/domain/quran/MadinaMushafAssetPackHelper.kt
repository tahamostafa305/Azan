package com.taha.azanquran.domain.quran

import android.content.Context
import android.os.Build
import com.google.android.play.core.assetpacks.AssetPackManagerFactory
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Resolves Madina Mushaf page files delivered via Google Play Asset Delivery
 * (`:mushaf_pages_pack`, deliveryType = `fast-follow`).
 *
 * Gracefully returns `null` / empty when running in sideloaded debug APKs,
 * Robolectric unit tests, or devices without Google Play Services so
 * [MadinaMushafPageCache] seamlessly falls back to bundled assets, disk cache, or HTTPS.
 */
object MadinaMushafAssetPackHelper {

  const val PACK_NAME: String = "mushaf_pages_pack"
  private const val SUB_DIR: String = "madina_pages"
  private const val PLAY_STORE_PACKAGE: String = "com.android.vending"
  private val fetchTriggered = AtomicBoolean(false)

  /**
   * Returns `true` when the app was installed from Google Play Store (`com.android.vending`).
   * Sideloaded GitHub Releases APKs and local debug installs return `false`.
   */
  fun isInstalledFromPlayStore(context: Context): Boolean = runCatching {
    val appCtx = context.applicationContext
    val pm = appCtx.packageManager
    val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      pm.getInstallSourceInfo(appCtx.packageName).installingPackageName
    } else {
      @Suppress("DEPRECATION")
      pm.getInstallerPackageName(appCtx.packageName)
    }
    installer == PLAY_STORE_PACKAGE
  }.getOrDefault(false)

  /**
   * Returns the resolved `madina_pages/` directory inside the installed Play Asset Pack,
   * or `null` if the pack has not been delivered yet.
   */
  fun resolvePackPagesDir(context: Context): File? {
    if (!isInstalledFromPlayStore(context)) return null
    val assetsPath = runCatching {
      AssetPackManagerFactory.getInstance(context.applicationContext)
        .getPackLocation(PACK_NAME)
        ?.assetsPath()
    }.getOrNull() ?: return null

    val dir = File(assetsPath, SUB_DIR)
    return dir.takeIf { it.isDirectory }
  }

  /**
   * Resolves a single page file (`page_%03d.webp` preferred, then `.png`) inside the
   * installed Play Asset Pack, or `null` if unavailable.
   */
  fun resolvePageFile(
    context: Context,
    pageNumber: Int,
    minValidBytes: Long = MadinaMushafPageCache.MIN_VALID_PAGE_BYTES,
  ): File? {
    val dir = resolvePackPagesDir(context) ?: return null
    return resolvePageFileInDir(dir, pageNumber, minValidBytes)
  }

  internal fun resolvePageFileInDir(
    pagesDir: File,
    pageNumber: Int,
    minValidBytes: Long = MadinaMushafPageCache.MIN_VALID_PAGE_BYTES,
  ): File? {
    if (!MadinaMushafPageCache.isValidPageNumber(pageNumber)) return null
    val webp = File(pagesDir, String.format(Locale.US, "page_%03d.webp", pageNumber))
    if (webp.isFile && webp.length() >= minValidBytes) return webp
    val png = File(pagesDir, String.format(Locale.US, "page_%03d.png", pageNumber))
    if (png.isFile && png.length() >= minValidBytes) return png
    return null
  }

  /**
   * Returns the set of filenames present in the installed Play Asset Pack's `madina_pages/` folder.
   */
  fun listAvailableFilenames(context: Context): Set<String> {
    val dir = resolvePackPagesDir(context) ?: return emptySet()
    return runCatching { dir.list()?.toHashSet() ?: emptySet() }.getOrDefault(emptySet())
  }

  /**
   * Requests Google Play to fetch the `fast-follow` Mushaf pack if it hasn't completed yet
   * (e.g., if delivery was deferred on metered data). Safe no-op on non-Play installs.
   */
  fun ensurePackFetched(context: Context) {
    if (!isInstalledFromPlayStore(context)) return
    if (resolvePackPagesDir(context) != null) return
    if (!fetchTriggered.compareAndSet(false, true)) return
    runCatching {
      AssetPackManagerFactory.getInstance(context.applicationContext)
        .fetch(listOf(PACK_NAME))
    }
  }
}
