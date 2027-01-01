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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.data.prefs.AppPreferences
import com.dawai.app.data.prefs.UserSettings
import com.dawai.app.ui.DawaiUiState
import com.dawai.app.ui.components.ArabicTimePickerDialog
import com.dawai.app.ui.components.ConfirmDeleteDialog
import com.dawai.app.ui.components.EyebrowSectionHeader
import com.dawai.app.ui.components.ProfileAvatarBadge
import com.dawai.app.ui.components.resolveProfileAvatarIcon
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DangerRed
import com.dawai.app.ui.theme.DangerRedContainer
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.ProfileAvatarChoices
import com.dawai.app.ui.theme.ProfileColorPalette
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SoftCreamBackground
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.SurfaceVariantTint
import com.dawai.app.ui.theme.TangerineAccent
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TealPrimaryContainer
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSecondaryMuted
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
    var pendingDeleteProfile by remember { mutableStateOf<ProfileEntity?>(null) }
    var showDeleteApiKeyDialog by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(uiState.settings.geminiApiKey) {
        mutableStateOf(uiState.settings.geminiApiKey)
    }
    var showApiKey by remember { mutableStateOf(false) }
    var isApiCardExpanded by remember(uiState.settings.hasApiKey) {
        mutableStateOf(!uiState.settings.hasApiKey)
    }

    val showApiKeyDetails = isApiCardExpanded ||
        !uiState.settings.hasApiKey ||
        uiState.isTestingApiKey ||
        uiState.apiTestStatusMessage != null

    LaunchedEffect(openAddProfileInitially) {
        if (openAddProfileInitially) {
            editingProfile = ProfileEntity(
                name = "",
                avatarEmoji = "mother",
                colorHex = ProfileColorPalette.getOrNull(uiState.profiles.size % ProfileColorPalette.size)?.second ?: 0xFF1E5FA8,
                relation = "فرد من العائلة"
            )
            onConsumeAddProfileFlag()
        }
    }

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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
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
                            text = "إدارة الرعاية والتنبيهات",
                            style = MaterialTheme.typography.labelMedium,
                            color = TangerineAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "العائلة والإعدادات",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepClinicalTeal
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = {
                        editingProfile = ProfileEntity(
                            name = "",
                            avatarEmoji = "mother",
                            colorHex = ProfileColorPalette[uiState.profiles.size % ProfileColorPalette.size].second,
                            relation = "فرد من العائلة"
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepClinicalTeal),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("فرد جديد", fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "family_section_title") {
                EyebrowSectionHeader(
                    eyebrow = "الملفات المحفوظة",
                    title = "أفراد العائلة (${uiState.profiles.size})"
                )
            }

            items(uiState.profiles, key = { it.id }) { profile ->
                ProfileCard(
                    profile = profile,
                    canDelete = uiState.profiles.size > 1,
                    onEdit = { editingProfile = profile },
                    onDelete = { pendingDeleteProfile = profile }
                )
            }

            item(key = "settings_section_title") {
                Spacer(modifier = Modifier.height(4.dp))
                EyebrowSectionHeader(
                    eyebrow = "تخصيص التطبيق",
                    title = "الذكاء الاصطناعي والتنبيهات"
                )
            }

            // Collapsible Verified Gemini API Key Card
            item(key = "gemini_settings_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PureCardSurface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (uiState.settings.hasApiKey && !showApiKeyDetails) {
                            SuccessGreen.copy(alpha = 0.32f)
                        } else {
                            HairlineBorder
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (uiState.settings.hasApiKey) SuccessGreenContainer else TealPrimaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (uiState.settings.hasApiKey) Icons.Rounded.CheckCircle else Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = if (uiState.settings.hasApiKey) SuccessGreen else TealPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (uiState.settings.hasApiKey) {
                                            "محرك القراءة الذكي مفعل"
                                        } else {
                                            "مفتاح الذكاء الاصطناعي (Gemini)"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryDark
                                    )
                                    val activeModelLabel = when (uiState.settings.geminiModel) {
                                        UserSettings.GEMINI_MODEL_LITE -> "Flash-Lite (عالي التوفر)"
                                        UserSettings.GEMINI_MODEL_ACCURATE -> "Neon (فائق الدقة)"
                                        else -> "Helium (سريع وموصى به)"
                                    }
                                    Text(
                                        text = if (uiState.settings.hasApiKey) {
                                            "النموذج النشط: $activeModelLabel"
                                        } else {
                                            "أدخل مفتاح Gemini API لقراءة الوصفات الورقية"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (uiState.settings.hasApiKey) SuccessGreen else TextSecondaryMuted
                                    )
                                }
                            }

                            if (uiState.settings.hasApiKey && showApiKeyDetails) {
                                IconButton(onClick = { isApiCardExpanded = false }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandLess,
                                        contentDescription = "طي تفاصيل المفتاح",
                                        tint = TealPrimary
                                    )
                                }
                            }
                        }

                        if (uiState.settings.hasApiKey && !showApiKeyDetails) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = { isApiCardExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceVariantTint
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "إدارة أو اختبار المفتاح وتغيير النموذج",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TealPrimary
                                    )
                                    Icon(
                                        Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = TealPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showApiKeyDetails) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                OutlinedTextField(
                                    value = apiKeyDraft,
                                    onValueChange = { apiKeyDraft = it },
                                    label = { Text("مفتاح Gemini API") },
                                    placeholder = { Text("AIza... أو AQ...") },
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
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, HairlineBorder)
                                    ) {
                                        Text("حفظ فقط")
                                    }
                                }

                                uiState.apiTestStatusMessage?.let { statusMsg ->
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val bg = when (uiState.apiTestSuccess) {
                                        true -> SuccessGreenContainer
                                        false -> DangerRedContainer
                                        null -> SurfaceVariantTint
                                    }
                                    val fg = when (uiState.apiTestSuccess) {
                                        true -> SuccessGreen
                                        false -> DangerRed
                                        null -> TextSecondaryMuted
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
                                Text("دقة نموذج قراءة خط اليد:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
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
                                        label = { Text("عالي التوفر (Flash-Lite)") }
                                    )
                                    FilterChip(
                                        selected = uiState.settings.geminiModel == UserSettings.GEMINI_MODEL_ACCURATE,
                                        onClick = { onSelectModel(UserSettings.GEMINI_MODEL_ACCURATE) },
                                        label = { Text("فائق للخط الصعب (Neon)") }
                                    )
                                }

                                if (uiState.settings.hasApiKey) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        onClick = { showDeleteApiKeyDialog = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = DangerRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "حذف المفتاح المحفوظ",
                                            color = DangerRed,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Voice Alert & Alarm Test Card
            item(key = "voice_alarm_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PureCardSurface),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(TealPrimaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = TealPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "نطق اسم الدواء صوتياً",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryDark
                                    )
                                    Text(
                                        text = "يقرأ التطبيق اسم الدواء والجرعة بالعربية عند الرنين لكبار السن",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondaryMuted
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
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تجربة جرس التنبيه وشاشة القفل الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // App Updates & Version Card
            item(key = "updates_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PureCardSurface),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(TealPrimaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = TealPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "تحديثات التطبيق التلقائية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimaryDark
                                )
                            }
                            Surface(
                                color = SurfaceVariantTint,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "v${uiState.installedVersionName}",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TealPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (val st = uiState.updateState) {
                                is InAppUpdateState.Checking -> "جارٍ البحث عن تحديثات جديدة..."
                                is InAppUpdateState.Downloading -> "جارٍ تنزيل الإصدار v${st.metadata.versionName} (${st.progressPercent}%)..."
                                is InAppUpdateState.ReadyToInstall -> "الإصدار v${st.metadata.versionName} جاهز للتثبيت الآن"
                                is InAppUpdateState.Available -> "يتوفر الإصدار الجديد v${st.metadata.versionName}"
                                else -> "يتحقق التطبيق تلقائياً من التحديثات ويُنزّلها مباشرة داخل التطبيق."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMuted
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
                                containerColor = if (isReady) SuccessGreen else TealPrimary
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
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(18.dp), tint = TealPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ما الجديد في هذا الإصدار؟", color = TextPrimaryDark)
                        }
                    }
                }
            }
        }
    }

    editingProfile?.let { profileToEdit ->
        EditProfileSheet(
            initial = profileToEdit,
            onDismiss = { editingProfile = null },
            onSave = { updated ->
                onSaveProfile(updated)
                editingProfile = null
            }
        )
    }

    pendingDeleteProfile?.let { profile ->
        ConfirmDeleteDialog(
            title = "حذف ملف ${profile.name}؟",
            message = "سيتم حذف ملف «${profile.name}» مع جميع الأدوية والوصفات والتنبيهات المرتبطة به نهائياً.",
            confirmLabel = "حذف الملف",
            onConfirm = {
                onDeleteProfile(profile)
                pendingDeleteProfile = null
            },
            onDismiss = { pendingDeleteProfile = null }
        )
    }

    if (showDeleteApiKeyDialog) {
        ConfirmDeleteDialog(
            title = "حذف مفتاح الذكاء الاصطناعي؟",
            message = "سيتم مسح مفتاح Gemini API المحفوظ من هذا الجهاز. يمكنك إدخال مفتاح جديد في أي وقت.",
            confirmLabel = "حذف المفتاح",
            onConfirm = {
                apiKeyDraft = ""
                onSaveApiKey("")
                showDeleteApiKeyDialog = false
            },
            onDismiss = { showDeleteApiKeyDialog = false }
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
        colors = CardDefaults.cardColors(containerColor = PureCardSurface),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    ProfileAvatarBadge(
                        avatarKeyOrLegacy = profile.avatarEmoji,
                        name = profile.name,
                        accent = accent,
                        size = 50.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(profile.name, style = MaterialTheme.typography.titleLarge, color = TextPrimaryDark)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            profile.relation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            fontWeight = FontWeight.Medium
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
                                tint = DangerRed
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealRoutinePill("الفطور", profile.breakfastMinutes, Modifier.weight(1f))
                MealRoutinePill("الغداء", profile.lunchMinutes, Modifier.weight(1f))
                MealRoutinePill("العشاء", profile.dinnerMinutes, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MealRoutinePill(label: String, minutes: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SurfaceVariantTint
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondaryMuted)
            Text(
                text = ArabicFormatters.formatMinutesArabic(minutes),
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimaryDark,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditProfileSheet(
    initial: ProfileEntity,
    onDismiss: () -> Unit,
    onSave: (ProfileEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var relation by remember { mutableStateOf(initial.relation) }
    var avatarKey by remember { mutableStateOf(initial.avatarEmoji) }
    var colorHex by remember { mutableLongStateOf(initial.colorHex) }
    var wakeUp by remember { mutableIntStateOf(initial.wakeUpMinutes) }
    var breakfast by remember { mutableIntStateOf(initial.breakfastMinutes) }
    var lunch by remember { mutableIntStateOf(initial.lunchMinutes) }
    var dinner by remember { mutableIntStateOf(initial.dinnerMinutes) }
    var bedtime by remember { mutableIntStateOf(initial.bedtimeMinutes) }
    var pickingSlot by remember { mutableStateOf<String?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedColor = Color(colorHex)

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
                    text = if (initial.id == 0L) "إضافة فرد جديد من العائلة" else "تعديل ملف ${initial.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepClinicalTeal
                )
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم (مثل: أمي، أبي، سارة) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text("صلة القرابة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text("الأيقونة:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileAvatarChoices.forEach { (key, label) ->
                        val isSelected = avatarKey == key
                        Surface(
                            onClick = { avatarKey = key },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) selectedColor else PureCardSurface,
                            border = if (isSelected) null else BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = resolveProfileAvatarIcon(key),
                                    contentDescription = label,
                                    tint = if (isSelected) Color.White else selectedColor,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) Color.White else TextPrimaryDark
                                )
                            }
                        }
                    }
                }
            }
            item {
                Text("اللون المميز للتنبيهات:", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileColorPalette.forEach { (_, hex) ->
                        val isSelected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    text = "أوقات الروتين اليومي (لتوزيع الجرعات تلقائياً):",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimaryDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoutineTimeTile("الاستيقاظ", wakeUp, Modifier.weight(1f)) { pickingSlot = "WAKE" }
                        RoutineTimeTile("الفطور", breakfast, Modifier.weight(1f)) { pickingSlot = "BREAKFAST" }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoutineTimeTile("الغداء", lunch, Modifier.weight(1f)) { pickingSlot = "LUNCH" }
                        RoutineTimeTile("العشاء", dinner, Modifier.weight(1f)) { pickingSlot = "DINNER" }
                    }
                    RoutineTimeTile("قبل النوم", bedtime, Modifier.fillMaxWidth()) { pickingSlot = "BEDTIME" }
                }
            }
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        onSave(
                            initial.copy(
                                name = name,
                                relation = relation.ifBlank { "فرد من العائلة" },
                                avatarEmoji = avatarKey,
                                colorHex = colorHex,
                                wakeUpMinutes = wakeUp,
                                breakfastMinutes = breakfast,
                                lunchMinutes = lunch,
                                dinnerMinutes = dinner,
                                bedtimeMinutes = bedtime
                            )
                        )
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("حفظ الملف", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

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
private fun RoutineTimeTile(
    label: String,
    minutes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceVariantTint,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondaryMuted)
            Text(
                text = ArabicFormatters.formatMinutesArabic(minutes),
                style = MaterialTheme.typography.labelLarge,
                color = TealPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
