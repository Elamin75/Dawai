package com.dawai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dawai.app.alarm.ScheduleCalculator
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.PrescriptionEntity
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.ui.DawaiUiState
import com.dawai.app.ui.components.ArabicTimePickerDialog
import com.dawai.app.ui.components.ConfirmDeleteDialog
import com.dawai.app.ui.components.CustomSegmentedTabRow
import com.dawai.app.ui.components.FullScreenPrescriptionDialog
import com.dawai.app.ui.components.MedicationFormIllustration
import com.dawai.app.ui.components.ProfileFilterBar
import com.dawai.app.ui.components.SearchAndAiScanBar
import com.dawai.app.ui.components.resolveProfileAvatarIcon
import com.dawai.app.ui.theme.AiryHeaderBrush
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.NeutralPillBg
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SageIconBg
import com.dawai.app.ui.theme.SageIconTint
import com.dawai.app.ui.theme.SoftCreamBackground
import com.dawai.app.ui.theme.SurfaceVariantTint
import com.dawai.app.ui.theme.TangerineAccent
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TealPrimaryContainer
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSecondaryMuted
import java.io.File

@Composable
fun CabinetScreen(
    uiState: DawaiUiState,
    openManualAddInitially: Boolean = false,
    onConsumeManualAddFlag: () -> Unit = {},
    onAiScanClick: () -> Unit = {},
    onSelectProfile: (Long?) -> Unit,
    onAddProfileClick: () -> Unit,
    onToggleMedicationActive: (MedicationEntity) -> Unit,
    onDeleteMedication: (MedicationEntity) -> Unit,
    onDeletePrescription: (PrescriptionEntity, Boolean) -> Unit,
    onClearCabinet: (Long?) -> Unit = {},
    onAddManualMedication: (
        profileId: Long,
        nameArabic: String,
        nameOriginal: String,
        doseQuantity: String,
        form: MedicationForm,
        mealRelation: MealRelation,
        isAsNeeded: Boolean,
        times: List<String>,
        durationDays: Int
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = الأدوية, 1 = أرشيف الوصفات
    var searchQuery by remember { mutableStateOf("") }
    var showManualSheet by remember { mutableStateOf(false) }
    var viewingPrescription by remember { mutableStateOf<PrescriptionEntity?>(null) }
    var pendingDeleteMed by remember { mutableStateOf<MedicationEntity?>(null) }
    var pendingDeleteRx by remember { mutableStateOf<Pair<PrescriptionEntity, Int>?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openManualAddInitially) {
        if (openManualAddInitially) {
            showManualSheet = true
            onConsumeManualAddFlag()
        }
    }

    val profilesById = uiState.profiles.associateBy { it.id }
    val normalizedQuery = searchQuery.trim()
    val filteredMeds = remember(uiState.allMedications, normalizedQuery) {
        if (normalizedQuery.isEmpty()) uiState.allMedications
        else uiState.allMedications.filter { med ->
            med.nameArabic.contains(normalizedQuery, ignoreCase = true) ||
                med.nameOriginal.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val filteredPrescriptions = remember(uiState.prescriptions, normalizedQuery) {
        if (normalizedQuery.isEmpty()) uiState.prescriptions
        else uiState.prescriptions.filter { rx ->
            rx.doctorName.contains(normalizedQuery, ignoreCase = true) ||
                rx.visitDate.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val hasCabinetItems = uiState.allMedications.isNotEmpty() || uiState.prescriptions.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftCreamBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PureCardSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(TangerineAccent)
                        )
                        Text(
                            text = "الأدوية والوصفات",
                            style = MaterialTheme.typography.labelMedium,
                            color = TangerineAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "خزانة الأدوية",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepClinicalTeal
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasCabinetItems) {
                        Surface(
                            onClick = { showClearAllDialog = true },
                            shape = CircleShape,
                            color = DangerRedContainer.copy(alpha = 0.72f)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "مسح الكل",
                                    tint = DangerRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { showManualSheet = true },
                        shape = RoundedCornerShape(50),
                        color = SageIconBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                tint = SageIconTint
                            )
                            Text("يدوياً", style = MaterialTheme.typography.labelLarge, color = SageIconTint, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            SearchAndAiScanBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "ابحث عن دواء أو طبيب...",
                onAiScanClick = onAiScanClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            ProfileFilterBar(
                profiles = uiState.profiles,
                selectedProfileId = uiState.selectedProfileId,
                onSelectProfile = onSelectProfile,
                onAddProfileClick = onAddProfileClick
            )

            CustomSegmentedTabRow(
                options = listOf(
                    "الأدوية (${filteredMeds.size})",
                    "أرشيف الوصفات (${filteredPrescriptions.size})"
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
            HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
        }

        if (selectedTab == 0) {
            if (filteredMeds.isEmpty()) {
                VectorEmptyState(
                    icon = Icons.Rounded.Medication,
                    title = if (normalizedQuery.isEmpty()) "خزانة الأدوية فارغة حالياً" else "لا توجد أدوية مطابقة للبحث",
                    subtitle = if (normalizedQuery.isEmpty()) {
                        "امسح روشتة بالكاميرا أو اضغط (يدوياً) لإضافة أول دواء ومتابعة جرعاته."
                    } else {
                        "جرّب البحث باسم آخر أو امسح نص البحث لعرض جميع الأدوية."
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredMeds, key = { it.id }) { med ->
                        val profile = profilesById[med.profileId]
                        CabinetMedicationCard(
                            med = med,
                            profile = profile,
                            onToggleActive = { onToggleMedicationActive(med) },
                            onDelete = { pendingDeleteMed = med }
                        )
                    }
                }
            }
        } else {
            if (filteredPrescriptions.isEmpty()) {
                VectorEmptyState(
                    icon = Icons.Rounded.Description,
                    title = if (normalizedQuery.isEmpty()) "لا توجد وصفات محفوظة بعد" else "لا توجد وصفات مطابقة للبحث",
                    subtitle = "كل وصفة تمسحها تُحفظ صورتها الأصلية هنا للرجوع إليها بسهولة في الصيدلية أو عند الطبيب."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredPrescriptions, key = { it.id }) { rx ->
                        val profile = profilesById[rx.profileId]
                        val linkedCount = uiState.allMedications.count { it.prescriptionId == rx.id }
                        PrescriptionVaultCard(
                            prescription = rx,
                            profile = profile,
                            linkedMedCount = linkedCount,
                            onOpenImage = { viewingPrescription = rx },
                            onDelete = { pendingDeleteRx = rx to linkedCount }
                        )
                    }
                }
            }
        }
    }

    if (showManualSheet && uiState.profiles.isNotEmpty()) {
        val defaultProfileId = uiState.selectedProfileId ?: uiState.profiles.first().id
        ManualAddMedicationSheet(
            profiles = uiState.profiles,
            initialProfileId = defaultProfileId,
            onDismiss = { showManualSheet = false },
            onSave = { profileId, nameAr, nameOrig, qty, form, meal, prn, times, days ->
                onAddManualMedication(profileId, nameAr, nameOrig, qty, form, meal, prn, times, days)
                showManualSheet = false
            }
        )
    }

    viewingPrescription?.let { rx ->
        if (rx.imagePath.isNotBlank()) {
            FullScreenPrescriptionDialog(
                imagePath = rx.imagePath,
                title = rx.doctorName.ifBlank { "وصفة طبية محفوظة" },
                onDismiss = { viewingPrescription = null }
            )
        } else {
            viewingPrescription = null
        }
    }

    pendingDeleteMed?.let { med ->
        ConfirmDeleteDialog(
            title = "حذف الدواء؟",
            message = "سيتم حذف «${med.nameArabic}» نهائياً وإيقاف جميع تنبيهاته القادمة.",
            confirmLabel = "حذف الدواء",
            onConfirm = {
                onDeleteMedication(med)
                pendingDeleteMed = null
            },
            onDismiss = { pendingDeleteMed = null }
        )
    }

    pendingDeleteRx?.let { (rx, linkedCount) ->
        if (linkedCount > 0) {
            ConfirmDeleteDialog(
                title = "حذف الوصفة الطبية؟",
                message = "يرتبط بهذه الوصفة $linkedCount أدوية في الخزانة. هل تريد حذف الوصفة مع أدويتها وتنبيهاتها، أم حذف صورة الوصفة فقط؟",
                confirmLabel = "حذف الوصفة مع أدويتها ($linkedCount)",
                secondaryLabel = "حذف صورة الوصفة فقط (إبقاء الأدوية)",
                onSecondaryAction = {
                    onDeletePrescription(rx, false)
                    pendingDeleteRx = null
                },
                onConfirm = {
                    onDeletePrescription(rx, true)
                    pendingDeleteRx = null
                },
                onDismiss = { pendingDeleteRx = null }
            )
        } else {
            ConfirmDeleteDialog(
                title = "حذف الوصفة من الأرشيف؟",
                message = "سيتم حذف صورة الوصفة «${rx.doctorName.ifBlank { "وصفة طبية" }}» نهائياً من السجل.",
                confirmLabel = "حذف الوصفة",
                onConfirm = {
                    onDeletePrescription(rx, false)
                    pendingDeleteRx = null
                },
                onDismiss = { pendingDeleteRx = null }
            )
        }
    }

    if (showClearAllDialog) {
        val selectedProfile = uiState.profiles.firstOrNull { it.id == uiState.selectedProfileId }
        val scopeDesc = if (selectedProfile != null) {
            "سيتم حذف جميع أدوية ووصفات «${selectedProfile.name}» وإيقاف تنبيهاتها. ستبقى ملفات العائلة ومفتاح الذكاء الاصطناعي كما هي."
        } else {
            "سيتم حذف جميع الأدوية والوصفات المحفوظة لكل أفراد العائلة وإيقاف جميع التنبيهات. ستبقى ملفات العائلة ومفتاح الذكاء الاصطناعي كما هي."
        }
        ConfirmDeleteDialog(
            title = if (selectedProfile != null) "مسح أدوية ${selectedProfile.name}؟" else "مسح جميع الأدوية والوصفات؟",
            message = scopeDesc,
            confirmLabel = "مسح الكل",
            onConfirm = {
                onClearCabinet(uiState.selectedProfileId)
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
    }
}

@Composable
private fun CabinetMedicationCard(
    med: MedicationEntity,
    profile: ProfileEntity?,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(profile?.colorHex ?: 0xFF0B7266)
    val form = MedicationForm.fromCode(med.form)
    val meal = MealRelation.fromCode(med.mealRelation)
    val timesFormatted = ScheduleCalculator.parseScheduleMinutes(med.scheduleTimesCsv)
        .joinToString(" • ") { ArabicFormatters.formatMinutesArabic(it) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (med.isActive) PureCardSurface else SurfaceVariantTint.copy(alpha = 0.72f)
        ),
        border = BorderStroke(1.dp, if (med.isActive) HairlineBorder else HairlineBorder.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val photoPath = med.pillPhotoPath
                    if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
                        AsyncImage(
                            model = File(photoPath),
                            contentDescription = med.nameArabic,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        MedicationFormIllustration(form = form, accent = accent, size = 48.dp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = med.nameArabic,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (med.nameOriginal.isNotBlank()) {
                            Text(
                                text = med.nameOriginal,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Switch(
                    checked = med.isActive,
                    onCheckedChange = { onToggleActive() }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                profile?.let {
                    Surface(
                        color = accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = resolveProfileAvatarIcon(it.avatarEmoji),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = it.name,
                                color = accent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = "${med.doseQuantity} • ${meal.arabicLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimaryDark
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceVariantTint,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (med.isAsNeeded) {
                                "عند اللزوم فقط"
                            } else {
                                "$timesFormatted (${ArabicFormatters.formatDurationArabic(med.durationDays)})"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TealPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف الدواء",
                        tint = DangerRed
                    )
                }
            }
        }
    }
}

@Composable
private fun PrescriptionVaultCard(
    prescription: PrescriptionEntity,
    profile: ProfileEntity?,
    linkedMedCount: Int,
    onOpenImage: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(profile?.colorHex ?: 0xFF0B7266)
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureCardSurface),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.clickable(onClick = onOpenImage)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prescription.imagePath.isNotBlank() && File(prescription.imagePath).exists()) {
                AsyncImage(
                    model = File(prescription.imagePath),
                    contentDescription = "صورة الوصفة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prescription.doctorName.ifBlank { "وصفة طبية" },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryDark
                )
                if (prescription.visitDate.isNotBlank()) {
                    Text(
                        text = "التاريخ: ${prescription.visitDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMuted
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    profile?.let {
                        Surface(
                            color = accent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = resolveProfileAvatarIcon(it.avatarEmoji),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = it.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = "$linkedMedCount أدوية",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondaryMuted
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف الوصفة",
                    tint = DangerRed
                )
            }
        }
    }
}

@Composable
private fun VectorEmptyState(icon: ImageVector, title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(TealPrimaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondaryMuted,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ManualAddMedicationSheet(
    profiles: List<ProfileEntity>,
    initialProfileId: Long,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, MedicationForm, MealRelation, Boolean, List<String>, Int) -> Unit
) {
    var selectedProfileId by remember { mutableStateOf(initialProfileId) }
    var nameArabic by remember { mutableStateOf("") }
    var nameOriginal by remember { mutableStateOf("") }
    var doseQuantity by remember { mutableStateOf("قرص واحد") }
    var form by remember { mutableStateOf(MedicationForm.TABLET) }
    var meal by remember { mutableStateOf(MealRelation.AFTER_MEAL) }
    var isAsNeeded by remember { mutableStateOf(false) }
    var times by remember { mutableStateOf(listOf("08:30", "20:00")) }
    var durationDays by remember { mutableIntStateOf(7) }
    var showAddTimePicker by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureCardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "إضافة دواء يدوياً",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepClinicalTeal
                )
            }
            item {
                Text("الملف الشخصي:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    profiles.forEach { p ->
                        val accent = Color(p.colorHex)
                        val isSelected = selectedProfileId == p.id
                        Surface(
                            onClick = { selectedProfileId = p.id },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) accent else PureCardSurface,
                            border = if (isSelected) null else BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = resolveProfileAvatarIcon(p.avatarEmoji),
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) Color.White else TextPrimaryDark
                                )
                            }
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = nameArabic,
                    onValueChange = { nameArabic = it },
                    label = { Text("اسم الدواء بالعربية *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameOriginal,
                        onValueChange = { nameOriginal = it },
                        label = { Text("الاسم على العلبة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = doseQuantity,
                        onValueChange = { doseQuantity = it },
                        label = { Text("الكمية لكل جرعة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Text("الشكل الدوائي:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        MedicationForm.TABLET,
                        MedicationForm.CAPSULE,
                        MedicationForm.SYRUP,
                        MedicationForm.DROPS,
                        MedicationForm.INJECTION,
                        MedicationForm.CREAM
                    ).forEach { f ->
                        FilterChip(
                            selected = form == f,
                            onClick = { form = f },
                            label = { Text(f.arabicLabel) }
                        )
                    }
                }
            }
            item {
                Text("التوقيت مع الطعام:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealRelation.entries.forEach { m ->
                        FilterChip(
                            selected = meal == m,
                            onClick = { meal = m },
                            label = { Text(m.arabicLabel) }
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("عند اللزوم فقط", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isAsNeeded, onCheckedChange = { isAsNeeded = it })
                }
            }
            if (!isAsNeeded) {
                item {
                    Text("أوقات التنبيه:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        times.forEach { hhmm ->
                            FilterChip(
                                selected = true,
                                onClick = {
                                    if (times.size > 1) times = times - hhmm
                                },
                                label = { Text("${ArabicFormatters.formatTimeCsvStringArabic(hhmm)} ×") }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { showAddTimePicker = true },
                            label = { Text("+ وقت") }
                        )
                    }
                }
                item {
                    Text("المدة:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 14, 30, 0).forEach { d ->
                            FilterChip(
                                selected = durationDays == d,
                                onClick = { durationDays = d },
                                label = { Text(ArabicFormatters.formatDurationArabic(d)) }
                            )
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        onSave(selectedProfileId, nameArabic, nameOriginal, doseQuantity, form, meal, isAsNeeded, times, durationDays)
                    },
                    enabled = nameArabic.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("حفظ وتفعيل التنبيهات", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddTimePicker) {
        ArabicTimePickerDialog(
            initialMinutes = 14 * 60,
            onDismiss = { showAddTimePicker = false },
            onConfirm = { picked ->
                times = (times + ArabicFormatters.formatMinutesTo24h(picked)).distinct().sorted()
                showAddTimePicker = false
            }
        )
    }
}
