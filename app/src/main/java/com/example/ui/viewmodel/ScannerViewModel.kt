package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.breed.BreedDatabase
import com.example.data.breed.BreedInfo
import com.example.data.local.BehaviorScanEntity
import com.example.data.local.PetProfileEntity
import com.example.data.repository.PetRepository
import com.example.model.BehaviorAnalysisResult
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.PostureObservation
import com.example.model.TailPosture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ScannerViewModel(
    private val petRepository: PetRepository,
    private val aiRepository: AiRepository,
    private val context: Context
) : ViewModel() {

    private val _species = MutableStateFlow(PetSpecies.DOG)
    val species: StateFlow<PetSpecies> = _species.asStateFlow()

    private val _observation = MutableStateFlow(PostureObservation(species = PetSpecies.DOG))
    val observation: StateFlow<PostureObservation> = _observation.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _analysisResult = MutableStateFlow<BehaviorAnalysisResult?>(null)
    val analysisResult: StateFlow<BehaviorAnalysisResult?> = _analysisResult.asStateFlow()

    private val _selectedPetName = MutableStateFlow("Mein Haustier")
    val selectedPetName: StateFlow<String> = _selectedPetName.asStateFlow()

    private val _activePet = MutableStateFlow<PetProfileEntity?>(null)
    val activePet: StateFlow<PetProfileEntity?> = _activePet.asStateFlow()

    private val _selectedBreed = MutableStateFlow<BreedInfo?>(null)
    val selectedBreed: StateFlow<BreedInfo?> = _selectedBreed.asStateFlow()

    private val _savedScanSuccess = MutableStateFlow(false)
    val savedScanSuccess: StateFlow<Boolean> = _savedScanSuccess.asStateFlow()

    private var photoUri: Uri? = null

    val allProfiles: StateFlow<List<PetProfileEntity>> = petRepository.allProfiles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val scanHistory: StateFlow<List<BehaviorScanEntity>> = petRepository.allScans
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setActivePet(pet: PetProfileEntity?) {
        _activePet.value = pet
        if (pet != null) {
            _selectedPetName.value = pet.name
            val petSpecies = if (pet.species == "CAT") PetSpecies.CAT else PetSpecies.DOG
            setSpecies(petSpecies)
            val matchedBreed = BreedDatabase.findBreedByName(pet.breed)
            _selectedBreed.value = matchedBreed
        }
    }

    fun setSelectedBreed(breed: BreedInfo?) {
        _selectedBreed.value = breed
        if (breed != null) {
            setSpecies(breed.species)
        }
    }

    fun setSpecies(newSpecies: PetSpecies) {
        _species.value = newSpecies
        _observation.value = _observation.value.copy(
            species = newSpecies,
            breedName = _selectedBreed.value?.nameGerman ?: _activePet.value?.breed,
            tail = if (newSpecies == PetSpecies.DOG) TailPosture.NEUTRAL_LOOSE else TailPosture.QUESTION_MARK_UP
        )
        _analysisResult.value = null
    }

    fun setPetName(name: String) {
        _selectedPetName.value = name
    }

    fun updateEars(ears: EarPosture) {
        _observation.value = _observation.value.copy(ears = ears)
    }

    fun updateTail(tail: TailPosture) {
        _observation.value = _observation.value.copy(tail = tail)
    }

    fun updateEyes(eyes: EyePosture) {
        _observation.value = _observation.value.copy(eyes = eyes)
    }

    fun updateMouth(mouth: MouthPosture) {
        _observation.value = _observation.value.copy(mouth = mouth)
    }

    fun updateBody(body: BodyPosture) {
        _observation.value = _observation.value.copy(body = body)
    }

    fun updateContext(notes: String) {
        _observation.value = _observation.value.copy(contextNotes = notes)
    }

    fun runAnalysis() {
        viewModelScope.launch {
            _isAnalyzing.value = true
            _savedScanSuccess.value = false
            try {
                val breedName = _selectedBreed.value?.nameGerman ?: _activePet.value?.breed
                val obs = _observation.value.copy(breedName = breedName)
                val result = aiRepository.analyzePetBehavior(obs)
                _analysisResult.value = result
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun analyzePhotoUpload(description: String, photoUriString: String?) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            _savedScanSuccess.value = false
            try {
                photoUri = photoUriString?.let(Uri::parse)?.let(::copySelectedImageToPrivateStorage)
                val breedName = _selectedBreed.value?.nameGerman ?: _activePet.value?.breed
                val enrichedDescription = if (breedName != null) {
                    "$description (Rasse: $breedName)"
                } else description
                val result = aiRepository.analyzePhoto(
                    species = _species.value,
                    imageDescription = enrichedDescription,
                    imageUri = photoUri
                )
                val finalResult = if (_selectedBreed.value != null) {
                    result.copy(
                        breedName = _selectedBreed.value?.nameGerman,
                        breedQuirks = _selectedBreed.value?.typicalBodyLanguageQuirks,
                        summaryGerman = "${result.summaryGerman}\n\n🔍 Rasse-Besonderheit (${_selectedBreed.value?.nameGerman}): ${_selectedBreed.value?.typicalBodyLanguageQuirks}"
                    )
                } else result
                _analysisResult.value = finalResult
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun saveCurrentScan() {
        val current = _analysisResult.value ?: return
        viewModelScope.launch {
            petRepository.saveScan(
                BehaviorScanEntity(
                    species = _species.value.name,
                    petName = _selectedPetName.value,
                    emotionTitle = current.emotionTitle,
                    stressLevel = current.stressLevel,
                    summary = current.summaryGerman,
                    detailedMeaning = current.detailedMeaning,
                    recommendations = current.whatToDo.joinToString("\n• "),
                    photoUri = photoUri?.toString()
                )
            )
            _savedScanSuccess.value = true
        }
    }

    private fun copySelectedImageToPrivateStorage(sourceUri: Uri): Uri? {
        return try {
            val photoDirectory = File(context.filesDir, "photo_scans").apply { mkdirs() }
            val target = File(photoDirectory, "${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(target)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteScan(scan: BehaviorScanEntity) {
        viewModelScope.launch {
            petRepository.deleteScan(scan)
        }
    }

    override fun onCleared() {
        aiRepository.close()
        super.onCleared()
    }
}
