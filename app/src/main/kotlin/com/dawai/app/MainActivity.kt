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
import androidx.compose.runtime.remember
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
import com.dawai.app.update.InAppUpdateState
import com.dawai.app.update.RemoteUpdateMetadata
import com.dawai.app.update.UpdateMetadataParser
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import java.io.File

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
    private var pendingApkToInstallAfterPermission: File? = null

    private var playUpdateManager: AppUpdateManager? = null
    private var cachedPlayUpdateInfo: AppUpdateInfo? = null
    private var playInstallStateListener: InstallStateUpdatedListener? = null

    private var activeCameraProfileId by mutableStateOf<Long?>(null)
    private var showCameraPermissionDialog by mutableStateOf(false)
    private var showInstallPermissionDialog by mutableStateOf(false)
    private var needsNotificationPermission by mutableStateOf(false)
    private var needsExactAlarmPermission by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshPermissionFlags()
    }

    private val playUpdateFlowLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) {
        // InstallStateUpdatedListener handles Play Store download/install progress
    }

    private val unknownSourcesPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val pendingFile = pendingApkToInstallAfterPermission
        if (pendingFile != null && viewModel.updateController.canRequestPackageInstalls(this)) {
            pendingApkToInstallAfterPermission = null
            launchApkInstallerNow(pendingFile)
        }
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
        setupGooglePlayUpdaterIfApplicable()

        setContent {
            DawaiTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val bundledNotes = remember { UpdateMetadataParser.parseBundledReleaseNotes(this@MainActivity) }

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
                    onRemoveReviewItem = viewModel::removeReviewItem,
                    onAddBlankReviewItem = viewModel::addBlankReviewItem,
                    onCapturePillPhoto = ::launchPillBoxCaptureWithPermission,
                    onConfirmSaveReview = viewModel::confirmAndSaveReviewedPrescription,
                    onToggleMedicationActive = viewModel::toggleMedicationActive,
                    onDeleteMedication = viewModel::deleteMedication,
                    onDeletePrescription = viewModel::deletePrescription,
                    onClearCabinet = viewModel::clearCabinetData,
                    onAddManualMedication = viewModel::addManualMedication,
                    onSaveProfile = viewModel::saveProfile,
                    onDeleteProfile = viewModel::deleteProfile,
                    onSaveApiKey = viewModel::saveGeminiApiKey,
                    onSaveAndTestApiKey = viewModel::saveAndTestGeminiApiKey,
                    onSelectModel = viewModel::saveGeminiModel,
                    onToggleVoiceAlert = viewModel::setVoiceAlertEnabled,
                    onTriggerTestAlarm = viewModel::triggerTestAlarm,
                    onCheckForUpdates = { triggerUpdateCheck(manual = true) },
                    onInstallUpdateNow = ::installReadyUpdate,
                    onDownloadOrRetryUpdate = { meta ->
                        if (viewModel.updateController.isGooglePlayInstall(this@MainActivity)) {
                            startPlayUpdateFlowIfAvailable()
                        } else {
                            viewModel.downloadDirectUpdate(meta)
                        }
                    },
                    onDismissUpdateBanner = viewModel::dismissUpdateBannerForSession,
                    onDismissPostUpdateWhatsNew = viewModel::dismissPostUpdateWhatsNew,
                    currentBundledNotes = bundledNotes,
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

                if (showInstallPermissionDialog) {
                    AlertDialog(
                        onDismissRequest = { showInstallPermissionDialog = false },
                        title = { Text("السماح بالتحديث المباشر مرة واحدة") },
                        text = {
                            Text("لتثبيت التحديثات تلقائياً من داخل التطبيق، يرجى تفعيل خيار «السماح من هذا المصدر» لتطبيق دوائي، وسيبدأ التثبيت فوراً بعد العودة.")
                        },
                        confirmButton = {
                            Button(onClick = {
                                showInstallPermissionDialog = false
                                openUnknownSourcesSettings()
                            }) {
                                Text("تفعيل السماح الآن")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(onClick = { showInstallPermissionDialog = false }) {
                                Text("إلغاء")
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
        triggerUpdateCheck(manual = false)

        // If user just returned from granting "Allow from this source", launch APK update immediately
        val pendingFile = pendingApkToInstallAfterPermission
        if (pendingFile != null && viewModel.updateController.canRequestPackageInstalls(this)) {
            pendingApkToInstallAfterPermission = null
            launchApkInstallerNow(pendingFile)
        }
    }

    override fun onDestroy() {
        playInstallStateListener?.let { listener ->
            runCatching { playUpdateManager?.unregisterListener(listener) }
        }
        super.onDestroy()
    }

    private fun setupGooglePlayUpdaterIfApplicable() {
        if (!viewModel.updateController.isGooglePlayInstall(this)) return
        val mgr = runCatching { AppUpdateManagerFactory.create(applicationContext) }.getOrNull() ?: return
        playUpdateManager = mgr
        val listener = InstallStateUpdatedListener { state ->
            val vc = cachedPlayUpdateInfo?.availableVersionCode() ?: 0
            val meta = RemoteUpdateMetadata(
                versionCode = vc,
                versionName = if (vc > 0) "1.$vc" else "جديد",
                apkUrl = ""
            )
            when (state.installStatus()) {
                InstallStatus.DOWNLOADING, InstallStatus.PENDING -> {
                    val total = state.totalBytesToDownload()
                    val done = state.bytesDownloaded()
                    val pct = if (total > 0) ((done * 100L) / total).toInt().coerceIn(0, 99) else 0
                    viewModel.setPlayStoreUpdateState(InAppUpdateState.Downloading(meta, pct))
                }
                InstallStatus.DOWNLOADED -> {
                    viewModel.setPlayStoreUpdateState(
                        InAppUpdateState.ReadyToInstall(meta, apkFilePath = null, isPlayUpdate = true)
                    )
                }
                InstallStatus.INSTALLED -> {
                    viewModel.setPlayStoreUpdateState(InAppUpdateState.UpToDate)
                }
                else -> Unit
            }
        }
        playInstallStateListener = listener
        runCatching { mgr.registerListener(listener) }
    }

    private fun triggerUpdateCheck(manual: Boolean) {
        if (viewModel.updateController.isGooglePlayInstall(this)) {
            checkGooglePlayUpdates(manual)
        } else {
            viewModel.checkForDirectUpdates(manual = manual)
        }
    }

    private fun checkGooglePlayUpdates(manual: Boolean) {
        val mgr = playUpdateManager ?: return
        mgr.appUpdateInfo.addOnSuccessListener { info ->
            cachedPlayUpdateInfo = info
            val avail = info.updateAvailability()
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                val meta = RemoteUpdateMetadata(
                    versionCode = info.availableVersionCode(),
                    versionName = "1.${info.availableVersionCode()}",
                    apkUrl = ""
                )
                viewModel.setPlayStoreUpdateState(
                    InAppUpdateState.ReadyToInstall(meta, apkFilePath = null, isPlayUpdate = true)
                )
            } else if (avail == UpdateAvailability.UPDATE_AVAILABLE ||
                avail == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
            ) {
                val meta = RemoteUpdateMetadata(
                    versionCode = info.availableVersionCode(),
                    versionName = "1.${info.availableVersionCode()}",
                    apkUrl = ""
                )
                viewModel.setPlayStoreUpdateState(InAppUpdateState.Available(meta))
                if (manual || info.updatePriority() >= 4) {
                    startPlayUpdateFlowIfAvailable()
                }
            } else if (manual) {
                viewModel.showBannerMessage("أنت تستخدم أحدث إصدار متاح على Google Play ✓")
            }
        }
    }

    private fun startPlayUpdateFlowIfAvailable() {
        val mgr = playUpdateManager ?: return
        val info = cachedPlayUpdateInfo ?: return
        val type = if (info.updatePriority() >= 4 && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
            AppUpdateType.IMMEDIATE
        } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
            AppUpdateType.FLEXIBLE
        } else {
            AppUpdateType.IMMEDIATE
        }
        runCatching {
            mgr.startUpdateFlowForResult(
                info,
                playUpdateFlowLauncher,
                AppUpdateOptions.newBuilder(type).build()
            )
        }
    }

    private fun installReadyUpdate() {
        val state = viewModel.uiState.value.updateState as? InAppUpdateState.ReadyToInstall ?: return
        if (state.isPlayUpdate) {
            runCatching { playUpdateManager?.completeUpdate() }
            return
        }
        val apkPath = state.apkFilePath ?: return
        val apkFile = File(apkPath)
        if (!apkFile.exists()) {
            viewModel.downloadDirectUpdate(state.metadata)
            return
        }

        if (viewModel.updateController.canRequestPackageInstalls(this)) {
            launchApkInstallerNow(apkFile)
        } else {
            pendingApkToInstallAfterPermission = apkFile
            showInstallPermissionDialog = true
        }
    }

    private fun launchApkInstallerNow(apkFile: File) {
        runCatching {
            val intent = viewModel.updateController.buildInstallApkIntent(this, apkFile)
            startActivity(intent)
        }.onFailure {
            viewModel.showBannerMessage("تعذر فتح مثبّت التحديث تلقائياً. يرجى المحاولة مجدداً.")
        }
    }

    private fun openUnknownSourcesSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { unknownSourcesPermissionLauncher.launch(intent) }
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
