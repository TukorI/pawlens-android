package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PetDao {
    @Query("SELECT * FROM pet_profiles ORDER BY name ASC")
    fun getAllProfiles(): Flow<List<PetProfileEntity>>

    @Query("SELECT * FROM pet_profiles ORDER BY name ASC")
    suspend fun getAllProfilesOnce(): List<PetProfileEntity>

    @Query("SELECT * FROM pet_profiles WHERE id = :id LIMIT 1")
    fun getProfileById(id: Long): Flow<PetProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: PetProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: PetProfileEntity)

    @Delete
    suspend fun deleteProfile(profile: PetProfileEntity)

    @Query("DELETE FROM pet_profiles")
    suspend fun clearProfiles()
}

@Dao
interface BehaviorScanDao {
    @Query("SELECT * FROM behavior_scans ORDER BY timestamp DESC")
    fun getAllScans(): Flow<List<BehaviorScanEntity>>

    @Query("SELECT * FROM behavior_scans ORDER BY timestamp DESC")
    suspend fun getAllScansOnce(): List<BehaviorScanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(scan: BehaviorScanEntity): Long

    @Delete
    suspend fun deleteScan(scan: BehaviorScanEntity)

    @Query("DELETE FROM behavior_scans")
    suspend fun clearScans()
}

@Dao
interface HealthEntryDao {
    @Query("SELECT * FROM health_entries WHERE petId = :petId ORDER BY timestamp DESC")
    fun getEntriesForPet(petId: Long): Flow<List<HealthEntryEntity>>

    @Query("SELECT * FROM health_entries ORDER BY timestamp DESC")
    fun getAllEntries(): Flow<List<HealthEntryEntity>>

    @Query("SELECT * FROM health_entries ORDER BY timestamp DESC")
    suspend fun getAllEntriesOnce(): List<HealthEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: HealthEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: HealthEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: HealthEntryEntity)

    @Query("DELETE FROM health_entries WHERE petId = :petId")
    suspend fun deleteEntriesForPet(petId: Long)

    @Query("DELETE FROM health_entries")
    suspend fun clearEntries()
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM custom_foods ORDER BY name ASC")
    fun getAllCustomFoods(): Flow<List<CustomFoodEntity>>

    @Query("SELECT * FROM custom_foods ORDER BY name ASC")
    suspend fun getAllCustomFoodsOnce(): List<CustomFoodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomFood(food: CustomFoodEntity): Long

    @Delete
    suspend fun deleteCustomFood(food: CustomFoodEntity)

    @Query("DELETE FROM custom_foods")
    suspend fun clearCustomFoods()
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications WHERE petId = :petId ORDER BY isActive DESC, name ASC")
    fun getMedicationsForPet(petId: Long): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications ORDER BY petId ASC, name ASC")
    suspend fun getAllMedicationsOnce(): List<MedicationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: MedicationEntity): Long

    @Update
    suspend fun updateMedication(medication: MedicationEntity)

    @Delete
    suspend fun deleteMedication(medication: MedicationEntity)

    @Query("DELETE FROM medications WHERE petId = :petId")
    suspend fun deleteMedicationsForPet(petId: Long)

    @Query("DELETE FROM medications")
    suspend fun clearMedications()
}
