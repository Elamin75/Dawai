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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.data.prefs.AppPreferences
import com.dawai.app.data.prefs.UserSettings
import com.dawai.app.ui.DawaiUiState
import com.dawai.app.ui.components.ArabicTimePickerDialog
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.ProfileColorPalette
import com.dawai.app.ui.theme.ProfileEmojiChoices
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.WarningAmber
import com.dawai.app.ui.theme.WarningAmberContainer
import com.dawai.app.update.InAppUpdateState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesSettingsScreen(
    uiState: DawaiUiState,
    openAddProfileInitially: Boolean,
    onConsumeAddProfileFlag: () -> Unit,
    onSaveProfile: (ProfileEntity) -> Unit,
    onDeleteProfile: (ProfileEntity) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSaveAndTestApiKey: (String) -> Unit = {},
    onSelectModel: (String) -> Unit,
    onToggleVoiceAlert: (Boolean) -> Unit,
    onTriggerTestAlarm: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onInstallReadyUpdate: () -> Unit = {},
    onShowCurrentWhatsNew: () -> Unit = {}
) {
    var editingProfile by remember { mutableStateOf<ProfileEntity?>(null) }
    var apiKeyDraft by remember(uiState.settings.geminiApiKey) {
        mutableStateOf(uiState.settings.geminiApiKey)
    }
    var showApiKey by remember { mutableStateOf(false) }

    LaunchedEffect(openAddProfileInitially) {
        if (openAddProfileInitially) {
            editingProfile = ProfileEntity(
                name = "",
                avatarEmoji = "👵",
                colorHex = ProfileColorPalette.getOrNull(uiState.profiles.size % ProfileColorPalette.size)?.second ?: 0xFF1565C0,
                relation = "فرد من العائلة"
            )
            onConsumeAddProfileFlag()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ملفات العائلة",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "كل فرد له ألوانه الخاصة ومواعيد وجباته اليومية",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingProfile = ProfileEntity(
                            name = "",
                            avatarEmoji = "👵",
                            colorHex = ProfileColorPalette[uiState.profiles.size % ProfileColorPalette.size].second,
                            relation = "أحد أفراد العائلة"
                        )
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة")
                }
            }
        }

        items(uiState.profiles, key = { it.id }) { profile ->
            ProfileCard(
                profile = profile,
                canDelete = uiState.profiles.size > 1,
                onEdit = { editingProfile = profile },
                onDelete = { onDeleteProfile(profile) }
            )
        }

        // AI Settings Card
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "إعدادات قراءة الوصفات والتنبيهات",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "مفتاح الذكاء الاصطناعي (Gemini API)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (uiState.settings.hasApiKey) {
                            "الحالة: متصل وجاهز لقراءة الوصفات الورقية والعلب ✓"
                        } else {
                            "أدخل مفتاح Gemini API المجاني من Google AI Studio لتفعيل قراءة صور الوصفات الحقيقية (أو استخدم الوضع التجريبي المدمج)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.settings.hasApiKey) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text("مفتاح Gemini API") },
                        placeholder = { Text("AIza...") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "إظهار أو إخفاء المفتاح"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val hasUnsavedKeyChange = AppPreferences.sanitizeApiKey(apiKeyDraft) !=
                        AppPreferences.sanitizeApiKey(uiState.settings.geminiApiKey)
                    if (hasUnsavedKeyChange) {
                        Surface(
                            color = WarningAmberContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لديك مفتاح غير محفوظ بعد — اضغط (حفظ واختبار الاتصال) بالأسفل.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarningAmber,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSaveAndTestApiKey(apiKeyDraft) },
                            enabled = !uiState.isTestingApiKey,
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = if (uiState.isTestingApiKey) "جارٍ الاختبار..." else "حفظ واختبار الاتصال",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { onSaveApiKey(apiKeyDraft) },
                            enabled = !uiState.isTestingApiKey,
                            modifier = Modifier.weight(0.9f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("حفظ فقط")
                        }
                    }

                    uiState.apiTestStatusMessage?.let { statusMsg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        val bg = when (uiState.apiTestSuccess) {
                            true -> SuccessGreenContainer
                            false -> DangerRedContainer
                            null -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = when (uiState.apiTestSuccess) {
                            true -> SuccessGreen
                            false -> DangerRed
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = fg,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("دقة نموذج قراءة خط اليد:", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = uiState.settings.geminiModel == UserSettings.GEMINI_MODEL_FAST,
                            onClick = { onSelectModel(UserSettings.GEMINI_MODEL_FAST) },
                            label = { Text("سريع وموصى به (Helium)") }
                        )
                        FilterChip(
                            selected = uiState.settings.geminiModel == UserSettings.GEMINI_MODEL_LITE,
                            onClick = { onSelectModel(UserSettings.GEMINI_MODEL_LITE) },
                            label = { Text("سريع عالي التوفر (Flash-Lite)") }
                        )
                        FilterChip(
                            selected = uiState.settings.geminiModel == UserSettings.GEMINI_MODEL_ACCURATE,
                            onClick = { onSelectModel(UserSettings.GEMINI_MODEL_ACCURATE) },
                            label = { Text("فائق للخط الصعب (Neon)") }
                        )
                    }
                }
            }
        }

        // Voice Alert & Alarm Test Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("نطق اسم الدواء صوتياً بالعربية", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "يقرأ التطبيق اسم الدواء والجرعة بصوت واضح عند رنين المنبه لكبار السن",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.settings.voiceAlertEnabled,
                            onCheckedChange = onToggleVoiceAlert
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onTriggerTestAlarm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تجربة جرس التنبيه وشاشة القفل الآن", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // App Updates & Version Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تحديثات التطبيق التلقائية", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "v${uiState.installedVersionName}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (val st = uiState.updateState) {
                            is InAppUpdateState.Checking -> "جارٍ البحث عن تحديثات جديدة..."
                            is InAppUpdateState.Downloading -> "جارٍ تنزيل الإصدار v${st.metadata.versionName} (${st.progressPercent}%)..."
                            is InAppUpdateState.ReadyToInstall -> "الإصدار v${st.metadata.versionName} جاهز للتثبيت الآن ✓"
                            is InAppUpdateState.Available -> "يتوفر الإصدار الجديد v${st.metadata.versionName}"
                            else -> "يتحقق التطبيق تلقائياً من التحديثات ويُنزّلها داخل التطبيق دون الحاجة لفتح المتصفح."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val isReady = uiState.updateState is InAppUpdateState.ReadyToInstall
                    Button(
                        onClick = if (isReady) onInstallReadyUpdate else onCheckForUpdates,
                        enabled = uiState.updateState !is InAppUpdateState.Checking &&
                            uiState.updateState !is InAppUpdateState.Downloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isReady) SuccessGreen else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isReady) "تثبيت التحديث الجديد الآن" else "التحقق من وجود تحديث الآن",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onShowCurrentWhatsNew,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ما الجديد في هذا الإصدار؟")
                    }
                }
            }
        }
    }

    editingProfile?.let { profileToEdit ->
        EditProfileDialog(
            initial = profileToEdit,
            onDismiss = { editingProfile = null },
            onSave = { updated ->
                onSaveProfile(updated)
                editingProfile = null
            }
        )
    }
}

@Composable
private fun ProfileCard(
    profile: ProfileEntity,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(profile.colorHex)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(profile.avatarEmoji, fontSize = 26.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(profile.name, style = MaterialTheme.typography.titleLarge, color = accent)
                        Text(
                            profile.relation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل الملف", tint = accent)
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف الملف",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "الفطور ${ArabicFormatters.formatMinutesArabic(profile.breakfastMinutes)} • " +
                    "الغداء ${ArabicFormatters.formatMinutesArabic(profile.lunchMinutes)} • " +
                    "العشاء ${ArabicFormatters.formatMinutesArabic(profile.dinnerMinutes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    initial: ProfileEntity,
    onDismiss: () -> Unit,
    onSave: (ProfileEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var relation by remember { mutableStateOf(initial.relation) }
    var emoji by remember { mutableStateOf(initial.avatarEmoji) }
    var colorHex by remember { mutableLongStateOf(initial.colorHex) }
    var wakeUp by remember { mutableIntStateOf(initial.wakeUpMinutes) }
    var breakfast by remember { mutableIntStateOf(initial.breakfastMinutes) }
    var lunch by remember { mutableIntStateOf(initial.lunchMinutes) }
    var dinner by remember { mutableIntStateOf(initial.dinnerMinutes) }
    var bedtime by remember { mutableIntStateOf(initial.bedtimeMinutes) }
    var pickingSlot by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial.id == 0L) "إضافة فرد جديد من العائلة" else "تعديل ملف ${initial.name}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("الاسم (مثل: أمي، أبي، سارة) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text("صلة القرابة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("الرمز:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProfileEmojiChoices.forEach { e ->
                            FilterChip(
                                selected = emoji == e,
                                onClick = { emoji = e },
                                label = { Text(e, fontSize = 18.sp) }
                            )
                        }
                    }
                }
                item {
                    Text("اللون المميز للتنبيهات:", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileColorPalette.forEach { (_, hex) ->
                            val isSelected = colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable { colorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
                item {
                    Text("أوقات الروتين اليومي (تُستخدم تلقائياً عند قراءة الوصفة):", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    RoutineTimeRow("الاستيقاظ", wakeUp) { pickingSlot = "WAKE" }
                    RoutineTimeRow("الفطور", breakfast) { pickingSlot = "BREAKFAST" }
                    RoutineTimeRow("الغداء", lunch) { pickingSlot = "LUNCH" }
                    RoutineTimeRow("العشاء", dinner) { pickingSlot = "DINNER" }
                    RoutineTimeRow("قبل النوم", bedtime) { pickingSlot = "BEDTIME" }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            relation = relation.ifBlank { "فرد من العائلة" },
                            avatarEmoji = emoji,
                            colorHex = colorHex,
                            wakeUpMinutes = wakeUp,
                            breakfastMinutes = breakfast,
                            lunchMinutes = lunch,
                            dinnerMinutes = dinner,
                            bedtimeMinutes = bedtime
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) {
                Text("حفظ الملف")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

    pickingSlot?.let { slot ->
        val current = when (slot) {
            "WAKE" -> wakeUp
            "BREAKFAST" -> breakfast
            "LUNCH" -> lunch
            "DINNER" -> dinner
            else -> bedtime
        }
        ArabicTimePickerDialog(
            initialMinutes = current,
            onDismiss = { pickingSlot = null },
            onConfirm = { picked ->
                when (slot) {
                    "WAKE" -> wakeUp = picked
                    "BREAKFAST" -> breakfast = picked
                    "LUNCH" -> lunch = picked
                    "DINNER" -> dinner = picked
                    else -> bedtime = picked
                }
                pickingSlot = null
            }
        )
    }
}

@Composable
private fun RoutineTimeRow(label: String, minutes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = ArabicFormatters.formatMinutesArabic(minutes),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
