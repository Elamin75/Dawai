package com.dawai.app.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

data class DemoPrescriptionResult(
    val imagePath: String,
    val extracted: ExtractedPrescription
)

object DemoPrescriptionGenerator {

    fun generateSamplePrescription(context: Context): DemoPrescriptionResult {
        val width = 1000
        val height = 1400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm paper background
        canvas.drawColor(Color.parseColor("#FCFBF7"))

        // Clinic header band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00695C")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 210f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9F2EE")
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("عيادة الشفاء التخصصية", width / 2f, 92f, titlePaint)
        canvas.drawText("د. أحمد المنصور • استشاري الباطنية", width / 2f, 155f, subtitlePaint)

        // Divider + Rx symbol
        val rxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00695C")
            textSize = 72f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        }
        canvas.drawText("Rx", 70f, 315f, rxPaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5568")
            textSize = 28f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("التاريخ: 2026/12/30", width - 70f, 295f, metaPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8E2DC")
            strokeWidth = 3f
        }
        canvas.drawLine(60f, 345f, width - 60f, 345f, linePaint)

        // Simulated prescription items with distinct bands matching normalized crop boxes (0..1000)
        val medTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A202C")
            textSize = 40f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        }
        val medSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2D3748")
            textSize = 32f
        }
        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A5F")
            textSize = 42f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textSkewX = -0.35f
        }

        // Item 1: y ~ 410..590 -> normalized y: 280..430
        canvas.drawText("1) Amoxil 500mg Cap", 80f, 455f, medTitlePaint)
        canvas.drawText("1 cap PO TID pc x 7 days (كبسولة ٣ مرات بعد الأكل)", 100f, 520f, medSubPaint)
        canvas.drawLine(70f, 580f, width - 70f, 580f, linePaint)

        // Item 2 (simulated cursive handwriting): y ~ 650..840 -> normalized y: 460..620
        canvas.drawText("2) Concor 5mg Tab", 80f, 705f, handPaint)
        canvas.drawText("1 tab OD ac morning - قرص واحد صباحاً قبل الفطور", 100f, 775f, medSubPaint)
        canvas.drawLine(70f, 835f, width - 70f, 835f, linePaint)

        // Item 3: y ~ 900..1080 -> normalized y: 640..790
        canvas.drawText("3) Panadol Extra 500mg", 80f, 955f, medTitlePaint)
        canvas.drawText("1-2 tabs SOS for headache (عند اللزوم للصداع)", 100f, 1020f, medSubPaint)
        canvas.drawLine(70f, 1085f, width - 70f, 1085f, linePaint)

        // Footer note
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#718096")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("وصفة تجريبية مدمجة للتعرف على خطوات المسح والمراجعة", width / 2f, 1290f, footerPaint)

        val dir = File(context.filesDir, "prescriptions").apply { mkdirs() }
        val file = File(dir, "demo_rx_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        bitmap.recycle()

        val extracted = ExtractedPrescription(
            doctorName = "د. أحمد المنصور - عيادة الشفاء",
            prescriptionDate = "2026/12/30",
            generalNotesArabic = "يرجى إكمال المضاد الحيوي لمدة ٧ أيام كاملة.",
            medications = listOf(
                ExtractedMedicationDraft(
                    nameArabic = "أموكسيل ٥٠٠ ملجم",
                    nameOriginal = "Amoxil 500mg",
                    strength = "500 ملجم",
                    form = MedicationForm.CAPSULE.code,
                    doseQuantity = "كبسولة واحدة",
                    frequencyType = "DAILY_SLOTS",
                    dailySlots = listOf("BREAKFAST", "LUNCH", "DINNER"),
                    intervalHours = 8,
                    mealRelation = MealRelation.AFTER_MEAL.code,
                    durationDays = 7,
                    instructionsArabic = "كبسولة واحدة ٣ مرات يومياً بعد الأكل لمدة ٧ أيام",
                    confidence = ConfidenceLevel.HIGH.code,
                    warningNoteArabic = "",
                    cropBox = listOf(285, 50, 425, 950)
                ),
                ExtractedMedicationDraft(
                    nameArabic = "كونكور ٥ ملجم",
                    nameOriginal = "Concor 5mg",
                    strength = "5 ملجم",
                    form = MedicationForm.TABLET.code,
                    doseQuantity = "قرص واحد",
                    frequencyType = "DAILY_SLOTS",
                    dailySlots = listOf("BREAKFAST"),
                    intervalHours = 24,
                    mealRelation = MealRelation.BEFORE_MEAL.code,
                    durationDays = 30,
                    instructionsArabic = "قرص واحد مرة واحدة صباحاً قبل الفطور",
                    confidence = ConfidenceLevel.MEDIUM.code,
                    warningNoteArabic = "الخط مائل — يرجى التأكد من تركيز 5 ملجم بمطابقته مع العلبة.",
                    cropBox = listOf(465, 50, 610, 950)
                ),
                ExtractedMedicationDraft(
                    nameArabic = "بنادول إكسترا ٥٠٠ ملجم",
                    nameOriginal = "Panadol Extra 500mg",
                    strength = "500 ملجم",
                    form = MedicationForm.TABLET.code,
                    doseQuantity = "قرص إلى قرصين",
                    frequencyType = "AS_NEEDED",
                    dailySlots = emptyList(),
                    intervalHours = 0,
                    mealRelation = MealRelation.AFTER_MEAL.code,
                    durationDays = 0,
                    instructionsArabic = "عند اللزوم للصداع أو الألم",
                    confidence = ConfidenceLevel.HIGH.code,
                    warningNoteArabic = "",
                    cropBox = listOf(645, 50, 785, 950)
                )
            )
        )

        return DemoPrescriptionResult(
            imagePath = file.absolutePath,
            extracted = extracted
        )
    }
}
