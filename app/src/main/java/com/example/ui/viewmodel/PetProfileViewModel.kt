package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ai.LocalModelManager
import com.example.data.ai.VisionSettingsStore
import com.example.data.backup.DataBackupManager
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppThemeMode
import com.example.data.privacy.HeroBannerStore
import com.example.data.privacy.PetPhotoStore
import com.example.data.privacy.PrivacyPreferences
import com.example.data.privacy.ThemePreferenceStore
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import com.example.data.pro.LicenseInvalidReason
import com.example.data.pro.LicenseVerificationResult
import com.example.data.pro.ProAccessManager
import com.example.data.pro.ProAccessState
import com.example.data.pro.ProFeatureReason
import com.example.data.reminders.HealthReminderScheduler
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class PetProfileViewModel(
    private val petRepository: PetRepository,
    private val context: Context,
    private val proAccessManager: ProAccessManager = ProAccessManager(context)
) : ViewModel() {

    private val vetStore = VetContactStore(context)
    private val petPhotoStore = PetPhotoStore(context)
    private val themeStore = ThemePreferenceStore(context)
    private val backupManager = DataBackupManager(context, petRepository)

    val proState: StateFlow<ProAccessState> = proAccessManager.state
    val proPromptReason: StateFlow<ProFeatureReason?> = proAccessManager.promptReason

    private val _proActivationFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
    val proActivationFeedback: StateFlow<Pair<Boolean, String>?> = _proActivationFeedback.asStateFlow()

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

    fun clearOperationMessage() {
        _operationMessage.value = null
    }

    fun clearBackupMessage() {
        _backupMessage.value = null
    }

    fun openProPrompt(reason: ProFeatureReason) {
        _proActivationFeedback.value = null
        proAccessManager.requestProPrompt(reason)
    }

    fun dismissProPrompt() {
        _proActivationFeedback.value = null
        proAccessManager.dismissProPrompt()
    }

    fun clearProActivationFeedback() {
        _proActivationFeedback.value = null
    }

    fun activateProLicenseKey(rawKey: String) {
        when (val result = proAccessManager.activateLicenseKey(rawKey)) {
            is LicenseVerificationResult.Valid -> {
                _proActivationFeedback.value = false to context.getString(R.string.pro_key_activated_feedback, result.label)
            }
            is LicenseVerificationResult.Invalid -> {
                val msgRes = when (result.reason) {
                    LicenseInvalidReason.EMPTY -> R.string.pro_key_error_empty
                    LicenseInvalidReason.MALFORMED,
                    LicenseInvalidReason.INVALID_PAYLOAD -> R.string.pro_key_error_malformed
                    LicenseInvalidReason.KEY_NOT_CONFIGURED -> R.string.pro_key_error_not_configured
                    LicenseInvalidReason.INVALID_SIGNATURE -> R.string.pro_key_error_signature
                }
                _proActivationFeedback.value = true to context.getString(msgRes)
            }
        }
    }

    fun removeProLicenseKey() {
        proAccessManager.removeLicenseKey()
        _proActivationFeedback.value = false to context.getString(R.string.pro_key_removed_feedback)
    }

    fun setDebugProEnabled(enabled: Boolean) {
        proAccessManager.setDebugProEnabled(enabled)
    }

    fun resetWeeklyPhotoScans() {
        proAccessManager.resetWeeklyScanQuota()
    }

    fun canCreatePetProfile(existingCount: Int = profiles.value.size): Boolean =
        proAccessManager.canCreatePetProfile(existingCount)

    fun canAddHealthEntry(existingCount: Int = petHealthEntries.value.size): Boolean =
        proAccessManager.canAddHealthEntry(existingCount)

    fun selectPet(pet: PetProfileEntity) {
        _selectedPet.value = pet
    }

    fun saveVetContact(contact: VetContact) {
        vetStore.save(contact)
        _vetContact.value = vetStore.load()
        _operationIsError.value = false
        _operationMessage.value = "Tierarztkontakt gespeichert."
    }

    fun savePetPhoto(petId: Long, sourceUri: Uri) {
        viewModelScope.launch {
            val result = petPhotoStore.savePhoto(petId, sourceUri)
            result.onSuccess {
                _photoVersion.value += 1
                _operationIsError.value = false
                _operationMessage.value = "Tierfoto lokal gespeichert."
            }.onFailure { err ->
                _operationIsError.value = true
                _operationMessage.value = err.message ?: "Das Tierfoto konnte nicht gespeichert werden."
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
            _operationMessage.value = "Tierfoto entfernt."
        }
    }

    fun saveProfile(profile: PetProfileEntity) {
        viewModelScope.launch {
            if (profile.id == 0L) {
                val existingCount = petRepository.allProfiles.first().size
                if (!proAccessManager.canCreatePetProfile(existingCount)) {
                    proAccessManager.requestProPrompt(ProFeatureReason.UNLIMITED_PETS)
                    return@launch
                }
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
            val petEntries = petRepository.getHealthEntries(profile.id).first()
            petEntries.forEach { HealthReminderScheduler.cancelReminder(context, it.id) }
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
            val existingCount = petRepository.getHealthEntries(entry.petId).first().size
            if (!proAccessManager.canAddHealthEntry(existingCount)) {
                proAccessManager.requestProPrompt(ProFeatureReason.UNLIMITED_HEALTH_ENTRIES)
                return@launch
            }
            val newId = petRepository.saveHealthEntry(entry)
            val petName = _selectedPet.value?.name ?: "Dein Tier"
            if (entry.nextDueDate != null) {
                HealthReminderScheduler.scheduleReminder(
                    context = context,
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
            petRepository.updateHealthEntry(entry)
            HealthReminderScheduler.cancelReminder(context, entry.id)
            val petName = _selectedPet.value?.name ?: "Dein Tier"
            if (entry.nextDueDate != null) {
                HealthReminderScheduler.scheduleReminder(
                    context = context,
                    entryId = entry.id,
                    petName = petName,
                    title = entry.title,
                    dueDateMillis = entry.nextDueDate
                )
            }
        }
    }

    fun deleteHealthEntry(entry: HealthEntryEntity) {
        viewModelScope.launch {
            HealthReminderScheduler.cancelReminder(context, entry.id)
            petRepository.deleteHealthEntry(entry)
        }
    }

    fun exportJsonBackup(targetUri: Uri) {
        if (!proAccessManager.canUseJsonBackup()) {
            proAccessManager.requestProPrompt(ProFeatureReason.JSON_BACKUP)
            return
        }
        viewModelScope.launch {
            val result = backupManager.exportJsonBackup(targetUri)
            result.onSuccess { summary ->
                _backupIsError.value = false
                _backupMessage.value = "Backup exportiert (${summary.profileCount} Profile, ${summary.healthEntryCount} Einträge, ${summary.scanCount} Scans)."
            }.onFailure { err ->
                _backupIsError.value = true
                _backupMessage.value = err.message ?: "Backup konnte nicht exportiert werden."
            }
        }
    }

    fun importJsonBackup(sourceUri: Uri) {
        if (!proAccessManager.canUseJsonBackup()) {
            proAccessManager.requestProPrompt(ProFeatureReason.JSON_BACKUP)
            return
        }
        viewModelScope.launch {
            val result = backupManager.importJsonBackup(sourceUri)
            result.onSuccess { summary ->
                _vetContact.value = vetStore.load()
                _backupIsError.value = false
                _backupMessage.value = "Backup importiert (${summary.profileCount} Profile, ${summary.healthEntryCount} Einträge, ${summary.scanCount} Scans)."
            }.onFailure { err ->
                _backupIsError.value = true
                _backupMessage.value = err.message ?: "Backup konnte nicht importiert werden."
            }
        }
    }

    fun exportPetPassportPdf(targetUri: Uri) {
        if (!proAccessManager.canExportPdf()) {
            proAccessManager.requestProPrompt(ProFeatureReason.PDF_EXPORT)
            return
        }
        val pet = _selectedPet.value ?: return
        viewModelScope.launch {
            val freshEntries = petRepository.getHealthEntries(pet.id).first()
            val result = backupManager.exportPetPassportPdf(targetUri, pet, freshEntries)
            result.onSuccess {
                _operationIsError.value = false
                _operationMessage.value = "PDF-Tierpass für „${pet.name}“ gespeichert."
            }.onFailure { err ->
                _operationIsError.value = true
                _operationMessage.value = err.message ?: "PDF konnte nicht erstellt werden."
            }
        }
    }

    fun clearAllPersonalData() {
        viewModelScope.launch {
            val allEntries = petRepository.getAllEntriesOnce()
            allEntries.forEach { HealthReminderScheduler.cancelReminder(context, it.id) }
            petRepository.clearAllPersonalData()
            withContext(Dispatchers.IO) {
                context.filesDir.resolve("photo_scans").deleteRecursively()
                petPhotoStore.clearAll()
                HeroBannerStore(context).clearAll()
                LocalModelManager(context).removeImportedModel()
                VisionSettingsStore(context).clearAll()
                PrivacyPreferences(context).liveSearchEnabled = false
                themeStore.clear()
                vetStore.clear()
            }
            proAccessManager.clearAll()
            _proActivationFeedback.value = null
            _vetContact.value = VetContact()
            _themeMode.value = AppThemeMode.SYSTEM
            _selectedPet.value = null
            _photoVersion.value += 1
            _operationMessage.value = null
            _backupIsError.value = false
            _backupMessage.value = "Alle lokalen Daten wurden gelöscht."
            _dataResetCount.value += 1
        }
    }
}
