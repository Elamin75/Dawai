package com.dawai.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DawaiDao {

    // Profiles
    @Query("SELECT * FROM profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY id ASC")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: Long): ProfileEntity?

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Delete
    suspend fun deleteProfile(profile: ProfileEntity)

    // Prescriptions
    @Query("SELECT * FROM prescriptions ORDER BY createdAt DESC")
    fun observePrescriptions(): Flow<List<PrescriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrescription(prescription: PrescriptionEntity): Long

    @Delete
    suspend fun deletePrescription(prescription: PrescriptionEntity)

    // Medications
    @Query("SELECT * FROM medications ORDER BY isActive DESC, createdAt DESC")
    fun observeMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE isActive = 1 AND isAsNeeded = 0")
    suspend fun getAllActiveScheduledMedications(): List<MedicationEntity>

    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getMedicationById(id: Long): MedicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: MedicationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedications(medications: List<MedicationEntity>): List<Long>

    @Update
    suspend fun updateMedication(medication: MedicationEntity)

    @Delete
    suspend fun deleteMedication(medication: MedicationEntity)

    @Transaction
    suspend fun savePrescriptionWithMedications(
        prescription: PrescriptionEntity,
        medications: List<MedicationEntity>
    ): List<Long> {
        val prescriptionId = insertPrescription(prescription)
        val linked = medications.map { it.copy(prescriptionId = prescriptionId) }
        return insertMedications(linked)
    }

    // Dose Logs
    @Query("SELECT * FROM dose_logs WHERE scheduledDateEpochDay = :epochDay")
    fun observeDoseLogsForDay(epochDay: Long): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs WHERE medicationId = :medicationId AND scheduledDateEpochDay = :epochDay")
    suspend fun getDoseLogsForMedicationOnDay(medicationId: Long, epochDay: Long): List<DoseLogEntity>

    @Query(
        "SELECT * FROM dose_logs WHERE medicationId = :medicationId " +
            "AND scheduledDateEpochDay = :epochDay AND scheduledTimeMinutes = :timeMinutes LIMIT 1"
    )
    suspend fun getDoseLog(
        medicationId: Long,
        epochDay: Long,
        timeMinutes: Int
    ): DoseLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoseLog(log: DoseLogEntity): Long

    @Query(
        "DELETE FROM dose_logs WHERE medicationId = :medicationId " +
            "AND scheduledDateEpochDay = :epochDay AND scheduledTimeMinutes = :timeMinutes"
    )
    suspend fun deleteDoseLog(medicationId: Long, epochDay: Long, timeMinutes: Int)
}
