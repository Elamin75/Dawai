package com.dawai.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarEmoji: String = "👤",
    val colorHex: Long = 0xFF00796B,
    val relation: String = "شخصي",
    val wakeUpMinutes: Int = 7 * 60,        // 07:00
    val breakfastMinutes: Int = 8 * 60 + 30, // 08:30
    val lunchMinutes: Int = 14 * 60,         // 14:00
    val dinnerMinutes: Int = 20 * 60,        // 20:00
    val bedtimeMinutes: Int = 22 * 60 + 30,  // 22:30
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "prescriptions",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class PrescriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val imagePath: String,
    val doctorName: String = "",
    val visitDate: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "medications",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PrescriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["prescriptionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("profileId"), Index("prescriptionId")]
)
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val prescriptionId: Long? = null,
    val nameArabic: String,
    val nameOriginal: String = "",
    val strength: String = "",
    val form: String = "TABLET",
    val doseQuantity: String = "قرص واحد",
    val mealRelation: String = "AFTER_MEAL",
    val instructionsArabic: String = "",
    val pillPhotoPath: String? = null,
    val isAsNeeded: Boolean = false,
    val scheduleTimesCsv: String = "08:30",
    val durationDays: Int = 0,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "dose_logs",
    foreignKeys = [
        ForeignKey(
            entity = MedicationEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["medicationId", "scheduledDateEpochDay", "scheduledTimeMinutes"],
            unique = true
        ),
        Index("scheduledDateEpochDay"),
        Index("profileId")
    ]
)
data class DoseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicationId: Long,
    val profileId: Long,
    val scheduledDateEpochDay: Long,
    val scheduledTimeMinutes: Int,
    val status: String, // TAKEN, SKIPPED, SNOOZED
    val snoozeUntilEpochMs: Long? = null,
    val loggedAtEpochMs: Long = System.currentTimeMillis()
)

object DoseStatus {
    const val TAKEN = "TAKEN"
    const val SKIPPED = "SKIPPED"
    const val SNOOZED = "SNOOZED"
}
