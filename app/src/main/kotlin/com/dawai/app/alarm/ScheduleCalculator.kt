package com.dawai.app.alarm

import com.dawai.app.data.ai.ExtractedMedicationDraft
import com.dawai.app.data.ai.RoutineSlot
import com.dawai.app.data.local.DoseLogEntity
import com.dawai.app.data.local.DoseStatus
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.ProfileEntity
import com.dawai.app.ui.theme.ArabicFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class DayPeriodArabic(val title: String, val emoji: String) {
    MORNING("الصباح", "🌅"),
    NOON("الظهر", "☀️"),
    EVENING("المساء", "🌇"),
    NIGHT("قبل النوم", "🌙");

    companion object {
        fun fromMinutes(minutes: Int): DayPeriodArabic = when {
            minutes < 12 * 60 -> MORNING
            minutes < 17 * 60 -> NOON
            minutes < 21 * 60 -> EVENING
            else -> NIGHT
        }
    }
}

enum class DisplayDoseState {
    PENDING,
    OVERDUE,
    SNOOZED,
    TAKEN,
    SKIPPED
}

data class TodayDoseItem(
    val medication: MedicationEntity,
    val profile: ProfileEntity,
    val scheduledDateEpochDay: Long,
    val scheduledTimeMinutes: Int,
    val state: DisplayDoseState,
    val snoozeUntilEpochMs: Long? = null
) {
    val period: DayPeriodArabic
        get() = DayPeriodArabic.fromMinutes(scheduledTimeMinutes)
}

data class NextAlarmTrigger(
    val triggerEpochMs: Long,
    val scheduledDateEpochDay: Long,
    val scheduledTimeMinutes: Int,
    val isSnooze: Boolean
)

object ScheduleCalculator {

    fun mapDraftToScheduleTimes(
        draft: ExtractedMedicationDraft,
        profile: ProfileEntity
    ): List<String> {
        if (draft.frequencyType.equals("AS_NEEDED", ignoreCase = true)) {
            return emptyList()
        }

        if (draft.frequencyType.equals("EVERY_X_HOURS", ignoreCase = true) && draft.intervalHours in 2..24) {
            val stepMinutes = draft.intervalHours * 60
            val count = (24 / draft.intervalHours).coerceIn(1, 6)
            val start = profile.wakeUpMinutes
            return (0 until count)
                .map { idx -> (start + idx * stepMinutes) % 1440 }
                .distinct()
                .sorted()
                .map { ArabicFormatters.formatMinutesTo24h(it) }
        }

        val slotTimes = draft.dailySlots
            .mapNotNull { RoutineSlot.fromCode(it) }
            .map { slot ->
                when (slot) {
                    RoutineSlot.WAKE_UP -> profile.wakeUpMinutes
                    RoutineSlot.BREAKFAST -> profile.breakfastMinutes
                    RoutineSlot.LUNCH -> profile.lunchMinutes
                    RoutineSlot.DINNER -> profile.dinnerMinutes
                    RoutineSlot.BEDTIME -> profile.bedtimeMinutes
                }
            }
            .distinct()
            .sorted()

        if (slotTimes.isNotEmpty()) {
            return slotTimes.map { ArabicFormatters.formatMinutesTo24h(it) }
        }

        // Sensible default if AI didn't emit explicit slots
        return listOf(ArabicFormatters.formatMinutesTo24h(profile.breakfastMinutes))
    }

    fun parseScheduleMinutes(scheduleTimesCsv: String): List<Int> {
        if (scheduleTimesCsv.isBlank()) return emptyList()
        return scheduleTimesCsv.split(",")
            .mapNotNull { ArabicFormatters.parse24hToMinutes(it) }
            .distinct()
            .sorted()
    }

    fun isMedicationScheduledOnDate(med: MedicationEntity, dateEpochDay: Long): Boolean {
        if (!med.isActive || med.isAsNeeded) return false
        if (dateEpochDay < med.startDateEpochDay) return false
        val end = med.endDateEpochDay
        if (end != null && dateEpochDay > end) return false
        return true
    }

    fun buildTodayTimeline(
        date: LocalDate,
        nowEpochMs: Long,
        medications: List<MedicationEntity>,
        profilesById: Map<Long, ProfileEntity>,
        logsForDay: List<DoseLogEntity>,
        selectedProfileId: Long?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<TodayDoseItem> {
        val epochDay = date.toEpochDay()
        val logMap = logsForDay.associateBy { Triple(it.medicationId, it.scheduledDateEpochDay, it.scheduledTimeMinutes) }
        val result = mutableListOf<TodayDoseItem>()

        for (med in medications) {
            if (selectedProfileId != null && med.profileId != selectedProfileId) continue
            if (!isMedicationScheduledOnDate(med, epochDay)) continue
            val profile = profilesById[med.profileId] ?: continue

            for (timeMinutes in parseScheduleMinutes(med.scheduleTimesCsv)) {
                val log = logMap[Triple(med.id, epochDay, timeMinutes)]
                val scheduledEpochMs = date.atTime(LocalTime.of(timeMinutes / 60, timeMinutes % 60))
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()

                val state = when (log?.status) {
                    DoseStatus.TAKEN -> DisplayDoseState.TAKEN
                    DoseStatus.SKIPPED -> DisplayDoseState.SKIPPED
                    DoseStatus.SNOOZED -> DisplayDoseState.SNOOZED
                    else -> if (nowEpochMs > scheduledEpochMs + 15 * 60_000L) {
                        DisplayDoseState.OVERDUE
                    } else {
                        DisplayDoseState.PENDING
                    }
                }

                result.add(
                    TodayDoseItem(
                        medication = med,
                        profile = profile,
                        scheduledDateEpochDay = epochDay,
                        scheduledTimeMinutes = timeMinutes,
                        state = state,
                        snoozeUntilEpochMs = log?.snoozeUntilEpochMs
                    )
                )
            }
        }

        return result.sortedWith(
            compareBy<TodayDoseItem> { it.scheduledTimeMinutes }
                .thenBy { it.profile.id }
                .thenBy { it.medication.nameArabic }
        )
    }

    fun computeNextAlarmTrigger(
        medication: MedicationEntity,
        nowEpochMs: Long,
        logsForToday: List<DoseLogEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): NextAlarmTrigger? {
        if (!medication.isActive || medication.isAsNeeded) return null
        val times = parseScheduleMinutes(medication.scheduleTimesCsv)
        if (times.isEmpty()) return null

        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val todayEpoch = today.toEpochDay()
        val todayLogsByTime = logsForToday
            .filter { it.medicationId == medication.id && it.scheduledDateEpochDay == todayEpoch }
            .associateBy { it.scheduledTimeMinutes }

        // Check if any today dose has a future active snooze first
        val pendingSnooze = todayLogsByTime.values
            .filter { it.status == DoseStatus.SNOOZED && (it.snoozeUntilEpochMs ?: 0L) > nowEpochMs }
            .minByOrNull { it.snoozeUntilEpochMs!! }

        var earliestCandidate: NextAlarmTrigger? = pendingSnooze?.let {
            NextAlarmTrigger(
                triggerEpochMs = it.snoozeUntilEpochMs!!,
                scheduledDateEpochDay = it.scheduledDateEpochDay,
                scheduledTimeMinutes = it.scheduledTimeMinutes,
                isSnooze = true
            )
        }

        // Look ahead up to 14 days for the next unlogged scheduled slot
        for (dayOffset in 0L..14L) {
            val candidateDate = today.plusDays(dayOffset)
            val candidateEpochDay = candidateDate.toEpochDay()
            if (candidateEpochDay < medication.startDateEpochDay) continue
            val endDay = medication.endDateEpochDay
            if (endDay != null && candidateEpochDay > endDay) break

            for (minutes in times) {
                if (dayOffset == 0L) {
                    val existingLog = todayLogsByTime[minutes]
                    if (existingLog?.status == DoseStatus.TAKEN || existingLog?.status == DoseStatus.SKIPPED) {
                        continue
                    }
                }
                val triggerMs = candidateDate
                    .atTime(LocalTime.of(minutes / 60, minutes % 60))
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()

                if (triggerMs > nowEpochMs) {
                    val candidate = NextAlarmTrigger(
                        triggerEpochMs = triggerMs,
                        scheduledDateEpochDay = candidateEpochDay,
                        scheduledTimeMinutes = minutes,
                        isSnooze = false
                    )
                    if (earliestCandidate == null || candidate.triggerEpochMs < earliestCandidate.triggerEpochMs) {
                        earliestCandidate = candidate
                    }
                    return earliestCandidate
                }
            }
        }
        return earliestCandidate
    }
}
