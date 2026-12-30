package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.VisionStatus
import com.example.data.breed.BreedDatabase
import com.example.data.breed.BreedInfo
import com.example.data.local.BehaviorScanEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.HeroBannerMode
import com.example.data.privacy.HeroBannerStore
import com.example.data.privacy.ImageProcessingUtils
import com.example.data.pro.ProAccessManager
import com.example.data.pro.ProAccessState
import com.example.data.pro.ProFeatureReason
import com.example.data.repository.PetRepository
import com.example.model.BehaviorAnalysisResult
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.PostureObservation
import com.example.model.TailPosture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ScannerViewModel(
    private val petRepository: PetRepository,
    private val aiRepository: AiRepository,
    context: Context,
    private val proAccessManager: ProAccessManager = ProAccessManager(context)
) : ViewModel() {

    @SuppressLint("StaticFieldLeak")
    private val appContext: Context = context.applicationContext

    val proState: StateFlow<ProAccessState> = proAccessManager.state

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
    private var lastSourcePhotoUri: String? = null
    private var photoSavedInScan = false
    private var isSavingScan = false

    private val heroBannerStore = HeroBannerStore(appContext)

    private val _heroBannerMode = MutableStateFlow(heroBannerStore.mode)
    val heroBannerMode: StateFlow<HeroBannerMode> = _heroBannerMode.asStateFlow()

    private val _hasCustomHeroPhoto = MutableStateFlow(heroBannerStore.hasCustomPhoto())
    val hasCustomHeroPhoto: StateFlow<Boolean> = _hasCustomHeroPhoto.asStateFlow()

    private val _heroPhotoVersion = MutableStateFlow(0)
    val heroPhotoVersion: StateFlow<Int> = _heroPhotoVersion.asStateFlow()

    private val _hasExplicitSpeciesSelection = MutableStateFlow(false)
    val hasExplicitSpeciesSelection: StateFlow<Boolean> = _hasExplicitSpeciesSelection.asStateFlow()

    private val _heroMessage = MutableStateFlow<String?>(null)
    val heroMessage: StateFlow<String?> = _heroMessage.asStateFlow()

    private val _visionStatus = MutableStateFlow(aiRepository.getVisionStatus())
    val visionStatus: StateFlow<VisionStatus> = _visionStatus.asStateFlow()

    val isLocalVisionModelAvailable: Boolean
        get() = _visionStatus.value.isLocalModelReady

    fun refreshVisionStatus() {
        _visionStatus.value = aiRepository.getVisionStatus()
    }

    fun getCustomHeroPhotoFile(): File? = heroBannerStore.getCustomPhotoFile()

    fun setHeroBannerMode(mode: HeroBannerMode) {
        if (mode == HeroBannerMode.CUSTOM_PHOTO && !heroBannerStore.hasCustomPhoto()) {
            return
        }
        heroBannerStore.mode = mode
        _heroBannerMode.value = mode
        _hasCustomHeroPhoto.value = heroBannerStore.hasCustomPhoto()
    }

    fun saveCustomHeroPhoto(sourceUri: Uri) {
        viewModelScope.launch {
            val result = heroBannerStore.saveCustomPhoto(sourceUri)
            result.onSuccess {
                _heroBannerMode.value = heroBannerStore.mode
                _hasCustomHeroPhoto.value = true
                _heroPhotoVersion.value += 1
                _heroMessage.value = null
            }.onFailure { err ->
                _heroMessage.value = err.message ?: "Das Titelbild konnte nicht gespeichert werden."
            }
        }
    }

    fun removeCustomHeroPhoto() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                heroBannerStore.deleteCustomPhoto()
            }
            _heroBannerMode.value = heroBannerStore.mode
            _hasCustomHeroPhoto.value = false
            _heroPhotoVersion.value += 1
        }
    }

    fun refreshHeroBanner() {
        _heroBannerMode.value = heroBannerStore.mode
        _hasCustomHeroPhoto.value = heroBannerStore.hasCustomPhoto()
        _heroPhotoVersion.value += 1
    }

    fun resetAfterDataClear() {
        clearPickedPhoto()
        _activePet.value = null
        _selectedPetName.value = "Mein Haustier"
        _selectedBreed.value = null
        _species.value = PetSpecies.DOG
        _observation.value = PostureObservation(species = PetSpecies.DOG)
        _hasExplicitSpeciesSelection.value = false
        _analysisResult.value = null
        _savedScanSuccess.value = false
        _heroMessage.value = null
        aiRepository.close()
        refreshHeroBanner()
        refreshVisionStatus()
    }

    fun showHeroMessage(message: String) {
        _heroMessage.value = message
    }

    fun clearHeroMessage() {
        _heroMessage.value = null
    }

    fun resetSavedScanFlag() {
        _savedScanSuccess.value = false
    }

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

    init {
        viewModelScope.launch {
            petRepository.allProfiles.collect { profiles ->
                val current = _activePet.value ?: return@collect
                val updated = profiles.firstOrNull { it.id == current.id }
                if (updated == null) {
                    setActivePet(null)
                } else if (updated != current) {
                    _activePet.value = updated
                    _selectedPetName.value = updated.name
                    val updatedSpecies = if (updated.species == "CAT") PetSpecies.CAT else PetSpecies.DOG
                    val matchedBreed = BreedDatabase.findBreedByName(updated.breed)
                    _selectedBreed.value = matchedBreed
                    if (_species.value != updatedSpecies) {
                        _species.value = updatedSpecies
                        _observation.value = _observation.value.copy(
                            species = updatedSpecies,
                            breedName = matchedBreed?.nameGerman ?: updated.breed.ifBlank { null },
                            tail = if (updatedSpecies == PetSpecies.DOG) TailPosture.NEUTRAL_LOOSE else TailPosture.QUESTION_MARK_UP
                        )
                    } else {
                        _observation.value = _observation.value.copy(
                            breedName = matchedBreed?.nameGerman ?: updated.breed.ifBlank { null }
                        )
                    }
                }
            }
        }
    }

    fun setActivePet(pet: PetProfileEntity?) {
        _activePet.value = pet
        if (pet != null) {
            _selectedPetName.value = pet.name
            val petSpecies = if (pet.species == "CAT") PetSpecies.CAT else PetSpecies.DOG
            val matchedBreed = BreedDatabase.findBreedByName(pet.breed)
            _selectedBreed.value = matchedBreed
            _hasExplicitSpeciesSelection.value = true
            applySpeciesState(petSpecies)
        } else {
            _selectedPetName.value = "Mein Haustier"
            _selectedBreed.value = null
            _hasExplicitSpeciesSelection.value = false
            _observation.value = _observation.value.copy(breedName = null)
            _analysisResult.value = null
            _savedScanSuccess.value = false
        }
    }

    fun setSelectedBreed(breed: BreedInfo?) {
        _selectedBreed.value = breed
        if (breed != null) {
            val activeSpecies = _activePet.value?.let { if (it.species == "CAT") PetSpecies.CAT else PetSpecies.DOG }
            if (activeSpecies != null && activeSpecies != breed.species) {
                _activePet.value = null
                _selectedPetName.value = "Mein Haustier"
            }
            _hasExplicitSpeciesSelection.value = true
            applySpeciesState(breed.species)
        } else {
            _observation.value = _observation.value.copy(breedName = _activePet.value?.breed)
        }
    }

    fun setSpecies(newSpecies: PetSpecies) {
        val activeSpecies = _activePet.value?.let { if (it.species == "CAT") PetSpecies.CAT else PetSpecies.DOG }
        if (activeSpecies != null && activeSpecies != newSpecies) {
            _activePet.value = null
            _selectedPetName.value = "Mein Haustier"
        }
        if (_selectedBreed.value?.species != null && _selectedBreed.value?.species != newSpecies) {
            _selectedBreed.value = null
        }
        _hasExplicitSpeciesSelection.value = true
        applySpeciesState(newSpecies)
    }

    private fun applySpeciesState(newSpecies: PetSpecies) {
        _species.value = newSpecies
        _observation.value = _observation.value.copy(
            species = newSpecies,
            breedName = _selectedBreed.value?.nameGerman ?: _activePet.value?.breed?.ifBlank { null },
            tail = if (newSpecies == PetSpecies.DOG) TailPosture.NEUTRAL_LOOSE else TailPosture.QUESTION_MARK_UP
        )
        _analysisResult.value = null
        _savedScanSuccess.value = false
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

    fun clearPickedPhoto() {
        val toDelete = if (!photoSavedInScan) photoUri?.toString() else null
        photoUri = null
        lastSourcePhotoUri = null
        photoSavedInScan = false
        _savedScanSuccess.value = false
        if (toDelete != null) {
            viewModelScope.launch(Dispatchers.IO) {
                deletePrivatePhotoSafely(toDelete)
            }
        }
    }

    fun runAnalysis() {
        if (_isAnalyzing.value) return
        viewModelScope.launch {
            _isAnalyzing.value = true
            _savedScanSuccess.value = false
            try {
                // Posture-only analysis must not inherit a photo from an earlier photo scan.
                val stalePhoto = if (!photoSavedInScan) photoUri?.toString() else null
                photoUri = null
                lastSourcePhotoUri = null
                photoSavedInScan = false
                if (stalePhoto != null) {
                    withContext(Dispatchers.IO) { deletePrivatePhotoSafely(stalePhoto) }
                }

                val breedName = _selectedBreed.value?.nameGerman ?: _activePet.value?.breed?.ifBlank { null }
                val obs = _observation.value.copy(breedName = breedName)
                val result = aiRepository.analyzePetBehavior(obs)
                _analysisResult.value = result
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun analyzePhotoUpload(description: String, photoUriString: String?) {
        if (_isAnalyzing.value) return
        refreshVisionStatus()
        if (!proAccessManager.canRunPhotoScan()) {
            proAccessManager.requestProPrompt(ProFeatureReason.UNLIMITED_PHOTO_SCANS)
            return
        }
        viewModelScope.launch {
            _isAnalyzing.value = true
            _savedScanSuccess.value = false
            try {
                if (photoUriString == null) {
                    val stalePhoto = if (!photoSavedInScan) photoUri?.toString() else null
                    photoUri = null
                    lastSourcePhotoUri = null
                    photoSavedInScan = false
                    if (stalePhoto != null) {
                        withContext(Dispatchers.IO) { deletePrivatePhotoSafely(stalePhoto) }
                    }
                } else {
                    val needsCopy = withContext(Dispatchers.IO) {
                        photoUriString != lastSourcePhotoUri ||
                            photoUri == null ||
                            photoUri?.path?.let { !File(it).exists() } != false
                    }
                    if (needsCopy) {
                        val stalePhoto = if (!photoSavedInScan) photoUri?.toString() else null
                        val copyResult = withContext(Dispatchers.IO) {
                            if (stalePhoto != null) deletePrivatePhotoSafely(stalePhoto)
                            val parsed = runCatching { Uri.parse(photoUriString) }.getOrNull()
                            if (parsed == null) {
                                Result.failure(IllegalArgumentException("Der ausgewählte Bildpfad ist ungültig."))
                            } else {
                                copySelectedImageToPrivateStorage(parsed)
                            }
                        }
                        val copied = copyResult.getOrElse { err ->
                            photoUri = null
                            lastSourcePhotoUri = null
                            photoSavedInScan = false
                            _analysisResult.value = BehaviorAnalysisResult(
                                emotionTitle = "Foto konnte nicht geladen werden",
                                emotionCategory = "UNKLAR",
                                confidencePercent = 0,
                                stressLevel = 0,
                                summaryGerman = err.message ?: "Das ausgewählte Foto konnte nicht geöffnet oder verarbeitet werden.",
                                detailedMeaning = "Mögliche Ursachen sind fehlender Zugriff auf die Datei, ein nicht unterstütztes Bildformat oder zu wenig Arbeitsspeicher.",
                                whatToDo = listOf(
                                    "Wähle ein anderes Foto (z. B. JPEG, PNG oder WebP) über die Foto-Auswahl.",
                                    "Oder nutze den Tab „Merkmale“ für eine sofortige Verhaltenseinschätzung."
                                ),
                                whatToAvoid = listOf(
                                    "Ohne geladenes Foto keine Vermutungen über Verhalten oder Rasse ableiten."
                                ),
                                expertBioInsight = "Das Foto wurde nicht an einen externen Dienst gesendet.",
                                isOfflineEngine = true
                            )
                            return@launch
                        }
                        photoUri = copied
                        lastSourcePhotoUri = photoUriString
                        photoSavedInScan = false
                    }
                }
                val countsAgainstQuota = photoUri == null || _visionStatus.value.hasAnyVisionEngine
                val result = aiRepository.analyzePhoto(
                    species = _species.value,
                    imageDescription = description,
                    imageUri = photoUri
                )
                if (countsAgainstQuota) {
                    proAccessManager.recordPhotoScanIfFree()
                }
                val chosenBreed = _selectedBreed.value
                val finalResult = if (
                    chosenBreed != null &&
                    photoUri == null &&
                    result.emotionCategory != "UNKLAR" &&
                    result.breedName == null
                ) {
                    result.copy(
                        breedName = chosenBreed.nameGerman,
                        breedQuirks = chosenBreed.typicalBodyLanguageQuirks,
                        summaryGerman = "${result.summaryGerman}\n\nHinweis aus deinem gewählten Profil (${chosenBreed.nameGerman}): ${chosenBreed.typicalBodyLanguageQuirks}"
                    )
                } else {
                    result
                }
                _analysisResult.value = finalResult
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun saveCurrentScan() {
        if (_savedScanSuccess.value || isSavingScan) return
        val current = _analysisResult.value ?: return
        isSavingScan = true
        viewModelScope.launch {
            try {
                val existingCount = petRepository.allScans.first().size
                if (!proAccessManager.canSaveBehaviorScan(existingCount)) {
                    proAccessManager.requestProPrompt(ProFeatureReason.UNLIMITED_SCAN_HISTORY)
                    return@launch
                }
                petRepository.saveScan(
                    BehaviorScanEntity(
                        petId = _activePet.value?.id,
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
                photoSavedInScan = true
                _savedScanSuccess.value = true
            } finally {
                isSavingScan = false
            }
        }
    }

    private fun copySelectedImageToPrivateStorage(sourceUri: Uri): Result<Uri> {
        val photoDirectory = File(appContext.filesDir, PHOTO_SCANS_DIR)
        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            return Result.failure(IllegalStateException("Der lokale Bildordner konnte nicht erstellt werden."))
        }
        val target = File(photoDirectory, "${UUID.randomUUID()}.jpg")
        return try {
            ImageProcessingUtils.normalizeImageToJpegFile(
                context = appContext,
                sourceUri = sourceUri,
                targetFile = target,
                maxDimensionPx = 1440,
                quality = 86,
                errorMessage = "Das ausgewählte Foto konnte nicht verarbeitet werden."
            )
            Result.success(Uri.fromFile(target))
        } catch (ce: CancellationException) {
            target.delete()
            throw ce
        } catch (_: OutOfMemoryError) {
            target.delete()
            Result.failure(IllegalStateException("Das Foto ist zu groß für den verfügbaren Arbeitsspeicher."))
        } catch (e: Exception) {
            target.delete()
            Result.failure(
                IllegalStateException(
                    e.message?.takeIf { it.isNotBlank() } ?: "Das ausgewählte Foto konnte nicht geladen werden."
                )
            )
        }
    }

    private fun cleanupUnsavedTempPhoto() {
        if (!photoSavedInScan) {
            deletePrivatePhotoSafely(photoUri?.toString())
        }
    }

    private fun deletePrivatePhotoSafely(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme != "file") return
            val path = uri.path ?: return
            val photoDir = File(appContext.filesDir, PHOTO_SCANS_DIR).canonicalPath + File.separator
            val file = File(path)
            if (file.canonicalPath.startsWith(photoDir) && file.exists()) {
                file.delete()
            }
        }
    }

    fun deleteScan(scan: BehaviorScanEntity) {
        viewModelScope.launch {
            petRepository.deleteScan(scan)
            withContext(Dispatchers.IO) {
                deletePrivatePhotoSafely(scan.photoUri)
            }
        }
    }

    override fun onCleared() {
        cleanupUnsavedTempPhoto()
        aiRepository.close()
        super.onCleared()
    }

    companion object {
        private const val PHOTO_SCANS_DIR = "photo_scans"
    }
}
