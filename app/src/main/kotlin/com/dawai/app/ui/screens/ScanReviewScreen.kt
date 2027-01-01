package com.dawai.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dawai.app.data.ai.ConfidenceLevel
import com.dawai.app.data.ai.EditableMedicationItem
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.ui.ScanFlowState
import com.dawai.app.ui.components.ArabicTimePickerDialog
import com.dawai.app.ui.components.CroppedSnippetPreview
import com.dawai.app.ui.components.FullScreenPrescriptionDialog
import com.dawai.app.ui.components.MedicationFormIllustration
import com.dawai.app.ui.components.resolveProfileAvatarIcon
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SoftCreamBackground
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.SurfaceVariantTint
import com.dawai.app.ui.theme.TangerineAccent
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSecondaryMuted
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
    onRemoveItem: (String) -> Unit = {},
    onAddBlankItem: () -> Unit,
    onCapturePillPhoto: (String) -> Unit,
    onConfirmSave: () -> Unit
) {
    var showFullImage by remember { mutableStateOf(false) }
    var editingTimeTarget by remember { mutableStateOf<Pair<EditableMedicationItem, Int>?>(null) }

    val selectedCount = review.items.count { it.included && it.nameArabic.isNotBlank() }
    val targetProfile = profiles.firstOrNull { it.id == review.targetProfileId }
    val activeAccent = Color(targetProfile?.colorHex ?: 0xFF0B7266)

    Scaffold(
        containerColor = SoftCreamBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("مراجعة الوصفة قبل التفعيل", style = MaterialTheme.typography.titleLarge)
                            if (review.isDemo) {
                                Text(
                                    text = "وضع العرض التجريبي",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TealPrimary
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
                        containerColor = PureCardSurface
                    )
                )
                HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
            }
        },
        bottomBar = {
            Surface(
                color = PureCardSurface,
                shadowElevation = 6.dp
            ) {
                Column {
                    HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                    Button(
                        onClick = onConfirmSave,
                        enabled = selectedCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .height(54.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = TangerineAccent)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "حفظ وتفعيل التنبيهات ($selectedCount أدوية)",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mandatory clinical safety banner
            item(key = "clinical_safety_banner") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(WarningAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = "تنبيه السلامة الدوائية: يرجى مطابقة أسماء الأدوية والتركيزات والجرعات مع الوصفة الورقية أو الصيدلي قبل التفعيل.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4A2C00),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Prescription photo preview + Profile selector + Doctor name
            item(key = "review_header_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PureCardSurface),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "لمن هذه الوصفة؟",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryDark
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(profiles, key = { it.id }) { profile ->
                                val accent = Color(profile.colorHex)
                                val isSelected = review.targetProfileId == profile.id
                                Surface(
                                    onClick = { onChangeProfile(profile.id) },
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

                        Spacer(modifier = Modifier.height(12.dp))

                        if (review.imagePath.isNotBlank() && File(review.imagePath).exists()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showFullImage = true }
                            ) {
                                AsyncImage(
                                    model = File(review.imagePath),
                                    contentDescription = "صورة الوصفة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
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

            // Medication Draft Cards with Smart Progressive Disclosure
            items(review.items, key = { it.localId }) { item ->
                ReviewMedicationCard(
                    item = item,
                    accent = activeAccent,
                    prescriptionImagePath = review.imagePath,
                    onOpenFullImage = { showFullImage = true },
                    onUpdate = onUpdateItem,
                    onRemove = { onRemoveItem(item.localId) },
                    onEditTimeIndex = { index -> editingTimeTarget = item to index },
                    onAddTime = { editingTimeTarget = item to -1 },
                    onCapturePillPhoto = { onCapturePillPhoto(item.localId) }
                )
            }

            item(key = "add_blank_med") {
                OutlinedButton(
                    onClick = onAddBlankItem,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة دواء آخر لم يُقرأ في الوصفة", fontWeight = FontWeight.SemiBold, color = TealPrimary)
                }
            }
        }
    }

    if (showFullImage && review.imagePath.isNotBlank()) {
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
    accent: Color,
    prescriptionImagePath: String,
    onOpenFullImage: () -> Unit,
    onUpdate: (EditableMedicationItem) -> Unit,
    onRemove: () -> Unit,
    onEditTimeIndex: (Int) -> Unit,
    onAddTime: () -> Unit,
    onCapturePillPhoto: () -> Unit
) {
    // Smart progressive disclosure: HIGH confidence items start cleanly summarized; MEDIUM/LOW or blank start expanded
    var isExpanded by remember(item.localId) {
        mutableStateOf(item.confidence != ConfidenceLevel.HIGH || item.nameArabic.isBlank())
    }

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
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureCardSurface),
        border = BorderStroke(
            width = if (item.confidence == ConfidenceLevel.HIGH) 1.dp else 1.5.dp,
            color = if (item.confidence == ConfidenceLevel.HIGH) {
                HairlineBorder
            } else {
                confidenceColor.copy(alpha = if (item.included) 0.55f else 0.2f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Utility Row: include checkbox + confidence badge + remove button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Checkbox(
                        checked = item.included,
                        onCheckedChange = { onUpdate(item.copy(included = it)) }
                    )
                    Surface(color = confidenceBg, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = item.confidence.arabicLabel,
                            color = confidenceColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف الدواء من المراجعة",
                        tint = DangerRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Full-width Medication Identity Row (zero name truncation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MedicationFormIllustration(
                    form = item.form,
                    accent = accent,
                    size = 46.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.nameArabic.ifBlank { "دواء جديد — أدخل الاسم" },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimaryDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.nameOriginal.isNotBlank()) {
                        Text(
                            text = item.nameOriginal,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${item.doseQuantity} • ${item.mealRelation.arabicLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }
            }

            if (item.warningNoteArabic.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = WarningAmberContainer.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = item.warningNoteArabic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF5A3700),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (item.cropBox.size == 4 && prescriptionImagePath.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                CroppedSnippetPreview(
                    imagePath = prescriptionImagePath,
                    cropBox = item.cropBox,
                    onClick = onOpenFullImage
                )
            }

            // Always-accessible schedule times strip
            Spacer(modifier = Modifier.height(10.dp))
            if (item.isAsNeeded) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceVariantTint
                ) {
                    Text(
                        text = "دواء عند اللزوم فقط (بدون منبه يومي)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondaryMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.scheduleTimes.forEachIndexed { idx, hhmm ->
                        InputChip(
                            selected = true,
                            onClick = { onEditTimeIndex(idx) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text(ArabicFormatters.formatTimeCsvStringArabic(hhmm)) },
                            trailingIcon = if (item.scheduleTimes.size > 1) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "حذف الوقت",
                                        modifier = Modifier
                                            .size(15.dp)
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
                        label = { Text("+ وقت") }
                    )
                }
            }

            // Progressive disclosure toggle
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                onClick = { isExpanded = !isExpanded },
                shape = RoundedCornerShape(12.dp),
                color = SurfaceVariantTint
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isExpanded) "إخفاء التفاصيل الإضافية" else "تعديل الاسم، الجرعة، المدة أو صورة العلبة",
                        style = MaterialTheme.typography.labelLarge,
                        color = TealPrimary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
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

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("الشكل الدوائي:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            MedicationForm.TABLET,
                            MedicationForm.CAPSULE,
                            MedicationForm.SYRUP,
                            MedicationForm.DROPS,
                            MedicationForm.INJECTION,
                            MedicationForm.CREAM,
                            MedicationForm.INHALER
                        ).forEach { formOption ->
                            FilterChip(
                                selected = item.form == formOption,
                                onClick = { onUpdate(item.copy(form = formOption)) },
                                label = { Text(formOption.arabicLabel) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("علاقة الدواء بالطعام:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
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
                        Text("مدة العلاج:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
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
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (item.pillPhotoPath != null) "تغيير صورة العلبة" else "تصوير علبة الدواء")
                        }

                        item.pillPhotoPath?.let { path ->
                            if (File(path).exists()) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "صورة العلبة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
