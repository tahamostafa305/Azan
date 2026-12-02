package com.taha.azanquran.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GitHubAppUpdateControllerTest {

  @Test
  fun isNewerVersion_comparesSemanticVersionsAccurately() {
    assertTrue(GitHubAppUpdateController.isNewerVersion("3.1.0", "3.0.0"))
    assertTrue(GitHubAppUpdateController.isNewerVersion("v3.0.1", "3.0.0"))
    assertTrue(GitHubAppUpdateController.isNewerVersion("4.0.0", "3.9.9"))
    assertFalse(GitHubAppUpdateController.isNewerVersion("3.0.0", "3.0.0"))
    assertFalse(GitHubAppUpdateController.isNewerVersion("2.9.9", "3.0.0"))
    assertFalse(GitHubAppUpdateController.isNewerVersion("v3.0.0-beta", "3.0.0"))
  }

  @Test
  fun isTrustedDownloadUrl_allowsOnlyGitHubHttpsHosts() {
    assertTrue(
      GitHubAppUpdateController.isTrustedDownloadUrl(
        "https://github.com/taha/taha-azan-clean-sync/releases/download/v3.1.0/app-release.apk"
      )
    )
    assertTrue(
      GitHubAppUpdateController.isTrustedDownloadUrl(
        "https://objects.githubusercontent.com/github-production-release-asset/app.apk"
      )
    )
    assertFalse(GitHubAppUpdateController.isTrustedDownloadUrl("http://github.com/taha/app.apk"))
    assertFalse(GitHubAppUpdateController.isTrustedDownloadUrl("https://evil.example.com/app.apk"))
  }

  @Test
  fun parseReleaseJson_extractsNewerApkAndRejectsUntrustedOrOlderReleases() {
    val validJson = """
      {
        "tag_name": "v3.1.0",
        "body": "إصلاحات وتحسينات جديدة",
        "assets": [
          {
            "name": "checksums.txt",
            "browser_download_url": "https://github.com/user/repo/releases/download/v3.1.0/checksums.txt"
          },
          {
            "name": "taha-azan-v3.1.0.apk",
            "browser_download_url": "https://github.com/user/repo/releases/download/v3.1.0/taha-azan-v3.1.0.apk"
          }
        ]
      }
    """.trimIndent()

    val parsed = GitHubAppUpdateController.parseReleaseJson(validJson, "3.0.0")
    assertNotNull(parsed)
    assertEquals("3.1.0", parsed?.versionName)
    assertEquals("إصلاحات وتحسينات جديدة", parsed?.releaseNotes)
    assertTrue(parsed?.apkDownloadUrl?.endsWith(".apk") == true)

    assertNull(GitHubAppUpdateController.parseReleaseJson(validJson, "3.1.0"))

    val untrustedJson = validJson.replace("https://github.com/", "https://evil.example/")
    assertNull(GitHubAppUpdateController.parseReleaseJson(untrustedJson, "3.0.0"))
  }

  @Test
  fun parseReleaseJson_excludesWearApkAndSelectsPhoneApk() {
    val mixedAssetsJson = """
      {
        "tag_name": "v3.2.0",
        "body": "Wear + Phone release",
        "assets": [
          {
            "name": "taha-azan-wear-v3.2.0.apk",
            "browser_download_url": "https://github.com/user/repo/releases/download/v3.2.0/taha-azan-wear-v3.2.0.apk"
          },
          {
            "name": "taha-azan-phone-v3.2.0.apk",
            "browser_download_url": "https://github.com/user/repo/releases/download/v3.2.0/taha-azan-phone-v3.2.0.apk"
          }
        ]
      }
    """.trimIndent()

    val parsed = GitHubAppUpdateController.parseReleaseJson(mixedAssetsJson, "3.1.0")
    assertNotNull(parsed)
    assertEquals("3.2.0", parsed?.versionName)
    assertEquals(
      "https://github.com/user/repo/releases/download/v3.2.0/taha-azan-phone-v3.2.0.apk",
      parsed?.apkDownloadUrl,
    )

    val wearOnlyJson = """
      {
        "tag_name": "v3.2.0",
        "body": "Wear only release",
        "assets": [
          {
            "name": "taha-azan-WearOS-v3.2.0.apk",
            "browser_download_url": "https://github.com/user/repo/releases/download/v3.2.0/taha-azan-WearOS-v3.2.0.apk"
          }
        ]
      }
    """.trimIndent()

    assertNull(GitHubAppUpdateController.parseReleaseJson(wearOnlyJson, "3.1.0"))
  }
}
