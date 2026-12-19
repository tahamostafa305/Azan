package com.taha.azanquran.audio

import android.content.Context
import com.taha.azanquran.domain.model.QuranReciter
import java.io.File

object QuranAudioPlayerHolder {
  @Volatile private var instance: QuranAudioPlayer? = null

  @JvmOverloads
  fun get(
    context: Context,
    localFileProvider: ((QuranReciter, Int) -> File?)? = null,
  ): QuranAudioPlayer {
    val existing = instance
    if (existing != null) return existing
    return synchronized(this) {
      val appCtx = context.applicationContext ?: context
      instance ?: QuranAudioPlayer(
        appContext = appCtx,
        localFileProvider = localFileProvider,
      ).also { instance = it }
    }
  }

  internal fun isHeld(player: QuranAudioPlayer): Boolean = instance === player

  internal fun clearForTests() {
    instance?.release()
    instance = null
  }
}
