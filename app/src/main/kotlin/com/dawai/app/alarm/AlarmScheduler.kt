package com.dawai.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.dawai.app.MainActivity
import com.dawai.app.data.local.DawaiDatabase
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.ProfileEntity
import java.time.LocalDate

object AlarmExtras {
    const val MEDICATION_ID = "extra_medication_id"
    const val PROFILE_ID = "extra_profile_id"
    const val PROFILE_NAME = "extra_profile_name"
    const val PROFILE_EMOJI = "extra_profile_emoji"
    const val PROFILE_COLOR = "extra_profile_color"
    const val MED_NAME_ARABIC = "extra_med_name_arabic"
    const val MED_NAME_ORIGINAL = "extra_med_name_original"
    const val DOSE_QUANTITY = "extra_dose_quantity"
    const val MEAL_RELATION = "extra_meal_relation"
    const val MED_FORM = "extra_med_form"
    const val PILL_PHOTO_PATH = "extra_pill_photo_path"
    const val SCHEDULED_DATE_EPOCH_DAY = "extra_scheduled_date_epoch_day"
    const val SCHEDULED_TIME_MINUTES = "extra_scheduled_time_minutes"
    const val IS_TEST_ALARM = "extra_is_test_alarm"
    const val ACTION_TYPE = "extra_action_type"
    const val NOTIFICATION_ID = "extra_notification_id"
}

object AlarmScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        return alarmManager.canScheduleExactAlarms()
    }

    suspend fun rescheduleAllActiveMedications(context: Context) {
        val db = DawaiDatabase.getInstance(context)
        val dao = db.dawaiDao()
        val profiles = dao.getAllProfiles().associateBy { it.id }
        val activeMeds = dao.getAllActiveScheduledMedications()
        val todayEpoch = LocalDate.now().toEpochDay()

        for (med in activeMeds) {
            val profile = profiles[med.profileId] ?: continue
            val logsToday = dao.getDoseLogsForMedicationOnDay(med.id, todayEpoch)
            scheduleNextForMedication(context, med, profile, logsToday)
        }
    }

    suspend fun rescheduleMedicationById(context: Context, medicationId: Long) {
        val db = DawaiDatabase.getInstance(context)
        val dao = db.dawaiDao()
        val med = dao.getMedicationById(medicationId)
        if (med == null || !med.isActive || med.isAsNeeded) {
            cancelMedicationAlarm(context, medicationId)
            return
        }
        val profile = dao.getProfileById(med.profileId) ?: return
        val logsToday = dao.getDoseLogsForMedicationOnDay(med.id, LocalDate.now().toEpochDay())
        scheduleNextForMedication(context, med, profile, logsToday)
    }

    fun scheduleNextForMedication(
        context: Context,
        medication: MedicationEntity,
        profile: ProfileEntity,
        logsToday: List<com.dawai.app.data.local.DoseLogEntity> = emptyList()
    ) {
        val next = ScheduleCalculator.computeNextAlarmTrigger(
            medication = medication,
            nowEpochMs = System.currentTimeMillis(),
            logsForToday = logsToday
        )
        if (next == null) {
            cancelMedicationAlarm(context, medication.id)
            return
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmExtras.MEDICATION_ID, medication.id)
            putExtra(AlarmExtras.PROFILE_ID, profile.id)
            putExtra(AlarmExtras.PROFILE_NAME, profile.name)
            putExtra(AlarmExtras.PROFILE_EMOJI, profile.avatarEmoji)
            putExtra(AlarmExtras.PROFILE_COLOR, profile.colorHex)
            putExtra(AlarmExtras.MED_NAME_ARABIC, medication.nameArabic)
            putExtra(AlarmExtras.MED_NAME_ORIGINAL, medication.nameOriginal)
            putExtra(AlarmExtras.DOSE_QUANTITY, medication.doseQuantity)
            putExtra(AlarmExtras.MEAL_RELATION, medication.mealRelation)
            putExtra(AlarmExtras.MED_FORM, medication.form)
            putExtra(AlarmExtras.PILL_PHOTO_PATH, medication.pillPhotoPath ?: "")
            putExtra(AlarmExtras.SCHEDULED_DATE_EPOCH_DAY, next.scheduledDateEpochDay)
            putExtra(AlarmExtras.SCHEDULED_TIME_MINUTES, next.scheduledTimeMinutes)
            putExtra(AlarmExtras.IS_TEST_ALARM, false)
        }

        val requestCode = requestCodeForMedication(medication.id)
        scheduleTriggerIntent(context, requestCode, next.triggerEpochMs, intent)
    }

    fun cancelMedicationAlarm(context: Context, medicationId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCodeForMedication(medicationId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun triggerTestAlarmNow(context: Context, profile: ProfileEntity?) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmExtras.MEDICATION_ID, -999L)
            putExtra(AlarmExtras.PROFILE_ID, profile?.id ?: 1L)
            putExtra(AlarmExtras.PROFILE_NAME, profile?.name ?: "أنا")
            putExtra(AlarmExtras.PROFILE_EMOJI, profile?.avatarEmoji ?: "👤")
            putExtra(AlarmExtras.PROFILE_COLOR, profile?.colorHex ?: 0xFF00796B)
            putExtra(AlarmExtras.MED_NAME_ARABIC, "أموكسيل ٥٠٠ ملجم (تنبيه تجريبي)")
            putExtra(AlarmExtras.MED_NAME_ORIGINAL, "Amoxil 500mg")
            putExtra(AlarmExtras.DOSE_QUANTITY, "كبسولة واحدة")
            putExtra(AlarmExtras.MEAL_RELATION, "AFTER_MEAL")
            putExtra(AlarmExtras.MED_FORM, "CAPSULE")
            putExtra(AlarmExtras.PILL_PHOTO_PATH, "")
            putExtra(AlarmExtras.SCHEDULED_DATE_EPOCH_DAY, LocalDate.now().toEpochDay())
            putExtra(AlarmExtras.SCHEDULED_TIME_MINUTES, 8 * 60 + 30)
            putExtra(AlarmExtras.IS_TEST_ALARM, true)
        }
        val triggerAt = System.currentTimeMillis() + 1500L
        scheduleTriggerIntent(context, TEST_ALARM_REQUEST_CODE, triggerAt, intent)
    }

    private fun scheduleTriggerIntent(
        context: Context,
        requestCode: Int,
        triggerAtMs: Long,
        receiverIntent: Intent
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms(context)) {
            val showIntent = PendingIntent.getActivity(
                context,
                requestCode + 100_000,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMs, showIntent)
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    fun requestCodeForMedication(medicationId: Long): Int =
        (medicationId % 100_000L).toInt() + 1000

    private const val TEST_ALARM_REQUEST_CODE = 999_001
}
