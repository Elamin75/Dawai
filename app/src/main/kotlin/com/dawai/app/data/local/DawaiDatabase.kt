package com.dawai.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        PrescriptionEntity::class,
        MedicationEntity::class,
        DoseLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DawaiDatabase : RoomDatabase() {
    abstract fun dawaiDao(): DawaiDao

    suspend fun ensureDefaultProfile(): ProfileEntity {
        val dao = dawaiDao()
        val existing = dao.getAllProfiles()
        if (existing.isNotEmpty()) return existing.first()
        val defaultProfile = ProfileEntity(
            name = "أنا",
            avatarEmoji = "👤",
            colorHex = 0xFF00796B,
            relation = "شخصي"
        )
        val id = dao.insertProfile(defaultProfile)
        return defaultProfile.copy(id = id)
    }

    companion object {
        @Volatile
        private var INSTANCE: DawaiDatabase? = null

        fun getInstance(context: Context): DawaiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DawaiDatabase::class.java,
                    "dawai_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
