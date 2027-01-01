package com.example.data.repository

import com.example.data.local.BehaviorScanDao
import com.example.data.local.BehaviorScanEntity
import com.example.data.local.CustomFoodEntity
import com.example.data.local.FoodDao
import com.example.data.local.HealthEntryDao
import com.example.data.local.HealthEntryEntity
import com.example.data.local.MedicationDao
import com.example.data.local.MedicationEntity
import com.example.data.local.PetDao
import com.example.data.local.PetProfileEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class PetRepository(
    private val petDao: PetDao,
    private val scanDao: BehaviorScanDao,
    private val healthDao: HealthEntryDao,
    private val foodDao: FoodDao? = null,
    private val medicationDao: MedicationDao? = null
) {
    val allProfiles: Flow<List<PetProfileEntity>> = petDao.getAllProfiles()
    val allScans: Flow<List<BehaviorScanEntity>> = scanDao.getAllScans()

    fun getProfile(id: Long): Flow<PetProfileEntity?> = petDao.getProfileById(id)

    suspend fun saveProfile(profile: PetProfileEntity): Long = petDao.insertProfile(profile)

    suspend fun updateProfile(profile: PetProfileEntity) = petDao.updateProfile(profile)

    suspend fun deleteProfile(profile: PetProfileEntity) {
        healthDao.deleteEntriesForPet(profile.id)
        medicationDao?.deleteMedicationsForPet(profile.id)
        petDao.deleteProfile(profile)
    }

    suspend fun saveScan(scan: BehaviorScanEntity): Long = scanDao.insertScan(scan)

    suspend fun deleteScan(scan: BehaviorScanEntity) = scanDao.deleteScan(scan)

    fun getHealthEntries(petId: Long): Flow<List<HealthEntryEntity>> = healthDao.getEntriesForPet(petId)

    suspend fun saveHealthEntry(entry: HealthEntryEntity): Long = healthDao.insertEntry(entry)

    suspend fun updateHealthEntry(entry: HealthEntryEntity) = healthDao.updateEntry(entry)

    suspend fun deleteHealthEntry(entry: HealthEntryEntity) = healthDao.deleteEntry(entry)

    fun getMedications(petId: Long): Flow<List<MedicationEntity>> =
        medicationDao?.getMedicationsForPet(petId) ?: flowOf(emptyList())

    suspend fun saveMedication(medication: MedicationEntity): Long =
        medicationDao?.insertMedication(medication) ?: 0L

    suspend fun updateMedication(medication: MedicationEntity) {
        medicationDao?.updateMedication(medication)
    }

    suspend fun deleteMedication(medication: MedicationEntity) {
        medicationDao?.deleteMedication(medication)
    }

    suspend fun getAllProfilesOnce(): List<PetProfileEntity> = petDao.getAllProfilesOnce()

    suspend fun getAllEntriesOnce(): List<HealthEntryEntity> = healthDao.getAllEntriesOnce()

    suspend fun getAllScansOnce(): List<BehaviorScanEntity> = scanDao.getAllScansOnce()

    suspend fun getAllCustomFoodsOnce(): List<CustomFoodEntity> = foodDao?.getAllCustomFoodsOnce().orEmpty()

    suspend fun getAllMedicationsOnce(): List<MedicationEntity> = medicationDao?.getAllMedicationsOnce().orEmpty()

    suspend fun saveCustomFood(food: CustomFoodEntity): Long = foodDao?.insertCustomFood(food) ?: 0L

    suspend fun clearAllPersonalData() {
        healthDao.clearEntries()
        medicationDao?.clearMedications()
        scanDao.clearScans()
        petDao.clearProfiles()
        foodDao?.clearCustomFoods()
    }
}
