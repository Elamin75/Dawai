package com.dawai.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawai.app.alarm.TodayDoseItem
import com.dawai.app.data.ai.EditableMedicationItem
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.PrescriptionEntity
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.ui.DawaiUiState
import com.dawai.app.ui.ScanFlowState
import com.dawai.app.ui.components.ReleaseNotesDialogArabic
import com.dawai.app.ui.components.resolveProfileAvatarIcon
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SageIconBg
import com.dawai.app.ui.theme.SoftCreamBackground
import com.dawai.app.ui.theme.TangerineAccent
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TealPrimaryContainer
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSubtleGray
import com.dawai.app.update.InAppUpdateState
import com.dawai.app.update.RemoteUpdateMetadata

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    uiState: DawaiUiState,
    needsNotificationPermission: Boolean,
    needsExactAlarmPermission: Boolean,
    activeCameraTargetProfileId: Long?,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onSelectProfileFilter: (Long?) -> Unit,
    onDoseAction: (TodayDoseItem, String) -> Unit,
    onUndoDose: (TodayDoseItem) -> Unit,
    onLogAsNeeded: (MedicationEntity) -> Unit,
    onLaunchScanner: (targetProfileId: Long) -> Unit,
    onCloseCamera: () -> Unit,
    onCameraPhotoConfirmed: (Uri, Long) -> Unit,
    onFallbackSystemCamera: (Long) -> Unit,
    onLaunchGalleryPicker: (targetProfileId: Long) -> Unit,
    onLaunchDemoScan: (targetProfileId: Long) -> Unit,
    onDismissScanFlow: () -> Unit,
    onChangeReviewProfile: (Long) -> Unit,
    onChangeReviewDoctor: (String) -> Unit,
    onUpdateReviewItem: (EditableMedicationItem) -> Unit,
    onRemoveReviewItem: (String) -> Unit = {},
    onAddBlankReviewItem: () -> Unit,
    onCapturePillPhoto: (String) -> Unit,
    onConfirmSaveReview: () -> Unit,
    onToggleMedicationActive: (MedicationEntity) -> Unit,
    onDeleteMedication: (MedicationEntity) -> Unit,
    onDeletePrescription: (PrescriptionEntity, Boolean) -> Unit,
    onClearCabinet: (Long?) -> Unit = {},
    onAddManualMedication: (Long, String, String, String, MedicationForm, MealRelation, Boolean, List<String>, Int) -> Unit,
    onSaveProfile: (ProfileEntity) -> Unit,
    onDeleteProfile: (ProfileEntity) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSaveAndTestApiKey: (String) -> Unit,
    onSelectModel: (String) -> Unit,
    onToggleVoiceAlert: (Boolean) -> Unit,
    onTriggerTestAlarm: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onInstallUpdateNow: () -> Unit,
    onDownloadOrRetryUpdate: (RemoteUpdateMetadata) -> Unit,
    onDismissUpdateBanner: () -> Unit,
    onDismissPostUpdateWhatsNew: () -> Unit,
    currentBundledNotes: Pair<String, List<String>>,
    onClearBanner: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = اليوم, 1 = الخزانة, 2 = العائلة
    var showScanSheet by remember { mutableStateOf(false) }
    var openAddProfileDialog by remember { mutableStateOf(false) }
    var openManualAddSheet by remember { mutableStateOf(false) }
    var previewingIncomingNotes by remember { mutableStateOf<RemoteUpdateMetadata?>(null) }
    var showCurrentWhatsNewDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearBanner()
        }
    }

    // Full-screen in-app Arabic CameraX viewfinder
    if (activeCameraTargetProfileId != null) {
        PrescriptionCameraScreen(
            onClose = onCloseCamera,
            onPhotoConfirmed = { uri -> onCameraPhotoConfirmed(uri, activeCameraTargetProfileId) },
            onPickFromGallery = {
                onCloseCamera()
                onLaunchGalleryPicker(activeCameraTargetProfileId)
            },
            onFallbackSystemCamera = {
                onCloseCamera()
                onFallbackSystemCamera(activeCameraTargetProfileId)
            }
        )
        return
    }

    // Full-screen Review mode when a prescription has been analyzed
    val currentScan = uiState.scanState
    if (currentScan is ScanFlowState.Review) {
        ScanReviewScreen(
            review = currentScan,
            profiles = uiState.profiles,
            onBack = onDismissScanFlow,
            onChangeProfile = onChangeReviewProfile,
            onDoctorNameChange = onChangeReviewDoctor,
            onUpdateItem = onUpdateReviewItem,
            onRemoveItem = onRemoveReviewItem,
            onAddBlankItem = onAddBlankReviewItem,
            onCapturePillPhoto = onCapturePillPhoto,
            onConfirmSave = onConfirmSaveReview
        )
        return
    }

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = DeepClinicalTeal,
        selectedTextColor = DeepClinicalTeal,
        indicatorColor = SageIconBg.copy(alpha = 0.72f),
        unselectedIconColor = TextSubtleGray,
        unselectedTextColor = TextSubtleGray
    )

    Scaffold(
        containerColor = SoftCreamBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                NavigationBar(
                    containerColor = PureCardSurface,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        icon = { Icon(Icons.Rounded.Today, contentDescription = null) },
                        label = { Text("اليوم", fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium) },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { showScanSheet = true },
                        icon = {
                            Icon(
                                Icons.Rounded.DocumentScanner,
                                contentDescription = "مسح وصفة",
                                tint = TangerineAccent
                            )
                        },
                        label = {
                            Text(
                                "مسح وصفة",
                                fontWeight = FontWeight.Bold,
                                color = TangerineAccent
                            )
                        },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        icon = { Icon(Icons.Rounded.Medication, contentDescription = null) },
                        label = { Text("الخزانة", fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium) },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                        label = { Text("العائلة", fontWeight = if (activeTab == 2) FontWeight.Bold else FontWeight.Medium) },
                        colors = navItemColors
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                0 -> TodayScreen(
                    uiState = uiState,
                    needsNotificationPermission = needsNotificationPermission,
                    needsExactAlarmPermission = needsExactAlarmPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onRequestExactAlarmPermission = onRequestExactAlarmPermission,
                    onSelectProfile = onSelectProfileFilter,
                    onAddProfileClick = {
                        activeTab = 2
                        openAddProfileDialog = true
                    },
                    onDoseAction = onDoseAction,
                    onUndoDose = onUndoDose,
                    onLogAsNeeded = onLogAsNeeded,
                    onDeleteMedication = onDeleteMedication,
                    onScanClick = { showScanSheet = true },
                    onTryDemoClick = {
                        val defaultTarget = uiState.selectedProfileId ?: uiState.profiles.firstOrNull()?.id ?: 1L
                        onLaunchDemoScan(defaultTarget)
                    },
                    onOpenCabinetClick = { activeTab = 1 },
                    onOpenSettingsClick = { activeTab = 2 },
                    onOpenManualAddClick = {
                        activeTab = 1
                        openManualAddSheet = true
                    },
                    onInstallUpdateNow = onInstallUpdateNow,
                    onDownloadOrRetryUpdate = onDownloadOrRetryUpdate,
                    onShowUpdateNotes = { meta -> previewingIncomingNotes = meta },
                    onDismissUpdateBanner = onDismissUpdateBanner
                )

                1 -> CabinetScreen(
                    uiState = uiState,
                    openManualAddInitially = openManualAddSheet,
                    onConsumeManualAddFlag = { openManualAddSheet = false },
                    onAiScanClick = { showScanSheet = true },
                    onSelectProfile = onSelectProfileFilter,
                    onAddProfileClick = {
                        activeTab = 2
                        openAddProfileDialog = true
                    },
                    onToggleMedicationActive = onToggleMedicationActive,
                    onDeleteMedication = onDeleteMedication,
                    onDeletePrescription = onDeletePrescription,
                    onClearCabinet = onClearCabinet,
                    onAddManualMedication = onAddManualMedication
                )

                2 -> ProfilesSettingsScreen(
                    uiState = uiState,
                    openAddProfileInitially = openAddProfileDialog,
                    onConsumeAddProfileFlag = { openAddProfileDialog = false },
                    onSaveProfile = onSaveProfile,
                    onDeleteProfile = onDeleteProfile,
                    onSaveApiKey = onSaveApiKey,
                    onSaveAndTestApiKey = onSaveAndTestApiKey,
                    onSelectModel = onSelectModel,
                    onToggleVoiceAlert = onToggleVoiceAlert,
                    onTriggerTestAlarm = onTriggerTestAlarm,
                    onCheckForUpdates = onCheckForUpdates,
                    onInstallReadyUpdate = onInstallUpdateNow,
                    onShowCurrentWhatsNew = { showCurrentWhatsNewDialog = true }
                )
            }

            if (currentScan is ScanFlowState.Analyzing) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black.copy(alpha = 0.52f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = PureCardSurface,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.padding(28.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(46.dp),
                                    color = TealPrimary
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = currentScan.message,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimaryDark,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (currentScan is ScanFlowState.Error) {
        AlertDialog(
            onDismissRequest = onDismissScanFlow,
            containerColor = PureCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("تعذر قراءة الوصفة", style = MaterialTheme.typography.titleLarge) },
            text = { Text(currentScan.message, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissScanFlow()
                        activeTab = 2
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("فتح الإعدادات", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissScanFlow) { Text("حسناً") }
            }
        )
    }

    if (showScanSheet && uiState.profiles.isNotEmpty()) {
        var targetProfileId by remember(uiState.selectedProfileId, uiState.profiles) {
            mutableLongStateOf(uiState.selectedProfileId ?: uiState.profiles.first().id)
        }

        ModalBottomSheet(
            onDismissRequest = { showScanSheet = false },
            containerColor = PureCardSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "مسح وصفة طبية جديدة",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepClinicalTeal
                )

                Text("لمن هذه الوصفة؟", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.profiles, key = { it.id }) { profile ->
                        val accent = Color(profile.colorHex)
                        val isSelected = targetProfileId == profile.id
                        Surface(
                            onClick = { targetProfileId = profile.id },
                            shape = RoundedCornerShape(22.dp),
                            color = if (isSelected) accent else PureCardSurface,
                            border = if (isSelected) null else BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) Color.White.copy(alpha = 0.22f)
                                            else accent.copy(alpha = 0.13f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = resolveProfileAvatarIcon(profile.avatarEmoji),
                                        contentDescription = profile.name,
                                        tint = if (isSelected) Color.White else accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) Color.White else TextPrimaryDark
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        showScanSheet = false
                        onLaunchScanner(targetProfileId)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تصوير الوصفة أو علبة الدواء بالكاميرا", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        showScanSheet = false
                        onLaunchGalleryPicker(targetProfileId)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TealPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("اختيار صورة وصفة من المعرض / واتساب", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimaryDark)
                }

                OutlinedButton(
                    onClick = {
                        showScanSheet = false
                        onLaunchDemoScan(targetProfileId)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تجربة وصفة طبية تجريبية (فورية)", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    // Incoming update release-notes preview dialog
    previewingIncomingNotes?.let { meta ->
        val isReady = uiState.updateState is InAppUpdateState.ReadyToInstall
        ReleaseNotesDialogArabic(
            title = meta.headlineAr,
            versionLabel = "v${meta.versionName}",
            bullets = meta.releaseNotesAr.ifEmpty { listOf("تحسينات عامة وإصلاحات للأداء.") },
            primaryButtonLabel = if (isReady) "تثبيت الآن" else "تنزيل وتثبيت",
            onPrimaryAction = {
                previewingIncomingNotes = null
                if (isReady) onInstallUpdateNow() else onDownloadOrRetryUpdate(meta)
            },
            onDismiss = { previewingIncomingNotes = null }
        )
    }

    // Post-upgrade automatic "What's New" dialog or manual "What's New" from Settings
    val whatsNewToShow = uiState.postUpdateWhatsNew ?: if (showCurrentWhatsNewDialog) currentBundledNotes else null
    whatsNewToShow?.let { (headline, bullets) ->
        ReleaseNotesDialogArabic(
            title = headline,
            versionLabel = "v${uiState.installedVersionName}",
            bullets = bullets,
            primaryButtonLabel = "حسناً",
            onPrimaryAction = {
                showCurrentWhatsNewDialog = false
                onDismissPostUpdateWhatsNew()
            },
            onDismiss = {
                showCurrentWhatsNewDialog = false
                onDismissPostUpdateWhatsNew()
            }
        )
    }
}
