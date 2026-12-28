package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        PetProfileEntity::class,
        BehaviorScanEntity::class,
        HealthEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun behaviorScanDao(): BehaviorScanDao
    abstract fun healthEntryDao(): HealthEntryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pawlens_db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Prepopulate default pet profile so app feels ready and inviting
                            CoroutineScope(Dispatchers.IO).launch {
                                val database = getInstance(context)
                                val lunaId = database.petDao().insertProfile(
                                    PetProfileEntity(
                                        name = "Luna",
                                        species = "DOG",
                                        breed = "Golden Retriever",
                                        birthYear = 2022,
                                        weightKg = 28.5,
                                        notes = "Liebt Suchspiele und Schwimmen. Leicht geräuschempfindlich bei Gewitter."
                                    )
                                )
                                val miloId = database.petDao().insertProfile(
                                    PetProfileEntity(
                                        name = "Milo",
                                        species = "CAT",
                                        breed = "Europäisch Kurzhaar",
                                        birthYear = 2023,
                                        weightKg = 4.2,
                                        notes = "Sehr neugierig, kommunikativ. Liebt erhöhte Liegeplätze."
                                    )
                                )

                                database.healthEntryDao().insertEntry(
                                    HealthEntryEntity(
                                        petId = lunaId,
                                        category = "IMPFUNG",
                                        title = "Tollwut & Kombi-Impfung SHPPi",
                                        notes = "Alles bestens vertragen. Nächste Auffrischung in 1 Jahr.",
                                        nextDueDate = System.currentTimeMillis() + 31536000000L
                                    )
                                )
                                database.healthEntryDao().insertEntry(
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
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
