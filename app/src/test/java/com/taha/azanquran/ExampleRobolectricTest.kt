package com.taha.azanquran

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Taha Azan & Quran", appName)
    assertEquals("3.2.1", BuildConfig.VERSION_NAME)
    assertEquals(12, BuildConfig.VERSION_CODE)

    val arConfig = Configuration(context.resources.configuration).apply {
      setLocale(Locale.forLanguageTag("ar"))
    }
    val arContext = context.createConfigurationContext(arConfig)
    assertEquals("طه أذان وقرآن", arContext.getString(R.string.app_name))
  }
}
