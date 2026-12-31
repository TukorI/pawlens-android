package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.privacy.AppLanguageStore
import com.example.model.PetSpecies
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawScreenHeader
import com.example.ui.components.PawSegmentedTabs
import com.example.ui.components.PawSpeciesTag
import com.example.ui.viewmodel.EncyclopediaViewModel

@Composable
fun EncyclopediaScreen(
    viewModel: EncyclopediaViewModel,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {}
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val breedSearchQuery by viewModel.breedSearchQuery.collectAsStateWithLifecycle()
    val speciesFilter by viewModel.speciesFilter.collectAsStateWithLifecycle()
    val selectedArticle by viewModel.selectedArticle.collectAsStateWithLifecycle()
    val selectedBreed by viewModel.selectedBreed.collectAsStateWithLifecycle()
    val liveSearchResult by viewModel.liveSearchResult.collectAsStateWithLifecycle()
    val isSearchingLive by viewModel.isSearchingLive.collectAsStateWithLifecycle()
    val liveSearchNoResult by viewModel.liveSearchNoResult.collectAsStateWithLifecycle()
    val qaMessages by viewModel.qaMessages.collectAsStateWithLifecycle()
    val isAnswering by viewModel.isAnswering.collectAsStateWithLifecycle()
    val isLiveSearchEnabled by viewModel.isLiveSearchEnabled.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)

    LaunchedEffect(Unit) {
        viewModel.refreshPrivacySettings()
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Signale, 1 = Rassen, 2 = Ratgeber
    var questionInput by remember { mutableStateOf("") }

    selectedArticle?.let { article ->
        ArticleDetailView(
            article = article,
            onBack = { viewModel.selectArticle(null) },
            modifier = modifier
        )
        return
    }

    selectedBreed?.let { breed ->
        BreedDetailView(
            breed = breed,
            isLiveSearchEnabled = isLiveSearchEnabled,
            isSearchingLive = isSearchingLive,
            liveSearchResult = liveSearchResult,
            liveSearchNoResult = liveSearchNoResult,
            onBack = { viewModel.selectBreed(null) },
            onFetchWikipedia = { viewModel.performLiveSearch(it) },
            onOpenSettings = onOpenSettings,
            modifier = modifier
        )
        return
    }

    val articles = remember(searchQuery, speciesFilter, isGerman) {
        viewModel.getFilteredArticles()
    }
    val breeds = remember(breedSearchQuery, speciesFilter, isGerman) {
        viewModel.getFilteredBreeds()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("encyclopedia_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp)
    ) {
        item {
            PawScreenHeader(
                eyebrow = if (isGerman) "WISSENSDATENBANK" else "KNOWLEDGE BASE",
                title = stringResource(R.string.encyclopedia_title),
                subtitle = stringResource(R.string.encyclopedia_subtitle)
            )

            Spacer(modifier = Modifier.height(14.dp))

            PawSegmentedTabs(
                tabs = listOf(
                    stringResource(R.string.encyclopedia_tab_signals),
                    stringResource(R.string.encyclopedia_tab_breeds),
                    stringResource(R.string.encyclopedia_tab_guide)
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OnlineServicesStatusStrip(
                isEnabled = isLiveSearchEnabled,
                onOpenSettings = onOpenSettings
            )

            Spacer(modifier = Modifier.height(14.dp))
        }

        if (selectedTab == 0) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    },
                    placeholder = { Text(stringResource(R.string.encyclopedia_search_articles_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                SpeciesFilterChipsRow(
                    speciesFilter = speciesFilter,
                    onSelectSpecies = { viewModel.setSpeciesFilter(it) }
                )

                Spacer(modifier = Modifier.height(14.dp))
            }

            if (articles.isEmpty()) {
                item(key = "empty_articles") {
                    PawHairlineCard(cornerRadius = 14.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isGerman) "Keine passenden Artikel gefunden" else "No matching articles found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isGerman) {
                                    "Für „$searchQuery“ gibt es im aktuellen Tierart-Filter keine Treffer."
                                } else {
                                    "No results for \"$searchQuery\" under the current species filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    viewModel.setSearchQuery("")
                                    viewModel.setSpeciesFilter(null)
                                }
                            ) {
                                Text(if (isGerman) "Filter zurücksetzen" else "Reset filter")
                            }
                        }
                    }
                }
            }
            items(articles, key = { it.id }) { article ->
                PawHairlineCard(
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { viewModel.selectArticle(article) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PawEyebrow(text = article.category, color = MaterialTheme.colorScheme.primary)
                            PawSpeciesTag(species = article.species.name)
                        }
                        Text(
                            text = article.titleGerman,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = article.subtitleGerman,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        } else if (selectedTab == 1) {
            item {
                OutlinedTextField(
                    value = breedSearchQuery,
                    onValueChange = { viewModel.setBreedSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (breedSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setBreedSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    },
                    placeholder = { Text(stringResource(R.string.encyclopedia_search_breeds_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                SpeciesFilterChipsRow(
                    speciesFilter = speciesFilter,
                    onSelectSpecies = { viewModel.setSpeciesFilter(it) }
                )

                Spacer(modifier = Modifier.height(14.dp))
            }

            if (breeds.isEmpty()) {
                item(key = "empty_breeds") {
                    PawHairlineCard(cornerRadius = 14.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isGerman) "Keine passende Rasse gefunden" else "No matching breed found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isGerman) {
                                    "Für „$breedSearchQuery“ gibt es im aktuellen Filter keinen Treffer. Versuche es mit „Alle“ oder einem anderen Namen."
                                } else {
                                    "No match for \"$breedSearchQuery\" in the current filter. Try \"All\" or another breed name."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    viewModel.setBreedSearchQuery("")
                                    viewModel.setSpeciesFilter(null)
                                }
                            ) {
                                Text(if (isGerman) "Filter zurücksetzen" else "Reset filter")
                            }
                        }
                    }
                }
            }
            items(breeds, key = { it.id }) { breed ->
                PawHairlineCard(
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { viewModel.selectBreed(breed) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PawSpeciesTag(species = breed.species.name)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = breed.originCountry,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = breed.nameGerman,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        PawEyebrow(text = breed.category, color = MaterialTheme.colorScheme.primary)

                        Text(
                            text = breed.temperamentDescription,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "${if (isGerman) "Besonderheit" else "Note"}: ${breed.typicalBodyLanguageQuirks}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        } else {
            item {
                PawHairlineCard(
                    cornerRadius = 16.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isGerman) "Verhaltens- & Gesundheitsratgeber" else "Behavior & Health Guide",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isGerman) {
                                "Stelle Fragen zu Körpersprache, Verhalten, Ernährung (z. B. Zitrone, Schokolade, Reis) oder Notfällen. Der Ratgeber liefert sofort fundierte tierärztliche und ethologische Antworten."
                            } else {
                                "Ask questions about body language, behavior, nutrition (e.g. lemon, chocolate, rice) or emergencies. The guide provides evidence-based veterinary and ethological answers."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                PawEyebrow(text = if (isGerman) "HÄUFIG GESTELLTE FRAGEN" else "FREQUENTLY ASKED QUESTIONS")
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val faqPrompts = if (isGerman) {
                        listOf(
                            "Darf mein Hund Zitrone fressen?",
                            "Warum leckt mein Hund die Pfoten?",
                            "Wie gewöhne ich die Katze an die Box?",
                            "Was tun bei Angst vor Gewitter?",
                            "Was hilft bei Durchfall (Morosche Suppe)?",
                            "Warum schnurren Katzen wirklich?"
                        )
                    } else {
                        listOf(
                            "Can my dog eat lemon?",
                            "Why does my dog lick its paws?",
                            "How do I get my cat used to the carrier?",
                            "What to do for thunderstorm anxiety?",
                            "What helps with diarrhea (Moro carrot soup)?",
                            "Why do cats really purr?"
                        )
                    }
                    faqPrompts.forEach { suggestion ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.askQuestion(suggestion)
                                }
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))

                PawEyebrow(text = if (isGerman) "BERATUNGSDIALOG" else "CONSULTATION")
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(qaMessages, key = { it.id }) { msg ->
                val isUser = msg.sender == "USER"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 14.dp,
                            topEnd = 14.dp,
                            bottomStart = if (isUser) 14.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 14.dp
                        ),
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (isAnswering) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.encyclopedia_qa_loading),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
                val submitQuestion = {
                    if (questionInput.isNotBlank()) {
                        val text = questionInput
                        questionInput = ""
                        viewModel.askQuestion(text)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        placeholder = { Text(stringResource(R.string.encyclopedia_qa_placeholder)) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitQuestion() })
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = submitQuestion,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.action_send),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeciesFilterChipsRow(
    speciesFilter: PetSpecies?,
    onSelectSpecies: (PetSpecies?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = speciesFilter == null,
            onClick = { onSelectSpecies(null) },
            label = { Text(stringResource(R.string.filter_all), maxLines = 1) },
            leadingIcon = if (speciesFilter == null) {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            } else null
        )
        FilterChip(
            selected = speciesFilter == PetSpecies.DOG,
            onClick = {
                onSelectSpecies(if (speciesFilter == PetSpecies.DOG) null else PetSpecies.DOG)
            },
            label = { Text(stringResource(R.string.species_dogs_chip), maxLines = 1) },
            leadingIcon = if (speciesFilter == PetSpecies.DOG) {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            } else null
        )
        FilterChip(
            selected = speciesFilter == PetSpecies.CAT,
            onClick = {
                onSelectSpecies(if (speciesFilter == PetSpecies.CAT) null else PetSpecies.CAT)
            },
            label = { Text(stringResource(R.string.species_cats_chip), maxLines = 1) },
            leadingIcon = if (speciesFilter == PetSpecies.CAT) {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            } else null
        )
    }
}
