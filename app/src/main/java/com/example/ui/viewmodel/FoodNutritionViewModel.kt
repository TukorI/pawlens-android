package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.food.ToxicFoodDatabase
import com.example.model.PetSpecies
import com.example.model.ToxicFoodItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FoodNutritionViewModel : ViewModel() {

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

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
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
