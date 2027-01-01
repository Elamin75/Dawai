package com.dawai.app.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dawai.app.data.local.DawaiDatabase
import com.dawai.app.data.local.DoseLogEntity
import com.dawai.app.data.local.DoseStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val actionType = intent.getStringExtra(AlarmExtras.ACTION_TYPE) ?: return
        val notificationId = intent.getIntExtra(AlarmExtras.NOTIFICATION_ID, -1)
        val medId = intent.getLongExtra(AlarmExtras.MEDICATION_ID, -1L)
        val profileId = intent.getLongExtra(AlarmExtras.PROFILE_ID, -1L)
        val dateEpochDay = intent.getLongExtra(AlarmExtras.SCHEDULED_DATE_EPOCH_DAY, -1L)
        val timeMinutes = intent.getIntExtra(AlarmExtras.SCHEDULED_TIME_MINUTES, -1)
        val isTest = intent.getBooleanExtra(AlarmExtras.IS_TEST_ALARM, false)

        if (notificationId != -1) {
            context.getSystemService(NotificationManager::class.java).cancel(notificationId)
        }

        if (isTest || medId <= 0L || profileId <= 0L || dateEpochDay <= 0L || timeMinutes < 0) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleAction(
                    context = context.applicationContext,
                    actionType = actionType,
                    medId = medId,
                    profileId = profileId,
                    dateEpochDay = dateEpochDay,
                    timeMinutes = timeMinutes
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TAKEN = "TAKEN"
        const val ACTION_SNOOZE = "SNOOZE_15M"
        const val ACTION_SKIP = "SKIP"

        suspend fun handleAction(
            context: Context,
            actionType: String,
            medId: Long,
            profileId: Long,
            dateEpochDay: Long,
            timeMinutes: Int
        ) {
            val dao = DawaiDatabase.getInstance(context).dawaiDao()
            val now = System.currentTimeMillis()
            val existing = dao.getDoseLog(medId, dateEpochDay, timeMinutes)

            val updated = when (actionType) {
                ACTION_TAKEN -> DoseLogEntity(
                    id = existing?.id ?: 0,
                    medicationId = medId,
                    profileId = profileId,
                    scheduledDateEpochDay = dateEpochDay,
                    scheduledTimeMinutes = timeMinutes,
                    status = DoseStatus.TAKEN,
                    snoozeUntilEpochMs = null,
                    loggedAtEpochMs = now
                )
                ACTION_SNOOZE -> DoseLogEntity(
                    id = existing?.id ?: 0,
                    medicationId = medId,
                    profileId = profileId,
                    scheduledDateEpochDay = dateEpochDay,
                    scheduledTimeMinutes = timeMinutes,
                    status = DoseStatus.SNOOZED,
                    snoozeUntilEpochMs = now + 15 * 60_000L,
                    loggedAtEpochMs = now
                )
                ACTION_SKIP -> DoseLogEntity(
                    id = existing?.id ?: 0,
                    medicationId = medId,
                    profileId = profileId,
                    scheduledDateEpochDay = dateEpochDay,
                    scheduledTimeMinutes = timeMinutes,
                    status = DoseStatus.SKIPPED,
                    snoozeUntilEpochMs = null,
                    loggedAtEpochMs = now
                )
                else -> return
            }

            dao.upsertDoseLog(updated)
            AlarmScheduler.rescheduleMedicationById(context, medId)
        }
    }
}
