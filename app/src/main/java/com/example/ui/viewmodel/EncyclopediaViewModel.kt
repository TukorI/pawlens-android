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
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.PrivacyPreferences
import com.example.model.PetSpecies
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QaMessage(
    val id: Long = 0L,
    val sender: String, // "USER" or "AI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class EncyclopediaViewModel(
    private val aiRepository: AiRepository,
    private val openSearchService: OpenSearchService = OpenSearchService(),
    context: Context
) : ViewModel() {

    private val appContext = context.applicationContext
    private val privacyPreferences = PrivacyPreferences(appContext)
    private var nextMessageId = 1L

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

    private val _qaMessages = MutableStateFlow<List<QaMessage>>(initialGreetingMessages())
    val qaMessages: StateFlow<List<QaMessage>> = _qaMessages.asStateFlow()

    private val _isAnswering = MutableStateFlow(false)
    val isAnswering: StateFlow<Boolean> = _isAnswering.asStateFlow()

    private var liveSearchJob: Job? = null
    private var liveSearchRequestId: Int = 0

    private fun initialGreetingMessages(): List<QaMessage> = listOf(
        QaMessage(
            id = nextMessageId++,
            sender = "AI",
            text = if (AppLanguageStore.isGerman(appContext)) {
                "Hallo! Ich beantworte Fragen zu Verhalten, Gesundheit und Giftstoffen bei Hunden und Katzen – 100 % offline aus dem lokalen Ratgeber. Für Wikipedia & DuckDuckGo nutze einfach die Online-Suche im Tab „Signale“ oder bei den Rassen."
            } else {
                "Hello! I answer questions about dog and cat behavior, health, and toxic foods – 100% offline from the built-in guide. For Wikipedia & DuckDuckGo lookups, use the online search in the Signals tab or on breed pages."
            }
        )
    )

    fun refreshLanguage() {
        val isGerman = AppLanguageStore.isGerman(appContext)
        val current = _qaMessages.value
        if (current.size == 1 && current.first().sender == "AI") {
            _qaMessages.value = initialGreetingMessages()
        }
        _selectedArticle.value?.let { selected ->
            PetEncyclopedia.articles.firstOrNull { it.id == selected.id }?.let { raw ->
                _selectedArticle.value = PetEncyclopedia.localize(raw, isGerman)
            }
        }
        _selectedBreed.value?.let { selected ->
            BreedDatabase.breeds.firstOrNull { it.id == selected.id }?.let { raw ->
                _selectedBreed.value = BreedDatabase.localize(raw, isGerman)
            }
        }
    }

    fun refreshPrivacySettings() {
        val enabled = privacyPreferences.liveSearchEnabled
        _isLiveSearchEnabled.value = enabled
        if (!enabled) {
            liveSearchRequestId++
            liveSearchJob?.cancel()
            liveSearchJob = null
            _liveSearchResult.value = null
            _liveSearchNoResult.value = false
            _isSearchingLive.value = false
        }
    }

    fun resetAfterDataClear() {
        liveSearchRequestId++
        liveSearchJob?.cancel()
        liveSearchJob = null
        qaSessionGeneration++
        activeQaRequests = 0
        _isAnswering.value = false
        _searchQuery.value = ""
        _breedSearchQuery.value = ""
        _speciesFilter.value = null
        _selectedArticle.value = null
        _selectedBreed.value = null
        _liveSearchResult.value = null
        _liveSearchNoResult.value = false
        _isSearchingLive.value = false
        _qaMessages.value = initialGreetingMessages()
        refreshPrivacySettings()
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
        liveSearchRequestId++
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
        return PetEncyclopedia.searchArticles(
            query = _searchQuery.value,
            species = _speciesFilter.value,
            isGerman = AppLanguageStore.isGerman(appContext)
        )
    }

    fun getFilteredBreeds(): List<BreedInfo> {
        return BreedDatabase.searchBreeds(
            query = _breedSearchQuery.value,
            species = _speciesFilter.value,
            isGerman = AppLanguageStore.isGerman(appContext)
        )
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
        val requestId = ++liveSearchRequestId
        liveSearchJob = viewModelScope.launch {
            _isSearchingLive.value = true
            _liveSearchNoResult.value = false
            try {
                val res = openSearchService.searchLiveInfo(query, isGerman = AppLanguageStore.isGerman(appContext))
                if (liveSearchRequestId != requestId) return@launch
                _liveSearchResult.value = res
                _liveSearchNoResult.value = res == null
            } finally {
                if (liveSearchRequestId == requestId) {
                    _isSearchingLive.value = false
                }
            }
        }
    }

    private var activeQaRequests = 0
    private var qaSessionGeneration = 0

    fun askQuestion(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val generation = qaSessionGeneration
        val speciesSnapshot = _speciesFilter.value ?: inferSpeciesFromQuery(trimmed)
        val userMsg = QaMessage(id = nextMessageId++, sender = "USER", text = trimmed)
        _qaMessages.value = _qaMessages.value + userMsg

        activeQaRequests++
        _isAnswering.value = true
        viewModelScope.launch {
            try {
                val localAnswer = aiRepository.askPetAdvice(
                    species = speciesSnapshot,
                    query = trimmed,
                    isGerman = AppLanguageStore.isGerman(appContext)
                )
                if (qaSessionGeneration != generation) return@launch
                _qaMessages.value = _qaMessages.value + QaMessage(
                    id = nextMessageId++,
                    sender = "AI",
                    text = localAnswer
                )
            } finally {
                if (qaSessionGeneration == generation) {
                    activeQaRequests = (activeQaRequests - 1).coerceAtLeast(0)
                    _isAnswering.value = activeQaRequests > 0
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        aiRepository.close()
    }

    companion object {
        internal fun inferSpeciesFromQuery(query: String): PetSpecies {
            val lower = query.lowercase()
            val tokens = Regex("[a-zäöüß]+").findAll(lower).map { it.value }.toSet()
            val mentionsCat = tokens.any {
                it in setOf("katze", "katzen", "kater", "kitten", "kätzchen", "kaetzchen", "cat", "cats", "feline", "kitty")
            } || lower.contains("katzenklo") || lower.contains("litter box") || lower.contains("schnurr") || lower.contains("purr")
            val mentionsDog = tokens.any {
                it in setOf("hund", "hunde", "hündin", "huendin", "welpe", "welpen", "dog", "dogs", "puppy", "canine")
            }
            return if (mentionsCat && !mentionsDog) PetSpecies.CAT else PetSpecies.DOG
        }
    }
}
