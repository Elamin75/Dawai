package com.dawai.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dawai.app.alarm.AlarmReceiver
import com.dawai.app.alarm.AlarmScheduler
import com.dawai.app.data.ai.ImagePreprocessor
import com.dawai.app.ui.DawaiViewModel
import com.dawai.app.ui.screens.MainAppScaffold
import com.dawai.app.ui.theme.DawaiTheme

private enum class PendingCameraRequest {
    NONE,
    PRESCRIPTION_SCANNER,
    SYSTEM_CAMERA,
    PILL_BOX_PHOTO
}

class MainActivity : ComponentActivity() {

    private val viewModel: DawaiViewModel by viewModels()

    private var pendingScanProfileId: Long = 1L
    private var pendingCameraUri: Uri? = null
    private var pendingPillItemLocalId: String? = null
    private var pendingPillPhotoUri: Uri? = null
    private var pendingCameraRequest: PendingCameraRequest = PendingCameraRequest.NONE

    private var activeCameraProfileId by mutableStateOf<Long?>(null)
    private var showCameraPermissionDialog by mutableStateOf(false)
    private var needsNotificationPermission by mutableStateOf(false)
    private var needsExactAlarmPermission by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshPermissionFlags()
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingCameraRequest
        pendingCameraRequest = PendingCameraRequest.NONE
        if (granted) {
            when (action) {
                PendingCameraRequest.PRESCRIPTION_SCANNER -> activeCameraProfileId = pendingScanProfileId
                PendingCameraRequest.SYSTEM_CAMERA -> launchSystemCameraInternal()
                PendingCameraRequest.PILL_BOX_PHOTO -> {
                    pendingPillItemLocalId?.let { launchPillBoxCaptureInternal(it) }
                }
                PendingCameraRequest.NONE -> Unit
            }
        } else {
            showCameraPermissionDialog = true
        }
    }

    private val systemCameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.analyzeImageUri(uri, pendingScanProfileId)
        }
    }

    private val galleryPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.analyzeImageUri(uri, pendingScanProfileId)
        }
    }

    private val pillBoxCameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val localId = pendingPillItemLocalId
        val uri = pendingPillPhotoUri
        if (success && localId != null && uri != null) {
            viewModel.attachPillPhotoToReviewItem(localId, uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AlarmReceiver.ensureAlarmNotificationChannel(this)
        refreshPermissionFlags()

        setContent {
            DawaiTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                MainAppScaffold(
                    uiState = uiState,
                    needsNotificationPermission = needsNotificationPermission,
                    needsExactAlarmPermission = needsExactAlarmPermission,
                    activeCameraTargetProfileId = activeCameraProfileId,
                    onRequestNotificationPermission = { requestNotificationsPermission() },
                    onRequestExactAlarmPermission = { openExactAlarmSettings() },
                    onSelectProfileFilter = viewModel::selectProfileFilter,
                    onDoseAction = viewModel::markDoseAction,
                    onUndoDose = viewModel::undoDoseLog,
                    onLogAsNeeded = viewModel::logAsNeededDose,
                    onLaunchScanner = ::launchBundledPrescriptionCamera,
                    onCloseCamera = { activeCameraProfileId = null },
                    onCameraPhotoConfirmed = { uri, profileId ->
                        activeCameraProfileId = null
                        viewModel.analyzeImageUri(uri, profileId)
                    },
                    onFallbackSystemCamera = ::launchSystemCameraWithPermission,
                    onLaunchGalleryPicker = ::launchGalleryPicker,
                    onLaunchDemoScan = viewModel::launchDemoPrescriptionScan,
                    onDismissScanFlow = viewModel::dismissScanFlow,
                    onChangeReviewProfile = viewModel::updateReviewTargetProfile,
                    onChangeReviewDoctor = viewModel::updateReviewDoctorName,
                    onUpdateReviewItem = viewModel::updateReviewItem,
                    onAddBlankReviewItem = viewModel::addBlankReviewItem,
                    onCapturePillPhoto = ::launchPillBoxCaptureWithPermission,
                    onConfirmSaveReview = viewModel::confirmAndSaveReviewedPrescription,
                    onToggleMedicationActive = viewModel::toggleMedicationActive,
                    onDeleteMedication = viewModel::deleteMedication,
                    onDeletePrescription = viewModel::deletePrescription,
                    onAddManualMedication = viewModel::addManualMedication,
                    onSaveProfile = viewModel::saveProfile,
                    onDeleteProfile = viewModel::deleteProfile,
                    onSaveApiKey = viewModel::saveGeminiApiKey,
                    onSelectModel = viewModel::saveGeminiModel,
                    onToggleVoiceAlert = viewModel::setVoiceAlertEnabled,
                    onTriggerTestAlarm = viewModel::triggerTestAlarm,
                    onClearBanner = viewModel::clearBanner
                )

                if (showCameraPermissionDialog) {
                    AlertDialog(
                        onDismissRequest = { showCameraPermissionDialog = false },
                        title = { Text("إذن الكاميرا مطلوب") },
                        text = {
                            Text("يرجى السماح لتطبيق دوائي باستخدام الكاميرا لتصوير الوصفات الطبية، أو يمكنك اختيار صورة الوصفة مباشرة من المعرض.")
                        },
                        confirmButton = {
                            Button(onClick = {
                                showCameraPermissionDialog = false
                                openAppSettings()
                            }) {
                                Text("فتح إعدادات التطبيق")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(onClick = {
                                showCameraPermissionDialog = false
                                launchGalleryPicker(pendingScanProfileId)
                            }) {
                                Text("اختيار من المعرض")
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionFlags()
    }

    private fun refreshPermissionFlags() {
        needsNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        } else {
            false
        }
        needsExactAlarmPermission = !AlarmScheduler.canScheduleExactAlarms(this)
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestNotificationsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            runCatching { startActivity(intent) }
        }
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
    }

    private fun launchBundledPrescriptionCamera(targetProfileId: Long) {
        pendingScanProfileId = targetProfileId
        if (hasCameraPermission()) {
            activeCameraProfileId = targetProfileId
        } else {
            pendingCameraRequest = PendingCameraRequest.PRESCRIPTION_SCANNER
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchSystemCameraWithPermission(targetProfileId: Long) {
        pendingScanProfileId = targetProfileId
        if (hasCameraPermission()) {
            launchSystemCameraInternal()
        } else {
            pendingCameraRequest = PendingCameraRequest.SYSTEM_CAMERA
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchSystemCameraInternal() {
        val file = ImagePreprocessor.createTempCaptureFile(this, "rx_cam")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        pendingCameraUri = uri
        runCatching { systemCameraLauncher.launch(uri) }
            .onFailure { launchGalleryPicker(pendingScanProfileId) }
    }

    private fun launchGalleryPicker(targetProfileId: Long) {
        pendingScanProfileId = targetProfileId
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    private fun launchPillBoxCaptureWithPermission(localId: String) {
        pendingPillItemLocalId = localId
        if (hasCameraPermission()) {
            launchPillBoxCaptureInternal(localId)
        } else {
            pendingCameraRequest = PendingCameraRequest.PILL_BOX_PHOTO
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchPillBoxCaptureInternal(localId: String) {
        pendingPillItemLocalId = localId
        val file = ImagePreprocessor.createTempCaptureFile(this, "pill_cam")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        pendingPillPhotoUri = uri
        runCatching { pillBoxCameraLauncher.launch(uri) }
    }
}
