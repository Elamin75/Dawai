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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.dawai.app.ui.components.MedicationFormIllustration
import com.dawai.app.ui.components.ProfileAvatarBadge
import com.dawai.app.ui.theme.ArabicFormatters
import com.dawai.app.ui.theme.DawaiTheme
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SoftCreamBackground
import com.dawai.app.ui.theme.SuccessGreen
import com.dawai.app.ui.theme.SurfaceVariantTint
import com.dawai.app.ui.theme.TangerineAccent
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSecondaryMuted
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
    val medForm: MedicationForm = MedicationForm.TABLET,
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
            profileEmoji = intent.getStringExtra(AlarmExtras.PROFILE_EMOJI).orEmpty().ifBlank { "self" },
            profileColorHex = intent.getLongExtra(AlarmExtras.PROFILE_COLOR, 0xFF0B7266),
            medNameArabic = intent.getStringExtra(AlarmExtras.MED_NAME_ARABIC).orEmpty().ifBlank { "دواء مجدول" },
            medNameOriginal = intent.getStringExtra(AlarmExtras.MED_NAME_ORIGINAL).orEmpty(),
            doseQuantity = intent.getStringExtra(AlarmExtras.DOSE_QUANTITY).orEmpty().ifBlank { "جرعة واحدة" },
            mealLabel = MealRelation.fromCode(intent.getStringExtra(AlarmExtras.MEAL_RELATION)).arabicLabel,
            medForm = MedicationForm.fromCode(intent.getStringExtra(AlarmExtras.MED_FORM)),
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
    val pulseTransition = rememberInfiniteTransition(label = "alarm_halo")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.14f),
                        SoftCreamBackground,
                        SoftCreamBackground
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Profile Banner
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = accent,
                    shape = RoundedCornerShape(50.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "حان موعد الدواء • ${ArabicFormatters.formatMinutesArabic(payload.scheduledTimeMinutes)}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                ProfileAvatarBadge(
                    avatarKeyOrLegacy = payload.profileEmoji,
                    name = payload.profileName,
                    accent = accent,
                    size = 66.dp,
                    filled = false
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = payload.profileName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Center Medicine Card with Breathing Concentric Halo
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(containerColor = PureCardSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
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
                                .height(148.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(134.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val baseRadius = size.minDimension / 2.4f
                                drawCircle(
                                    color = accent.copy(alpha = haloAlpha),
                                    radius = baseRadius * haloScale
                                )
                                drawCircle(
                                    color = accent.copy(alpha = haloAlpha * 1.4f),
                                    radius = baseRadius * (0.86f + (haloScale - 1f) * 0.6f)
                                )
                            }
                            MedicationFormIllustration(
                                form = payload.medForm,
                                accent = accent,
                                size = 86.dp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = payload.medNameArabic,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        color = TextPrimaryDark
                    )

                    if (payload.medNameOriginal.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = SurfaceVariantTint,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = payload.medNameOriginal,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondaryMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        color = accent.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f))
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

            // Ergonomic Thumb-Zone Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onTaken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepClinicalTeal)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "تم تناول الجرعة", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(52.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = TangerineAccent)
                    ) {
                        Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "غفوة ١٥ دقيقة", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(52.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextSecondaryMuted)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "تخطي", fontSize = 15.sp, color = TextPrimaryDark)
                    }
                }
            }
        }
    }
}
