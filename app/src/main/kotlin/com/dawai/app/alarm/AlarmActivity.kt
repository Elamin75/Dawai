package com.dawai.app.alarm

import android.app.KeyguardManager
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import com.dawai.app.data.ai.MealRelation
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.data.prefs.AppPreferences
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DawaiTheme
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

data class AlarmUiPayload(
    val medicationId: Long,
    val profileId: Long,
    val profileName: String,
    val profileEmoji: String,
    val profileColorHex: Long,
    val medNameArabic: String,
    val medNameOriginal: String,
    val doseQuantity: String,
    val mealLabel: String,
    val formEmoji: String,
    val pillPhotoPath: String,
    val scheduledDateEpochDay: Long,
    val scheduledTimeMinutes: Int,
    val isTestAlarm: Boolean,
    val notificationId: Int
)

class AlarmActivity : ComponentActivity() {

    private var ringtone: Ringtone? = null
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockScreenDisplay()

        val payload = AlarmUiPayload(
            medicationId = intent.getLongExtra(AlarmExtras.MEDICATION_ID, -1L),
            profileId = intent.getLongExtra(AlarmExtras.PROFILE_ID, -1L),
            profileName = intent.getStringExtra(AlarmExtras.PROFILE_NAME).orEmpty().ifBlank { "أنا" },
            profileEmoji = intent.getStringExtra(AlarmExtras.PROFILE_EMOJI).orEmpty().ifBlank { "👤" },
            profileColorHex = intent.getLongExtra(AlarmExtras.PROFILE_COLOR, 0xFF00796B),
            medNameArabic = intent.getStringExtra(AlarmExtras.MED_NAME_ARABIC).orEmpty().ifBlank { "دواء مجدول" },
            medNameOriginal = intent.getStringExtra(AlarmExtras.MED_NAME_ORIGINAL).orEmpty(),
            doseQuantity = intent.getStringExtra(AlarmExtras.DOSE_QUANTITY).orEmpty().ifBlank { "جرعة واحدة" },
            mealLabel = MealRelation.fromCode(intent.getStringExtra(AlarmExtras.MEAL_RELATION)).arabicLabel,
            formEmoji = MedicationForm.fromCode(intent.getStringExtra(AlarmExtras.MED_FORM)).emoji,
            pillPhotoPath = intent.getStringExtra(AlarmExtras.PILL_PHOTO_PATH).orEmpty(),
            scheduledDateEpochDay = intent.getLongExtra(AlarmExtras.SCHEDULED_DATE_EPOCH_DAY, -1L),
            scheduledTimeMinutes = intent.getIntExtra(AlarmExtras.SCHEDULED_TIME_MINUTES, 8 * 60 + 30),
            isTestAlarm = intent.getBooleanExtra(AlarmExtras.IS_TEST_ALARM, false),
            notificationId = intent.getIntExtra(AlarmExtras.NOTIFICATION_ID, -1)
        )

        startAlarmSoundAndVoice(payload)

        setContent {
            DawaiTheme {
                AlarmFullScreenContent(
                    payload = payload,
                    onTaken = { commitAndClose(payload, AlarmActionReceiver.ACTION_TAKEN) },
                    onSnooze = { commitAndClose(payload, AlarmActionReceiver.ACTION_SNOOZE) },
                    onSkip = { commitAndClose(payload, AlarmActionReceiver.ACTION_SKIP) }
                )
            }
        }
    }

    private fun enableLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun startAlarmSoundAndVoice(payload: AlarmUiPayload) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(applicationContext, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        }

        lifecycleScope.launch {
            val settings = AppPreferences(applicationContext).getSettingsSnapshot()
            if (settings.voiceAlertEnabled) {
                val spokenText = "حان موعد دواء ${payload.profileName}. ${payload.medNameArabic}، ${payload.doseQuantity}، ${payload.mealLabel}."
                tts = TextToSpeech(applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        tts?.language = Locale.forLanguageTag("ar")
                        tts?.setSpeechRate(0.92f)
                        tts?.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "dawai_alarm_tts")
                    }
                }
            }
        }
    }

    private fun commitAndClose(payload: AlarmUiPayload, actionType: String) {
        stopAudio()
        if (payload.notificationId != -1) {
            getSystemService(NotificationManager::class.java).cancel(payload.notificationId)
        }
        if (!payload.isTestAlarm && payload.medicationId > 0L && payload.profileId > 0L) {
            lifecycleScope.launch {
                AlarmActionReceiver.handleAction(
                    context = applicationContext,
                    actionType = actionType,
                    medId = payload.medicationId,
                    profileId = payload.profileId,
                    dateEpochDay = payload.scheduledDateEpochDay,
                    timeMinutes = payload.scheduledTimeMinutes
                )
                finish()
            }
        } else {
            finish()
        }
    }

    private fun stopAudio() {
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    override fun onDestroy() {
        stopAudio()
        super.onDestroy()
    }
}

@Composable
fun AlarmFullScreenContent(
    payload: AlarmUiPayload,
    onTaken: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit
) {
    val accent = Color(payload.profileColorHex)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = accent.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Profile Banner
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = accent,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "حان موعد الدواء • ${ArabicFormatters.formatMinutesArabic(payload.scheduledTimeMinutes)}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = payload.profileEmoji, fontSize = 42.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = payload.profileName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Center Medicine Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (payload.pillPhotoPath.isNotBlank() && File(payload.pillPhotoPath).exists()) {
                        AsyncImage(
                            model = File(payload.pillPhotoPath),
                            contentDescription = "صورة علبة الدواء",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = payload.formEmoji, fontSize = 38.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = payload.medNameArabic,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (payload.medNameOriginal.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = payload.medNameOriginal,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        color = accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "${payload.doseQuantity}  •  ${payload.mealLabel}",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.titleLarge,
                            color = accent,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom Oversized Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onTaken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "تم تناول الجرعة", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "غفوة ١٥ دقيقة", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "تخطي هذه الجرعة", fontSize = 16.sp)
                }
            }
        }
    }
}
