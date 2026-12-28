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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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
    modifier: Modifier = Modifier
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

    LaunchedEffect(Unit) {
        viewModel.refreshPrivacySettings()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Signale, 1 = Rassen, 2 = Ratgeber
    var questionInput by remember { mutableStateOf("") }
    var liveSearchInput by remember { mutableStateOf("") }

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
            onBack = { viewModel.selectBreed(null) },
            onFetchWikipedia = { viewModel.performLiveSearch(it) },
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("encyclopedia_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp)
    ) {
        item {
            PawScreenHeader(
                eyebrow = "WISSENSDATENBANK",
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

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (selectedTab == 0) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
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

            val articles = viewModel.getFilteredArticles()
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

            val breeds = viewModel.getFilteredBreeds()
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
                            text = "Besonderheit: ${breed.typicalBodyLanguageQuirks}",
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
                    cornerRadius = 14.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.encyclopedia_live_search_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.encyclopedia_live_search_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!isLiveSearchEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.encyclopedia_live_search_disabled_notice),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = liveSearchInput,
                                onValueChange = { liveSearchInput = it },
                                placeholder = { Text(stringResource(R.string.encyclopedia_live_search_placeholder)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                enabled = isLiveSearchEnabled
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { viewModel.performLiveSearch(liveSearchInput) },
                                shape = RoundedCornerShape(10.dp),
                                enabled = isLiveSearchEnabled
                            ) {
                                Text(stringResource(R.string.action_search), maxLines = 1)
                            }
                        }

                        if (isSearchingLive) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    stringResource(R.string.encyclopedia_live_search_loading),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        if (liveSearchResult != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = liveSearchResult!!.title,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = liveSearchResult!!.summaryGerman,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Quelle: ${liveSearchResult!!.sourceName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        } else if (liveSearchNoResult && !isSearchingLive && isLiveSearchEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.encyclopedia_live_search_no_result),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                PawEyebrow(text = "RATGEBER-DIALOG")
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.encyclopedia_qa_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(qaMessages) { msg ->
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
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (questionInput.isNotBlank()) {
                                val text = questionInput
                                questionInput = ""
                                viewModel.askQuestion(text)
                            }
                        },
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
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FilterChip(
            selected = speciesFilter == null,
            onClick = { onSelectSpecies(null) },
            label = { Text(stringResource(R.string.filter_all), maxLines = 1) }
        )
        FilterChip(
            selected = speciesFilter == PetSpecies.DOG,
            onClick = { onSelectSpecies(PetSpecies.DOG) },
            label = { Text(stringResource(R.string.species_dogs_chip), maxLines = 1) }
        )
        FilterChip(
            selected = speciesFilter == PetSpecies.CAT,
            onClick = { onSelectSpecies(PetSpecies.CAT) },
            label = { Text(stringResource(R.string.species_cats_chip), maxLines = 1) }
        )
    }
}
