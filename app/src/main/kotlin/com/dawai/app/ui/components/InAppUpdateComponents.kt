package com.dawai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SuccessGreenContainer
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TealPrimaryContainer
import com.dawai.app.update.InAppUpdateState
import com.dawai.app.update.RemoteUpdateMetadata

@Composable
fun InAppUpdateBannerCard(
    updateState: InAppUpdateState,
    onInstallNow: () -> Unit,
    onDownloadOrRetry: (RemoteUpdateMetadata) -> Unit,
    onShowNotes: (RemoteUpdateMetadata) -> Unit,
    onDismissForSession: () -> Unit
) {
    when (updateState) {
        is InAppUpdateState.Downloading -> {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TealPrimaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = TealPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "جارٍ تنزيل تحديث دوائي الجديد (v${updateState.metadata.versionName}) تلقائياً...",
                            style = MaterialTheme.typography.titleMedium,
                            color = TealPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (updateState.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = TealPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${updateState.progressPercent}% — سيصبح التحديث جاهزاً للتثبيت بضغطة واحدة فور اكتمال التحميل",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is InAppUpdateState.ReadyToInstall -> {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SuccessGreenContainer),
                border = BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = SuccessGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "التحديث الجديد (v${updateState.metadata.versionName}) جاهز للتثبيت",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF0A3D1C),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "تم تحميل التحديث داخل التطبيق بنجاح — اضغط للتثبيت مع الحفاظ على جميع بياناتك.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF1A522C)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onInstallNow,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تثبيت التحديث الآن", fontWeight = FontWeight.Bold)
                        }

                        if (updateState.metadata.releaseNotesAr.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onShowNotes(updateState.metadata) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("ما الجديد؟")
                            }
                        }

                        TextButton(onClick = onDismissForSession) {
                            Text("لاحقاً")
                        }
                    }
                }
            }
        }

        is InAppUpdateState.Available -> {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TealPrimaryContainer.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = TealPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "يتوفر تحديث جديد لتطبيق دوائي (v${updateState.metadata.versionName})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TealPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onDownloadOrRetry(updateState.metadata) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تنزيل وتثبيت الآن", fontWeight = FontWeight.Bold)
                        }
                        if (updateState.metadata.releaseNotesAr.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onShowNotes(updateState.metadata) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("ما الجديد؟")
                            }
                        }
                        TextButton(onClick = onDismissForSession) {
                            Text("لاحقاً")
                        }
                    }
                }
            }
        }

        is InAppUpdateState.Error -> {
            val retryMeta = updateState.retryMetadata ?: return
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = updateState.messageArabic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onDownloadOrRetry(retryMeta) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إعادة المحاولة")
                        }
                        TextButton(onClick = onDismissForSession) {
                            Text("إخفاء")
                        }
                    }
                }
            }
        }

        InAppUpdateState.UpToDate, InAppUpdateState.Checking -> Unit
    }
}

@Composable
fun ReleaseNotesDialogArabic(
    title: String,
    versionLabel: String,
    bullets: List<String>,
    primaryButtonLabel: String = "حسناً",
    onPrimaryAction: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                if (versionLabel.isNotBlank()) {
                    Text(
                        text = "الإصدار $versionLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TealPrimary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bullets.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onPrimaryAction, shape = RoundedCornerShape(12.dp)) {
                Text(primaryButtonLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = if (primaryButtonLabel != "حسناً") {
            {
                TextButton(onClick = onDismiss) {
                    Text("إغلاق")
                }
            }
        } else null
    )
}
