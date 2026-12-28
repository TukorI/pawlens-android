package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.breed.BreedDatabase
import com.example.data.breed.BreedInfo
import com.example.data.encyclopedia.EncyclopediaArticle
import com.example.data.encyclopedia.PetEncyclopedia
import com.example.data.network.OpenSearchResult
import com.example.data.network.OpenSearchService
import com.example.data.privacy.PrivacyPreferences
import com.example.model.PetSpecies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QaMessage(
    val sender: String, // "USER" or "AI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class EncyclopediaViewModel(
    private val aiRepository: AiRepository,
    private val openSearchService: OpenSearchService = OpenSearchService(),
    context: Context
) : ViewModel() {

    private val privacyPreferences = PrivacyPreferences(context)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _breedSearchQuery = MutableStateFlow("")
    val breedSearchQuery: StateFlow<String> = _breedSearchQuery.asStateFlow()

    private val _speciesFilter = MutableStateFlow<PetSpecies?>(null)
    val speciesFilter: StateFlow<PetSpecies?> = _speciesFilter.asStateFlow()

    private val _selectedArticle = MutableStateFlow<EncyclopediaArticle?>(null)
    val selectedArticle: StateFlow<EncyclopediaArticle?> = _selectedArticle.asStateFlow()

    private val _selectedBreed = MutableStateFlow<BreedInfo?>(null)
    val selectedBreed: StateFlow<BreedInfo?> = _selectedBreed.asStateFlow()

    private val _liveSearchResult = MutableStateFlow<OpenSearchResult?>(null)
    val liveSearchResult: StateFlow<OpenSearchResult?> = _liveSearchResult.asStateFlow()

    private val _isSearchingLive = MutableStateFlow(false)
    val isSearchingLive: StateFlow<Boolean> = _isSearchingLive.asStateFlow()

    private val _qaMessages = MutableStateFlow<List<QaMessage>>(
        listOf(
            QaMessage(
                sender = "AI",
                text = "Hallo! Ich bin dein PawLens Tier-Ratgeber mit freier Wissens-Anbindung (DuckDuckGo & Wikipedia). Du kannst mich alles über Rassen, Verhaltensweisen, Gesundheit oder Ernährung fragen."
            )
        )
    )
    val qaMessages: StateFlow<List<QaMessage>> = _qaMessages.asStateFlow()

    private val _isAnswering = MutableStateFlow(false)
    val isAnswering: StateFlow<Boolean> = _isAnswering.asStateFlow()

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setBreedSearchQuery(q: String) {
        _breedSearchQuery.value = q
    }

    fun setSpeciesFilter(species: PetSpecies?) {
        _speciesFilter.value = species
    }

    fun selectArticle(article: EncyclopediaArticle?) {
        _selectedArticle.value = article
    }

    fun selectBreed(breed: BreedInfo?) {
        _selectedBreed.value = breed
        if (breed != null) {
            // Automatically fetch live Wikipedia summary if connected
            performLiveSearch(breed.wikipediaTitle)
        }
    }

    fun getFilteredArticles(): List<EncyclopediaArticle> {
        return PetEncyclopedia.searchArticles(_searchQuery.value, _speciesFilter.value)
    }

    fun getFilteredBreeds(): List<BreedInfo> {
        return BreedDatabase.searchBreeds(_breedSearchQuery.value, _speciesFilter.value)
    }

    fun performLiveSearch(query: String) {
        if (query.isBlank()) return
        if (!privacyPreferences.liveSearchEnabled) {
            _liveSearchResult.value = null
            _isSearchingLive.value = false
            return
        }
        viewModelScope.launch {
            _isSearchingLive.value = true
            try {
                val res = openSearchService.searchLiveInfo(query)
                _liveSearchResult.value = res
            } finally {
                _isSearchingLive.value = false
            }
        }
    }

    fun askQuestion(query: String) {
        if (query.isBlank()) return
        val userMsg = QaMessage(sender = "USER", text = query)
        _qaMessages.value = _qaMessages.value + userMsg

        viewModelScope.launch {
            _isAnswering.value = true
            try {
                val liveResult = if (privacyPreferences.liveSearchEnabled) {
                    openSearchService.searchDuckDuckGo(query) ?: openSearchService.searchWikipedia(query)
                } else {
                    null
                }

                val localAnswer = aiRepository.askPetAdvice(
                    species = _speciesFilter.value ?: PetSpecies.DOG,
                    query = query
                )

                val combinedText = if (liveResult != null && liveResult.summaryGerman.isNotBlank()) {
                    "$localAnswer\n\n🌐 Freies Webwissen (${liveResult.sourceName}):\n\"${liveResult.summaryGerman}\""
                } else {
                    localAnswer
                }

                _qaMessages.value = _qaMessages.value + QaMessage(sender = "AI", text = combinedText)
            } finally {
                _isAnswering.value = false
            }
        }
    }
}
