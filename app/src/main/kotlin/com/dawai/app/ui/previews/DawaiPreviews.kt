package com.dawai.app.ui.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.dawai.app.alarm.AlarmFullScreenContent
import com.dawai.app.alarm.AlarmUiPayload
import com.dawai.app.alarm.DisplayDoseState
import com.dawai.app.alarm.TodayDoseItem
import com.dawai.app.data.ai.ConfidenceLevel
import com.dawai.app.data.ai.EditableMedicationItem
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.data.prefs.UserSettings
import com.dawai.app.ui.DawaiUiState
import com.dawai.app.ui.ScanFlowState
import com.dawai.app.ui.screens.CabinetScreen
import com.dawai.app.ui.screens.ProfilesSettingsScreen
import com.dawai.app.ui.screens.ScanReviewScreen
import com.dawai.app.ui.screens.TodayScreen
import com.dawai.app.ui.theme.DawaiTheme

private val sampleProfiles = listOf(
    ProfileEntity(id = 1, name = "أنا", avatarEmoji = "self", colorHex = 0xFF145341, relation = "شخصي"),
    ProfileEntity(id = 2, name = "أمي", avatarEmoji = "mother", colorHex = 0xFFE86C1F, relation = "الوالدة"),
    ProfileEntity(id = 3, name = "أبي", avatarEmoji = "father", colorHex = 0xFF1E5FA8, relation = "الوالد")
)

private val sampleMed1 = MedicationEntity(
    id = 10,
    profileId = 2,
    nameArabic = "أموكسيل ٥٠٠ ملجم",
    nameOriginal = "Amoxil 500mg",
    form = MedicationForm.CAPSULE.code,
    doseQuantity = "كبسولة واحدة",
    mealRelation = MealRelation.AFTER_MEAL.code,
    scheduleTimesCsv = "08:30,14:00,20:00",
    durationDays = 7,
    startDateEpochDay = 20000L
)

private val sampleMed2 = MedicationEntity(
    id = 11,
    profileId = 3,
    nameArabic = "كونكور ٥ ملجم",
    nameOriginal = "Concor 5mg",
    form = MedicationForm.TABLET.code,
    doseQuantity = "قرص واحد",
    mealRelation = MealRelation.BEFORE_MEAL.code,
    scheduleTimesCsv = "08:00",
    durationDays = 30,
    startDateEpochDay = 20000L
)

@Preview(showBackground = true, locale = "ar", name = "شاشة اليوم")
@Composable
fun TodayScreenPreview() {
    DawaiTheme {
        TodayScreen(
            uiState = DawaiUiState(
                profiles = sampleProfiles,
                selectedProfileId = null,
                allMedications = listOf(sampleMed1, sampleMed2),
                todayDoses = listOf(
                    TodayDoseItem(sampleMed2, sampleProfiles[2], 20000L, 8 * 60, DisplayDoseState.TAKEN),
                    TodayDoseItem(sampleMed1, sampleProfiles[1], 20000L, 8 * 60 + 30, DisplayDoseState.PENDING),
                    TodayDoseItem(sampleMed1, sampleProfiles[1], 20000L, 14 * 60, DisplayDoseState.PENDING)
                )
            ),
            needsNotificationPermission = false,
            needsExactAlarmPermission = false,
            onRequestNotificationPermission = {},
            onRequestExactAlarmPermission = {},
            onSelectProfile = {},
            onAddProfileClick = {},
            onDoseAction = { _, _ -> },
            onUndoDose = {},
            onLogAsNeeded = {},
            onScanClick = {},
            onTryDemoClick = {}
        )
    }
}

@Preview(showBackground = true, locale = "ar", name = "مراجعة الوصفة")
@Composable
fun ScanReviewScreenPreview() {
    DawaiTheme {
        ScanReviewScreen(
            review = ScanFlowState.Review(
                targetProfileId = 2L,
                imagePath = "",
                doctorName = "د. أحمد المنصور - عيادة الشفاء",
                visitDate = "2026/12/30",
                generalNotes = "",
                isDemo = true,
                items = listOf(
                    EditableMedicationItem(
                        localId = "1",
                        nameArabic = "أموكسيل ٥٠٠ ملجم",
                        nameOriginal = "Amoxil 500mg",
                        strength = "500 ملجم",
                        form = MedicationForm.CAPSULE,
                        doseQuantity = "كبسولة واحدة",
                        mealRelation = MealRelation.AFTER_MEAL,
                        instructionsArabic = "٣ مرات يومياً بعد الأكل",
                        isAsNeeded = false,
                        scheduleTimes = listOf("08:30", "14:00", "20:00"),
                        durationDays = 7,
                        confidence = ConfidenceLevel.HIGH,
                        warningNoteArabic = "",
                        cropBox = emptyList()
                    ),
                    EditableMedicationItem(
                        localId = "2",
                        nameArabic = "كونكور ٥ ملجم",
                        nameOriginal = "Concor 5mg",
                        strength = "5 ملجم",
                        form = MedicationForm.TABLET,
                        doseQuantity = "قرص واحد",
                        mealRelation = MealRelation.BEFORE_MEAL,
                        instructionsArabic = "مرة واحدة صباحاً",
                        isAsNeeded = false,
                        scheduleTimes = listOf("08:00"),
                        durationDays = 30,
                        confidence = ConfidenceLevel.MEDIUM,
                        warningNoteArabic = "يرجى التأكد من تركيز 5 ملجم مع علبة الدواء.",
                        cropBox = emptyList()
                    )
                )
            ),
            profiles = sampleProfiles,
            onBack = {},
            onChangeProfile = {},
            onDoctorNameChange = {},
            onUpdateItem = {},
            onAddBlankItem = {},
            onCapturePillPhoto = {},
            onConfirmSave = {}
        )
    }
}

@Preview(showBackground = true, locale = "ar", name = "شاشة المنبه")
@Composable
fun AlarmScreenPreview() {
    DawaiTheme {
        AlarmFullScreenContent(
            payload = AlarmUiPayload(
                medicationId = 10L,
                profileId = 2L,
                profileName = "أمي",
                profileEmoji = "mother",
                profileColorHex = 0xFFE86C1F,
                medNameArabic = "أموكسيل ٥٠٠ ملجم",
                medNameOriginal = "Amoxil 500mg",
                doseQuantity = "كبسولة واحدة",
                mealLabel = "بعد الأكل",
                medForm = MedicationForm.CAPSULE,
                pillPhotoPath = "",
                scheduledDateEpochDay = 20000L,
                scheduledTimeMinutes = 8 * 60 + 30,
                isTestAlarm = true,
                notificationId = 1
            ),
            onTaken = {},
            onSnooze = {},
            onSkip = {}
        )
    }
}

@Preview(showBackground = true, locale = "ar", name = "خزانة الأدوية")
@Composable
fun CabinetScreenPreview() {
    DawaiTheme {
        CabinetScreen(
            uiState = DawaiUiState(
                profiles = sampleProfiles,
                selectedProfileId = null,
                allMedications = listOf(sampleMed1, sampleMed2)
            ),
            onSelectProfile = {},
            onAddProfileClick = {},
            onToggleMedicationActive = {},
            onDeleteMedication = {},
            onDeletePrescription = { _, _ -> },
            onAddManualMedication = { _, _, _, _, _, _, _, _, _ -> }
        )
    }
}

@Preview(showBackground = true, locale = "ar", name = "العائلة والإعدادات")
@Composable
fun ProfilesSettingsScreenPreview() {
    DawaiTheme {
        ProfilesSettingsScreen(
            uiState = DawaiUiState(
                profiles = sampleProfiles,
                settings = UserSettings(geminiApiKey = "AIzaPreviewVerifiedKey", voiceAlertEnabled = true)
            ),
            openAddProfileInitially = false,
            onConsumeAddProfileFlag = {},
            onSaveProfile = {},
            onDeleteProfile = {},
            onSaveApiKey = {},
            onSelectModel = {},
            onToggleVoiceAlert = {},
            onTriggerTestAlarm = {}
        )
    }
}
