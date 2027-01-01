package com.dawai.app.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiResponseParserTest {

    @Test
    fun parsesInteractionsApiV1StepsResponse() {
        val innerJson = """
            {
              "doctor_name": "د. سامي العلي",
              "prescription_date": "2026/12/30",
              "general_notes_arabic": "شرب كمية كافية من الماء",
              "medications": [
                {
                  "name_arabic": "أوغمنتين ١ جم",
                  "name_original": "Augmentin 1g",
                  "strength": "1000 ملجم",
                  "form": "TABLET",
                  "dose_quantity": "قرص واحد",
                  "frequency_type": "DAILY_SLOTS",
                  "daily_slots": ["BREAKFAST", "DINNER"],
                  "interval_hours": 12,
                  "meal_relation": "AFTER_MEAL",
                  "duration_days": 7,
                  "instructions_arabic": "قرص واحد مرتين يومياً بعد الأكل لمدة ٧ أيام",
                  "confidence": "HIGH",
                  "warning_note_arabic": "",
                  "crop_box": [-20, 40, 1200, 950]
                }
              ]
            }
        """.trimIndent().replace("\"", "\\\"").replace("\n", "")

        val interactionPayload = """
            {
              "id": "int_12345",
              "status": "completed",
              "steps": [
                {
                  "type": "user_input",
                  "content": [{"type": "text", "text": "analyze"}]
                },
                {
                  "type": "model_output",
                  "content": [{"type": "text", "text": "$innerJson"}]
                }
              ]
            }
        """.trimIndent()

        val result = GeminiResponseParser.extractPrescriptionFromInteractionResponse(interactionPayload)

        assertEquals("د. سامي العلي", result.doctorName)
        assertEquals(1, result.medications.size)
        val med = result.medications.first()
        assertEquals("أوغمنتين ١ جم", med.nameArabic)
        assertEquals("Augmentin 1g", med.nameOriginal)
        assertEquals(listOf("BREAKFAST", "DINNER"), med.dailySlots)
        // Clamped safely to 0..1000
        assertEquals(listOf(0, 40, 1000, 950), med.cropBox)
    }

    @Test
    fun stripsMarkdownCodeFencesFromOutputText() {
        val raw = """
            {
              "output_text": "```json\n{\"doctor_name\":\"عيادة النور\",\"prescription_date\":\"\",\"general_notes_arabic\":\"\",\"medications\":[]}\n```"
            }
        """.trimIndent()

        val result = GeminiResponseParser.extractPrescriptionFromInteractionResponse(raw)
        assertEquals("عيادة النور", result.doctorName)
        assertTrue(result.medications.isEmpty())
    }

    @Test
    fun invalidCropBoxReturnsEmptyList() {
        assertTrue(GeminiResponseParser.clampCropBox(listOf(500, 100, 400, 900)).isEmpty())
        assertTrue(GeminiResponseParser.clampCropBox(listOf(10, 20)).isEmpty())
    }

    @Test
    fun buildsResilientModelFallbackChain() {
        assertEquals(
            listOf("gemini-helium", "gemini-3.5-flash-lite"),
            GeminiPrescriptionAnalyzer.buildModelFallbackChain("gemini-helium")
        )
        assertEquals(
            listOf("gemini-4-neon", "gemini-3.5-flash-lite", "gemini-helium"),
            GeminiPrescriptionAnalyzer.buildModelFallbackChain("gemini-4-neon")
        )
        assertEquals(
            listOf("gemini-3.5-flash-lite", "gemini-helium"),
            GeminiPrescriptionAnalyzer.buildModelFallbackChain("gemini-3.5-flash-lite")
        )
    }

    @Test
    fun sanitizesApiKeyWithInvisibleRtlMarksAndQuotes() {
        val dirty = " \u200F\"AQ.Ab8RN6Test_Key\u200E\"\n "
        assertEquals(
            "AQ.Ab8RN6Test_Key",
            com.dawai.app.data.prefs.AppPreferences.sanitizeApiKey(dirty)
        )
    }

    @Test
    fun classifiesGeoBlockVsInvalidKeyVsRetryableErrors() {
        val geo = GeminiPrescriptionAnalyzer.classifyGoogleApiError(
            400,
            """{"error":{"code":400,"message":"User location is not supported for the API use.","status":"FAILED_PRECONDITION"}}"""
        )
        assertTrue(geo.messageArabic.contains("VPN"))
        assertEquals(false, geo.allowModelFallback)

        val badKey = GeminiPrescriptionAnalyzer.classifyGoogleApiError(
            400,
            """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        )
        assertTrue(badKey.messageArabic.contains("غير صالح"))
        assertEquals(false, badKey.allowModelFallback)

        val overloaded = GeminiPrescriptionAnalyzer.classifyGoogleApiError(503, """{"error":{"code":503}}""")
        assertEquals(true, overloaded.allowModelFallback)
    }
}
