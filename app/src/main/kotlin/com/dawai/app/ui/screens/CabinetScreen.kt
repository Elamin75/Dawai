package com.dawai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dawai.app.alarm.ScheduleCalculator
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.PrescriptionEntity
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.ui.DawaiUiState
import com.dawai.app.ui.components.ArabicTimePickerDialog
import com.dawai.app.ui.components.FullScreenPrescriptionDialog
import com.dawai.app.ui.components.ProfileFilterBar
import com.dawai.app.ui.theme.ArabicFormatters
import java.io.File

@Composable
fun CabinetScreen(
    uiState: DawaiUiState,
    onSelectProfile: (Long?) -> Unit,
    onAddProfileClick: () -> Unit,
    onToggleMedicationActive: (MedicationEntity) -> Unit,
    onDeleteMedication: (MedicationEntity) -> Unit,
    onDeletePrescription: (PrescriptionEntity) -> Unit,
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
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = الأدوية, 1 = سجل الوصفات
    var showManualDialog by remember { mutableStateOf(false) }
    var viewingPrescription by remember { mutableStateOf<PrescriptionEntity?>(null) }

    val profilesById = uiState.profiles.associateBy { it.id }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "خزانة الأدوية والوصفات",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة يدوياً")
                    }
                }

                ProfileFilterBar(
                    profiles = uiState.profiles,
                    selectedProfileId = uiState.selectedProfileId,
                    onSelectProfile = onSelectProfile,
                    onAddProfileClick = onAddProfileClick
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Rounded.Medication, contentDescription = null) }
                    ) {
                        Text("الأدوية (${uiState.allMedications.size})")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = { Icon(Icons.Rounded.Description, contentDescription = null) }
                    ) {
                        Text("سجل الوصفات (${uiState.prescriptions.size})")
                    }
                }
            }
        }

        if (selectedTab == 0) {
            if (uiState.allMedications.isEmpty()) {
                BoxEmptyState(
                    emoji = "🗄️",
                    title = "خزانة الأدوية فارغة حالياً",
                    subtitle = "امسح روشتة بالكاميرا أو اضغط (إضافة يدوياً) لتسجيل أول دواء."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.allMedications, key = { it.id }) { med ->
                        val profile = profilesById[med.profileId]
                        CabinetMedicationCard(
                            med = med,
                            profile = profile,
                            onToggleActive = { onToggleMedicationActive(med) },
                            onDelete = { onDeleteMedication(med) }
                        )
                    }
                }
            }
        } else {
            if (uiState.prescriptions.isEmpty()) {
                BoxEmptyState(
                    emoji = "📄",
                    title = "لا توجد وصفات محفوظة بعد",
                    subtitle = "كل وصفة تمسحها تُحفظ صورتها الأصلية هنا للرجوع إليها في الصيدلية أو عند الطبيب."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.prescriptions, key = { it.id }) { rx ->
                        val profile = profilesById[rx.profileId]
                        val linkedCount = uiState.allMedications.count { it.prescriptionId == rx.id }
                        PrescriptionVaultCard(
                            prescription = rx,
                            profile = profile,
                            linkedMedCount = linkedCount,
                            onOpenImage = { viewingPrescription = rx },
                            onDelete = { onDeletePrescription(rx) }
                        )
                    }
                }
            }
        }
    }

    if (showManualDialog && uiState.profiles.isNotEmpty()) {
        val defaultProfileId = uiState.selectedProfileId ?: uiState.profiles.first().id
        ManualAddMedicationDialog(
            profiles = uiState.profiles,
            initialProfileId = defaultProfileId,
            onDismiss = { showManualDialog = false },
            onSave = { profileId, nameAr, nameOrig, qty, form, meal, prn, times, days ->
                onAddManualMedication(profileId, nameAr, nameOrig, qty, form, meal, prn, times, days)
                showManualDialog = false
            }
        )
    }

    viewingPrescription?.let { rx ->
        FullScreenPrescriptionDialog(
            imagePath = rx.imagePath,
            title = rx.doctorName.ifBlank { "وصفة طبية محفوظة" },
            onDismiss = { viewingPrescription = null }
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
    val accent = Color(profile?.colorHex ?: 0xFF00796B)
    val form = MedicationForm.fromCode(med.form)
    val meal = MealRelation.fromCode(med.mealRelation)
    val timesFormatted = ScheduleCalculator.parseScheduleMinutes(med.scheduleTimesCsv)
        .joinToString(" • ") { ArabicFormatters.formatMinutesArabic(it) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (med.isActive) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = if (med.isActive) 0.3f else 0.12f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(form.emoji, fontSize = 26.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = med.nameArabic, style = MaterialTheme.typography.titleLarge)
                        if (med.nameOriginal.isNotBlank()) {
                            Text(
                                text = med.nameOriginal,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Switch(
                    checked = med.isActive,
                    onCheckedChange = { onToggleActive() }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                profile?.let {
                    Surface(color = accent.copy(alpha = 0.15f), shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "${it.avatarEmoji} ${it.name}",
                            color = accent,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "${med.doseQuantity} • ${meal.arabicLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (med.isAsNeeded) {
                        "عند اللزوم فقط"
                    } else {
                        "المواعيد: $timesFormatted (${ArabicFormatters.formatDurationArabic(med.durationDays)})"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف الدواء",
                        tint = MaterialTheme.colorScheme.error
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
    val accent = Color(profile?.colorHex ?: 0xFF00796B)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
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
                        .size(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prescription.doctorName.ifBlank { "وصفة طبية" },
                    style = MaterialTheme.typography.titleMedium
                )
                if (prescription.visitDate.isNotBlank()) {
                    Text(
                        text = "التاريخ: ${prescription.visitDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    profile?.let {
                        Text(
                            text = "${it.avatarEmoji} ${it.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "• $linkedMedCount أدوية",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف الوصفة",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun BoxEmptyState(emoji: String, title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(emoji, fontSize = 52.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualAddMedicationDialog(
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة دواء يدوياً", style = MaterialTheme.typography.titleLarge) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("الملف الشخصي:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        profiles.forEach { p ->
                            FilterChip(
                                selected = selectedProfileId == p.id,
                                onClick = { selectedProfileId = p.id },
                                label = { Text("${p.avatarEmoji} ${p.name}") }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = nameArabic,
                        onValueChange = { nameArabic = it },
                        label = { Text("اسم الدواء بالعربية *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = nameOriginal,
                        onValueChange = { nameOriginal = it },
                        label = { Text("الاسم على العلبة (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = doseQuantity,
                        onValueChange = { doseQuantity = it },
                        label = { Text("الكمية لكل جرعة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("الشكل الدوائي:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            MedicationForm.TABLET,
                            MedicationForm.CAPSULE,
                            MedicationForm.SYRUP,
                            MedicationForm.DROPS,
                            MedicationForm.INJECTION
                        ).forEach { f ->
                            FilterChip(
                                selected = form == f,
                                onClick = { form = f },
                                label = { Text("${f.emoji} ${f.arabicLabel}") }
                            )
                        }
                    }
                }
                item {
                    Text("التوقيت مع الطعام:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        Text("عند اللزوم فقط")
                        Switch(checked = isAsNeeded, onCheckedChange = { isAsNeeded = it })
                    }
                }
                if (!isAsNeeded) {
                    item {
                        Text("أوقات التنبيه:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        Text("المدة:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedProfileId, nameArabic, nameOriginal, doseQuantity, form, meal, isAsNeeded, times, durationDays)
                },
                enabled = nameArabic.isNotBlank()
            ) {
                Text("حفظ وتفعيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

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
