package com.dawai.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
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
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

class MainActivity : ComponentActivity() {

    private val viewModel: DawaiViewModel by viewModels()

    private var pendingScanProfileId: Long = 1L
    private var pendingCameraUri: Uri? = null
    private var pendingPillItemLocalId: String? = null
    private var pendingPillPhotoUri: Uri? = null

    private var needsNotificationPermission by mutableStateOf(false)
    private var needsExactAlarmPermission by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshPermissionFlags()
    }

    private val documentScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val firstPageUri = scanResult?.pages?.firstOrNull()?.imageUri
            if (firstPageUri != null) {
                viewModel.analyzeImageUri(firstPageUri, pendingScanProfileId)
            }
        }
    }

    private val fallbackCameraLauncher = registerForActivityResult(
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
                    onRequestNotificationPermission = { requestNotificationsPermission() },
                    onRequestExactAlarmPermission = { openExactAlarmSettings() },
                    onSelectProfileFilter = viewModel::selectProfileFilter,
                    onDoseAction = viewModel::markDoseAction,
                    onUndoDose = viewModel::undoDoseLog,
                    onLogAsNeeded = viewModel::logAsNeededDose,
                    onLaunchScanner = ::launchDocumentScannerWithFallback,
                    onLaunchGalleryPicker = ::launchGalleryPicker,
                    onLaunchDemoScan = viewModel::launchDemoPrescriptionScan,
                    onDismissScanFlow = viewModel::dismissScanFlow,
                    onChangeReviewProfile = viewModel::updateReviewTargetProfile,
                    onChangeReviewDoctor = viewModel::updateReviewDoctorName,
                    onUpdateReviewItem = viewModel::updateReviewItem,
                    onAddBlankReviewItem = viewModel::addBlankReviewItem,
                    onCapturePillPhoto = ::launchPillBoxCapture,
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

    private fun launchDocumentScannerWithFallback(targetProfileId: Long) {
        pendingScanProfileId = targetProfileId
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        val scanner = GmsDocumentScanning.getClient(options)
        scanner.getStartScanIntent(this)
            .addOnSuccessListener { intentSender ->
                documentScannerLauncher.launch(
                    IntentSenderRequest.Builder(intentSender).build()
                )
            }
            .addOnFailureListener {
                // Automatic fallback to standard Android Camera intent if ML Kit/Play Services isn't available
                launchFallbackCamera()
            }
    }

    private fun launchFallbackCamera() {
        val file = ImagePreprocessor.createTempCaptureFile(this, "rx_cam")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        pendingCameraUri = uri
        runCatching { fallbackCameraLauncher.launch(uri) }
            .onFailure { launchGalleryPicker(pendingScanProfileId) }
    }

    private fun launchGalleryPicker(targetProfileId: Long) {
        pendingScanProfileId = targetProfileId
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    private fun launchPillBoxCapture(localId: String) {
        pendingPillItemLocalId = localId
        val file = ImagePreprocessor.createTempCaptureFile(this, "pill_cam")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        pendingPillPhotoUri = uri
        runCatching { pillBoxCameraLauncher.launch(uri) }
    }
}
