package com.sahl.notes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class UpdaterTest {

    @Test
    fun parseVersionSegmentsHandlesPrefixAndSuffix() {
        assertEquals(listOf(0, 1, 0), Updater.parseVersionSegments("v0.1.0"))
        assertEquals(listOf(0, 2, 1), Updater.parseVersionSegments("V0.2.1"))
        assertEquals(listOf(1, 0, 0), Updater.parseVersionSegments(" 1.0.0 "))
        assertEquals(listOf(0, 3, 1), Updater.parseVersionSegments("v0.3.1-beta1"))
        assertEquals(listOf(2, 0), Updater.parseVersionSegments("v2.0+build4"))
        assertNull(Updater.parseVersionSegments("latest"))
        assertNull(Updater.parseVersionSegments("v0..1"))
        assertNull(Updater.parseVersionSegments(""))
    }

    @Test
    fun isNewerVersionComparesSemantically() {
        assertTrue(Updater.isNewerVersion("v0.2.0", "0.1.0"))
        assertTrue(Updater.isNewerVersion("0.1.1", "0.1.0"))
        assertTrue(Updater.isNewerVersion("v0.10.0", "0.2.0"))
        assertTrue(Updater.isNewerVersion("v1.0.0", "0.99.9"))
        assertTrue(Updater.isNewerVersion("v0.1.0.1", "0.1.0"))

        assertFalse(Updater.isNewerVersion("v0.1.0", "0.1.0"))
        assertFalse(Updater.isNewerVersion("v0.1", "0.1.0"))
        assertFalse(Updater.isNewerVersion("v0.0.9", "0.1.0"))
        assertFalse(Updater.isNewerVersion("invalid", "0.1.0"))
    }

    @Test
    fun parseTagFromReleaseUrlHandlesAbsoluteRelativeAndQuery() {
        assertEquals(
            "v0.2.0",
            Updater.parseTagFromReleaseUrl("https://github.com/AliSherif1309/SahlNotes/releases/tag/v0.2.0")
        )
        assertEquals(
            "v0.3.0",
            Updater.parseTagFromReleaseUrl("/AliSherif1309/SahlNotes/releases/tag/v0.3.0?src=app#top")
        )
        assertEquals(
            "v0.4.0",
            Updater.parseTagFromReleaseUrl("https://github.com/AliSherif1309/SahlNotes/releases/tag/v0.4.0/")
        )
        assertNull(Updater.parseTagFromReleaseUrl("https://github.com/AliSherif1309/SahlNotes/releases"))
        assertNull(Updater.parseTagFromReleaseUrl("https://github.com/AliSherif1309/SahlNotes/releases/tag/"))
    }

    @Test
    fun buildDirectApkUrlMatchesReleaseConvention() {
        assertEquals(
            "https://github.com/AliSherif1309/SahlNotes/releases/download/v0.2.0/SahlNotes-v0.2.0.apk",
            Updater.buildDirectApkUrl("v0.2.0")
        )
    }

    @Test
    fun checkForUpdateParsesApiReleaseAndPrefersNonDebugApk() {
        val json = """
            {
              "tag_name": "v0.2.0",
              "body": "Added checklist drag reorder\nMore notes",
              "assets": [
                {"name": "SahlNotes-v0.2.0-debug.apk", "browser_download_url": "https://example.com/debug.apk"},
                {"name": "SahlNotes-v0.2.0.apk", "browser_download_url": "https://example.com/SahlNotes-v0.2.0.apk"}
              ]
            }
        """.trimIndent()

        var webCalled = false
        val result = Updater.checkForUpdateInternal(
            currentVersion = "0.1.0",
            apiRequest = { Updater.HttpResponse(code = 200, body = json) },
            webLatestRequest = {
                webCalled = true
                Updater.HttpResponse(code = 500)
            }
        )

        assertFalse(webCalled)
        assertTrue(result is Updater.CheckResult.UpdateAvailable)
        val release = (result as Updater.CheckResult.UpdateAvailable).release
        assertEquals("v0.2.0", release.name)
        assertEquals("https://example.com/SahlNotes-v0.2.0.apk", release.apkUrl)
        assertEquals("Added checklist drag reorder", release.notes)
    }

    @Test
    fun checkForUpdateFallsBackToZeroRateLimitRedirectOnHttp403() {
        val result = Updater.checkForUpdateInternal(
            currentVersion = "0.1.0",
            apiRequest = { Updater.HttpResponse(code = 403, body = """{"message":"API rate limit exceeded"}""") },
            webLatestRequest = {
                Updater.HttpResponse(
                    code = 302,
                    location = "https://github.com/AliSherif1309/SahlNotes/releases/tag/v0.2.0"
                )
            }
        )

        assertTrue(result is Updater.CheckResult.UpdateAvailable)
        val release = (result as Updater.CheckResult.UpdateAvailable).release
        assertEquals("v0.2.0", release.name)
        assertEquals(
            "https://github.com/AliSherif1309/SahlNotes/releases/download/v0.2.0/SahlNotes-v0.2.0.apk",
            release.apkUrl
        )
        assertEquals(Updater.versionToCode("v0.2.0"), release.code)
    }

    @Test
    fun checkForUpdateReportsUpToDateViaRedirectOn429() {
        val result = Updater.checkForUpdateInternal(
            currentVersion = "0.1.0",
            apiRequest = { Updater.HttpResponse(code = 429) },
            webLatestRequest = {
                Updater.HttpResponse(
                    code = 302,
                    location = "https://github.com/AliSherif1309/SahlNotes/releases/tag/v0.1.0"
                )
            }
        )
        assertEquals(Updater.CheckResult.UpToDate("0.1.0"), result)
    }

    @Test
    fun checkForUpdateFallsBackOnTimeoutAndReportsFailureWhenBothFail() {
        val recovered = Updater.checkForUpdateInternal(
            currentVersion = "0.1.0",
            apiRequest = { throw SocketTimeoutException("Read timed out") },
            webLatestRequest = {
                Updater.HttpResponse(
                    code = 200,
                    finalUrl = "https://github.com/AliSherif1309/SahlNotes/releases/tag/v0.1.5"
                )
            }
        )
        assertTrue(recovered is Updater.CheckResult.UpdateAvailable)
        assertEquals("v0.1.5", (recovered as Updater.CheckResult.UpdateAvailable).release.name)

        val failed = Updater.checkForUpdateInternal(
            currentVersion = "0.1.0",
            apiRequest = { throw UnknownHostException("api.github.com") },
            webLatestRequest = { throw UnknownHostException("github.com") }
        )
        assertTrue(failed is Updater.CheckResult.Failed)
        assertEquals("No connection", (failed as Updater.CheckResult.Failed).reason)
    }
}
