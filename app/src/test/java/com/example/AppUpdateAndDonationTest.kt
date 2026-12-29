package com.example

import com.example.domain.AppUpdateEngine
import com.example.domain.DonationSupportConfig
import com.example.domain.UpdateCheckState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppUpdateAndDonationTest {

    @Test
    fun versionComparisonAndRepoValidationWorkCleanly() {
        assertTrue(AppUpdateEngine.compareVersions("v1.2.0", "1.0") > 0)
        assertTrue(AppUpdateEngine.compareVersions("1.0.1", "1.0") > 0)
        assertEquals(0, AppUpdateEngine.compareVersions("v1.0.0", "1.0"))
        assertTrue(AppUpdateEngine.compareVersions("1.0.0", "1.1.0") < 0)
        assertEquals(0, AppUpdateEngine.compareVersions("invalid", "1.0"))

        assertTrue(AppUpdateEngine.isConfiguredRepo("ayushdev677/cadence"))
        assertFalse(AppUpdateEngine.isConfiguredRepo(""))
        assertFalse(AppUpdateEngine.isConfiguredRepo("https://github.com/a/b"))
        assertFalse(AppUpdateEngine.isConfiguredRepo("invalid repo"))

        assertTrue(AppUpdateEngine.isTrustedGitHubUrl("https://github.com/ayushdev677/cadence/releases/tag/v1.1.0"))
        assertTrue(AppUpdateEngine.isTrustedGitHubUrl("https://objects.githubusercontent.com/file.apk"))
        assertFalse(AppUpdateEngine.isTrustedGitHubUrl("http://github.com/ayushdev677/cadence"))
        assertFalse(AppUpdateEngine.isTrustedGitHubUrl("https://evil.example/github.com/file.apk"))
    }

    @Test
    fun autoCheckThrottleAndDismissSnoozeBehaveCorrectly() {
        val day = AppUpdateEngine.AUTO_CHECK_INTERVAL_MS
        assertTrue(AppUpdateEngine.shouldAutoCheck(0L, 10_000L))
        assertFalse(AppUpdateEngine.shouldAutoCheck(10_000L, 10_000L + day - 1L))
        assertTrue(AppUpdateEngine.shouldAutoCheck(10_000L, 10_000L + day))

        val releaseJson = """
            {
              "tag_name": "v1.2.0",
              "name": "Cadence 1.2.0",
              "html_url": "https://github.com/ayushdev677/cadence/releases/tag/v1.2.0",
              "body": "Smoother audio fades\nBug fixes",
              "published_at": "2026-12-27T10:00:00Z",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "cadence-v1.2.0.apk",
                  "size": 15728640,
                  "browser_download_url": "https://github.com/ayushdev677/cadence/releases/download/v1.2.0/cadence-v1.2.0.apk"
                }
              ]
            }
        """.trimIndent()
        val state = AppUpdateEngine.parseLatestReleaseJson(releaseJson, "1.0")
        assertTrue(state is UpdateCheckState.UpdateAvailable)
        val info = (state as UpdateCheckState.UpdateAvailable).release
        assertEquals("1.2.0", info.displayVersion)
        assertEquals("15.0 MB", info.formattedApkSize)
        assertTrue(info.preferredOpenUrl.endsWith(".apk"))
        assertFalse(AppUpdateEngine.shouldPromptUser(info, "v1.2.0"))
        assertTrue(AppUpdateEngine.shouldPromptUser(info, "v1.1.0"))

        val prereleaseJson = releaseJson.replace("\"prerelease\": false", "\"prerelease\": true")
        assertTrue(AppUpdateEngine.parseLatestReleaseJson(prereleaseJson, "1.0") is UpdateCheckState.UpToDate)

        val evilUrlJson = releaseJson.replace("https://github.com/ayushdev677/cadence/releases/tag/v1.2.0", "https://evil.example/app")
        assertTrue(AppUpdateEngine.parseLatestReleaseJson(evilUrlJson, "1.0") is UpdateCheckState.Error)
    }

    @Test
    fun donationConfigValidatesAmountsAndBuildsSafeUpiUri() {
        assertEquals(99, DonationSupportConfig.parseCustomAmount("99"))
        assertEquals(1500, DonationSupportConfig.parseCustomAmount("₹1,500"))
        assertNull(DonationSupportConfig.parseCustomAmount(""))
        assertNull(DonationSupportConfig.parseCustomAmount("0"))
        assertNull(DonationSupportConfig.parseCustomAmount("-50"))
        assertNull(DonationSupportConfig.parseCustomAmount("abc"))
        assertNull(DonationSupportConfig.parseCustomAmount("200000"))

        val withAmount = DonationSupportConfig.buildUpiPaymentUri(99)
        assertTrue(withAmount.startsWith("upi://pay?"))
        assertTrue(withAmount.contains("pa=ayush..badmosh%40fam"))
        assertTrue(withAmount.contains("pn=Ayush"))
        assertTrue(withAmount.contains("cu=INR"))
        assertTrue(withAmount.contains("am=99.00"))
        assertTrue(withAmount.contains("tn=Support%20Cadence"))

        val withoutAmount = DonationSupportConfig.buildUpiPaymentUri(null)
        assertFalse(withoutAmount.contains("am="))
    }
}
