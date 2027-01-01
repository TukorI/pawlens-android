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
        HealthEntryEntity::class,
        CustomFoodEntity::class,
        MedicationEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun behaviorScanDao(): BehaviorScanDao
    abstract fun healthEntryDao(): HealthEntryDao
    abstract fun foodDao(): FoodDao
    abstract fun medicationDao(): MedicationDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS custom_foods (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, species TEXT NOT NULL, kcalPer100g REAL NOT NULL, foodType TEXT NOT NULL, notes TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_foods_name ON custom_foods(name)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE health_entries ADD COLUMN costEuro REAL DEFAULT NULL")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS medications (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "petId INTEGER NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "dosage TEXT NOT NULL, " +
                        "schedule TEXT NOT NULL, " +
                        "notes TEXT NOT NULL, " +
                        "lastGivenDate TEXT, " +
                        "lastGivenSlots TEXT NOT NULL, " +
                        "isActive INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_medications_petId ON medications(petId)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(appContext, AppDatabase::class.java, "pawlens_db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
