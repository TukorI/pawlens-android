package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ai.LocalModelManager
import com.example.data.ai.VisionSettingsStore
import com.example.data.backup.BackupPreferencesStore
import com.example.data.backup.BackupPreviewInfo
import com.example.data.backup.DataBackupManager
import com.example.data.local.HealthEntryEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.PetProfileEntity
import com.example.data.network.NearbyPlace
import com.example.data.network.NearbyPlaceCategory
import com.example.data.network.OpenStreetMapService
import com.example.data.network.WalkWeatherReport
import com.example.data.network.WalkWeatherService
import com.example.data.passport.NormalizedCropRect
import com.example.data.passport.ParsedPassportEntry
import com.example.data.passport.ParsedTierpassResult
import com.example.data.passport.TierpassParser
import com.example.data.passport.TierpassScanCoordinator
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.AppThemeMode
import com.example.data.privacy.HeroBannerStore
import com.example.data.privacy.PetPhotoStore
import com.example.data.privacy.PrivacyPreferences
import com.example.data.privacy.ThemePreferenceStore
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import com.example.data.reminders.CalendarIcsExporter
import com.example.data.reminders.HealthReminderScheduler
import com.example.data.reminders.MedicationPlannerHelper
import com.example.data.reminders.RecurringReminderHelper
import com.example.data.reminders.VaccinationScheduleTemplates
import com.example.data.reminders.VaccineScheduleItem
import com.example.data.repository.PetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface TierpassScanUiState {
    data object Idle : TierpassScanUiState
    data object Scanning : TierpassScanUiState
    data class Review(
        val result: ParsedTierpassResult,
        val isAppendingPage: Boolean = false
    ) : TierpassScanUiState
    data class Error(val message: String) : TierpassScanUiState
}

data class PendingBackupImport(
    val sourceUri: Uri,
    val preview: BackupPreviewInfo
)

@OptIn(ExperimentalCoroutinesApi::class)
class PetProfileViewModel(
    private val petRepository: PetRepository,
    context: Context,
    private val tierpassCoordinator: TierpassScanCoordinator = TierpassScanCoordinator(context.applicationContext),
    private val openStreetMapService: OpenStreetMapService = OpenStreetMapService(),
    private val walkWeatherService: WalkWeatherService = WalkWeatherService(openStreetMapService)
) : ViewModel() {

    @SuppressLint("StaticFieldLeak")
    private val appContext: Context = context.applicationContext
    private fun isGerman(): Boolean = AppLanguageStore.isGerman(appContext)
    private var lastIsGerman: Boolean = isGerman()

    fun refreshLanguage() {
        val currentIsGerman = isGerman()
        if (currentIsGerman != lastIsGerman) {
            lastIsGerman = currentIsGerman
            _operationMessage.value = null
            _backupMessage.value = null
            _nearbyError.value = null
            _walkWeatherError.value = null
        }
    }
    private val vetStore = VetContactStore(appContext)
    private val petPhotoStore = PetPhotoStore(appContext)
    private val themeStore = ThemePreferenceStore(appContext)
    private val privacyPreferences = PrivacyPreferences(appContext)
    private val backupManager = DataBackupManager(appContext, petRepository)
    private val backupMetaStore = BackupPreferencesStore(appContext)

    private val _isLiveSearchEnabled = MutableStateFlow(privacyPreferences.liveSearchEnabled)
    val isLiveSearchEnabled: StateFlow<Boolean> = _isLiveSearchEnabled.asStateFlow()

    private val _nearbyPlaces = MutableStateFlow<List<NearbyPlace>>(emptyList())
    val nearbyPlaces: StateFlow<List<NearbyPlace>> = _nearbyPlaces.asStateFlow()

    private val _nearbyLocationLabel = MutableStateFlow<String?>(null)
    val nearbyLocationLabel: StateFlow<String?> = _nearbyLocationLabel.asStateFlow()

    private val _nearbyError = MutableStateFlow<String?>(null)
    val nearbyError: StateFlow<String?> = _nearbyError.asStateFlow()

    private val _isSearchingNearby = MutableStateFlow(false)
    val isSearchingNearby: StateFlow<Boolean> = _isSearchingNearby.asStateFlow()

    private var nearbySearchJob: Job? = null
    private var nearbySearchRequestId: Int = 0

    private val _savedWeatherQuery = MutableStateFlow(privacyPreferences.weatherLocationQuery)
    val savedWeatherQuery: StateFlow<String> = _savedWeatherQuery.asStateFlow()

    private val _walkWeatherReport = MutableStateFlow<WalkWeatherReport?>(null)
    val walkWeatherReport: StateFlow<WalkWeatherReport?> = _walkWeatherReport.asStateFlow()

    private val _walkWeatherError = MutableStateFlow<String?>(null)
    val walkWeatherError: StateFlow<String?> = _walkWeatherError.asStateFlow()

    private val _isLoadingWeather = MutableStateFlow(false)
    val isLoadingWeather: StateFlow<Boolean> = _isLoadingWeather.asStateFlow()

    private var weatherJob: Job? = null
    private var weatherRequestId: Int = 0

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

    val petMedications: StateFlow<List<MedicationEntity>> = _selectedPet
        .flatMapLatest { pet ->
            if (pet != null) {
                petRepository.getMedications(pet.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _vetContact = MutableStateFlow(vetStore.load())
    val vetContact: StateFlow<VetContact> = _vetContact.asStateFlow()

    private val _themeMode = MutableStateFlow(themeStore.themeMode)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _dataResetCount = MutableStateFlow(0)
    val dataResetCount: StateFlow<Int> = _dataResetCount.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        themeStore.themeMode = mode
        _themeMode.value = mode
    }

    private val _photoVersion = MutableStateFlow(0)
    val photoVersion: StateFlow<Int> = _photoVersion.asStateFlow()

    private val _operationMessage = MutableStateFlow<String?>(null)
    val operationMessage: StateFlow<String?> = _operationMessage.asStateFlow()

    private val _operationIsError = MutableStateFlow(false)
    val operationIsError: StateFlow<Boolean> = _operationIsError.asStateFlow()

    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage: StateFlow<String?> = _backupMessage.asStateFlow()

    private val _backupIsError = MutableStateFlow(false)
    val backupIsError: StateFlow<Boolean> = _backupIsError.asStateFlow()

    private val _lastBackupTimestampMillis = MutableStateFlow(backupMetaStore.lastBackupTimestampMillis)
    val lastBackupTimestampMillis: StateFlow<Long> = _lastBackupTimestampMillis.asStateFlow()

    private val _lastBackupFormat = MutableStateFlow(backupMetaStore.lastBackupFormat)
    val lastBackupFormat: StateFlow<String> = _lastBackupFormat.asStateFlow()

    private val _pendingBackupImport = MutableStateFlow<PendingBackupImport?>(null)
    val pendingBackupImport: StateFlow<PendingBackupImport?> = _pendingBackupImport.asStateFlow()

    private var inspectBackupJob: Job? = null

    private val _tierpassScanState = MutableStateFlow<TierpassScanUiState>(TierpassScanUiState.Idle)
    val tierpassScanState: StateFlow<TierpassScanUiState> = _tierpassScanState.asStateFlow()

    private var tierpassScanJob: Job? = null
    private var tierpassScanRequestId: Int = 0

    private val _openVetEditorRequest = MutableStateFlow(false)
    val openVetEditorRequest: StateFlow<Boolean> = _openVetEditorRequest.asStateFlow()

    fun requestOpenVetEditor() {
        _openVetEditorRequest.value = true
    }

    fun consumeOpenVetEditorRequest() {
        _openVetEditorRequest.value = false
    }

    fun showOperationError(message: String) {
        _operationIsError.value = true
        _operationMessage.value = message
    }

    fun clearOperationMessage() {
        _operationMessage.value = null
    }

    fun showBackupError(message: String) {
        _backupIsError.value = true
        _backupMessage.value = message
    }

    fun clearBackupMessage() {
        _backupMessage.value = null
    }

    fun refreshPrivacySettings() {
        val enabled = privacyPreferences.liveSearchEnabled
        _isLiveSearchEnabled.value = enabled
        if (!enabled) {
            clearNearbyResults()
            clearWalkWeather(clearSavedQuery = false)
        }
    }

    fun searchNearbyPlaces(
        locationQuery: String,
        radiusMeters: Int = 5_000,
        categoryFilter: NearbyPlaceCategory? = null
    ) {
        val german = isGerman()
        val trimmed = locationQuery.trim()
        if (trimmed.length < 2) {
            _nearbyError.value = if (german) {
                "Bitte gib eine PLZ oder einen Ort ein."
            } else {
                "Please enter a postal code or city."
            }
            return
        }
        refreshPrivacySettings()
        if (!_isLiveSearchEnabled.value) {
            _nearbyError.value = if (german) {
                "Online-Dienste sind deaktiviert. Aktiviere sie in den Einstellungen, um OpenStreetMap abzufragen."
            } else {
                "Online services are disabled. Enable them in Settings to query OpenStreetMap."
            }
            return
        }
        nearbySearchJob?.cancel()
        val requestId = ++nearbySearchRequestId
        nearbySearchJob = viewModelScope.launch {
            _isSearchingNearby.value = true
            _nearbyError.value = null
            _nearbyPlaces.value = emptyList()
            _nearbyLocationLabel.value = null
            try {
                val result = openStreetMapService.searchNearby(
                    locationQuery = trimmed,
                    radiusMeters = radiusMeters,
                    categoryFilter = categoryFilter,
                    isGerman = german
                )
                if (nearbySearchRequestId != requestId) return@launch
                result.onSuccess { res ->
                    _nearbyLocationLabel.value = res.location.displayName
                    _nearbyPlaces.value = res.places
                    if (res.places.isEmpty()) {
                        _nearbyError.value = if (german) {
                            "Im Umkreis von ${radiusMeters / 1000} km um ${res.location.displayName} wurden keine Einträge gefunden."
                        } else {
                            "No places found within ${radiusMeters / 1000} km of ${res.location.displayName}."
                        }
                    }
                }.onFailure { err ->
                    _nearbyError.value = err.message ?: if (german) {
                        "OpenStreetMap konnte nicht erreicht werden (keine Verbindung oder Zeitüberschreitung)."
                    } else {
                        "Could not reach OpenStreetMap (no connection or timeout)."
                    }
                }
            } finally {
                if (nearbySearchRequestId == requestId) {
                    _isSearchingNearby.value = false
                }
            }
        }
    }

    fun clearNearbyResults() {
        nearbySearchRequestId++
        nearbySearchJob?.cancel()
        nearbySearchJob = null
        _nearbyPlaces.value = emptyList()
        _nearbyLocationLabel.value = null
        _nearbyError.value = null
        _isSearchingNearby.value = false
    }

    fun searchWalkWeather(locationQuery: String) {
        val german = isGerman()
        val trimmed = locationQuery.trim()
        if (trimmed.length < 2) {
            _walkWeatherError.value = if (german) {
                "Bitte gib eine PLZ oder einen Ort ein."
            } else {
                "Please enter a postal code or city."
            }
            return
        }
        refreshPrivacySettings()
        if (!_isLiveSearchEnabled.value) {
            _walkWeatherError.value = if (german) {
                "Online-Dienste sind deaktiviert. Aktiviere sie in den Einstellungen, um das Gassi-Wetter abzufragen."
            } else {
                "Online services are disabled. Enable them in Settings to check walk weather."
            }
            return
        }
        privacyPreferences.weatherLocationQuery = trimmed
        _savedWeatherQuery.value = trimmed
        weatherJob?.cancel()
        val requestId = ++weatherRequestId
        weatherJob = viewModelScope.launch {
            _isLoadingWeather.value = true
            _walkWeatherError.value = null
            try {
                val result = walkWeatherService.fetchWalkWeather(trimmed, isGerman = german)
                if (weatherRequestId != requestId) return@launch
                result.onSuccess { report ->
                    _walkWeatherReport.value = report
                }.onFailure { err ->
                    _walkWeatherReport.value = null
                    _walkWeatherError.value = err.message ?: if (german) {
                        "Wetterdaten konnten nicht geladen werden."
                    } else {
                        "Could not load weather data."
                    }
                }
            } finally {
                if (weatherRequestId == requestId) {
                    _isLoadingWeather.value = false
                }
            }
        }
    }

    fun clearWalkWeather(clearSavedQuery: Boolean = true) {
        weatherRequestId++
        weatherJob?.cancel()
        weatherJob = null
        _walkWeatherReport.value = null
        _walkWeatherError.value = null
        _isLoadingWeather.value = false
        if (clearSavedQuery) {
            privacyPreferences.weatherLocationQuery = ""
            _savedWeatherQuery.value = ""
        }
    }

    fun selectPet(pet: PetProfileEntity?) {
        _selectedPet.value = pet
    }

    fun saveVetContact(contact: VetContact) {
        vetStore.save(contact)
        _vetContact.value = vetStore.load()
        _operationIsError.value = false
        _operationMessage.value = if (isGerman()) "Tierarztkontakt gespeichert." else "Vet contact saved."
    }

    fun savePetPhoto(
        petId: Long,
        sourceUri: Uri,
        onResult: ((Boolean, String?) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val german = isGerman()
            val result = petPhotoStore.savePhoto(petId, sourceUri)
            result.onSuccess {
                _photoVersion.value += 1
                _operationIsError.value = false
                _operationMessage.value = if (german) "Tierfoto lokal gespeichert." else "Pet photo saved locally."
                onResult?.invoke(true, null)
            }.onFailure { err ->
                val message = err.message ?: if (german) {
                    "Das Tierfoto konnte nicht gespeichert werden."
                } else {
                    "Could not save the pet photo."
                }
                _operationIsError.value = true
                _operationMessage.value = message
                onResult?.invoke(false, message)
            }
        }
    }

    fun removePetPhoto(petId: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                petPhotoStore.deletePhoto(petId)
            }
            _photoVersion.value += 1
            _operationIsError.value = false
            _operationMessage.value = if (isGerman()) "Tierfoto entfernt." else "Pet photo removed."
        }
    }

    fun saveProfile(profile: PetProfileEntity) {
        val cleanName = profile.name.trim()
        if (cleanName.isEmpty()) return
        val safeWeight = if (profile.weightKg.isFinite()) profile.weightKg.coerceIn(0.1, 150.0) else 10.0
        val sanitized = profile.copy(name = cleanName, weightKg = safeWeight)
        viewModelScope.launch {
            if (sanitized.id == 0L) {
                val newId = petRepository.saveProfile(sanitized)
                _selectedPet.value = sanitized.copy(id = newId)
            } else {
                val previousPet = petRepository.allProfiles.first().firstOrNull { it.id == sanitized.id }
                petRepository.updateProfile(sanitized)
                _selectedPet.value = sanitized
                if (previousPet != null && previousPet.name != sanitized.name) {
                    val now = System.currentTimeMillis()
                    petRepository.getHealthEntries(sanitized.id).first()
                        .filter { it.nextDueDate != null && it.nextDueDate > now }
                        .forEach { reminderEntry ->
                            HealthReminderScheduler.scheduleReminder(
                                context = appContext,
                                entryId = reminderEntry.id,
                                petName = sanitized.name,
                                title = reminderEntry.title,
                                dueDateMillis = reminderEntry.nextDueDate!!
                            )
                        }
                }
            }
        }
    }

    fun deleteProfile(profile: PetProfileEntity) {
        viewModelScope.launch {
            val petEntries = petRepository.getHealthEntries(profile.id).first()
            petEntries.forEach { HealthReminderScheduler.cancelReminder(appContext, it.id) }
            withContext(Dispatchers.IO) {
                petPhotoStore.deletePhoto(profile.id)
            }
            petRepository.deleteProfile(profile)
            _photoVersion.value += 1
            if (_selectedPet.value?.id == profile.id) {
                _selectedPet.value = null
            }
        }
    }

    fun addHealthEntry(entry: HealthEntryEntity) {
        viewModelScope.launch {
            val newId = petRepository.saveHealthEntry(entry)
            if (entry.category == "GEWICHT" && entry.weightValue != null) {
                syncLatestWeightToPetProfile(entry.petId)
            }
            val defaultPetName = if (isGerman()) "Dein Tier" else "Your pet"
            val petName = profiles.value.firstOrNull { it.id == entry.petId }?.name
                ?: _selectedPet.value?.name
                ?: defaultPetName
            if (entry.nextDueDate != null) {
                HealthReminderScheduler.scheduleReminder(
                    context = appContext,
                    entryId = newId,
                    petName = petName,
                    title = entry.title,
                    dueDateMillis = entry.nextDueDate
                )
            }
        }
    }

    fun updateHealthEntry(entry: HealthEntryEntity) {
        viewModelScope.launch {
            val previousEntry = petRepository.getHealthEntries(entry.petId)
                .first()
                .firstOrNull { it.id == entry.id }
            petRepository.updateHealthEntry(entry)
            if (entry.category == "GEWICHT" || previousEntry?.category == "GEWICHT") {
                syncLatestWeightToPetProfile(entry.petId)
            }
            HealthReminderScheduler.cancelReminder(appContext, entry.id)
            val defaultPetName = if (isGerman()) "Dein Tier" else "Your pet"
            val petName = profiles.value.firstOrNull { it.id == entry.petId }?.name
                ?: _selectedPet.value?.name
                ?: defaultPetName
            if (entry.nextDueDate != null) {
                HealthReminderScheduler.scheduleReminder(
                    context = appContext,
                    entryId = entry.id,
                    petName = petName,
                    title = entry.title,
                    dueDateMillis = entry.nextDueDate
                )
            }
        }
    }

    private suspend fun syncLatestWeightToPetProfile(petId: Long) {
        val latestWeight = petRepository.getHealthEntries(petId)
            .first()
            .filter { it.category == "GEWICHT" && it.weightValue != null }
            .maxByOrNull { it.timestamp }
            ?.weightValue ?: return
        val currentPet = petRepository.allProfiles.first().firstOrNull { it.id == petId } ?: return
        if (currentPet.weightKg != latestWeight) {
            val updatedPet = currentPet.copy(weightKg = latestWeight)
            petRepository.updateProfile(updatedPet)
            if (_selectedPet.value?.id == updatedPet.id) {
                _selectedPet.value = updatedPet
            }
        }
    }

    fun deleteHealthEntry(entry: HealthEntryEntity) {
        viewModelScope.launch {
            HealthReminderScheduler.cancelReminder(appContext, entry.id)
            petRepository.deleteHealthEntry(entry)
            if (entry.category == "GEWICHT") {
                syncLatestWeightToPetProfile(entry.petId)
            }
        }
    }

    fun completeAndScheduleRecurringReminder(
        entry: HealthEntryEntity,
        intervalMonths: Int,
        completedAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val nextDueMillis = RecurringReminderHelper.computeNextRecurringDueDate(completedAtMillis, intervalMonths)
            // Clear the previous reminder so it no longer shows as overdue.
            HealthReminderScheduler.cancelReminder(appContext, entry.id)
            petRepository.updateHealthEntry(entry.copy(nextDueDate = null))

            val followUpEntry = HealthEntryEntity(
                petId = entry.petId,
                timestamp = completedAtMillis,
                category = entry.category,
                title = entry.title,
                notes = entry.notes,
                weightValue = null,
                nextDueDate = nextDueMillis
            )
            val newId = petRepository.saveHealthEntry(followUpEntry)
            val german = isGerman()
            val petName = profiles.value.firstOrNull { it.id == entry.petId }?.name
                ?: _selectedPet.value?.name
                ?: if (german) "Dein Tier" else "Your pet"
            HealthReminderScheduler.scheduleReminder(
                context = appContext,
                entryId = newId,
                petName = petName,
                title = followUpEntry.title,
                dueDateMillis = nextDueMillis
            )
            _operationIsError.value = false
            val intervalText = RecurringReminderHelper.formatIntervalLabel(intervalMonths, isGerman = german).removePrefix("+")
            _operationMessage.value = if (german) {
                "Erledigt! Nächster Termin für „${entry.title}“ in $intervalText gesetzt."
            } else {
                "Done! Next reminder for \"${entry.title}\" scheduled in $intervalText."
            }
        }
    }

    fun applyVaccinationTemplate(
        pet: PetProfileEntity,
        items: List<VaccineScheduleItem>,
        baseDateMillis: Long = System.currentTimeMillis()
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val german = isGerman()
            val nowMillis = System.currentTimeMillis()
            var createdCount = 0
            for (item in items) {
                val dueDateMillis = VaccinationScheduleTemplates.computeDueDateMillis(
                    baseDateMillis = baseDateMillis,
                    offsetDays = item.offsetDaysFromStart
                )
                val entry = HealthEntryEntity(
                    petId = pet.id,
                    timestamp = nowMillis,
                    category = item.category,
                    title = item.localizedTitle(german),
                    notes = item.localizedNotes(german),
                    weightValue = null,
                    nextDueDate = dueDateMillis
                )
                val newId = petRepository.saveHealthEntry(entry)
                HealthReminderScheduler.scheduleReminder(
                    context = appContext,
                    entryId = newId,
                    petName = pet.name,
                    title = entry.title,
                    dueDateMillis = dueDateMillis
                )
                createdCount++
            }
            _operationIsError.value = false
            _operationMessage.value = if (german) {
                "$createdCount Impfkalender-Termine für „${pet.name}“ eingeplant."
            } else {
                "Scheduled $createdCount vaccination calendar items for \"${pet.name}\"."
            }
        }
    }

    fun exportEntriesToIcsUri(
        targetUri: Uri,
        pet: PetProfileEntity,
        entries: List<HealthEntryEntity>
    ) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            val german = isGerman()
            val ics = CalendarIcsExporter.buildIcsForEntries(
                pet = pet,
                entries = entries,
                isGerman = german
            )
            val result = CalendarIcsExporter.writeIcsToUri(
                context = appContext,
                targetUri = targetUri,
                icsContent = ics,
                isGerman = german
            )
            result.onSuccess {
                _operationIsError.value = false
                _operationMessage.value = if (german) {
                    "Kalenderdatei (.ics) mit ${entries.size} Termin(en) gespeichert."
                } else {
                    "Saved calendar file (.ics) with ${entries.size} appointment(s)."
                }
            }.onFailure { err ->
                _operationIsError.value = true
                _operationMessage.value = err.message ?: if (german) {
                    "Kalenderdatei (.ics) konnte nicht gespeichert werden."
                } else {
                    "Could not save calendar file (.ics)."
                }
            }
        }
    }

    fun scanTierpassPhoto(
        imageUri: Uri,
        rotationDegrees: Int = 0,
        cropRect: NormalizedCropRect = NormalizedCropRect.FULL
    ) {
        tierpassScanJob?.cancel()
        val requestId = ++tierpassScanRequestId
        tierpassScanJob = viewModelScope.launch {
            _tierpassScanState.value = TierpassScanUiState.Scanning
            val result = tierpassCoordinator.scanPassportPhoto(
                imageUri = imageUri,
                rotationDegrees = rotationDegrees,
                cropRect = cropRect
            )
            if (tierpassScanRequestId != requestId) return@launch
            result.onSuccess { parsed ->
                _tierpassScanState.value = TierpassScanUiState.Review(parsed)
            }.onFailure { err ->
                _tierpassScanState.value = TierpassScanUiState.Error(
                    err.message ?: if (isGerman()) {
                        "Der Tierpass konnte nicht gelesen werden."
                    } else {
                        "Could not read the pet passport."
                    }
                )
            }
        }
    }

    fun appendTierpassPageScan(
        imageUri: Uri,
        rotationDegrees: Int = 0,
        cropRect: NormalizedCropRect = NormalizedCropRect.FULL
    ) {
        val currentReview = _tierpassScanState.value as? TierpassScanUiState.Review ?: return
        tierpassScanJob?.cancel()
        val requestId = ++tierpassScanRequestId
        tierpassScanJob = viewModelScope.launch {
            _tierpassScanState.value = currentReview.copy(isAppendingPage = true)
            val german = isGerman()
            val result = tierpassCoordinator.scanPassportPhoto(
                imageUri = imageUri,
                rotationDegrees = rotationDegrees,
                cropRect = cropRect,
                isGerman = german
            )
            if (tierpassScanRequestId != requestId) return@launch
            result.onSuccess { nextPage ->
                val merged = TierpassParser.mergeMultiPageResults(
                    existing = currentReview.result,
                    addedPage = nextPage,
                    isGerman = german
                )
                _tierpassScanState.value = TierpassScanUiState.Review(merged, isAppendingPage = false)
            }.onFailure { err ->
                val msg = err.message ?: if (german) {
                    "Die zusätzliche Seite konnte nicht gelesen werden."
                } else {
                    "Could not read the additional page."
                }
                _tierpassScanState.value = currentReview.copy(
                    result = currentReview.result.copy(warningMessage = msg),
                    isAppendingPage = false
                )
            }
        }
    }

    fun dismissTierpassScan() {
        tierpassScanRequestId++
        tierpassScanJob?.cancel()
        tierpassScanJob = null
        _tierpassScanState.value = TierpassScanUiState.Idle
    }

    fun commitTierpassImport(
        targetExistingPet: PetProfileEntity?,
        petProfileDraft: PetProfileEntity,
        selectedEntries: List<ParsedPassportEntry>
    ) {
        val sanitizedDraft = petProfileDraft.copy(
            name = petProfileDraft.name.trim(),
            breed = petProfileDraft.breed.trim(),
            chipNumber = petProfileDraft.chipNumber.trim(),
            notes = petProfileDraft.notes.trim(),
            weightKg = if (petProfileDraft.weightKg.isFinite()) petProfileDraft.weightKg.coerceIn(0.1, 150.0) else 10.0
        )
        if (targetExistingPet == null && sanitizedDraft.name.isEmpty()) return
        viewModelScope.launch {
            val resolvedPetId: Long
            val resolvedPetName: String
            if (targetExistingPet == null) {
                resolvedPetId = petRepository.saveProfile(sanitizedDraft)
                resolvedPetName = sanitizedDraft.name
                _selectedPet.value = sanitizedDraft.copy(id = resolvedPetId)
            } else {
                val mergedPet = targetExistingPet.copy(
                    breed = targetExistingPet.breed.ifBlank { sanitizedDraft.breed },
                    chipNumber = targetExistingPet.chipNumber.ifBlank { sanitizedDraft.chipNumber },
                    notes = targetExistingPet.notes.ifBlank { sanitizedDraft.notes }
                )
                if (mergedPet != targetExistingPet) {
                    petRepository.updateProfile(mergedPet)
                }
                resolvedPetId = targetExistingPet.id
                resolvedPetName = mergedPet.name
                _selectedPet.value = mergedPet
            }

            var importedCount = 0
            for (entry in selectedEntries) {
                val entity = HealthEntryEntity(
                    petId = resolvedPetId,
                    timestamp = entry.recordedDateMillis,
                    category = entry.category,
                    title = entry.title.trim(),
                    notes = entry.notes.trim(),
                    weightValue = if (entry.category == "GEWICHT") sanitizedDraft.weightKg else null,
                    nextDueDate = entry.nextDueDateMillis
                )
                val newEntryId = petRepository.saveHealthEntry(entity)
                if (entity.category == "GEWICHT" && entity.weightValue != null) {
                    syncLatestWeightToPetProfile(resolvedPetId)
                }
                importedCount++
                if (entity.nextDueDate != null) {
                    HealthReminderScheduler.scheduleReminder(
                        context = appContext,
                        entryId = newEntryId,
                        petName = resolvedPetName,
                        title = entity.title,
                        dueDateMillis = entity.nextDueDate
                    )
                }
            }

            _tierpassScanState.value = TierpassScanUiState.Idle
            _operationIsError.value = false
            _operationMessage.value = if (isGerman()) {
                "Tierpass für „$resolvedPetName“ übernommen ($importedCount Einträge)."
            } else {
                "Imported passport for \"$resolvedPetName\" ($importedCount entries)."
            }
        }
    }

    fun exportZipBackup(targetUri: Uri, includePhotos: Boolean = true) {
        viewModelScope.launch {
            val german = isGerman()
            val result = backupManager.exportZipBackup(targetUri, includePhotos = includePhotos)
            result.onSuccess { summary ->
                backupMetaStore.recordBackup("ZIP")
                _lastBackupTimestampMillis.value = backupMetaStore.lastBackupTimestampMillis
                _lastBackupFormat.value = backupMetaStore.lastBackupFormat
                _backupIsError.value = false
                if (german) {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} eigene Futter" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} Medikamente" else ""
                    val photoSuffix = if (summary.photoCount > 0) ", ${summary.photoCount} Fotos" else ""
                    _backupMessage.value = "ZIP-Backup exportiert (${summary.profileCount} Profile, ${summary.healthEntryCount} Einträge, ${summary.scanCount} Scans$foodSuffix$medSuffix$photoSuffix)."
                } else {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} custom foods" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} medications" else ""
                    val photoSuffix = if (summary.photoCount > 0) ", ${summary.photoCount} photos" else ""
                    _backupMessage.value = "ZIP backup exported (${summary.profileCount} profiles, ${summary.healthEntryCount} records, ${summary.scanCount} scans$foodSuffix$medSuffix$photoSuffix)."
                }
            }.onFailure { err ->
                _backupIsError.value = true
                _backupMessage.value = err.message ?: if (german) {
                    "ZIP-Backup konnte nicht exportiert werden."
                } else {
                    "Could not export ZIP backup."
                }
            }
        }
    }

    fun inspectBackupForImport(sourceUri: Uri) {
        inspectBackupJob?.cancel()
        inspectBackupJob = viewModelScope.launch {
            val german = isGerman()
            val result = backupManager.inspectBackup(sourceUri)
            result.onSuccess { preview ->
                _pendingBackupImport.value = PendingBackupImport(sourceUri, preview)
            }.onFailure { err ->
                _backupIsError.value = true
                _backupMessage.value = err.message ?: if (german) {
                    "Backup-Datei konnte nicht geprüft werden."
                } else {
                    "Could not inspect backup file."
                }
            }
        }
    }

    fun dismissBackupPreview() {
        inspectBackupJob?.cancel()
        _pendingBackupImport.value = null
    }

    fun confirmBackupImport(replaceExisting: Boolean) {
        val pending = _pendingBackupImport.value ?: return
        _pendingBackupImport.value = null
        importBackupAuto(pending.sourceUri, replaceExisting = replaceExisting)
    }

    fun importBackupAuto(sourceUri: Uri, replaceExisting: Boolean = false) {
        viewModelScope.launch {
            val german = isGerman()
            val result = backupManager.importBackupAuto(sourceUri, replaceExisting = replaceExisting)
            result.onSuccess { summary ->
                _vetContact.value = vetStore.load()
                if (replaceExisting || summary.photoCount > 0) {
                    _photoVersion.value += 1
                }
                if (replaceExisting) {
                    _selectedPet.value = null
                }
                _backupIsError.value = false
                if (german) {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} eigene Futter" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} Medikamente" else ""
                    val photoSuffix = if (summary.photoCount > 0) ", ${summary.photoCount} Fotos" else ""
                    _backupMessage.value = "Backup importiert (${summary.profileCount} Profile, ${summary.healthEntryCount} Einträge, ${summary.scanCount} Scans$foodSuffix$medSuffix$photoSuffix)."
                } else {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} custom foods" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} medications" else ""
                    val photoSuffix = if (summary.photoCount > 0) ", ${summary.photoCount} photos" else ""
                    _backupMessage.value = "Backup imported (${summary.profileCount} profiles, ${summary.healthEntryCount} records, ${summary.scanCount} scans$foodSuffix$medSuffix$photoSuffix)."
                }
            }.onFailure { err ->
                _backupIsError.value = true
                _backupMessage.value = err.message ?: if (german) {
                    "Backup konnte nicht importiert werden."
                } else {
                    "Could not import backup."
                }
            }
        }
    }

    fun exportJsonBackup(targetUri: Uri) {
        viewModelScope.launch {
            val german = isGerman()
            val result = backupManager.exportJsonBackup(targetUri)
            result.onSuccess { summary ->
                backupMetaStore.recordBackup("JSON")
                _lastBackupTimestampMillis.value = backupMetaStore.lastBackupTimestampMillis
                _lastBackupFormat.value = backupMetaStore.lastBackupFormat
                _backupIsError.value = false
                if (german) {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} eigene Futter" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} Medikamente" else ""
                    _backupMessage.value = "Backup exportiert (${summary.profileCount} Profile, ${summary.healthEntryCount} Einträge, ${summary.scanCount} Scans$foodSuffix$medSuffix)."
                } else {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} custom foods" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} medications" else ""
                    _backupMessage.value = "Backup exported (${summary.profileCount} profiles, ${summary.healthEntryCount} records, ${summary.scanCount} scans$foodSuffix$medSuffix)."
                }
            }.onFailure { err ->
                _backupIsError.value = true
                _backupMessage.value = err.message ?: if (german) {
                    "Backup konnte nicht exportiert werden."
                } else {
                    "Could not export backup."
                }
            }
        }
    }

    fun importJsonBackup(sourceUri: Uri) {
        viewModelScope.launch {
            val german = isGerman()
            val result = backupManager.importJsonBackup(sourceUri)
            result.onSuccess { summary ->
                _vetContact.value = vetStore.load()
                _backupIsError.value = false
                if (german) {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} eigene Futter" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} Medikamente" else ""
                    _backupMessage.value = "Backup importiert (${summary.profileCount} Profile, ${summary.healthEntryCount} Einträge, ${summary.scanCount} Scans$foodSuffix$medSuffix)."
                } else {
                    val foodSuffix = if (summary.customFoodCount > 0) ", ${summary.customFoodCount} custom foods" else ""
                    val medSuffix = if (summary.medicationCount > 0) ", ${summary.medicationCount} medications" else ""
                    _backupMessage.value = "Backup imported (${summary.profileCount} profiles, ${summary.healthEntryCount} records, ${summary.scanCount} scans$foodSuffix$medSuffix)."
                }
            }.onFailure { err ->
                _backupIsError.value = true
                _backupMessage.value = err.message ?: if (german) {
                    "Backup konnte nicht importiert werden."
                } else {
                    "Could not import backup."
                }
            }
        }
    }

    fun saveMedication(medication: MedicationEntity) {
        val cleanName = medication.name.trim()
        if (cleanName.isEmpty()) return
        val sanitized = medication.copy(
            name = cleanName.take(80),
            dosage = medication.dosage.trim().take(80),
            schedule = MedicationPlannerHelper.normalizeSchedule(medication.schedule),
            notes = medication.notes.trim().take(300)
        )
        viewModelScope.launch {
            if (sanitized.id == 0L) {
                petRepository.saveMedication(sanitized)
            } else {
                petRepository.updateMedication(sanitized)
            }
        }
    }

    fun deleteMedication(medication: MedicationEntity) {
        viewModelScope.launch {
            petRepository.deleteMedication(medication)
        }
    }

    fun toggleMedicationSlot(
        medication: MedicationEntity,
        slot: String,
        isoDate: String = MedicationPlannerHelper.todayIsoDate()
    ) {
        val updated = MedicationPlannerHelper.toggleMedicationSlot(medication, slot, isoDate)
        viewModelScope.launch {
            petRepository.updateMedication(updated)
        }
    }

    fun exportPetPassportPdf(targetUri: Uri) {
        val pet = _selectedPet.value ?: return
        viewModelScope.launch {
            val german = isGerman()
            val freshEntries = petRepository.getHealthEntries(pet.id).first()
            val result = backupManager.exportPetPassportPdf(targetUri, pet, freshEntries)
            result.onSuccess {
                _operationIsError.value = false
                _operationMessage.value = if (german) {
                    "PDF-Tierpass für „${pet.name}“ gespeichert."
                } else {
                    "PDF pet passport saved for \"${pet.name}\"."
                }
            }.onFailure { err ->
                _operationIsError.value = true
                _operationMessage.value = err.message ?: if (german) {
                    "PDF konnte nicht erstellt werden."
                } else {
                    "Could not create PDF."
                }
            }
        }
    }

    fun clearAllPersonalData() {
        viewModelScope.launch {
            val german = isGerman()
            val allEntries = petRepository.getAllEntriesOnce()
            allEntries.forEach { HealthReminderScheduler.cancelReminder(appContext, it.id) }
            petRepository.clearAllPersonalData()
            withContext(Dispatchers.IO) {
                appContext.filesDir.resolve("photo_scans").deleteRecursively()
                appContext.cacheDir.resolve("exports").deleteRecursively()
                petPhotoStore.clearAll()
                HeroBannerStore(appContext).clearAll()
                LocalModelManager(appContext).removeImportedModel()
                VisionSettingsStore(appContext).clearAll()
                PrivacyPreferences(appContext).clearAll()
                themeStore.clear()
                vetStore.clear()
                backupMetaStore.clear()
            }
            inspectBackupJob?.cancel()
            _lastBackupTimestampMillis.value = 0L
            _lastBackupFormat.value = ""
            _pendingBackupImport.value = null
            clearNearbyResults()
            clearWalkWeather(clearSavedQuery = true)
            refreshPrivacySettings()
            _vetContact.value = VetContact()
            _themeMode.value = AppThemeMode.SYSTEM
            _selectedPet.value = null
            tierpassScanRequestId++
            tierpassScanJob?.cancel()
            tierpassScanJob = null
            _tierpassScanState.value = TierpassScanUiState.Idle
            _openVetEditorRequest.value = false
            _photoVersion.value += 1
            _operationMessage.value = null
            _backupIsError.value = false
            _backupMessage.value = if (german) {
                "Alle lokalen Daten wurden gelöscht."
            } else {
                "All local data has been deleted."
            }
            _dataResetCount.value += 1
        }
    }
}
