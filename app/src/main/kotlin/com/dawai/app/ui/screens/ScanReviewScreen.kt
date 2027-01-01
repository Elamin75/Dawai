package com.dawai.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.dawai.app.data.ai.ConfidenceLevel
import com.dawai.app.data.ai.EditableMedicationItem
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.ui.ScanFlowState
import com.dawai.app.ui.components.ArabicTimePickerDialog
import com.dawai.app.ui.components.CroppedSnippetPreview
import com.dawai.app.ui.components.FullScreenPrescriptionDialog
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.WarningAmber
import com.dawai.app.ui.theme.WarningAmberContainer
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReviewScreen(
    review: ScanFlowState.Review,
    profiles: List<ProfileEntity>,
    onBack: () -> Unit,
    onChangeProfile: (Long) -> Unit,
    onDoctorNameChange: (String) -> Unit,
    onUpdateItem: (EditableMedicationItem) -> Unit,
    onAddBlankItem: () -> Unit,
    onCapturePillPhoto: (String) -> Unit,
    onConfirmSave: () -> Unit
) {
    var showFullImage by remember { mutableStateOf(false) }
    var editingTimeTarget by remember { mutableStateOf<Pair<EditableMedicationItem, Int>?>(null) }

    val selectedCount = review.items.count { it.included && it.nameArabic.isNotBlank() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("مراجعة الوصفة قبل التفعيل", style = MaterialTheme.typography.titleLarge)
                        if (review.isDemo) {
                            Text(
                                text = "وضع العرض التجريبي",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                shadowElevation = 10.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Button(
                    onClick = onConfirmSave,
                    enabled = selectedCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .height(58.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "حفظ وتفعيل التنبيهات ($selectedCount أدوية)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mandatory clinical safety banner
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "تنبيه للسلامة الدوائية: يرجى مطابقة أسماء الأدوية والتركيزات والجرعات مع الوصفة الورقية أو الصيدلي قبل تفعيل التنبيهات.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4A2C00),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Prescription photo preview + Profile selector + Doctor name
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("لمن هذه الوصفة؟", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(profiles, key = { it.id }) { profile ->
                                val accent = Color(profile.colorHex)
                                FilterChip(
                                    selected = review.targetProfileId == profile.id,
                                    onClick = { onChangeProfile(profile.id) },
                                    label = { Text("${profile.avatarEmoji} ${profile.name}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Prescription thumbnail
                        if (review.imagePath.isNotBlank() && File(review.imagePath).exists()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showFullImage = true }
                            ) {
                                AsyncImage(
                                    model = File(review.imagePath),
                                    contentDescription = "صورة الوصفة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.ZoomIn,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("عرض الوصفة كاملة", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = review.doctorName,
                            onValueChange = onDoctorNameChange,
                            label = { Text("اسم الطبيب أو العيادة (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            // Medication Draft Cards
            items(review.items, key = { it.localId }) { item ->
                ReviewMedicationCard(
                    item = item,
                    prescriptionImagePath = review.imagePath,
                    onOpenFullImage = { showFullImage = true },
                    onUpdate = onUpdateItem,
                    onEditTimeIndex = { index -> editingTimeTarget = item to index },
                    onAddTime = { editingTimeTarget = item to -1 },
                    onCapturePillPhoto = { onCapturePillPhoto(item.localId) }
                )
            }

            item {
                OutlinedButton(
                    onClick = onAddBlankItem,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة دواء آخر لم يُقرأ في الوصفة", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showFullImage) {
        FullScreenPrescriptionDialog(
            imagePath = review.imagePath,
            title = review.doctorName.ifBlank { "صورة الوصفة الطبية" },
            onDismiss = { showFullImage = false }
        )
    }

    editingTimeTarget?.let { (item, index) ->
        val initialMinutes = if (index in item.scheduleTimes.indices) {
            ArabicFormatters.parse24hToMinutes(item.scheduleTimes[index]) ?: (8 * 60 + 30)
        } else {
            14 * 60
        }
        ArabicTimePickerDialog(
            initialMinutes = initialMinutes,
            title = if (index >= 0) "تعديل وقت الجرعة" else "إضافة وقت جرعة جديد",
            onDismiss = { editingTimeTarget = null },
            onConfirm = { pickedMinutes ->
                val formatted = ArabicFormatters.formatMinutesTo24h(pickedMinutes)
                val updatedTimes = item.scheduleTimes.toMutableList()
                if (index in updatedTimes.indices) {
                    updatedTimes[index] = formatted
                } else {
                    updatedTimes.add(formatted)
                }
                onUpdateItem(item.copy(scheduleTimes = updatedTimes.distinct().sorted()))
                editingTimeTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewMedicationCard(
    item: EditableMedicationItem,
    prescriptionImagePath: String,
    onOpenFullImage: () -> Unit,
    onUpdate: (EditableMedicationItem) -> Unit,
    onEditTimeIndex: (Int) -> Unit,
    onAddTime: () -> Unit,
    onCapturePillPhoto: () -> Unit
) {
    val confidenceColor = when (item.confidence) {
        ConfidenceLevel.HIGH -> SuccessGreen
        ConfidenceLevel.MEDIUM -> WarningAmber
        ConfidenceLevel.LOW -> DangerRed
    }
    val confidenceBg = when (item.confidence) {
        ConfidenceLevel.HIGH -> SuccessGreenContainer
        ConfidenceLevel.MEDIUM -> WarningAmberContainer
        ConfidenceLevel.LOW -> DangerRedContainer
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (item.confidence == ConfidenceLevel.HIGH) 1.dp else 2.dp,
            color = confidenceColor.copy(alpha = if (item.included) 0.55f else 0.2f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card top header: include checkbox + confidence badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = item.included,
                        onCheckedChange = { onUpdate(item.copy(included = it)) }
                    )
                    Text(
                        text = "${item.form.emoji} ${item.form.arabicLabel}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Surface(color = confidenceBg, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = item.confidence.arabicLabel,
                        color = confidenceColor,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.warningNoteArabic.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = WarningAmberContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚠️ ${item.warningNoteArabic}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF5A3700),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (item.cropBox.size == 4) {
                Spacer(modifier = Modifier.height(10.dp))
                CroppedSnippetPreview(
                    imagePath = prescriptionImagePath,
                    cropBox = item.cropBox,
                    onClick = onOpenFullImage
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = item.nameArabic,
                onValueChange = { onUpdate(item.copy(nameArabic = it)) },
                label = { Text("اسم الدواء بالعربية") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = item.nameOriginal,
                    onValueChange = { onUpdate(item.copy(nameOriginal = it)) },
                    label = { Text("الاسم على العلبة") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = item.doseQuantity,
                    onValueChange = { onUpdate(item.copy(doseQuantity = it)) },
                    label = { Text("الكمية للجرعة") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("علاقة الدواء بالطعام:", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealRelation.entries.forEach { meal ->
                    FilterChip(
                        selected = item.mealRelation == meal,
                        onClick = { onUpdate(item.copy(mealRelation = meal)) },
                        label = { Text(meal.arabicLabel) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("دواء عند اللزوم فقط (بدون منبه يومي)", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = item.isAsNeeded,
                    onCheckedChange = { asNeeded ->
                        onUpdate(
                            item.copy(
                                isAsNeeded = asNeeded,
                                scheduleTimes = if (!asNeeded && item.scheduleTimes.isEmpty()) listOf("08:30") else item.scheduleTimes
                            )
                        )
                    }
                )
            }

            if (!item.isAsNeeded) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("أوقات التنبيه اليومية (اضغط للتعديل):", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.scheduleTimes.forEachIndexed { idx, hhmm ->
                        InputChip(
                            selected = true,
                            onClick = { onEditTimeIndex(idx) },
                            label = { Text(ArabicFormatters.formatTimeCsvStringArabic(hhmm)) },
                            trailingIcon = if (item.scheduleTimes.size > 1) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "حذف الوقت",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                onUpdate(
                                                    item.copy(
                                                        scheduleTimes = item.scheduleTimes.filterIndexed { i, _ -> i != idx }
                                                    )
                                                )
                                            }
                                    )
                                }
                            } else null
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onAddTime,
                        label = { Text("+ وقت إضافي") }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("مدة العلاج:", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                val durationChoices = listOf(5, 7, 10, 14, 30, 0)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    durationChoices.forEach { days ->
                        FilterChip(
                            selected = item.durationDays == days,
                            onClick = { onUpdate(item.copy(durationDays = days)) },
                            label = { Text(ArabicFormatters.formatDurationArabic(days)) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCapturePillPhoto,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (item.pillPhotoPath != null) "تغيير صورة العلبة" else "تصوير علبة الدواء (اختياري)")
                }

                item.pillPhotoPath?.let { path ->
                    if (File(path).exists()) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "صورة العلبة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
        }
    }
}
