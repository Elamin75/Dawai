package com.dawai.app.data.ai

import com.dawai.app.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

class PrescriptionAnalysisException(message: String) : Exception(message)

object GeminiResponseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun extractPrescriptionFromInteractionResponse(rawBody: String): ExtractedPrescription {
        val root = runCatching { json.parseToJsonElement(rawBody).jsonObject }
            .getOrElse { throw PrescriptionAnalysisException("تعذر قراءة استجابة الخادم. يرجى المحاولة مرة أخرى.") }

        val outputText = extractOutputText(root)
            ?.let(::stripMarkdownCodeFences)
            ?.trim()
            .orEmpty()

        if (outputText.isBlank()) {
            throw PrescriptionAnalysisException("لم يتم العثور على بيانات أدوية في الصورة. يرجى التقاط صورة أوضح للوصفة.")
        }

        val parsed = runCatching {
            json.decodeFromString(ExtractedPrescription.serializer(), outputText)
        }.getOrElse {
            throw PrescriptionAnalysisException("تعذر تحليل تفاصيل الوصفة تلقائياً. يرجى التقاط صورة أكثر وضوحاً.")
        }

        return parsed.copy(
            medications = parsed.medications.map { med ->
                med.copy(cropBox = clampCropBox(med.cropBox))
            }
        )
    }

    fun clampCropBox(raw: List<Int>): List<Int> {
        if (raw.size != 4) return emptyList()
        val yMin = raw[0].coerceIn(0, 1000)
        val xMin = raw[1].coerceIn(0, 1000)
        val yMax = raw[2].coerceIn(0, 1000)
        val xMax = raw[3].coerceIn(0, 1000)
        if (yMax <= yMin || xMax <= xMin) return emptyList()
        return listOf(yMin, xMin, yMax, xMax)
    }

    private fun extractOutputText(root: JsonObject): String? {
        // 1. Direct convenience field if present
        root["output_text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { return it }

        // 2. Standard Interactions API v1 steps array
        val steps = root["steps"]?.jsonArray ?: return null
        val trailingModelTexts = mutableListOf<String>()
        for (stepElement in steps) {
            val stepObj = stepElement as? JsonObject ?: continue
            val stepType = stepObj["type"]?.jsonPrimitive?.contentOrNull
            if (stepType == "model_output") {
                val contentArray = stepObj["content"] as? JsonArray ?: continue
                val builder = StringBuilder()
                for (item in contentArray) {
                    val itemObj = item as? JsonObject ?: continue
                    if (itemObj["type"]?.jsonPrimitive?.contentOrNull == "text") {
                        itemObj["text"]?.jsonPrimitive?.contentOrNull?.let { builder.append(it) }
                    }
                }
                if (builder.isNotBlank()) {
                    trailingModelTexts.add(builder.toString())
                }
            }
        }
        return trailingModelTexts.lastOrNull()
    }

    private fun stripMarkdownCodeFences(text: String): String {
        val trimmed = text.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewLine = trimmed.indexOf('\n')
        val withoutStart = if (firstNewLine >= 0) trimmed.substring(firstNewLine + 1) else trimmed.removePrefix("```")
        return withoutStart.removeSuffix("```").trim()
    }
}

class GeminiPrescriptionAnalyzer {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val fastFailoverClient = client.newBuilder()
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun analyzePrescription(
        base64Jpeg: String,
        apiKey: String,
        model: String
    ): ExtractedPrescription = withContext(Dispatchers.IO) {
        val cleanKey = AppPreferences.sanitizeApiKey(apiKey)
        if (cleanKey.isBlank()) {
            throw PrescriptionAnalysisException(
                "لم يتم إدخال مفتاح Gemini API بعد. يمكنك إضافته من تبويب (العائلة والإعدادات) أو تجربة الوصفة التجريبية."
            )
        }

        val candidates = buildModelFallbackChain(model)
        var lastError: PrescriptionAnalysisException? = null

        for ((index, candidateModel) in candidates.withIndex()) {
            val hasNextFallback = index < candidates.lastIndex
            val payload = buildRequestPayload(base64Jpeg = base64Jpeg, model = candidateModel)
            val request = Request.Builder()
                .url(INTERACTIONS_ENDPOINT)
                .addHeader("x-goog-api-key", cleanKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val httpClient = if (hasNextFallback) fastFailoverClient else client
            val response = try {
                httpClient.newCall(request).execute()
            } catch (e: SocketTimeoutException) {
                lastError = PrescriptionAnalysisException("استغرق التحليل وقتاً أطول من المعتاد. يرجى المحاولة مرة أخرى.")
                if (hasNextFallback) continue else throw lastError
            } catch (e: IOException) {
                val msg = e.message.orEmpty()
                if (hasNextFallback && msg.contains("Canceled", ignoreCase = true)) {
                    lastError = PrescriptionAnalysisException("استغرق النموذج الأساسي وقتاً طويلاً وجارٍ التبديل لنموذج أسرع.")
                    continue
                }
                throw PrescriptionAnalysisException("تعذر الاتصال بالإنترنت. يرجى التحقق من الشبكة ثم إعادة المحاولة.")
            }

            val parsedOrNull = response.use { res ->
                val bodyString = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val classified = classifyGoogleApiError(res.code, bodyString)
                    if (classified.allowModelFallback && hasNextFallback) {
                        lastError = PrescriptionAnalysisException(classified.messageArabic)
                        return@use null
                    }
                    throw PrescriptionAnalysisException(classified.messageArabic)
                }
                GeminiResponseParser.extractPrescriptionFromInteractionResponse(bodyString)
            }

            if (parsedOrNull != null) {
                return@withContext parsedOrNull
            }
        }

        throw lastError ?: PrescriptionAnalysisException("تعذر قراءة الوصفة حالياً. يرجى المحاولة بعد قليل.")
    }

    suspend fun testConnection(
        apiKey: String,
        preferredModel: String
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = AppPreferences.sanitizeApiKey(apiKey)
        if (cleanKey.isBlank()) {
            throw PrescriptionAnalysisException("يرجى لصق مفتاح Gemini API أولاً.")
        }

        val candidates = buildModelFallbackChain(preferredModel)
        var lastError: PrescriptionAnalysisException? = null

        for ((index, candidateModel) in candidates.withIndex()) {
            val hasNextFallback = index < candidates.lastIndex
            val payload = buildJsonObject {
                put("model", candidateModel)
                put("store", false)
                put("input", "أجب بكلمة: جاهز")
            }
            val request = Request.Builder()
                .url(INTERACTIONS_ENDPOINT)
                .addHeader("x-goog-api-key", cleanKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val response = try {
                fastFailoverClient.newCall(request).execute()
            } catch (e: IOException) {
                lastError = PrescriptionAnalysisException("تعذر الاتصال بخادم Gemini. تحقق من الإنترنت أو VPN.")
                if (hasNextFallback) continue else throw lastError
            }

            val ok = response.use { res ->
                val bodyString = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val classified = classifyGoogleApiError(res.code, bodyString)
                    if (classified.allowModelFallback && hasNextFallback) {
                        lastError = PrescriptionAnalysisException(classified.messageArabic)
                        return@use false
                    }
                    throw PrescriptionAnalysisException(classified.messageArabic)
                }
                true
            }
            if (ok) {
                return@withContext "الاتصال ناجح ✓ المفتاح يعمل وجاهز لقراءة الوصفات (النموذج: $candidateModel)"
            }
        }

        throw lastError ?: PrescriptionAnalysisException("تعذر الاتصال بخدمة Gemini حالياً.")
    }

    internal fun buildRequestPayload(base64Jpeg: String, model: String): JsonObject {
        return buildJsonObject {
            put("model", model)
            put("store", false)
            put("system_instruction", SYSTEM_INSTRUCTION_AR)
            put("input", buildJsonArray {
                add(buildJsonObject {
                    put("type", "image")
                    put("mime_type", "image/jpeg")
                    put("data", base64Jpeg)
                })
                add(buildJsonObject {
                    put("type", "text")
                    put(
                        "text",
                        "اقرأ هذه الوصفة الطبية أو ملصق علبة الدواء (قد تحتوي على خط يد أو طباعة بالعربية أو الإنجليزية واختصارات طبية مثل OD, BID, TID, QID, HS, pc, ac, SOS, 1x3). " +
                            "استخرج كل دواء وترجم تعليمات الجرعة والتوقيت إلى عربية مبسطة وواضحة جداً للمريض، مع تحديد إحداثيات crop_box [ymin, xmin, ymax, xmax] من 0 إلى 1000 لكل دواء."
                    )
                })
            })
            put("response_format", buildJsonObject {
                put("type", "text")
                put("mime_type", "application/json")
                put("schema", buildResponseSchema())
            })
        }
    }

    private fun buildResponseSchema(): JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("doctor_name", buildJsonObject {
                put("type", "string")
                put("description", "اسم الطبيب أو العيادة إن وجد، وإلا نص فارغ")
            })
            put("prescription_date", buildJsonObject {
                put("type", "string")
                put("description", "تاريخ الوصفة إن وجد، وإلا نص فارغ")
            })
            put("general_notes_arabic", buildJsonObject {
                put("type", "string")
                put("description", "أي ملاحظات عامة للطبيب مترجمة للعربية")
            })
            put("medications", buildJsonObject {
                put("type", "array")
                put("items", buildJsonObject {
                    put("type", "object")
                    put("properties", buildJsonObject {
                        put("name_arabic", buildJsonObject {
                            put("type", "string")
                            put("description", "اسم الدواء مكتوباً بالعربية بشكل واضح للمريض")
                        })
                        put("name_original", buildJsonObject {
                            put("type", "string")
                            put("description", "الاسم التجاري أو العلمي الأصلي كما هو مكتوب على الوصفة")
                        })
                        put("strength", buildJsonObject {
                            put("type", "string")
                            put("description", "التركيز مثل 500 ملجم أو 250 ملجم/5مل")
                        })
                        put("form", buildJsonObject {
                            put("type", "string")
                            put("enum", buildJsonArray {
                                MedicationForm.entries.forEach { add(JsonPrimitive(it.code)) }
                            })
                        })
                        put("dose_quantity", buildJsonObject {
                            put("type", "string")
                            put("description", "الكمية في الجرعة الواحدة بالعربية مثل: قرص واحد، كبسولتان، 5 مل")
                        })
                        put("frequency_type", buildJsonObject {
                            put("type", "string")
                            put("enum", buildJsonArray {
                                add(JsonPrimitive("DAILY_SLOTS"))
                                add(JsonPrimitive("EVERY_X_HOURS"))
                                add(JsonPrimitive("AS_NEEDED"))
                            })
                        })
                        put("daily_slots", buildJsonObject {
                            put("type", "array")
                            put("items", buildJsonObject {
                                put("type", "string")
                                put("enum", buildJsonArray {
                                    RoutineSlot.entries.forEach { add(JsonPrimitive(it.code)) }
                                })
                            })
                            put("description", "الأوقات المناسبة للجرعات اليومية من روتين المريض")
                        })
                        put("interval_hours", buildJsonObject {
                            put("type", "integer")
                            put("description", "عدد الساعات بين الجرعات إذا كان كل 6 أو 8 أو 12 ساعة، وإلا 0")
                        })
                        put("meal_relation", buildJsonObject {
                            put("type", "string")
                            put("enum", buildJsonArray {
                                MealRelation.entries.forEach { add(JsonPrimitive(it.code)) }
                            })
                        })
                        put("duration_days", buildJsonObject {
                            put("type", "integer")
                            put("description", "مدة العلاج بالأيام، أو 0 إذا كان علاجاً مزمناً أو لم تُذكر مدة")
                        })
                        put("instructions_arabic", buildJsonObject {
                            put("type", "string")
                            put("description", "ملخص واضح للجرعة والتوقيت بالعربية المبسطة")
                        })
                        put("confidence", buildJsonObject {
                            put("type", "string")
                            put("enum", buildJsonArray {
                                add(JsonPrimitive("HIGH"))
                                add(JsonPrimitive("MEDIUM"))
                                add(JsonPrimitive("LOW"))
                            })
                        })
                        put("warning_note_arabic", buildJsonObject {
                            put("type", "string")
                            put("description", "رسالة تنبيه للمريض بالعربية إذا كان الخط أو الجرعة غير واضحة، وإلا نص فارغ")
                        })
                        put("crop_box", buildJsonObject {
                            put("type", "array")
                            put("items", buildJsonObject { put("type", "integer") })
                            put("description", "مربع إحداثيات سطر الدواء في الصورة [ymin, xmin, ymax, xmax] بقيم من 0 إلى 1000")
                        })
                    })
                    put("required", buildJsonArray {
                        add(JsonPrimitive("name_arabic"))
                        add(JsonPrimitive("name_original"))
                        add(JsonPrimitive("strength"))
                        add(JsonPrimitive("form"))
                        add(JsonPrimitive("dose_quantity"))
                        add(JsonPrimitive("frequency_type"))
                        add(JsonPrimitive("daily_slots"))
                        add(JsonPrimitive("interval_hours"))
                        add(JsonPrimitive("meal_relation"))
                        add(JsonPrimitive("duration_days"))
                        add(JsonPrimitive("instructions_arabic"))
                        add(JsonPrimitive("confidence"))
                        add(JsonPrimitive("warning_note_arabic"))
                        add(JsonPrimitive("crop_box"))
                    })
                })
            })
        })
        put("required", buildJsonArray {
            add(JsonPrimitive("doctor_name"))
            add(JsonPrimitive("prescription_date"))
            add(JsonPrimitive("general_notes_arabic"))
            add(JsonPrimitive("medications"))
        })
    }

    internal data class ClassifiedApiError(
        val messageArabic: String,
        val allowModelFallback: Boolean
    )

    companion object {
        private const val INTERACTIONS_ENDPOINT = "https://generativelanguage.googleapis.com/v1/interactions"

        internal fun buildModelFallbackChain(preferredModel: String): List<String> {
            val primary = preferredModel.trim().ifBlank { "gemini-helium" }
            return listOf(primary, "gemini-3.5-flash-lite", "gemini-helium").distinct()
        }

        internal fun classifyGoogleApiError(httpCode: Int, rawBody: String): ClassifiedApiError {
            val lower = rawBody.lowercase()
            val detailMessage = extractServerMessage(rawBody)

            if (lower.contains("user location is not supported") || lower.contains("failed_precondition")) {
                return ClassifiedApiError(
                    messageArabic = "خدمة Gemini غير متاحة مباشرة في منطقتك الجغرافية عبر شبكة الهاتف الحالية (الموقع الجغرافي غير مدعوم من Google). يرجى تشغيل VPN على الهاتف ثم إعادة المحاولة.",
                    allowModelFallback = false
                )
            }

            if (httpCode == 401 || httpCode == 403 ||
                lower.contains("api key not valid") ||
                lower.contains("api_key_invalid") ||
                lower.contains("access_token_type_unsupported") ||
                lower.contains("api_key_service_blocked") ||
                lower.contains("unrestricted")
            ) {
                return ClassifiedApiError(
                    messageArabic = "مفتاح Gemini API غير صالح أو غير مكتمل. تأكد من لصق المفتاح كاملاً في الإعدادات ثم اضغط (حفظ واختبار الاتصال).",
                    allowModelFallback = false
                )
            }

            if (httpCode == 429) {
                return ClassifiedApiError(
                    messageArabic = "تم تجاوز الحد المسموح لهذا النموذج على الباقة المجانية (429). اختر نموذج (Flash-Lite) من الإعدادات أو حاول بعد قليل.",
                    allowModelFallback = true
                )
            }

            if (httpCode == 503 || httpCode == 500 || httpCode == 504) {
                return ClassifiedApiError(
                    messageArabic = "خدمة التحليل مشغولة مؤقتاً (رمز $httpCode). يرجى المحاولة بعد لحظات.",
                    allowModelFallback = true
                )
            }

            val suffix = if (detailMessage.isNotBlank()) " — $detailMessage" else ""
            return ClassifiedApiError(
                messageArabic = "تعذر قبول الطلب من الخدمة (رمز $httpCode$suffix). يرجى التحقق من المفتاح أو تجربة صورة أوضح.",
                allowModelFallback = httpCode == 400
            )
        }

        private fun extractServerMessage(rawBody: String): String {
            val match = Regex("\"message\"\\s*:\\s*\"([^\"]{1,160})\"").find(rawBody)
            return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
        }

        private const val SYSTEM_INSTRUCTION_AR = """
أنت صيدلي سريري خبير في قراءة الوصفات الطبية (الروشتات) وملصقات علب الأدوية باللغتين العربية والإنجليزية.
القواعد الصارمة للسلامة الدوائية:
1. لا تخمّن أبداً اسماً أو تركيزاً إذا كان الخط غير واضح. إذا كان هناك أي شك، ضع confidence بقيمة "MEDIUM" أو "LOW" واكتب ملاحظة واضحة في warning_note_arabic تطلب من المريض التأكد مع الصيدلي أو الوصفة الأصلية.
2. ترجم الاختصارات الطبية الشائعة تلقائياً إلى عربية بسيطة:
   - OD / qd = مرة يومياً
   - BID / 1x2 = مرتان يومياً (الفطور والعشاء)
   - TID / 1x3 = ثلاث مرات يومياً (الفطور والغداء والعشاء)
   - QID / 1x4 = أربع مرات يومياً
   - HS / QHS = قبل النوم
   - ac = قبل الأكل، pc = بعد الأكل، SOS / PRN = عند اللزوم
3. اجعل جميع الحقول المخصصة للمريض باللغة العربية السهلة والمباشرة، واحتفظ بالاسم الأصلي في name_original لمساعدة المريض على مطابقته مع علبة الدواء.
4. أعطِ crop_box بدقة [ymin, xmin, ymax, xmax] في النطاق 0..1000 لسطر كل دواء حتى يرى المريض قصاصة الخط الأصلي بجانب كل بطاقة.
"""
    }
}
