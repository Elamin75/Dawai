package com.dawai.app.alarm

import com.dawai.app.data.ai.ExtractedMedicationDraft
import com.dawai.app.data.local.DoseLogEntity
import com.dawai.app.data.local.DoseStatus
import com.dawai.app.data.local.MedicationEntity
import com.dawai.app.data.local.ProfileEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ScheduleCalculatorTest {

    private val utc = ZoneId.of("UTC")

    private val sampleProfile = ProfileEntity(
        id = 1L,
        name = "أمي",
        wakeUpMinutes = 7 * 60,        // 07:00
        breakfastMinutes = 8 * 60 + 30, // 08:30
        lunchMinutes = 14 * 60,         // 14:00
        dinnerMinutes = 20 * 60,        // 20:00
        bedtimeMinutes = 22 * 60 + 30   // 22:30
    )

    @Test
    fun mapsDailySlotsToProfileRoutineTimes() {
        val draft = ExtractedMedicationDraft(
            frequencyType = "DAILY_SLOTS",
            dailySlots = listOf("DINNER", "BREAKFAST")
        )
        val times = ScheduleCalculator.mapDraftToScheduleTimes(draft, sampleProfile)
        assertEquals(listOf("08:30", "20:00"), times)
    }

    @Test
    fun mapsEveryEightHoursFromWakeUpTime() {
        val draft = ExtractedMedicationDraft(
            frequencyType = "EVERY_X_HOURS",
            intervalHours = 8
        )
        val times = ScheduleCalculator.mapDraftToScheduleTimes(draft, sampleProfile)
        assertEquals(listOf("07:00", "15:00", "23:00"), times)
    }

    @Test
    fun asNeededDraftProducesEmptySchedule() {
        val draft = ExtractedMedicationDraft(frequencyType = "AS_NEEDED")
        val times = ScheduleCalculator.mapDraftToScheduleTimes(draft, sampleProfile)
        assertTrue(times.isEmpty())
    }

    @Test
    fun computeNextAlarmSkipsTakenSlotAndPicksNextToday() {
        val date = LocalDate.of(2026, 12, 30)
        val epochDay = date.toEpochDay()
        val med = MedicationEntity(
            id = 5L,
            profileId = 1L,
            nameArabic = "أموكسيل",
            scheduleTimesCsv = "08:30,14:00,20:00",
            startDateEpochDay = epochDay,
            endDateEpochDay = epochDay + 6
        )

        val nowMs = date.atTime(LocalTime.of(8, 0)).atZone(utc).toInstant().toEpochMilli()
        val takenMorning = DoseLogEntity(
            medicationId = 5L,
            profileId = 1L,
            scheduledDateEpochDay = epochDay,
            scheduledTimeMinutes = 8 * 60 + 30,
            status = DoseStatus.TAKEN
        )

        val next = ScheduleCalculator.computeNextAlarmTrigger(
            medication = med,
            nowEpochMs = nowMs,
            logsForToday = listOf(takenMorning),
            zoneId = utc
        )

        assertNotNull(next)
        assertEquals(14 * 60, next!!.scheduledTimeMinutes)
        assertEquals(epochDay, next.scheduledDateEpochDay)
        assertFalse(next.isSnooze)
    }

    @Test
    fun computeNextAlarmPrioritizesFutureSnooze() {
        val date = LocalDate.of(2026, 12, 30)
        val epochDay = date.toEpochDay()
        val med = MedicationEntity(
            id = 6L,
            profileId = 1L,
            nameArabic = "كونكور",
            scheduleTimesCsv = "08:30,20:00",
            startDateEpochDay = epochDay,
            endDateEpochDay = null
        )

        val nowMs = date.atTime(LocalTime.of(8, 35)).atZone(utc).toInstant().toEpochMilli()
        val snoozeMs = nowMs + 15 * 60_000L
        val snoozedLog = DoseLogEntity(
            medicationId = 6L,
            profileId = 1L,
            scheduledDateEpochDay = epochDay,
            scheduledTimeMinutes = 8 * 60 + 30,
            status = DoseStatus.SNOOZED,
            snoozeUntilEpochMs = snoozeMs
        )

        val next = ScheduleCalculator.computeNextAlarmTrigger(
            medication = med,
            nowEpochMs = nowMs,
            logsForToday = listOf(snoozedLog),
            zoneId = utc
        )

        assertNotNull(next)
        assertTrue(next!!.isSnooze)
        assertEquals(snoozeMs, next.triggerEpochMs)
    }

    @Test
    fun computeNextAlarmReturnsNullAfterEndDate() {
        val date = LocalDate.of(2026, 12, 30)
        val epochDay = date.toEpochDay()
        val med = MedicationEntity(
            id = 7L,
            profileId = 1L,
            nameArabic = "مضاد منتهي",
            scheduleTimesCsv = "08:30",
            startDateEpochDay = epochDay - 7,
            endDateEpochDay = epochDay - 1
        )
        val nowMs = date.atTime(LocalTime.of(7, 0)).atZone(utc).toInstant().toEpochMilli()
        val next = ScheduleCalculator.computeNextAlarmTrigger(med, nowMs, emptyList(), utc)
        assertNull(next)
    }
}
