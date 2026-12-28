package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.food.ToxicFoodDatabase
import com.example.data.local.CustomFoodEntity
import com.example.data.local.FoodDao
import com.example.data.network.OpenSearchResult
import com.example.data.network.OpenSearchService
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

class FoodNutritionViewModel(
    private val foodDao: FoodDao? = null,
    private val openSearchService: OpenSearchService = OpenSearchService()
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _speciesFilter = MutableStateFlow<PetSpecies?>(null)
    val speciesFilter: StateFlow<PetSpecies?> = _speciesFilter.asStateFlow()

    private val _calcSpecies = MutableStateFlow(PetSpecies.DOG)
    val calcSpecies: StateFlow<PetSpecies> = _calcSpecies.asStateFlow()

    private val _calcWeightKg = MutableStateFlow(15.0)
    val calcWeightKg: StateFlow<Double> = _calcWeightKg.asStateFlow()

    private val _calcActivityFactor = MutableStateFlow(1.6) // 1.2 to 2.0
    val calcActivityFactor: StateFlow<Double> = _calcActivityFactor.asStateFlow()

    private val _lifeStageFactor = MutableStateFlow(1.0)
    val lifeStageFactor: StateFlow<Double> = _lifeStageFactor.asStateFlow()

    private val _wikiResult = MutableStateFlow<OpenSearchResult?>(null)
    val wikiResult: StateFlow<OpenSearchResult?> = _wikiResult.asStateFlow()

    private val _isWikiSearching = MutableStateFlow(false)
    val isWikiSearching: StateFlow<Boolean> = _isWikiSearching.asStateFlow()

    private val _activeWikiQuery = MutableStateFlow<String?>(null)
    val activeWikiQuery: StateFlow<String?> = _activeWikiQuery.asStateFlow()

    private var wikiSearchJob: Job? = null

    val customFoods: StateFlow<List<CustomFoodEntity>> = foodDao?.getAllCustomFoods()?.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    ) ?: flowOf<List<CustomFoodEntity>>(emptyList()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addCustomFood(name: String, species: String, kcalPer100g: Double, foodType: String, notes: String) {
        if (foodDao == null || name.isBlank() || kcalPer100g <= 0) return
        viewModelScope.launch {
            foodDao.insertCustomFood(
                CustomFoodEntity(
                    name = name.trim(),
                    species = species,
                    kcalPer100g = kcalPer100g.coerceIn(10.0, 1000.0),
                    foodType = foodType,
                    notes = notes.trim()
                )
            )
        }
    }

    fun deleteCustomFood(food: CustomFoodEntity) {
        if (foodDao == null) return
        viewModelScope.launch {
            foodDao.deleteCustomFood(food)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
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
    }

    fun setCalcWeight(weight: Double) {
        if (weight.isFinite() && weight > 0.0) {
            _calcWeightKg.value = weight.coerceIn(0.5, 100.0)
        }
    }

    fun setCalcActivity(factor: Double) {
        if (factor.isFinite()) {
            _calcActivityFactor.value = factor.coerceIn(1.0, 2.4)
        }
    }

    fun setLifeStageFactor(factor: Double) {
        if (factor.isFinite()) {
            _lifeStageFactor.value = factor.coerceIn(0.8, 1.2)
        }
    }

    fun fetchOnlineKnowledge(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        _activeWikiQuery.value = trimmed
        wikiSearchJob?.cancel()
        wikiSearchJob = viewModelScope.launch {
            _isWikiSearching.value = true
            try {
                val res = openSearchService.searchWikipedia(trimmed) ?: openSearchService.searchDuckDuckGo(trimmed)
                _wikiResult.value = res
            } finally {
                _isWikiSearching.value = false
            }
        }
    }

    fun clearOnlineKnowledge() {
        wikiSearchJob?.cancel()
        _wikiResult.value = null
        _activeWikiQuery.value = null
        _isWikiSearching.value = false
    }

    fun getFilteredFoodItems(): List<ToxicFoodItem> {
        val query = _searchQuery.value.trim()
        val directHits = ToxicFoodDatabase.search(query, _speciesFilter.value)
        if (directHits.isEmpty() && query.isNotEmpty()) {
            return listOf(ToxicFoodDatabase.evaluateFoodQuery(query, _speciesFilter.value))
        }
        return directHits
    }

    fun getNutritionCalculation(): ToxicFoodDatabase.CalorieRequirement {
        return ToxicFoodDatabase.calculateDailyNutrition(
            species = _calcSpecies.value,
            weightKg = _calcWeightKg.value,
            activityFactor = (_calcActivityFactor.value * _lifeStageFactor.value).coerceIn(1.0, 2.4)
        )
    }
}
