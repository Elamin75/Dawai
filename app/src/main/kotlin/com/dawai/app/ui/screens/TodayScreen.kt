package com.dawai.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.dawai.app.ui.components.AdherenceRingGauge
import com.dawai.app.ui.components.ConfirmDeleteDialog
import com.dawai.app.ui.components.InAppUpdateBannerCard
import com.dawai.app.ui.components.MedicationFormIllustration
import com.dawai.app.ui.components.PeriodVectorIcon
import com.dawai.app.ui.components.ProfileFilterBar
import com.dawai.app.ui.components.resolveProfileAvatarIcon
import com.dawai.app.ui.theme.AiryHeaderBrush
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.HeroTealBrush
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SoftCreamBackground
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.SurfaceVariantTint
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TealPrimaryContainer
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSecondaryMuted
import com.dawai.app.ui.theme.TextSubtleGray
import com.dawai.app.ui.theme.WarmGoldAccent
import com.dawai.app.ui.theme.WarmGoldSoft
import com.dawai.app.ui.theme.WarningAmber
import com.dawai.app.ui.theme.WarningAmberContainer
import com.dawai.app.update.RemoteUpdateMetadata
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
    onDeleteMedication: (MedicationEntity) -> Unit = {},
    onScanClick: () -> Unit,
    onTryDemoClick: () -> Unit,
    onInstallUpdateNow: () -> Unit = {},
    onDownloadOrRetryUpdate: (RemoteUpdateMetadata) -> Unit = {},
    onShowUpdateNotes: (RemoteUpdateMetadata) -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {}
) {
    var pendingDeleteMed by remember { mutableStateOf<MedicationEntity?>(null) }
    val totalCount = uiState.todayDoses.size
    val takenCount = uiState.todayDoses.count { it.state == DisplayDoseState.TAKEN }
    val nextDose = uiState.todayDoses.firstOrNull {
        it.state == DisplayDoseState.OVERDUE ||
            it.state == DisplayDoseState.PENDING ||
            it.state == DisplayDoseState.SNOOZED
    }
    val grouped = uiState.todayDoses.groupBy { it.period }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftCreamBackground)
    ) {
        // Airy Clinical Top Bar + Profile Filter Pills
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AiryHeaderBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "دوائي",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DeepClinicalTeal
                    )
                    Text(
                        text = ArabicFormatters.formatTodayHeaderArabic(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMuted
                    )
                }

                val selectedProfile = uiState.profiles.firstOrNull { it.id == uiState.selectedProfileId }
                Surface(
                    color = PureCardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedProfile != null) Color(selectedProfile.colorHex)
                                    else TealPrimary
                                )
                        )
                        Text(
                            text = selectedProfile?.name ?: "ملف العائلة",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimaryDark
                        )
                    }
                }
            }

            ProfileFilterBar(
                profiles = uiState.profiles,
                selectedProfileId = uiState.selectedProfileId,
                onSelectProfile = onSelectProfile,
                onAddProfileClick = onAddProfileClick
            )
            HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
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
                item(key = "perm_notification") {
                    PermissionAlertCard(
                        title = "تفعيل الإشعارات مطلوب",
                        description = "اسمح للتطبيق بإرسال التنبيهات حتى لا تفوتك أي جرعة دواء.",
                        buttonText = "تفعيل الإشعارات",
                        onClick = onRequestNotificationPermission
                    )
                }
            }

            if (needsExactAlarmPermission) {
                item(key = "perm_exact_alarm") {
                    PermissionAlertCard(
                        title = "تفعيل التنبيهات الدقيقة",
                        description = "لضمان رنين المنبه في الدقيقة المحددة تماماً حتى عند قفل الشاشة.",
                        buttonText = "فتح إعدادات التنبيه الدقيق",
                        onClick = onRequestExactAlarmPermission
                    )
                }
            }

            if (totalCount > 0) {
                item(key = "clinical_hero_card") {
                    ClinicalHeroCard(
                        takenCount = takenCount,
                        totalCount = totalCount,
                        nextDose = nextDose
                    )
                }

                DayPeriodArabic.entries.forEach { period ->
                    val dosesInPeriod = grouped[period].orEmpty()
                    if (dosesInPeriod.isNotEmpty()) {
                        item(key = "header_${period.name}") {
                            PeriodSectionHeader(
                                period = period,
                                count = dosesInPeriod.size
                            )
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
                                onUndo = { onUndoDose(dose) },
                                onDelete = { pendingDeleteMed = dose.medication }
                            )
                        }
                    }
                }
            } else {
                item(key = "empty_today_card") {
                    EmptyTodayCard(
                        onScanClick = onScanClick,
                        onTryDemoClick = onTryDemoClick
                    )
                }
            }

            if (uiState.asNeededMedications.isNotEmpty()) {
                item(key = "prn_header") {
                    Row(
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(WarmGoldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = WarmGoldAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = "أدوية عند اللزوم",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimaryDark
                        )
                    }
                }
                items(
                    items = uiState.asNeededMedications,
                    key = { "prn_${it.first.id}" }
                ) { (med, profile) ->
                    AsNeededMedicationCard(
                        med = med,
                        profile = profile,
                        onTakeNow = { onLogAsNeeded(med) },
                        onDelete = { pendingDeleteMed = med }
                    )
                }
            }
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
}

@Composable
private fun ClinicalHeroCard(
    takenCount: Int,
    totalCount: Int,
    nextDose: TodayDoseItem?
) {
    val allDone = takenCount == totalCount && totalCount > 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(HeroTealBrush)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (allDone) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = Color(0xFFA7F3E5),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (allDone) "أحسنت! أتممت اليوم" else "التزامك اليومي",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (allDone) {
                        "تم تسجيل جميع الجرعات المجدولة ($takenCount من $totalCount)"
                    } else {
                        "تم تناول $takenCount من أصل $totalCount جرعات اليوم"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Next dose spotlight pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (nextDose != null) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFFA7F3E5),
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = when {
                                    nextDose == null -> "اكتمل جدول اليوم"
                                    nextDose.state == DisplayDoseState.OVERDUE ->
                                        "جرعة متأخرة • ${ArabicFormatters.formatMinutesArabic(nextDose.scheduledTimeMinutes)}"
                                    else ->
                                        "الجرعة القادمة • ${ArabicFormatters.formatMinutesArabic(nextDose.scheduledTimeMinutes)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7F3E5)
                            )
                            Text(
                                text = nextDose?.medication?.nameArabic ?: "نتمنى لكم دوام الصحة والعافية",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            AdherenceRingGauge(
                taken = takenCount,
                total = totalCount,
                size = 82.dp
            )
        }
    }
}

@Composable
private fun PeriodSectionHeader(period: DayPeriodArabic, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(TealPrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                PeriodVectorIcon(period = period, tint = TealPrimary, size = 18.dp)
            }
            Text(
                text = period.title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimaryDark
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceVariantTint
        ) {
            Text(
                text = if (count == 1) "جرعة واحدة" else "$count جرعات",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondaryMuted,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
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
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(WarningAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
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
private fun DoseCard(
    item: TodayDoseItem,
    showProfileBadge: Boolean,
    onTaken: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
    onDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val accent = Color(item.profile.colorHex)
    val form = MedicationForm.fromCode(item.medication.form)
    val meal = MealRelation.fromCode(item.medication.mealRelation)
    val isDone = item.state == DisplayDoseState.TAKEN || item.state == DisplayDoseState.SKIPPED

    if (isDone) {
        val isTaken = item.state == DisplayDoseState.TAKEN
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isTaken) SuccessGreenContainer.copy(alpha = 0.52f) else PureCardSurface
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isTaken) SuccessGreen.copy(alpha = 0.28f) else HairlineBorder
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isTaken) Icons.Rounded.CheckCircle else Icons.Rounded.RemoveCircleOutline,
                        contentDescription = null,
                        tint = if (isTaken) SuccessGreen else TextSubtleGray,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.medication.nameArabic,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isTaken) Color(0xFF0E472A) else TextSecondaryMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(ArabicFormatters.formatMinutesArabic(item.scheduledTimeMinutes))
                                append(" • ")
                                append(if (isTaken) "تم التناول" else "تم التخطي")
                                if (showProfileBadge) {
                                    append(" • ")
                                    append(item.profile.name)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isTaken) SuccessGreen else TextSubtleGray
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onUndo,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = TextSecondaryMuted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تراجع", style = MaterialTheme.typography.labelLarge, color = TextSecondaryMuted)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف الدواء",
                            tint = TextSubtleGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        return
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.state == DisplayDoseState.OVERDUE) {
                DangerRedContainer.copy(alpha = 0.25f)
            } else {
                PureCardSurface
            }
        ),
        border = BorderStroke(
            width = if (item.state == DisplayDoseState.OVERDUE) 1.5.dp else 1.dp,
            color = if (item.state == DisplayDoseState.OVERDUE) DangerRed.copy(alpha = 0.5f) else HairlineBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // RTL start vertical profile accent bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(if (item.state == DisplayDoseState.OVERDUE) DangerRed else accent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = ArabicFormatters.formatMinutesArabic(item.scheduledTimeMinutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showProfileBadge) {
                            Surface(
                                color = accent.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = resolveProfileAvatarIcon(item.profile.avatarEmoji),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = item.profile.name,
                                        color = accent,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        when (item.state) {
                            DisplayDoseState.OVERDUE -> StatusBadge("متأخرة", DangerRed, DangerRedContainer)
                            DisplayDoseState.SNOOZED -> StatusBadge("مؤجلة ١٥ د", WarningAmber, WarningAmberContainer)
                            else -> Unit
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف الدواء",
                                tint = TextSubtleGray,
                                modifier = Modifier.size(18.dp)
                            )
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
                                .clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        MedicationFormIllustration(
                            form = form,
                            accent = accent,
                            size = 54.dp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.medication.nameArabic,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimaryDark
                        )
                        if (item.medication.nameOriginal.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                color = SurfaceVariantTint,
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(
                                    text = item.medication.nameOriginal,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondaryMuted,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "${item.medication.doseQuantity}  •  ${meal.arabicLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTaken()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تم التناول", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Snooze,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = TextSecondaryMuted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("غفوة", color = TextPrimaryDark)
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("تخطي", color = TextSubtleGray)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String, textColor: Color, bgColor: Color) {
    Surface(color = bgColor, shape = RoundedCornerShape(9.dp)) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AsNeededMedicationCard(
    med: MedicationEntity,
    profile: ProfileEntity,
    onTakeNow: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(profile.colorHex)
    val form = MedicationForm.fromCode(med.form)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureCardSurface),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MedicationFormIllustration(form = form, accent = accent, size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = med.nameArabic, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                Text(
                    text = "${med.doseQuantity} • ${med.instructionsArabic.ifBlank { "عند اللزوم" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onTakeNow,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text("سجّل جرعة", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف الدواء",
                    tint = TextSubtleGray,
                    modifier = Modifier.size(19.dp)
                )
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
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = PureCardSurface),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MedicationFormIllustration(
                form = MedicationForm.CAPSULE,
                accent = TealPrimary,
                size = 76.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "ابدأ بمسح أول وصفة طبية",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimaryDark,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "وجّه الكاميرا نحو الروشتة أو علبة الدواء، وسيتعرف التطبيق تلقائياً على الأدوية ومواعيد الجرعات ويضبط المنبهات لعائلتك.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondaryMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))

            // 3-step vector mini-guide
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OnboardingMiniStep(
                    icon = Icons.Rounded.CameraAlt,
                    label = "صوّر الوصفة",
                    modifier = Modifier.weight(1f)
                )
                OnboardingMiniStep(
                    icon = Icons.Rounded.FactCheck,
                    label = "راجع الجرعات",
                    modifier = Modifier.weight(1f)
                )
                OnboardingMiniStep(
                    icon = Icons.Rounded.NotificationsActive,
                    label = "تنبّه بالموعد",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onScanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("مسح وصفة طبية بالكاميرا", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onTryDemoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Text("تجربة وصفة تجريبية الآن", fontWeight = FontWeight.SemiBold, color = TealPrimary)
            }
        }
    }
}

@Composable
private fun OnboardingMiniStep(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceVariantTint
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimaryDark,
                textAlign = TextAlign.Center
            )
        }
    }
}
