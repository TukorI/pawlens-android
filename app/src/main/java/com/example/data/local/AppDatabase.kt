package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PetProfileEntity::class,
        BehaviorScanEntity::class,
        HealthEntryEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun behaviorScanDao(): BehaviorScanDao
    abstract fun healthEntryDao(): HealthEntryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pet_profiles_name ON pet_profiles(name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_behavior_scans_timestamp ON behavior_scans(timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_health_entries_petId_timestamp ON health_entries(petId, timestamp)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(appContext, AppDatabase::class.java, "pawlens_db")
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
