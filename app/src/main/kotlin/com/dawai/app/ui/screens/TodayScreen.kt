package com.dawai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dawai.app.alarm.AlarmActionReceiver
import com.dawai.app.alarm.DayPeriodArabic
import com.dawai.app.alarm.DisplayDoseState
import com.dawai.app.alarm.TodayDoseItem
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.ui.DawaiUiState
import com.dawai.app.ui.components.InAppUpdateBannerCard
import com.dawai.app.ui.components.ProfileFilterBar
import com.dawai.app.update.RemoteUpdateMetadata
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.WarningAmber
import com.dawai.app.ui.theme.WarningAmberContainer
import java.io.File

@Composable
fun TodayScreen(
    uiState: DawaiUiState,
    needsNotificationPermission: Boolean,
    needsExactAlarmPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onSelectProfile: (Long?) -> Unit,
    onAddProfileClick: () -> Unit,
    onDoseAction: (TodayDoseItem, String) -> Unit,
    onUndoDose: (TodayDoseItem) -> Unit,
    onLogAsNeeded: (MedicationEntity) -> Unit,
    onScanClick: () -> Unit,
    onTryDemoClick: () -> Unit,
    onInstallUpdateNow: () -> Unit = {},
    onDownloadOrRetryUpdate: (RemoteUpdateMetadata) -> Unit = {},
    onShowUpdateNotes: (RemoteUpdateMetadata) -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {}
) {
    val totalCount = uiState.todayDoses.size
    val takenCount = uiState.todayDoses.count { it.state == DisplayDoseState.TAKEN }
    val grouped = uiState.todayDoses.groupBy { it.period }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Profile Filter Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "دوائي",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = ArabicFormatters.formatTodayHeaderArabic(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (totalCount == 0) "لا جرعات اليوم" else "تم $takenCount من $totalCount",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                ProfileFilterBar(
                    profiles = uiState.profiles,
                    selectedProfileId = uiState.selectedProfileId,
                    onSelectProfile = onSelectProfile,
                    onAddProfileClick = onAddProfileClick
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.updateBannerDismissedForSession) {
                item(key = "in_app_update_banner") {
                    InAppUpdateBannerCard(
                        updateState = uiState.updateState,
                        onInstallNow = onInstallUpdateNow,
                        onDownloadOrRetry = onDownloadOrRetryUpdate,
                        onShowNotes = onShowUpdateNotes,
                        onDismissForSession = onDismissUpdateBanner
                    )
                }
            }

            if (needsNotificationPermission) {
                item {
                    PermissionAlertCard(
                        title = "تفعيل الإشعارات مطلوب",
                        description = "اسمح للتطبيق بإرسال التنبيهات حتى لا تفوتك أي جرعة دواء.",
                        buttonText = "تفعيل الإشعارات",
                        onClick = onRequestNotificationPermission
                    )
                }
            }

            if (needsExactAlarmPermission) {
                item {
                    PermissionAlertCard(
                        title = "تفعيل التنبيهات الدقيقة",
                        description = "لضمان رنين المنبه في الدقيقة المحددة تماماً حتى عند قفل الشاشة.",
                        buttonText = "فتح إعدادات التنبيه الدقيق",
                        onClick = onRequestExactAlarmPermission
                    )
                }
            }

            if (totalCount > 0) {
                item {
                    DailyProgressCard(takenCount = takenCount, totalCount = totalCount)
                }

                DayPeriodArabic.entries.forEach { period ->
                    val dosesInPeriod = grouped[period].orEmpty()
                    if (dosesInPeriod.isNotEmpty()) {
                        item(key = "header_${period.name}") {
                            Row(
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = period.emoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = period.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        items(
                            items = dosesInPeriod,
                            key = { "${it.medication.id}_${it.scheduledTimeMinutes}" }
                        ) { dose ->
                            DoseCard(
                                item = dose,
                                showProfileBadge = uiState.selectedProfileId == null && uiState.profiles.size > 1,
                                onTaken = { onDoseAction(dose, AlarmActionReceiver.ACTION_TAKEN) },
                                onSnooze = { onDoseAction(dose, AlarmActionReceiver.ACTION_SNOOZE) },
                                onSkip = { onDoseAction(dose, AlarmActionReceiver.ACTION_SKIP) },
                                onUndo = { onUndoDose(dose) }
                            )
                        }
                    }
                }
            } else {
                item {
                    EmptyTodayCard(
                        onScanClick = onScanClick,
                        onTryDemoClick = onTryDemoClick
                    )
                }
            }

            if (uiState.asNeededMedications.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "أدوية عند اللزوم",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(
                    items = uiState.asNeededMedications,
                    key = { "prn_${it.first.id}" }
                ) { (med, profile) ->
                    AsNeededMedicationCard(
                        med = med,
                        profile = profile,
                        onTakeNow = { onLogAsNeeded(med) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionAlertCard(
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = WarningAmber)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF4A2C00)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF5D3A00)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(buttonText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DailyProgressCard(takenCount: Int, totalCount: Int) {
    val progress = if (totalCount == 0) 0f else takenCount.toFloat() / totalCount.toFloat()
    val allDone = takenCount == totalCount && totalCount > 0

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (allDone) SuccessGreenContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (allDone) "أحسنت! أتممت جميع جرعات اليوم 🎉" else "ملخص التزام اليوم",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (allDone) SuccessGreen else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (allDone) SuccessGreen else MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = if (allDone) SuccessGreen else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun DoseCard(
    item: TodayDoseItem,
    showProfileBadge: Boolean,
    onTaken: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit
) {
    val accent = Color(item.profile.colorHex)
    val form = MedicationForm.fromCode(item.medication.form)
    val meal = MealRelation.fromCode(item.medication.mealRelation)
    val isDone = item.state == DisplayDoseState.TAKEN || item.state == DisplayDoseState.SKIPPED

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (item.state) {
                DisplayDoseState.TAKEN -> SuccessGreenContainer.copy(alpha = 0.55f)
                DisplayDoseState.OVERDUE -> DangerRedContainer.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (item.state == DisplayDoseState.OVERDUE) 1.5.dp else 1.dp,
            color = when (item.state) {
                DisplayDoseState.OVERDUE -> DangerRed.copy(alpha = 0.55f)
                DisplayDoseState.TAKEN -> SuccessGreen.copy(alpha = 0.45f)
                else -> accent.copy(alpha = 0.22f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDone) 0.dp else 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time Pill
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = ArabicFormatters.formatMinutesArabic(item.scheduledTimeMinutes),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }
                }

                // Profile chip or state chip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showProfileBadge) {
                        Surface(
                            color = accent,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${item.profile.avatarEmoji} ${item.profile.name}",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    when (item.state) {
                        DisplayDoseState.OVERDUE -> StatusBadge("متأخرة", DangerRed, DangerRedContainer)
                        DisplayDoseState.SNOOZED -> StatusBadge("مؤجلة ١٥ د", WarningAmber, WarningAmberContainer)
                        DisplayDoseState.TAKEN -> StatusBadge("تم التناول ✓", SuccessGreen, SuccessGreenContainer)
                        DisplayDoseState.SKIPPED -> StatusBadge("تم التخطي", Color.Gray, Color(0xFFEAEAEA))
                        DisplayDoseState.PENDING -> Unit
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val photoPath = item.medication.pillPhotoPath
                if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
                    AsyncImage(
                        model = File(photoPath),
                        contentDescription = item.medication.nameArabic,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = form.emoji, fontSize = 26.sp)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.medication.nameArabic,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.medication.nameOriginal.isNotBlank()) {
                        Text(
                            text = item.medication.nameOriginal,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${item.medication.doseQuantity}  •  ${meal.arabicLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isDone) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onUndo) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تراجع عن التسجيل")
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTaken,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تم التناول", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("غفوة")
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("تخطي", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String, textColor: Color, bgColor: Color) {
    Surface(color = bgColor, shape = RoundedCornerShape(10.dp)) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AsNeededMedicationCard(
    med: MedicationEntity,
    profile: ProfileEntity,
    onTakeNow: () -> Unit
) {
    val accent = Color(profile.colorHex)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = med.nameArabic, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${med.doseQuantity} • ${med.instructionsArabic.ifBlank { "عند اللزوم" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onTakeNow,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text("سجّل جرعة")
            }
        }
    }
}

@Composable
private fun EmptyTodayCard(
    onScanClick: () -> Unit,
    onTryDemoClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("💊", fontSize = 38.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "ابدأ بمسح أول وصفة طبية",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "وجّه الكاميرا نحو الروشتة أو علبة الدواء، وسيتعرف التطبيق تلقائياً على أسماء الأدوية ومواعيد الجرعات ويضبط المنبهات لك ولعائلتك.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onScanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("مسح وصفة طبية بالكاميرا", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onTryDemoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("تجربة وصفة طبية تجريبية (بدون مفتاح API)", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
