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
import com.example.data.privacy.AppLanguageStore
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
import kotlinx.coroutines.Job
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

    private fun isGerman(): Boolean = AppLanguageStore.isGerman(appContext)
    private fun defaultPetName(): String = if (isGerman()) "Mein Haustier" else "My Pet"

    private val _selectedPetName = MutableStateFlow(defaultPetName())
    val selectedPetName: StateFlow<String> = _selectedPetName.asStateFlow()

    fun refreshLanguage() {
        val german = isGerman()
        if (_activePet.value == null &&
            (_selectedPetName.value == "Mein Haustier" || _selectedPetName.value == "My Pet")
        ) {
            _selectedPetName.value = defaultPetName()
        }
        _selectedBreed.value?.let { selected ->
            BreedDatabase.breeds.firstOrNull { it.id == selected.id }?.let { raw ->
                val localized = BreedDatabase.localize(raw, german)
                _selectedBreed.value = localized
                _observation.value = _observation.value.copy(breedName = localized.nameGerman)
            }
        }
        _activePet.value?.let { active ->
            if (_selectedBreed.value == null && active.breed.isNotBlank()) {
                _observation.value = _observation.value.copy(
                    breedName = BreedDatabase.displayBreedName(active.breed, active.species, german)
                )
            }
        }
    }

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
    private var analysisJob: Job? = null
    private var analysisRequestId: Int = 0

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
                _heroMessage.value = err.message ?: if (isGerman()) {
                    "Das Titelbild konnte nicht gespeichert werden."
                } else {
                    "Could not save the header photo."
                }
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
        analysisRequestId++
        analysisJob?.cancel()
        analysisJob = null
        _isAnalyzing.value = false
        clearPickedPhoto()
        _activePet.value = null
        _selectedPetName.value = defaultPetName()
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
                    val matchedBreed = BreedDatabase.findBreedByName(updated.breed, isGerman = isGerman(), species = updatedSpecies)
                    _selectedBreed.value = matchedBreed
                    if (_species.value != updatedSpecies) {
                        _species.value = updatedSpecies
                        _observation.value = _observation.value.copy(
                            species = updatedSpecies,
                            breedName = matchedBreed?.nameGerman ?: updated.breed.ifBlank { null },
                            tail = if (updatedSpecies == PetSpecies.DOG) TailPosture.NEUTRAL_LOOSE else TailPosture.QUESTION_MARK_UP
                        )
                        _analysisResult.value = null
                        _savedScanSuccess.value = false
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
            val matchedBreed = BreedDatabase.findBreedByName(pet.breed, isGerman = isGerman(), species = petSpecies)
            _selectedBreed.value = matchedBreed
            _hasExplicitSpeciesSelection.value = true
            applySpeciesState(petSpecies)
        } else {
            _selectedPetName.value = defaultPetName()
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
                _selectedPetName.value = defaultPetName()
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
            _selectedPetName.value = defaultPetName()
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
        val requestId = ++analysisRequestId
        analysisJob = viewModelScope.launch {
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
                val result = aiRepository.analyzePetBehavior(obs, isGerman = isGerman())
                if (analysisRequestId != requestId) return@launch
                _analysisResult.value = result
            } finally {
                if (analysisRequestId == requestId) {
                    _isAnalyzing.value = false
                }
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
        val requestId = ++analysisRequestId
        val german = isGerman()
        analysisJob = viewModelScope.launch {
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
                                Result.failure(
                                    IllegalArgumentException(
                                        if (german) "Der ausgewählte Bildpfad ist ungültig."
                                        else "The selected image path is invalid."
                                    )
                                )
                            } else {
                                copySelectedImageToPrivateStorage(parsed)
                            }
                        }
                        if (analysisRequestId != requestId) {
                            copyResult.getOrNull()?.let { copied ->
                                withContext(Dispatchers.IO) { deletePrivatePhotoSafely(copied.toString()) }
                            }
                            return@launch
                        }
                        val copied = copyResult.getOrElse { err ->
                            photoUri = null
                            lastSourcePhotoUri = null
                            photoSavedInScan = false
                            _analysisResult.value = BehaviorAnalysisResult(
                                emotionTitle = if (german) "Foto konnte nicht geladen werden" else "Could not load photo",
                                emotionCategory = "UNKLAR",
                                confidencePercent = 0,
                                stressLevel = 0,
                                summaryGerman = err.message ?: if (german) {
                                    "Das ausgewählte Foto konnte nicht geöffnet oder verarbeitet werden."
                                } else {
                                    "The selected photo could not be opened or processed."
                                },
                                detailedMeaning = if (german) {
                                    "Mögliche Ursachen sind fehlender Zugriff auf die Datei, ein nicht unterstütztes Bildformat oder zu wenig Arbeitsspeicher."
                                } else {
                                    "Possible causes include missing file access, an unsupported image format, or insufficient memory."
                                },
                                whatToDo = if (german) {
                                    listOf(
                                        "Wähle ein anderes Foto (z. B. JPEG, PNG oder WebP) über die Foto-Auswahl.",
                                        "Oder nutze den Tab „Merkmale“ für eine sofortige Verhaltenseinschätzung."
                                    )
                                } else {
                                    listOf(
                                        "Choose another photo (e.g. JPEG, PNG, or WebP) via the photo picker.",
                                        "Or use the Features tab for an immediate behavior assessment."
                                    )
                                },
                                whatToAvoid = if (german) {
                                    listOf("Ohne geladenes Foto keine Vermutungen über Verhalten oder Rasse ableiten.")
                                } else {
                                    listOf("Do not guess behavior or breed without a loaded photo.")
                                },
                                expertBioInsight = if (german) {
                                    "Das Foto wurde nicht an einen externen Dienst gesendet."
                                } else {
                                    "The photo was not sent to any external service."
                                },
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
                    imageUri = photoUri,
                    isGerman = german
                )
                if (analysisRequestId != requestId) return@launch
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
                    val profileNote = if (german) {
                        "Hinweis aus deinem gewählten Profil (${chosenBreed.nameGerman}): ${chosenBreed.typicalBodyLanguageQuirks}"
                    } else {
                        "Note from your selected profile (${chosenBreed.nameGerman}): ${chosenBreed.typicalBodyLanguageQuirks}"
                    }
                    result.copy(
                        breedName = chosenBreed.nameGerman,
                        breedQuirks = chosenBreed.typicalBodyLanguageQuirks,
                        summaryGerman = "${result.summaryGerman}\n\n$profileNote"
                    )
                } else {
                    result
                }
                _analysisResult.value = finalResult
            } finally {
                if (analysisRequestId == requestId) {
                    _isAnalyzing.value = false
                }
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
        val german = isGerman()
        val photoDirectory = File(appContext.filesDir, PHOTO_SCANS_DIR)
        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            return Result.failure(
                IllegalStateException(
                    if (german) "Der lokale Bildordner konnte nicht erstellt werden."
                    else "Could not create the local image folder."
                )
            )
        }
        val target = File(photoDirectory, "${UUID.randomUUID()}.jpg")
        return try {
            ImageProcessingUtils.normalizeImageToJpegFile(
                context = appContext,
                sourceUri = sourceUri,
                targetFile = target,
                maxDimensionPx = 1440,
                quality = 86,
                errorMessage = if (german) {
                    "Das ausgewählte Foto konnte nicht verarbeitet werden."
                } else {
                    "Could not process the selected photo."
                }
            )
            Result.success(Uri.fromFile(target))
        } catch (ce: CancellationException) {
            target.delete()
            throw ce
        } catch (_: OutOfMemoryError) {
            target.delete()
            Result.failure(
                IllegalStateException(
                    if (german) "Das Foto ist zu groß für den verfügbaren Arbeitsspeicher."
                    else "The photo is too large for the available memory."
                )
            )
        } catch (e: Exception) {
            target.delete()
            Result.failure(
                IllegalStateException(
                    e.message?.takeIf { it.isNotBlank() } ?: if (german) {
                        "Das ausgewählte Foto konnte nicht geladen werden."
                    } else {
                        "Could not load the selected photo."
                    }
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
