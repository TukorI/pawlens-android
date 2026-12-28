package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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

        private const val SEED_PREFS_NAME = "pawlens_db_meta"
        private const val KEY_SEEDED_INITIAL_DATA = "has_seeded_initial_data"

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

                val metaPrefs = appContext.getSharedPreferences(SEED_PREFS_NAME, Context.MODE_PRIVATE)
                if (!metaPrefs.getBoolean(KEY_SEEDED_INITIAL_DATA, false)) {
                    metaPrefs.edit().putBoolean(KEY_SEEDED_INITIAL_DATA, true).apply()
                    CoroutineScope(Dispatchers.IO).launch {
                        if (instance.petDao().getAllProfiles().first().isEmpty()) {
                            val lunaId = instance.petDao().insertProfile(
                                PetProfileEntity(
                                    name = "Luna",
                                    species = "DOG",
                                    breed = "Golden Retriever",
                                    birthYear = 2022,
                                    weightKg = 28.5,
                                    notes = "Liebt Suchspiele und Schwimmen. Leicht geräuschempfindlich bei Gewitter."
                                )
                            )
                            instance.petDao().insertProfile(
                                PetProfileEntity(
                                    name = "Milo",
                                    species = "CAT",
                                    breed = "Europäisch Kurzhaar",
                                    birthYear = 2023,
                                    weightKg = 4.2,
                                    notes = "Sehr neugierig, kommunikativ. Liebt erhöhte Liegeplätze."
                                )
                            )

                            instance.healthEntryDao().insertEntry(
                                HealthEntryEntity(
                                    petId = lunaId,
                                    category = "IMPFUNG",
                                    title = "Tollwut & Kombi-Impfung SHPPi",
                                    notes = "Alles bestens vertragen. Nächste Auffrischung in 1 Jahr.",
                                    nextDueDate = System.currentTimeMillis() + 31536000000L
                                )
                            )
                            instance.healthEntryDao().insertEntry(
                                HealthEntryEntity(
                                    petId = lunaId,
                                    category = "GEWICHT",
                                    title = "Gewichts-Check",
                                    weightValue = 28.5,
                                    notes = "Idealgewicht gehalten."
                                )
                            )
                        }
                    }
                }
                instance
            }
        }
    }
}
