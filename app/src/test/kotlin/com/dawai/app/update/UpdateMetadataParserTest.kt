package com.dawai.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateMetadataParserTest {

    @Test
    fun parsesVersionJsonWithArabicReleaseNotes() {
        val raw = """
            {
              "versionCode": 4,
              "versionName": "1.4",
              "apkUrl": "https://github.com/Elamin75/Dawai/releases/download/v4/Dawai.apk",
              "headlineAr": "ما الجديد في تحديث «دوائي»",
              "releaseNotesAr": [
                "تحديثات تلقائية داخل التطبيق.",
                "تحسين سرعة قراءة الوصفات."
              ]
            }
        """.trimIndent()

        val parsed = UpdateMetadataParser.parseVersionJson(raw)
        assertNotNull(parsed)
        assertEquals(4, parsed!!.versionCode)
        assertEquals("1.4", parsed.versionName)
        assertEquals("https://github.com/Elamin75/Dawai/releases/download/v4/Dawai.apk", parsed.apkUrl)
        assertEquals(2, parsed.releaseNotesAr.size)
    }

    @Test
    fun parsesFallbackGitHubLatestReleasePayload() {
        val raw = """
            {
              "tag_name": "v7",
              "assets": [
                {
                  "name": "Dawai.aab",
                  "browser_download_url": "https://github.com/Elamin75/Dawai/releases/download/v7/Dawai.aab"
                },
                {
                  "name": "Dawai.apk",
                  "browser_download_url": "https://github.com/Elamin75/Dawai/releases/download/v7/Dawai.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = UpdateMetadataParser.parseGitHubLatestReleaseJson(raw)
        assertNotNull(parsed)
        assertEquals(7, parsed!!.versionCode)
        assertEquals("1.7", parsed.versionName)
        assertEquals("https://github.com/Elamin75/Dawai/releases/download/v7/Dawai.apk", parsed.apkUrl)
    }

    @Test
    fun rejectsInvalidOrZeroVersionMetadata() {
        assertNull(UpdateMetadataParser.parseVersionJson("""{"versionCode": 0}"""))
        assertNull(UpdateMetadataParser.parseGitHubLatestReleaseJson("""{"tag_name": "invalid"}"""))
    }
}
