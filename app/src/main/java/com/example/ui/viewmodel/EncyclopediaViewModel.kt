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
import kotlinx.coroutines.Job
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

    private val _liveSearchNoResult = MutableStateFlow(false)
    val liveSearchNoResult: StateFlow<Boolean> = _liveSearchNoResult.asStateFlow()

    private val _isLiveSearchEnabled = MutableStateFlow(privacyPreferences.liveSearchEnabled)
    val isLiveSearchEnabled: StateFlow<Boolean> = _isLiveSearchEnabled.asStateFlow()

    private val _qaMessages = MutableStateFlow<List<QaMessage>>(
        listOf(
            QaMessage(
                sender = "AI",
                text = "Hallo! Ich beantworte Fragen zu Hunden und Katzen – offline aus der App und auf Wunsch zusätzlich über Wikipedia und DuckDuckGo."
            )
        )
    )
    val qaMessages: StateFlow<List<QaMessage>> = _qaMessages.asStateFlow()

    private val _isAnswering = MutableStateFlow(false)
    val isAnswering: StateFlow<Boolean> = _isAnswering.asStateFlow()

    private var liveSearchJob: Job? = null

    fun refreshPrivacySettings() {
        val enabled = privacyPreferences.liveSearchEnabled
        _isLiveSearchEnabled.value = enabled
        if (!enabled) {
            liveSearchJob?.cancel()
            liveSearchJob = null
            _liveSearchResult.value = null
            _liveSearchNoResult.value = false
            _isSearchingLive.value = false
        }
    }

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
        liveSearchJob?.cancel()
        liveSearchJob = null
        _isSearchingLive.value = false
        _selectedBreed.value = breed
        _liveSearchResult.value = null
        _liveSearchNoResult.value = false
        refreshPrivacySettings()
        if (breed != null && _isLiveSearchEnabled.value) {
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
        refreshPrivacySettings()
        if (!_isLiveSearchEnabled.value) {
            _liveSearchResult.value = null
            _isSearchingLive.value = false
            return
        }
        liveSearchJob?.cancel()
        liveSearchJob = viewModelScope.launch {
            _isSearchingLive.value = true
            _liveSearchNoResult.value = false
            try {
                val res = openSearchService.searchLiveInfo(query)
                _liveSearchResult.value = res
                _liveSearchNoResult.value = res == null
            } finally {
                _isSearchingLive.value = false
            }
        }
    }

    private var activeQaRequests = 0

    fun askQuestion(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        refreshPrivacySettings()
        val speciesSnapshot = _speciesFilter.value ?: PetSpecies.DOG
        val liveEnabledSnapshot = _isLiveSearchEnabled.value
        val userMsg = QaMessage(sender = "USER", text = trimmed)
        _qaMessages.value = _qaMessages.value + userMsg

        activeQaRequests++
        _isAnswering.value = true
        viewModelScope.launch {
            try {
                val liveResult = if (liveEnabledSnapshot) {
                    openSearchService.searchDuckDuckGo(trimmed) ?: openSearchService.searchWikipedia(trimmed)
                } else {
                    null
                }

                val localAnswer = aiRepository.askPetAdvice(
                    species = speciesSnapshot,
                    query = trimmed
                )

                val combinedText = if (liveResult != null && liveResult.summaryGerman.isNotBlank()) {
                    "$localAnswer\n\nFreies Webwissen (${liveResult.sourceName}):\n„${liveResult.summaryGerman}“"
                } else {
                    localAnswer
                }

                _qaMessages.value = _qaMessages.value + QaMessage(sender = "AI", text = combinedText)
            } finally {
                activeQaRequests = (activeQaRequests - 1).coerceAtLeast(0)
                _isAnswering.value = activeQaRequests > 0
            }
        }
    }
}
