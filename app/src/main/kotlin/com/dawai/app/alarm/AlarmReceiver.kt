package com.dawai.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.dawai.app.R
import com.dawai.app.data.ai.MealRelation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medId = intent.getLongExtra(AlarmExtras.MEDICATION_ID, -1L)
        val profileName = intent.getStringExtra(AlarmExtras.PROFILE_NAME).orEmpty().ifBlank { "أنا" }
        val profileEmoji = intent.getStringExtra(AlarmExtras.PROFILE_EMOJI).orEmpty().ifBlank { "👤" }
        val medNameArabic = intent.getStringExtra(AlarmExtras.MED_NAME_ARABIC).orEmpty().ifBlank { "دواء مجدول" }
        val doseQuantity = intent.getStringExtra(AlarmExtras.DOSE_QUANTITY).orEmpty().ifBlank { "جرعة واحدة" }
        val mealCode = intent.getStringExtra(AlarmExtras.MEAL_RELATION)
        val mealLabel = MealRelation.fromCode(mealCode).arabicLabel
        val isTest = intent.getBooleanExtra(AlarmExtras.IS_TEST_ALARM, false)

        val notificationId = if (isTest) 888_888 else ((medId % 50_000L).toInt() + 5000)

        ensureAlarmNotificationChannel(context)

        val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtras(intent)
            putExtra(AlarmExtras.NOTIFICATION_ID, notificationId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenPendingIntent = buildActionIntent(
            context, intent, notificationId, AlarmActionReceiver.ACTION_TAKEN, notificationId + 1
        )
        val snoozePendingIntent = buildActionIntent(
            context, intent, notificationId, AlarmActionReceiver.ACTION_SNOOZE, notificationId + 2
        )
        val skipPendingIntent = buildActionIntent(
            context, intent, notificationId, AlarmActionReceiver.ACTION_SKIP, notificationId + 3
        )

        val title = "$profileEmoji موعد دواء $profileName"
        val body = "$medNameArabic — $doseQuantity ($mealLabel)"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, "✓ تم التناول", takenPendingIntent)
            .addAction(0, "غفوة ١٥ د", snoozePendingIntent)
            .addAction(0, "تخطي", skipPendingIntent)
            .build()

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.notify(notificationId, notification)

        // Also reschedule the next upcoming dose in background for real medications
        if (!isTest && medId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    AlarmScheduler.rescheduleMedicationById(context.applicationContext, medId)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun buildActionIntent(
        context: Context,
        sourceIntent: Intent,
        notificationId: Int,
        actionType: String,
        requestCode: Int
    ): PendingIntent {
        val actionIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            putExtras(sourceIntent)
            putExtra(AlarmExtras.ACTION_TYPE, actionType)
            putExtra(AlarmExtras.NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "dawai_medication_alarms_v1"

        fun ensureAlarmNotificationChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return

            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val channel = NotificationChannel(
                CHANNEL_ID,
                "تنبيهات مواعيد الأدوية",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات دقيقة لمواعيد تناول الأدوية لجميع أفراد العائلة"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 600)
                setSound(
                    alarmSound,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            nm.createNotificationChannel(channel)
        }
    }
}
