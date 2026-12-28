package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.repository.PetRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PetProfileViewModel(
    private val petRepository: PetRepository,
    private val context: Context
) : ViewModel() {

    val profiles: StateFlow<List<PetProfileEntity>> = petRepository.allProfiles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedPet = MutableStateFlow<PetProfileEntity?>(null)
    val selectedPet: StateFlow<PetProfileEntity?> = _selectedPet.asStateFlow()

    val petHealthEntries: StateFlow<List<HealthEntryEntity>> = _selectedPet
        .flatMapLatest { pet ->
            if (pet != null) {
                petRepository.getHealthEntries(pet.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectPet(pet: PetProfileEntity) {
        _selectedPet.value = pet
    }

    fun saveProfile(profile: PetProfileEntity) {
        viewModelScope.launch {
            if (profile.id == 0L) {
                val newId = petRepository.saveProfile(profile)
                _selectedPet.value = profile.copy(id = newId)
            } else {
                petRepository.updateProfile(profile)
                _selectedPet.value = profile
            }
        }
    }

    fun deleteProfile(profile: PetProfileEntity) {
        viewModelScope.launch {
            petRepository.deleteProfile(profile)
            if (_selectedPet.value?.id == profile.id) {
                _selectedPet.value = null
            }
        }
    }

    fun addHealthEntry(entry: HealthEntryEntity) {
        viewModelScope.launch {
            petRepository.saveHealthEntry(entry)
        }
    }

    fun deleteHealthEntry(entry: HealthEntryEntity) {
        viewModelScope.launch {
            petRepository.deleteHealthEntry(entry)
        }
    }

    fun clearAllPersonalData() {
        viewModelScope.launch {
            petRepository.clearAllPersonalData()
            context.filesDir.resolve("photo_scans").deleteRecursively()
            _selectedPet.value = null
        }
    }
}
