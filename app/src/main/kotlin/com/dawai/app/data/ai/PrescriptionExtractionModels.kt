package com.dawai.app.data.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class MedicationForm(val code: String, val arabicLabel: String, val emoji: String) {
    TABLET("TABLET", "أقراص", "💊"),
    CAPSULE("CAPSULE", "كبسولات", "💊"),
    SYRUP("SYRUP", "شراب", "🧴"),
    DROPS("DROPS", "قطرة", "💧"),
    INJECTION("INJECTION", "حقنة", "💉"),
    CREAM("CREAM", "مرهم / كريم", "🧴"),
    INHALER("INHALER", "بخاخ", "🌬️"),
    SACHET("SACHET", "فوار / أكياس", "📦"),
    OTHER("OTHER", "دواء آخر", "🩺");

    companion object {
        fun fromCode(code: String?): MedicationForm =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: TABLET
    }
}

enum class MealRelation(val code: String, val arabicLabel: String) {
    BEFORE_MEAL("BEFORE_MEAL", "قبل الأكل"),
    WITH_MEAL("WITH_MEAL", "مع الأكل"),
    AFTER_MEAL("AFTER_MEAL", "بعد الأكل"),
    EMPTY_STOMACH("EMPTY_STOMACH", "على معدة فارغة"),
    ANYTIME("ANYTIME", "في أي وقت");

    companion object {
        fun fromCode(code: String?): MealRelation =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: AFTER_MEAL
    }
}

enum class ConfidenceLevel(val code: String, val arabicLabel: String) {
    HIGH("HIGH", "واضح ومؤكد"),
    MEDIUM("MEDIUM", "يرجى المراجعة"),
    LOW("LOW", "خط غير واضح — راجع الوصفة");

    companion object {
        fun fromCode(code: String?): ConfidenceLevel =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

enum class RoutineSlot(val code: String, val arabicLabel: String) {
    WAKE_UP("WAKE_UP", "عند الاستيقاظ"),
    BREAKFAST("BREAKFAST", "الفطور"),
    LUNCH("LUNCH", "الغداء"),
    DINNER("DINNER", "العشاء"),
    BEDTIME("BEDTIME", "قبل النوم");

    companion object {
        fun fromCode(code: String?): RoutineSlot? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }
    }
}

@Serializable
data class ExtractedPrescription(
    @SerialName("doctor_name") val doctorName: String = "",
    @SerialName("prescription_date") val prescriptionDate: String = "",
    @SerialName("general_notes_arabic") val generalNotesArabic: String = "",
    @SerialName("medications") val medications: List<ExtractedMedicationDraft> = emptyList()
)

@Serializable
data class ExtractedMedicationDraft(
    @SerialName("name_arabic") val nameArabic: String = "",
    @SerialName("name_original") val nameOriginal: String = "",
    @SerialName("strength") val strength: String = "",
    @SerialName("form") val form: String = "TABLET",
    @SerialName("dose_quantity") val doseQuantity: String = "قرص واحد",
    @SerialName("frequency_type") val frequencyType: String = "DAILY_SLOTS",
    @SerialName("daily_slots") val dailySlots: List<String> = emptyList(),
    @SerialName("interval_hours") val intervalHours: Int = 0,
    @SerialName("meal_relation") val mealRelation: String = "AFTER_MEAL",
    @SerialName("duration_days") val durationDays: Int = 0,
    @SerialName("instructions_arabic") val instructionsArabic: String = "",
    @SerialName("confidence") val confidence: String = "MEDIUM",
    @SerialName("warning_note_arabic") val warningNoteArabic: String = "",
    @SerialName("crop_box") val cropBox: List<Int> = emptyList()
)

data class EditableMedicationItem(
    val localId: String,
    val included: Boolean = true,
    val nameArabic: String,
    val nameOriginal: String,
    val strength: String,
    val form: MedicationForm,
    val doseQuantity: String,
    val mealRelation: MealRelation,
    val instructionsArabic: String,
    val isAsNeeded: Boolean,
    val scheduleTimes: List<String>, // "HH:mm"
    val durationDays: Int,           // 0 = ongoing
    val confidence: ConfidenceLevel,
    val warningNoteArabic: String,
    val cropBox: List<Int>,          // [ymin, xmin, ymax, xmax] 0..1000
    val pillPhotoPath: String? = null
)
