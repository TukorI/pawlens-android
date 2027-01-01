package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pet_profiles",
    indices = [Index(value = ["name"])]
)
data class PetProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val species: String, // "DOG" or "CAT"
    val breed: String = "",
    val birthYear: Int = 2022,
    val weightKg: Double = 12.0,
    val notes: String = "",
    val chipNumber: String = ""
)

@Entity(
    tableName = "behavior_scans",
    indices = [Index(value = ["timestamp"])]
)
data class BehaviorScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Long? = null,
    val petName: String = "Haustier",
    val timestamp: Long = System.currentTimeMillis(),
    val species: String,
    val emotionTitle: String,
    val stressLevel: Int,
    val summary: String,
    val detailedMeaning: String,
    val recommendations: String,
    val photoUri: String? = null
)

@Entity(
    tableName = "health_entries",
    indices = [Index(value = ["petId", "timestamp"])]
)
data class HealthEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String, // "IMPFUNG", "WURMKUR", "GEWICHT", "TIERARZT"
    val title: String,
    val notes: String = "",
    val weightValue: Double? = null,
    val nextDueDate: Long? = null,
    val costEuro: Double? = null
)

@Entity(
    tableName = "custom_foods",
    indices = [Index(value = ["name"])]
)
data class CustomFoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val species: String = "BOTH", // "DOG", "CAT", "BOTH"
    val kcalPer100g: Double = 360.0,
    val foodType: String = "Trockenfutter", // "Trockenfutter", "Nassfutter", "Snack"
    val notes: String = ""
)

@Entity(
    tableName = "medications",
    indices = [Index(value = ["petId"])]
)
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val petId: Long,
    val name: String,
    val dosage: String = "",
    val schedule: String = "MORNING", // "MORNING", "EVENING", "TWICE_DAILY", "WEEKLY", "AS_NEEDED"
    val notes: String = "",
    val lastGivenDate: String? = null, // Local "yyyy-MM-dd"
    val lastGivenSlots: String = "", // Comma-separated slots for lastGivenDate: "MORNING", "EVENING", "DONE"
    val isActive: Boolean = true
)
