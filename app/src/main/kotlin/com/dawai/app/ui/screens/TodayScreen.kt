package com.dawai.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Tune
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
import com.dawai.app.ui.components.BotanicalWatermarkCanvas
import com.dawai.app.ui.components.ConfirmDeleteDialog
import com.dawai.app.ui.components.EyebrowSectionHeader
import com.dawai.app.ui.components.InAppUpdateBannerCard
import com.dawai.app.ui.components.MedicationFormIllustration
import com.dawai.app.ui.components.ProfileAvatarBadge
import com.dawai.app.ui.components.ProfileFilterBar
import com.dawai.app.ui.components.SearchAndAiScanBar
import com.dawai.app.ui.components.resolveProfileAvatarIcon
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.HeroTealBrush
import com.dawai.app.ui.theme.NeutralPillBg
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SageIconBg
import com.dawai.app.ui.theme.SageIconTint
import com.dawai.app.ui.theme.SoftCreamBackground
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.TangerineAccent
import com.dawai.app.ui.theme.TangerineSoft
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSecondaryMuted
import com.dawai.app.ui.theme.TextSubtleGray
import com.dawai.app.ui.theme.WarningAmber
import com.dawai.app.ui.theme.WarningAmberContainer
import com.dawai.app.update.RemoteUpdateMetadata
import java.io.File
import java.time.LocalTime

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
    onOpenCabinetClick: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onOpenManualAddClick: () -> Unit = {},
    onInstallUpdateNow: () -> Unit = {},
    onDownloadOrRetryUpdate: (RemoteUpdateMetadata) -> Unit = {},
    onShowUpdateNotes: (RemoteUpdateMetadata) -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {}
) {
    var pendingDeleteMed by remember { mutableStateOf<MedicationEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val normalizedQuery = searchQuery.trim()
    val visibleDoses = remember(uiState.todayDoses, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            uiState.todayDoses
        } else {
            uiState.todayDoses.filter { dose ->
                dose.medication.nameArabic.contains(normalizedQuery, ignoreCase = true) ||
                    dose.medication.nameOriginal.contains(normalizedQuery, ignoreCase = true) ||
                    dose.profile.name.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }
    val visiblePrn = remember(uiState.asNeededMedications, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            uiState.asNeededMedications
        } else {
            uiState.asNeededMedications.filter { (med, profile) ->
                med.nameArabic.contains(normalizedQuery, ignoreCase = true) ||
                    med.nameOriginal.contains(normalizedQuery, ignoreCase = true) ||
                    profile.name.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val totalCount = uiState.todayDoses.size
    val takenCount = uiState.todayDoses.count { it.state == DisplayDoseState.TAKEN }
    val activeMedCount = uiState.allMedications.count { it.isActive }
    val nextDose = uiState.todayDoses.firstOrNull {
        it.state == DisplayDoseState.OVERDUE ||
            it.state == DisplayDoseState.PENDING ||
            it.state == DisplayDoseState.SNOOZED
    }
    val grouped = visibleDoses.groupBy { it.period }
    val selectedProfile = uiState.profiles.firstOrNull { it.id == uiState.selectedProfileId }
    val primaryProfile = selectedProfile ?: uiState.profiles.firstOrNull()
    val hasAttentionDot = needsNotificationPermission || needsExactAlarmPermission

    val greetingLabel = remember {
        val hour = LocalTime.now().hour
        if (hour in 4..11) "صباح الخير،" else "مساء الخير،"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftCreamBackground)
    ) {
        // Pure-white modern greeting header + unified Search/AI bar + neutral profile pills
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ProfileAvatarBadge(
                        avatarKeyOrLegacy = primaryProfile?.avatarEmoji ?: "self",
                        name = primaryProfile?.name ?: "دوائي",
                        accent = Color(primaryProfile?.colorHex ?: 0xFF145341),
                        size = 46.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = greetingLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMuted
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = selectedProfile?.name ?: "عائلة دوائي",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = TangerineAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onOpenSettingsClick,
                        shape = CircleShape,
                        color = NeutralPillBg,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "الإعدادات",
                                tint = TextPrimaryDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            when {
                                needsNotificationPermission -> onRequestNotificationPermission()
                                needsExactAlarmPermission -> onRequestExactAlarmPermission()
                                else -> onOpenSettingsClick()
                            }
                        },
                        shape = CircleShape,
                        color = NeutralPillBg,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = "التنبيهات",
                                tint = TextPrimaryDark,
                                modifier = Modifier.size(20.dp)
                            )
                            if (hasAttentionDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 8.dp, end = 8.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(TangerineAccent)
                                )
                            }
                        }
                    }
                }
            }

            SearchAndAiScanBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "ابحث عن دواء أو فرد...",
                onAiScanClick = onScanClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                if (normalizedQuery.isEmpty()) {
                    item(key = "luminane_hero_card") {
                        LuminaneHeroCard(
                            takenCount = takenCount,
                            totalCount = totalCount,
                            nextDose = nextDose,
                            onLogNextDose = { dose -> onDoseAction(dose, AlarmActionReceiver.ACTION_TAKEN) },
                            onScanClick = onScanClick
                        )
                    }

                    item(key = "impact_stats_trio") {
                        ImpactStatsTrioCard(
                            takenCount = takenCount,
                            totalCount = totalCount,
                            activeMedCount = activeMedCount,
                            profileCount = uiState.profiles.size
                        )
                    }

                    item(key = "quick_actions_row") {
                        QuickActionsGridRow(
                            onScanClick = onScanClick,
                            onAddManualClick = onOpenManualAddClick,
                            onCabinetClick = onOpenCabinetClick,
                            onDemoClick = onTryDemoClick
                        )
                    }
                }

                if (visibleDoses.isEmpty() && normalizedQuery.isNotEmpty()) {
                    item(key = "no_search_results") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = PureCardSurface),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "لا توجد جرعات مطابقة لـ «$normalizedQuery»",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimaryDark,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(onClick = { searchQuery = "" }) {
                                    Text("مسح البحث", color = TangerineAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    DayPeriodArabic.entries.forEach { period ->
                        val dosesInPeriod = grouped[period].orEmpty()
                        if (dosesInPeriod.isNotEmpty()) {
                            item(key = "header_${period.name}") {
                                EyebrowSectionHeader(
                                    eyebrow = "رحلة الجرعات اليوم",
                                    title = period.title,
                                    actionLabel = if (dosesInPeriod.size == 1) "جرعة واحدة" else "${dosesInPeriod.size} جرعات",
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            itemsIndexed(
                                items = dosesInPeriod,
                                key = { _, it -> "${it.medication.id}_${it.scheduledTimeMinutes}" }
                            ) { index, dose ->
                                TimelineDoseRow(
                                    item = dose,
                                    isLastInPeriod = index == dosesInPeriod.lastIndex,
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
                }
            } else {
                item(key = "quick_actions_empty") {
                    QuickActionsGridRow(
                        onScanClick = onScanClick,
                        onAddManualClick = onOpenManualAddClick,
                        onCabinetClick = onOpenCabinetClick,
                        onDemoClick = onTryDemoClick
                    )
                }
                item(key = "empty_today_card") {
                    EmptyTodayCard(
                        onScanClick = onScanClick,
                        onTryDemoClick = onTryDemoClick
                    )
                }
            }

            if (visiblePrn.isNotEmpty()) {
                item(key = "prn_header") {
                    EyebrowSectionHeader(
                        eyebrow = "جرعات مرنة",
                        title = "أدوية عند اللزوم",
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                itemsIndexed(
                    items = visiblePrn,
                    key = { _, it -> "prn_${it.first.id}" }
                ) { _, (med, profile) ->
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
private fun LuminaneHeroCard(
    takenCount: Int,
    totalCount: Int,
    nextDose: TodayDoseItem?,
    onLogNextDose: (TodayDoseItem) -> Unit,
    onScanClick: () -> Unit
) {
    val allDone = takenCount == totalCount && totalCount > 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(HeroTealBrush)
    ) {
        BotanicalWatermarkCanvas(modifier = Modifier.matchParentSize())

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(TangerineAccent)
                    )
                    Text(
                        text = ArabicFormatters.formatTodayHeaderArabic(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFD5B5),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (allDone) "أحسنت! اكتمل جدول اليوم" else "التزامك اليومي بالدواء",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (nextDose != null) {
                        "القادمة: ${nextDose.medication.nameArabic} • ${ArabicFormatters.formatMinutesArabic(nextDose.scheduledTimeMinutes)}"
                    } else {
                        "تم تناول جميع الجرعات المجدولة بنجاح ($takenCount/$totalCount)"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Luminane Warm Tangerine full-capsule CTA pill
                Surface(
                    onClick = {
                        if (nextDose != null) onLogNextDose(nextDose) else onScanClick()
                    },
                    shape = RoundedCornerShape(50),
                    color = TangerineAccent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (nextDose != null) "سجّل الجرعة القادمة" else "مسح وصفة جديدة",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            AdherenceRingGauge(
                taken = takenCount,
                total = totalCount,
                size = 82.dp
            )
        }
    }
}

@Composable
private fun ImpactStatsTrioCard(
    takenCount: Int,
    totalCount: Int,
    activeMedCount: Int,
    profileCount: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatMetricColumn(
                value = "$takenCount/$totalCount",
                label = "جرعات اليوم",
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
                    .background(HairlineBorder)
            )
            StatMetricColumn(
                value = "$activeMedCount",
                label = "أدوية نشطة",
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
                    .background(HairlineBorder)
            )
            StatMetricColumn(
                value = "$profileCount",
                label = "أفراد العائلة",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatMetricColumn(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = DeepClinicalTeal,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondaryMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickActionsGridRow(
    onScanClick: () -> Unit,
    onAddManualClick: () -> Unit,
    onCabinetClick: () -> Unit,
    onDemoClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionTile(
            icon = Icons.Rounded.DocumentScanner,
            label = "مسح وصفة",
            iconBg = TangerineSoft,
            iconTint = TangerineAccent,
            onClick = onScanClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Rounded.Add,
            label = "إضافة دواء",
            iconBg = SageIconBg,
            iconTint = SageIconTint,
            onClick = onAddManualClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Rounded.Medication,
            label = "الخزانة",
            iconBg = SageIconBg,
            iconTint = SageIconTint,
            onClick = onCabinetClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Rounded.AutoAwesome,
            label = "تجريبي",
            iconBg = SageIconBg,
            iconTint = SageIconTint,
            onClick = onDemoClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimaryDark,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TimelineDoseRow(
    item: TodayDoseItem,
    isLastInPeriod: Boolean,
    showProfileBadge: Boolean,
    onTaken: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
    onDelete: () -> Unit
) {
    val isTaken = item.state == DisplayDoseState.TAKEN
    val isSkipped = item.state == DisplayDoseState.SKIPPED
    val isOverdue = item.state == DisplayDoseState.OVERDUE

    val nodeColor = when {
        isTaken -> SageIconTint
        isOverdue -> DangerRed
        isSkipped -> TextSubtleGray
        else -> TangerineAccent
    }
    val timeText = formatCompactTimeArabic(item.scheduledTimeMinutes)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Luminane "Our Journey" Connected Vertical Timeline Rail
        Column(
            modifier = Modifier
                .width(46.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeText.first,
                style = MaterialTheme.typography.labelMedium,
                color = if (isOverdue) DangerRed else TextPrimaryDark,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = timeText.second,
                style = MaterialTheme.typography.labelSmall,
                color = TextSubtleGray
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(nodeColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                if (isTaken) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = SageIconTint,
                        modifier = Modifier.size(12.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(nodeColor)
                    )
                }
            }
            if (!isLastInPeriod) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(TangerineAccent.copy(alpha = 0.25f))
                )
            }
        }

        // Medication Card beside the timeline node
        Box(modifier = Modifier.weight(1f)) {
            DoseCard(
                item = item,
                showProfileBadge = showProfileBadge,
                onTaken = onTaken,
                onSnooze = onSnooze,
                onSkip = onSkip,
                onUndo = onUndo,
                onDelete = onDelete
            )
        }
    }
}

private fun formatCompactTimeArabic(totalMinutes: Int): Pair<String, String> {
    val norm = ((totalMinutes % 1440) + 1440) % 1440
    val hour24 = norm / 60
    val minute = norm % 60
    val isAm = hour24 < 12
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format("%d:%02d", hour12, minute) to (if (isAm) "صباحاً" else "مساءً")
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
                shape = RoundedCornerShape(50)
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
                containerColor = if (isTaken) SageIconBg.copy(alpha = 0.55f) else PureCardSurface
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isTaken) SageIconTint.copy(alpha = 0.25f) else HairlineBorder
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isTaken) Icons.Rounded.CheckCircle else Icons.Rounded.RemoveCircleOutline,
                        contentDescription = null,
                        tint = if (isTaken) SageIconTint else TextSubtleGray,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.medication.nameArabic,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isTaken) DeepClinicalTeal else TextSecondaryMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(if (isTaken) "تم التناول" else "تم التخطي")
                                if (showProfileBadge) {
                                    append(" • ")
                                    append(item.profile.name)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isTaken) SageIconTint else TextSubtleGray
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onUndo,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = TextSecondaryMuted
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("تراجع", style = MaterialTheme.typography.labelMedium, color = TextSecondaryMuted)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف الدواء",
                            tint = TextSubtleGray,
                            modifier = Modifier.size(17.dp)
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
        shape = RoundedCornerShape(20.dp),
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
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top badges + delete icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showProfileBadge) {
                        Surface(
                            color = accent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = resolveProfileAvatarIcon(item.profile.avatarEmoji),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(13.dp)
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
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف الدواء",
                        tint = TextSubtleGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    MedicationFormIllustration(
                        form = form,
                        accent = accent,
                        size = 48.dp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.medication.nameArabic,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.medication.nameOriginal.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            color = NeutralPillBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = item.medication.nameOriginal,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${item.medication.doseQuantity} • ${meal.arabicLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TealPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTaken()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepClinicalTeal),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("تم التناول", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                }

                Surface(
                    onClick = onSnooze,
                    shape = RoundedCornerShape(50),
                    color = NeutralPillBg,
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Snooze,
                            contentDescription = "غفوة",
                            modifier = Modifier.size(16.dp),
                            tint = TextSecondaryMuted
                        )
                        Text("غفوة", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                    }
                }

                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.height(44.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text("تخطي", style = MaterialTheme.typography.labelMedium, color = TextSubtleGray)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String, textColor: Color, bgColor: Color) {
    Surface(color = bgColor, shape = RoundedCornerShape(50)) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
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
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = DeepClinicalTeal),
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
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = PureCardSurface),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(TangerineAccent)
                )
                Text(
                    text = "رعاية صحية أذكى لكل العائلة",
                    style = MaterialTheme.typography.labelMedium,
                    color = TangerineAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "ابدأ بمسح أول وصفة طبية",
                style = MaterialTheme.typography.headlineSmall,
                color = DeepClinicalTeal,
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
                    icon = Icons.AutoMirrored.Rounded.FactCheck,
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
                    .height(54.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TangerineAccent)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("مسح أول وصفة طبية", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onTryDemoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Text("تجربة وصفة تجريبية الآن", fontWeight = FontWeight.SemiBold, color = DeepClinicalTeal)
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
        color = PureCardSurface,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(SageIconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SageIconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimaryDark,
                textAlign = TextAlign.Center
            )
        }
    }
}
