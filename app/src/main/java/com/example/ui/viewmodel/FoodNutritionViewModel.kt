package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.food.BrandFoodItem
import com.example.data.food.PetFoodCatalog
import com.example.data.food.PetFoodCatalogEnglishData
import com.example.data.food.ToxicFoodDatabase
import com.example.data.local.CustomFoodEntity
import com.example.data.local.FoodDao
import com.example.data.local.PetProfileEntity
import com.example.data.network.OpenPetFoodFactsService
import com.example.data.network.OpenPetFoodProduct
import com.example.data.network.OpenSearchResult
import com.example.data.network.OpenSearchService
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.PrivacyPreferences
import com.example.data.repository.PetRepository
import com.example.model.PetSpecies
import com.example.model.ToxicFoodItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SelectedFoodPortion(
    val id: String,
    val title: String,
    val foodType: String,
    val kcalPer100g: Double,
    val sourceLabel: String,
    val species: String? = null
)

class FoodNutritionViewModel(
    private val foodDao: FoodDao? = null,
    private val petRepository: PetRepository? = null,
    private val openSearchService: OpenSearchService = OpenSearchService(),
    private val openPetFoodFactsService: OpenPetFoodFactsService = OpenPetFoodFactsService(),
    context: Context? = null
) : ViewModel() {

    private val appContext: Context? = context?.applicationContext
    private val privacyPreferences: PrivacyPreferences? = appContext?.let { PrivacyPreferences(it) }

    private fun isGerman(): Boolean = appContext?.let { AppLanguageStore.isGerman(it) }
        ?: AppLanguageStore.isGerman(null)

    private var lastIsGerman: Boolean = isGerman()

    fun refreshLanguage() {
        val currentIsGerman = isGerman()
        if (currentIsGerman != lastIsGerman) {
            lastIsGerman = currentIsGerman
            _opffStatusMessage.value = null
            _selectedFood.value?.let { selected ->
                if (selected.id.startsWith("brand_")) {
                    val brandId = selected.id.removePrefix("brand_")
                    val catalogItem = PetFoodCatalog.items.firstOrNull { it.id == brandId }
                    if (catalogItem != null) {
                        _selectedFood.value = selected.copy(
                            title = catalogItem.displayName,
                            foodType = PetFoodCatalogEnglishData.localizeFoodType(catalogItem.foodType, currentIsGerman),
                            sourceLabel = if (currentIsGerman) "Markenkatalog" else "Brand catalog"
                        )
                    }
                } else {
                    val updatedSource = when (selected.sourceLabel) {
                        "Mein Futter", "My food" -> if (currentIsGerman) "Mein Futter" else "My food"
                        "Markenkatalog", "Brand catalog" -> if (currentIsGerman) "Markenkatalog" else "Brand catalog"
                        else -> selected.sourceLabel
                    }
                    val updatedFoodType = PetFoodCatalogEnglishData.localizeFoodType(selected.foodType, currentIsGerman)
                    if (updatedSource != selected.sourceLabel || updatedFoodType != selected.foodType) {
                        _selectedFood.value = selected.copy(
                            foodType = updatedFoodType,
                            sourceLabel = updatedSource
                        )
                    }
                }
            }
        }
    }

    private val _isLiveSearchEnabled = MutableStateFlow(privacyPreferences?.liveSearchEnabled ?: false)
    val isLiveSearchEnabled: StateFlow<Boolean> = _isLiveSearchEnabled.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _speciesFilter = MutableStateFlow<PetSpecies?>(null)
    val speciesFilter: StateFlow<PetSpecies?> = _speciesFilter.asStateFlow()

    private val _calcSpecies = MutableStateFlow(PetSpecies.DOG)
    val calcSpecies: StateFlow<PetSpecies> = _calcSpecies.asStateFlow()

    private val _calcWeightKg = MutableStateFlow(15.0)
    val calcWeightKg: StateFlow<Double> = _calcWeightKg.asStateFlow()

    private val _calcActivityFactor = MutableStateFlow(1.6)
    val calcActivityFactor: StateFlow<Double> = _calcActivityFactor.asStateFlow()

    private val _lifeStageFactor = MutableStateFlow(1.0)
    val lifeStageFactor: StateFlow<Double> = _lifeStageFactor.asStateFlow()

    private val _mealsPerDay = MutableStateFlow(2)
    val mealsPerDay: StateFlow<Int> = _mealsPerDay.asStateFlow()

    private val _selectedFood = MutableStateFlow<SelectedFoodPortion?>(null)
    val selectedFood: StateFlow<SelectedFoodPortion?> = _selectedFood.asStateFlow()

    private val _brandSearchQuery = MutableStateFlow("")
    val brandSearchQuery: StateFlow<String> = _brandSearchQuery.asStateFlow()

    private val _brandTypeFilter = MutableStateFlow<String?>(null)
    val brandTypeFilter: StateFlow<String?> = _brandTypeFilter.asStateFlow()

    private val _wikiResult = MutableStateFlow<OpenSearchResult?>(null)
    val wikiResult: StateFlow<OpenSearchResult?> = _wikiResult.asStateFlow()

    private val _isWikiSearching = MutableStateFlow(false)
    val isWikiSearching: StateFlow<Boolean> = _isWikiSearching.asStateFlow()

    private val _wikiNoResult = MutableStateFlow(false)
    val wikiNoResult: StateFlow<Boolean> = _wikiNoResult.asStateFlow()

    private val _activeWikiQuery = MutableStateFlow<String?>(null)
    val activeWikiQuery: StateFlow<String?> = _activeWikiQuery.asStateFlow()

    private val _opffResults = MutableStateFlow<List<OpenPetFoodProduct>>(emptyList())
    val opffResults: StateFlow<List<OpenPetFoodProduct>> = _opffResults.asStateFlow()

    private val _isOpffSearching = MutableStateFlow(false)
    val isOpffSearching: StateFlow<Boolean> = _isOpffSearching.asStateFlow()

    private val _opffStatusMessage = MutableStateFlow<String?>(null)
    val opffStatusMessage: StateFlow<String?> = _opffStatusMessage.asStateFlow()

    private var wikiSearchJob: Job? = null
    private var wikiSearchRequestId: Int = 0
    private var opffSearchJob: Job? = null
    private var opffSearchRequestId: Int = 0

    val customFoods: StateFlow<List<CustomFoodEntity>> = foodDao?.getAllCustomFoods()?.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    ) ?: flowOf<List<CustomFoodEntity>>(emptyList()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val petProfiles: StateFlow<List<PetProfileEntity>> = petRepository?.allProfiles?.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    ) ?: flowOf<List<PetProfileEntity>>(emptyList()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addCustomFood(name: String, species: String, kcalPer100g: Double, foodType: String, notes: String) {
        if (foodDao == null || name.isBlank() || !kcalPer100g.isFinite() || kcalPer100g <= 0.0) return
        val clampedKcal = kcalPer100g.coerceIn(10.0, 1000.0)
        val cleanName = name.trim()
        val canonicalType = PetFoodCatalogEnglishData.normalizeFoodType(foodType)
        viewModelScope.launch {
            val insertedId = foodDao.insertCustomFood(
                CustomFoodEntity(
                    name = cleanName,
                    species = species,
                    kcalPer100g = clampedKcal,
                    foodType = canonicalType,
                    notes = notes.trim()
                )
            )
            _selectedFood.value = SelectedFoodPortion(
                id = "custom_$insertedId",
                title = cleanName,
                foodType = canonicalType,
                kcalPer100g = clampedKcal,
                sourceLabel = if (isGerman()) "Mein Futter" else "My food",
                species = species
            )
        }
    }

    fun deleteCustomFood(food: CustomFoodEntity) {
        if (foodDao == null) return
        viewModelScope.launch {
            foodDao.deleteCustomFood(food)
            if (_selectedFood.value?.id == "custom_${food.id}") {
                _selectedFood.value = null
            }
        }
    }

    fun selectBrandFood(item: BrandFoodItem) {
        _selectedFood.value = SelectedFoodPortion(
            id = "brand_${item.id}",
            title = item.displayName,
            foodType = item.foodType,
            kcalPer100g = item.kcalPer100g,
            sourceLabel = if (isGerman()) "Markenkatalog" else "Brand catalog",
            species = item.species.name
        )
    }

    fun selectCustomFood(food: CustomFoodEntity) {
        val canonicalType = PetFoodCatalogEnglishData.normalizeFoodType(food.foodType)
        _selectedFood.value = SelectedFoodPortion(
            id = "custom_${food.id}",
            title = food.name,
            foodType = canonicalType,
            kcalPer100g = food.kcalPer100g,
            sourceLabel = if (isGerman()) "Mein Futter" else "My food",
            species = food.species
        )
    }

    fun clearSelectedFood() {
        _selectedFood.value = null
    }

    fun setBrandSearchQuery(query: String) {
        _brandSearchQuery.value = query
    }

    fun setBrandTypeFilter(type: String?) {
        _brandTypeFilter.value = type
    }

    fun setMealsPerDay(meals: Int) {
        _mealsPerDay.value = meals.coerceIn(1, 4)
    }

    fun refreshPrivacySettings() {
        val enabled = privacyPreferences?.liveSearchEnabled ?: false
        _isLiveSearchEnabled.value = enabled
        if (!enabled) {
            clearOnlineKnowledge()
            clearOpffResults()
        }
    }

    fun resetAfterDataClear() {
        clearOnlineKnowledge()
        clearOpffResults()
        _searchQuery.value = ""
        _speciesFilter.value = null
        _brandSearchQuery.value = ""
        _brandTypeFilter.value = null
        _selectedFood.value = null
        _calcSpecies.value = PetSpecies.DOG
        _calcWeightKg.value = 15.0
        _calcActivityFactor.value = 1.6
        _lifeStageFactor.value = 1.0
        _mealsPerDay.value = 2
        refreshPrivacySettings()
    }

    fun applyPetProfile(pet: PetProfileEntity) {
        val targetSpecies = if (pet.species == "CAT") PetSpecies.CAT else PetSpecies.DOG
        _calcSpecies.value = targetSpecies
        _calcWeightKg.value = pet.weightKg.coerceIn(0.5, if (targetSpecies == PetSpecies.CAT) 15.0 else 100.0)
        _calcActivityFactor.value = if (targetSpecies == PetSpecies.CAT) 1.2 else 1.6
        _lifeStageFactor.value = 1.0
        clearMismatchedBrandSelection(targetSpecies)
    }

    private fun clearMismatchedBrandSelection(targetSpecies: PetSpecies) {
        val currentSelected = _selectedFood.value ?: return
        if (currentSelected.id.startsWith("brand_")) {
            val brandId = currentSelected.id.removePrefix("brand_")
            val brandItem = PetFoodCatalog.items.firstOrNull { it.id == brandId }
            if (brandItem != null && brandItem.species != targetSpecies) {
                _selectedFood.value = null
            }
        } else if (currentSelected.id.startsWith("custom_")) {
            val customId = currentSelected.id.removePrefix("custom_").toLongOrNull()
            val customSpecies = currentSelected.species
                ?: customId?.let { id -> customFoods.value.firstOrNull { it.id == id }?.species }
            if ((customSpecies == "DOG" || customSpecies == "CAT") && customSpecies != targetSpecies.name) {
                _selectedFood.value = null
            }
        }
    }

    fun getFilteredBrandFoods(): List<BrandFoodItem> {
        return PetFoodCatalog.search(
            query = _brandSearchQuery.value,
            species = _calcSpecies.value,
            foodType = _brandTypeFilter.value,
            isGerman = isGerman()
        )
    }

    fun searchOpenPetFoodFacts(query: String) {
        val german = isGerman()
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        if (privacyPreferences != null) {
            refreshPrivacySettings()
            if (!_isLiveSearchEnabled.value) {
                _opffStatusMessage.value = if (german) {
                    "Online-Dienste sind deaktiviert. Aktiviere sie in den Einstellungen, um Open Pet Food Facts abzufragen."
                } else {
                    "Online services are disabled. Enable them in Settings to search Open Pet Food Facts."
                }
                return
            }
        }
        opffSearchJob?.cancel()
        val requestId = ++opffSearchRequestId
        opffSearchJob = viewModelScope.launch {
            _isOpffSearching.value = true
            _opffStatusMessage.value = null
            try {
                val result = openPetFoodFactsService.searchProducts(trimmed, isGerman = german)
                if (opffSearchRequestId != requestId) return@launch
                result.onSuccess { list ->
                    _opffResults.value = list
                    _opffStatusMessage.value = if (list.isEmpty()) {
                        if (german) {
                            "Keine Einträge für „$trimmed“ bei Open Pet Food Facts gefunden. Tipp: Du kannst dein Futter direkt über „+ Eigenes Futter“ anlegen (auch aus Rohprotein & Rohfett)."
                        } else {
                            "No matches for \"$trimmed\" on Open Pet Food Facts. Tip: you can add your food directly via \"+ Custom food\" (including from crude protein & fat)."
                        }
                    } else {
                        if (german) {
                            "${list.size} Treffer aus Open Pet Food Facts geladen."
                        } else {
                            "Loaded ${list.size} results from Open Pet Food Facts."
                        }
                    }
                }.onFailure {
                    _opffResults.value = emptyList()
                    _opffStatusMessage.value = if (german) {
                        "Online-Abfrage fehlgeschlagen (keine Verbindung oder Zeitüberschreitung). Der Offline-Markenkatalog bleibt jederzeit nutzbar."
                    } else {
                        "Online lookup failed (no connection or timeout). The offline brand catalog remains available."
                    }
                }
            } finally {
                if (opffSearchRequestId == requestId) {
                    _isOpffSearching.value = false
                }
            }
        }
    }

    fun clearOpffResults() {
        opffSearchRequestId++
        opffSearchJob?.cancel()
        opffSearchJob = null
        _opffResults.value = emptyList()
        _opffStatusMessage.value = null
        _isOpffSearching.value = false
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        // Clear stale online result whenever the user edits the query to something else
        val active = _activeWikiQuery.value
        if (query.isBlank() || (active != null && !query.trim().equals(active, ignoreCase = true))) {
            clearOnlineKnowledge()
        }
    }

    fun setSpeciesFilter(species: PetSpecies?) {
        _speciesFilter.value = species
    }

    fun setCalcSpecies(species: PetSpecies) {
        _calcSpecies.value = species
        if (species == PetSpecies.CAT) {
            _calcWeightKg.value = 4.5
            _calcActivityFactor.value = 1.2
        } else {
            _calcWeightKg.value = 15.0
            _calcActivityFactor.value = 1.6
        }
        _lifeStageFactor.value = 1.0
        // Clear brand selection if species switched and selected brand belongs to the other species
        clearMismatchedBrandSelection(species)
    }

    fun setCalcWeight(weight: Double) {
        if (weight.isFinite() && weight > 0.0) {
            val maxWeight = if (_calcSpecies.value == PetSpecies.CAT) 15.0 else 100.0
            _calcWeightKg.value = weight.coerceIn(0.5, maxWeight)
        }
    }

    fun setCalcActivity(factor: Double) {
        if (factor.isFinite()) {
            _calcActivityFactor.value = factor.coerceIn(1.0, 2.4)
        }
    }

    fun setLifeStageFactor(factor: Double) {
        if (factor.isFinite()) {
            _lifeStageFactor.value = factor.coerceIn(0.8, 2.0)
        }
    }

    fun resolveEffectiveSpecies(profiles: List<PetProfileEntity> = petProfiles.value): PetSpecies? {
        _speciesFilter.value?.let { return it }
        val distinctSpecies = profiles
            .map { if (it.species == "CAT") PetSpecies.CAT else PetSpecies.DOG }
            .distinct()
        return distinctSpecies.singleOrNull()
    }

    fun fetchOnlineKnowledge(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        if (privacyPreferences != null) {
            refreshPrivacySettings()
            if (!_isLiveSearchEnabled.value) return
        }
        _activeWikiQuery.value = trimmed
        wikiSearchJob?.cancel()
        val requestId = ++wikiSearchRequestId
        wikiSearchJob = viewModelScope.launch {
            _isWikiSearching.value = true
            _wikiNoResult.value = false
            _wikiResult.value = null
            try {
                val res = openSearchService.searchWikipedia(trimmed, isGerman = isGerman())
                if (wikiSearchRequestId != requestId) return@launch
                _wikiResult.value = res
                _wikiNoResult.value = res == null
            } finally {
                if (wikiSearchRequestId == requestId) {
                    _isWikiSearching.value = false
                }
            }
        }
    }

    fun clearOnlineKnowledge() {
        wikiSearchRequestId++
        wikiSearchJob?.cancel()
        wikiSearchJob = null
        _wikiResult.value = null
        _activeWikiQuery.value = null
        _isWikiSearching.value = false
        _wikiNoResult.value = false
    }

    fun getFilteredFoodItems(): List<ToxicFoodItem> {
        val query = _searchQuery.value.trim()
        val german = isGerman()
        val directHits = ToxicFoodDatabase.search(query, _speciesFilter.value, isGerman = german)
        if (directHits.isEmpty() && query.isNotEmpty()) {
            return listOf(ToxicFoodDatabase.evaluateFoodQuery(query, _speciesFilter.value, isGerman = german))
        }
        return directHits
    }

    fun getEffectiveMerFactor(): Double {
        val stage = _lifeStageFactor.value
        return when {
            // FEDIAF growth uses a dedicated life-stage MER independent of adult activity/neutering.
            stage >= 1.8 -> if (_calcSpecies.value == PetSpecies.CAT) 2.5 else 2.0
            // Senior applies a moderate reduction while preventing MER from dropping below resting energy (RER).
            stage < 0.95 -> (_calcActivityFactor.value * stage).coerceIn(1.05, 3.0)
            else -> _calcActivityFactor.value.coerceIn(1.0, 3.0)
        }
    }

    fun getNutritionCalculation(): ToxicFoodDatabase.CalorieRequirement {
        return ToxicFoodDatabase.calculateDailyNutrition(
            species = _calcSpecies.value,
            weightKg = _calcWeightKg.value,
            activityFactor = getEffectiveMerFactor()
        )
    }
}
