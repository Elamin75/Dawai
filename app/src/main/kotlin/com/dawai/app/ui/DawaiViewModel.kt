package com.dawai.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dawai.app.alarm.AlarmActionReceiver
import com.dawai.app.alarm.AlarmScheduler
import com.dawai.app.alarm.ScheduleCalculator
import com.dawai.app.alarm.TodayDoseItem
import com.dawai.app.data.ai.ConfidenceLevel
import com.dawai.app.data.ai.DemoPrescriptionGenerator
import com.dawai.app.data.ai.EditableMedicationItem
import com.dawai.app.data.ai.ExtractedPrescription
import com.dawai.app.data.ai.GeminiPrescriptionAnalyzer
import com.dawai.app.data.ai.ImagePreprocessor
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.local.DawaiDatabase
import com.dawai.app.data.local.DoseLogEntity
import com.dawai.app.data.local.DoseStatus
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.PrescriptionEntity
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.data.prefs.AppPreferences
import com.dawai.app.data.prefs.UserSettings
import com.dawai.app.ui.theme.ArabicFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

sealed interface ScanFlowState {
    data object Idle : ScanFlowState
    data class Analyzing(val message: String) : ScanFlowState
    data class Review(
        val targetProfileId: Long,
        val imagePath: String,
        val doctorName: String,
        val visitDate: String,
        val generalNotes: String,
        val items: List<EditableMedicationItem>,
        val isDemo: Boolean = false
    ) : ScanFlowState
    data class Error(val message: String) : ScanFlowState
}

data class DawaiUiState(
    val profiles: List<ProfileEntity> = emptyList(),
    val selectedProfileId: Long? = null, // null = الكل
    val todayDoses: List<TodayDoseItem> = emptyList(),
    val asNeededMedications: List<Pair<MedicationEntity, ProfileEntity>> = emptyList(),
    val allMedications: List<MedicationEntity> = emptyList(),
    val prescriptions: List<PrescriptionEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val scanState: ScanFlowState = ScanFlowState.Idle,
    val bannerMessage: String? = null
)

class DawaiViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DawaiDatabase.getInstance(application)
    private val dao = db.dawaiDao()
    private val prefs = AppPreferences(application)
    private val analyzer = GeminiPrescriptionAnalyzer()

    private val todayEpochDay = LocalDate.now().toEpochDay()
    private val _selectedProfileId = MutableStateFlow<Long?>(null)
    private val _scanState = MutableStateFlow<ScanFlowState>(ScanFlowState.Idle)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        dao.observeProfiles(),
        dao.observeMedications(),
        dao.observePrescriptions(),
        dao.observeDoseLogsForDay(todayEpochDay),
        prefs.settingsFlow
    ) { profiles, meds, prescriptions, logs, settings ->
        Quint(profiles, meds, prescriptions, logs, settings)
    }

    val uiState: StateFlow<DawaiUiState> = combine(
        baseDataFlow,
        _selectedProfileId,
        _scanState,
        _bannerMessage
    ) { data, selectedProfileId, scanState, banner ->
        val (profiles, meds, prescriptions, logs, settings) = data
        val profilesById = profiles.associateBy { it.id }
        val effectiveProfileFilter = selectedProfileId?.takeIf { profilesById.containsKey(it) }

        val today = LocalDate.now()
        val timeline = ScheduleCalculator.buildTodayTimeline(
            date = today,
            nowEpochMs = System.currentTimeMillis(),
            medications = meds,
            profilesById = profilesById,
            logsForDay = logs,
            selectedProfileId = effectiveProfileFilter
        )

        val asNeeded = meds
            .filter { it.isActive && it.isAsNeeded }
            .filter { effectiveProfileFilter == null || it.profileId == effectiveProfileFilter }
            .mapNotNull { med -> profilesById[med.profileId]?.let { med to it } }

        val filteredMeds = meds.filter { effectiveProfileFilter == null || it.profileId == effectiveProfileFilter }
        val filteredPrescriptions = prescriptions.filter {
            effectiveProfileFilter == null || it.profileId == effectiveProfileFilter
        }

        DawaiUiState(
            profiles = profiles,
            selectedProfileId = effectiveProfileFilter,
            todayDoses = timeline,
            asNeededMedications = asNeeded,
            allMedications = filteredMeds,
            prescriptions = filteredPrescriptions,
            settings = settings,
            scanState = scanState,
            bannerMessage = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DawaiUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            db.ensureDefaultProfile()
            AlarmScheduler.rescheduleAllActiveMedications(getApplication())
        }
    }

    fun selectProfileFilter(profileId: Long?) {
        _selectedProfileId.value = profileId
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun markDoseAction(item: TodayDoseItem, action: String) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmActionReceiver.handleAction(
                context = getApplication(),
                actionType = action,
                medId = item.medication.id,
                profileId = item.profile.id,
                dateEpochDay = item.scheduledDateEpochDay,
                timeMinutes = item.scheduledTimeMinutes
            )
            val msg = when (action) {
                AlarmActionReceiver.ACTION_TAKEN -> "تم تسجيل تناول ${item.medication.nameArabic} ✓"
                AlarmActionReceiver.ACTION_SNOOZE -> "تم تأجيل تنبيه ${item.medication.nameArabic} لمدة ١٥ دقيقة"
                AlarmActionReceiver.ACTION_SKIP -> "تم تخطي جرعة ${item.medication.nameArabic}"
                else -> null
            }
            _bannerMessage.value = msg
        }
    }

    fun undoDoseLog(item: TodayDoseItem) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteDoseLog(
                medicationId = item.medication.id,
                epochDay = item.scheduledDateEpochDay,
                timeMinutes = item.scheduledTimeMinutes
            )
            AlarmScheduler.rescheduleMedicationById(getApplication(), item.medication.id)
            _bannerMessage.value = "تم التراجع عن تسجيل الجرعة"
        }
    }

    fun logAsNeededDose(med: MedicationEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val today = LocalDate.now().toEpochDay()
            val nowMinutes = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
            dao.upsertDoseLog(
                DoseLogEntity(
                    medicationId = med.id,
                    profileId = med.profileId,
                    scheduledDateEpochDay = today,
                    scheduledTimeMinutes = nowMinutes,
                    status = DoseStatus.TAKEN,
                    loggedAtEpochMs = now
                )
            )
            _bannerMessage.value = "تم تسجيل جرعة عند اللزوم: ${med.nameArabic} ✓"
        }
    }

    // --- Prescription Scanning Flow ---

    fun analyzeImageUri(uri: Uri, targetProfileId: Long) {
        viewModelScope.launch {
            _scanState.value = ScanFlowState.Analyzing("جارٍ تجهيز صورة الوصفة وقراءة الأدوية والجرعات...")
            try {
                val context = getApplication<Application>()
                val settings = prefs.getSettingsSnapshot()
                val profile = withContext(Dispatchers.IO) {
                    dao.getProfileById(targetProfileId) ?: db.ensureDefaultProfile()
                }
                val prepared = withContext(Dispatchers.IO) {
                    ImagePreprocessor.preparePrescriptionImage(context, uri)
                }
                val extracted = analyzer.analyzePrescription(
                    base64Jpeg = prepared.base64Jpeg,
                    apiKey = settings.effectiveApiKey,
                    model = settings.geminiModel
                )
                enterReviewState(
                    profile = profile,
                    imagePath = prepared.savedFilePath,
                    extracted = extracted,
                    isDemo = false
                )
            } catch (e: Exception) {
                _scanState.value = ScanFlowState.Error(
                    e.message ?: "تعذر قراءة الوصفة. يرجى المحاولة مرة أخرى بصورة أوضح."
                )
            }
        }
    }

    fun launchDemoPrescriptionScan(targetProfileId: Long) {
        viewModelScope.launch {
            _scanState.value = ScanFlowState.Analyzing("جارٍ تجهيز وصفة طبية تجريبية...")
            try {
                val profile = withContext(Dispatchers.IO) {
                    dao.getProfileById(targetProfileId) ?: db.ensureDefaultProfile()
                }
                val demo = withContext(Dispatchers.IO) {
                    DemoPrescriptionGenerator.generateSamplePrescription(getApplication())
                }
                enterReviewState(
                    profile = profile,
                    imagePath = demo.imagePath,
                    extracted = demo.extracted,
                    isDemo = true
                )
            } catch (e: Exception) {
                _scanState.value = ScanFlowState.Error("تعذر إنشاء الوصفة التجريبية.")
            }
        }
    }

    private fun enterReviewState(
        profile: ProfileEntity,
        imagePath: String,
        extracted: ExtractedPrescription,
        isDemo: Boolean
    ) {
        val items = extracted.medications.map { draft ->
            val isPrn = draft.frequencyType.equals("AS_NEEDED", ignoreCase = true)
            val times = ScheduleCalculator.mapDraftToScheduleTimes(draft, profile)
            EditableMedicationItem(
                localId = UUID.randomUUID().toString(),
                included = true,
                nameArabic = draft.nameArabic.ifBlank { draft.nameOriginal.ifBlank { "دواء جديد" } },
                nameOriginal = draft.nameOriginal,
                strength = draft.strength,
                form = MedicationForm.fromCode(draft.form),
                doseQuantity = draft.doseQuantity.ifBlank { "قرص واحد" },
                mealRelation = MealRelation.fromCode(draft.mealRelation),
                instructionsArabic = draft.instructionsArabic,
                isAsNeeded = isPrn,
                scheduleTimes = times,
                durationDays = draft.durationDays.coerceAtLeast(0),
                confidence = ConfidenceLevel.fromCode(draft.confidence),
                warningNoteArabic = draft.warningNoteArabic,
                cropBox = draft.cropBox
            )
        }

        if (items.isEmpty()) {
            _scanState.value = ScanFlowState.Error(
                "لم يظهر أي دواء واضح في الصورة. يمكنك المحاولة بصورة أوضح أو إضافة الدواء يدوياً."
            )
            return
        }

        _scanState.value = ScanFlowState.Review(
            targetProfileId = profile.id,
            imagePath = imagePath,
            doctorName = extracted.doctorName,
            visitDate = extracted.prescriptionDate,
            generalNotes = extracted.generalNotesArabic,
            items = items,
            isDemo = isDemo
        )
    }

    fun updateReviewDoctorName(name: String) {
        _scanState.update { state ->
            if (state is ScanFlowState.Review) state.copy(doctorName = name) else state
        }
    }

    fun updateReviewTargetProfile(profileId: Long) {
        _scanState.update { state ->
            if (state is ScanFlowState.Review) state.copy(targetProfileId = profileId) else state
        }
    }

    fun updateReviewItem(updated: EditableMedicationItem) {
        _scanState.update { state ->
            if (state is ScanFlowState.Review) {
                state.copy(items = state.items.map { if (it.localId == updated.localId) updated else it })
            } else {
                state
            }
        }
    }

    fun attachPillPhotoToReviewItem(localId: String, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val path = ImagePreprocessor.savePillBoxPhoto(getApplication(), uri) ?: return@launch
            _scanState.update { state ->
                if (state is ScanFlowState.Review) {
                    state.copy(
                        items = state.items.map {
                            if (it.localId == localId) it.copy(pillPhotoPath = path) else it
                        }
                    )
                } else {
                    state
                }
            }
        }
    }

    fun addBlankReviewItem() {
        _scanState.update { state ->
            if (state is ScanFlowState.Review) {
                val newItem = EditableMedicationItem(
                    localId = UUID.randomUUID().toString(),
                    included = true,
                    nameArabic = "",
                    nameOriginal = "",
                    strength = "",
                    form = MedicationForm.TABLET,
                    doseQuantity = "قرص واحد",
                    mealRelation = MealRelation.AFTER_MEAL,
                    instructionsArabic = "",
                    isAsNeeded = false,
                    scheduleTimes = listOf("08:30"),
                    durationDays = 7,
                    confidence = ConfidenceLevel.HIGH,
                    warningNoteArabic = "",
                    cropBox = emptyList()
                )
                state.copy(items = state.items + newItem)
            } else {
                state
            }
        }
    }

    fun dismissScanFlow() {
        _scanState.value = ScanFlowState.Idle
    }

    fun confirmAndSaveReviewedPrescription() {
        val review = _scanState.value as? ScanFlowState.Review ?: return
        val selectedItems = review.items.filter { it.included && it.nameArabic.isNotBlank() }
        if (selectedItems.isEmpty()) {
            _bannerMessage.value = "يرجى اختيار دواء واحد على الأقل مع كتابة اسمه."
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val startDay = LocalDate.now().toEpochDay()
            val prescription = PrescriptionEntity(
                profileId = review.targetProfileId,
                imagePath = review.imagePath,
                doctorName = review.doctorName.ifBlank { "وصفة طبية" },
                visitDate = review.visitDate.ifBlank { LocalDate.now().toString() },
                notes = review.generalNotes
            )

            val medEntities = selectedItems.map { item ->
                val endDay = if (item.durationDays > 0) startDay + item.durationDays - 1 else null
                MedicationEntity(
                    profileId = review.targetProfileId,
                    nameArabic = item.nameArabic.trim(),
                    nameOriginal = item.nameOriginal.trim(),
                    strength = item.strength.trim(),
                    form = item.form.code,
                    doseQuantity = item.doseQuantity.trim().ifBlank { "جرعة واحدة" },
                    mealRelation = item.mealRelation.code,
                    instructionsArabic = item.instructionsArabic.trim(),
                    pillPhotoPath = item.pillPhotoPath,
                    isAsNeeded = item.isAsNeeded,
                    scheduleTimesCsv = if (item.isAsNeeded) "" else item.scheduleTimes.distinct().sorted().joinToString(","),
                    durationDays = item.durationDays,
                    startDateEpochDay = startDay,
                    endDateEpochDay = endDay,
                    isActive = true
                )
            }

            val newIds = dao.savePrescriptionWithMedications(prescription, medEntities)
            for (medId in newIds) {
                AlarmScheduler.rescheduleMedicationById(getApplication(), medId)
            }

            _scanState.value = ScanFlowState.Idle
            _bannerMessage.value = "تم حفظ وتفعيل التنبيهات لـ ${selectedItems.size} أدوية بنجاح ✓"
        }
    }

    // --- Manual Medication & Cabinet Management ---

    fun addManualMedication(
        profileId: Long,
        nameArabic: String,
        nameOriginal: String,
        doseQuantity: String,
        form: MedicationForm,
        mealRelation: MealRelation,
        isAsNeeded: Boolean,
        times: List<String>,
        durationDays: Int
    ) {
        if (nameArabic.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val startDay = LocalDate.now().toEpochDay()
            val endDay = if (durationDays > 0) startDay + durationDays - 1 else null
            val entity = MedicationEntity(
                profileId = profileId,
                nameArabic = nameArabic.trim(),
                nameOriginal = nameOriginal.trim(),
                form = form.code,
                doseQuantity = doseQuantity.trim().ifBlank { "قرص واحد" },
                mealRelation = mealRelation.code,
                instructionsArabic = if (isAsNeeded) "عند اللزوم" else "${doseQuantity.trim()} • ${mealRelation.arabicLabel}",
                isAsNeeded = isAsNeeded,
                scheduleTimesCsv = if (isAsNeeded) "" else times.distinct().sorted().joinToString(","),
                durationDays = durationDays,
                startDateEpochDay = startDay,
                endDateEpochDay = endDay,
                isActive = true
            )
            val id = dao.insertMedication(entity)
            AlarmScheduler.rescheduleMedicationById(getApplication(), id)
            _bannerMessage.value = "تمت إضافة ${entity.nameArabic} وتفعيل تنبيهاته ✓"
        }
    }

    fun toggleMedicationActive(med: MedicationEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = med.copy(isActive = !med.isActive)
            dao.updateMedication(updated)
            AlarmScheduler.rescheduleMedicationById(getApplication(), updated.id)
            _bannerMessage.value = if (updated.isActive) {
                "تم استئناف تنبيهات ${med.nameArabic}"
            } else {
                "تم إيقاف تنبيهات ${med.nameArabic} مؤقتاً"
            }
        }
    }

    fun updateMedicationTimes(med: MedicationEntity, newTimes: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = med.copy(scheduleTimesCsv = newTimes.distinct().sorted().joinToString(","))
            dao.updateMedication(updated)
            AlarmScheduler.rescheduleMedicationById(getApplication(), updated.id)
            _bannerMessage.value = "تم تحديث أوقات تنبيه ${med.nameArabic} ✓"
        }
    }

    fun deleteMedication(med: MedicationEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancelMedicationAlarm(getApplication(), med.id)
            dao.deleteMedication(med)
            _bannerMessage.value = "تم حذف ${med.nameArabic}"
        }
    }

    fun deletePrescription(prescription: PrescriptionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deletePrescription(prescription)
            _bannerMessage.value = "تم حذف الوصفة من السجل"
        }
    }

    // --- Profiles Management ---

    fun saveProfile(profile: ProfileEntity) {
        if (profile.name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            if (profile.id == 0L) {
                dao.insertProfile(profile.copy(name = profile.name.trim()))
                _bannerMessage.value = "تمت إضافة ملف ${profile.name.trim()} ✓"
            } else {
                dao.updateProfile(profile.copy(name = profile.name.trim()))
                _bannerMessage.value = "تم حفظ تعديلات ملف ${profile.name.trim()} ✓"
            }
        }
    }

    fun deleteProfile(profile: ProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.getProfileCount() <= 1) {
                _bannerMessage.value = "يجب بقاء ملف شخصي واحد على الأقل."
                return@launch
            }
            dao.deleteProfile(profile)
            if (_selectedProfileId.value == profile.id) {
                _selectedProfileId.value = null
            }
            AlarmScheduler.rescheduleAllActiveMedications(getApplication())
            _bannerMessage.value = "تم حذف ملف ${profile.name}"
        }
    }

    // --- Settings ---

    fun saveGeminiApiKey(key: String) {
        viewModelScope.launch {
            prefs.saveGeminiApiKey(key)
            _bannerMessage.value = if (key.isBlank()) {
                "تم مسح مفتاح API"
            } else {
                "تم حفظ مفتاح Gemini API بنجاح ✓"
            }
        }
    }

    fun saveGeminiModel(model: String) {
        viewModelScope.launch {
            prefs.saveGeminiModel(model)
            _bannerMessage.value = "تم تحديث نموذج قراءة الوصفات"
        }
    }

    fun setVoiceAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setVoiceAlertEnabled(enabled)
        }
    }

    fun triggerTestAlarm() {
        val currentProfiles = uiState.value.profiles
        val target = currentProfiles.firstOrNull { it.id == uiState.value.selectedProfileId }
            ?: currentProfiles.firstOrNull()
        AlarmScheduler.triggerTestAlarmNow(getApplication(), target)
        _bannerMessage.value = "سيعمل جرس التنبيه التجريبي خلال ثانيتين..."
    }
}

private data class Quint<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)
