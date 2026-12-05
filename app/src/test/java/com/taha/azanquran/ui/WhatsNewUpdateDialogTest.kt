package com.taha.azanquran.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.taha.azanquran.ui.components.WhatsNewUpdateDialog
import com.taha.azanquran.update.GitHubReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WhatsNewUpdateDialogTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun whatsNewDialog_rendersArabicBulletsAndTriggersButtons() {
    var updated = 0
    var dismissed = 0
    val release = GitHubReleaseInfo(
      versionName = "3.3.1",
      releaseNotes = "- **إضافة** وقت محدد لتذكير الصلاة على النبي\n- خيار جديد: تكبيرتان فقط",
      apkDownloadUrl = "https://github.com/tahamostafa305/Azan/releases/download/v3.3.1/app-release.apk",
    )

    composeRule.setContent {
      MaterialTheme {
        WhatsNewUpdateDialog(
          release = release,
          isRtl = true,
          onUpdateNow = { updated++ },
          onDismiss = { dismissed++ },
        )
      }
    }

    composeRule.onNodeWithText("الجديد في التحديث").assertIsDisplayed()
    composeRule.onNodeWithTag("whats_new_version_text").assertTextContains("3.3.1", substring = true)
    composeRule.onNodeWithTag("whats_new_notes_body").assertIsDisplayed()
    composeRule.onNodeWithText("تحديث الآن").assertIsDisplayed().performClick()
    composeRule.onNodeWithText("لاحقاً").assertIsDisplayed().performClick()

    assertEquals(1, updated)
    assertEquals(1, dismissed)
  }

  @Test
  fun whatsNewDialog_emptyNotesStillShowsVersionOnly() {
    val release = GitHubReleaseInfo(
      versionName = "3.3.1",
      releaseNotes = "",
      apkDownloadUrl = "https://github.com/tahamostafa305/Azan/releases/download/v3.3.1/app-release.apk",
    )

    composeRule.setContent {
      MaterialTheme {
        WhatsNewUpdateDialog(
          release = release,
          isRtl = true,
          onUpdateNow = {},
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithText("الجديد في التحديث").assertIsDisplayed()
    composeRule.onNodeWithTag("whats_new_version_text").assertTextContains("3.3.1", substring = true)
    composeRule.onNodeWithTag("whats_new_notes_body").assertDoesNotExist()
    composeRule.onNodeWithText("تحديث الآن").assertIsDisplayed()
    composeRule.onNodeWithText("لاحقاً").assertIsDisplayed()
  }
}
