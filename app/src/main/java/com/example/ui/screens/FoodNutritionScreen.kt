package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.example.R
import com.example.data.network.OpenSearchResult
import com.example.data.network.OpenSearchService
import com.example.data.privacy.AppLanguageStore
import com.example.model.PetSpecies
import com.example.model.ToxicFoodItem
import com.example.model.ToxicityLevel
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawScreenHeader
import com.example.ui.components.PawSegmentedTabs
import com.example.ui.components.PawSpeciesTag
import com.example.ui.theme.LocalPawSemanticColors
import com.example.ui.viewmodel.FoodNutritionViewModel

@Composable
fun FoodNutritionScreen(
    viewModel: FoodNutritionViewModel,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {}
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val speciesFilter by viewModel.speciesFilter.collectAsStateWithLifecycle()
    val wikiResult by viewModel.wikiResult.collectAsStateWithLifecycle()
    val isWikiSearching by viewModel.isWikiSearching.collectAsStateWithLifecycle()
    val wikiNoResult by viewModel.wikiNoResult.collectAsStateWithLifecycle()
    val activeWikiQuery by viewModel.activeWikiQuery.collectAsStateWithLifecycle()
    val isLiveSearchEnabled by viewModel.isLiveSearchEnabled.collectAsStateWithLifecycle()
    val petProfiles by viewModel.petProfiles.collectAsStateWithLifecycle()
    val effectiveSpecies = remember(speciesFilter, petProfiles) {
        viewModel.resolveEffectiveSpecies(petProfiles)
    }
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val semanticColors = LocalPawSemanticColors.current

    LaunchedEffect(Unit) {
        viewModel.refreshPrivacySettings()
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Gift-Prüfer, 1 = Futterrechner
    val filteredFoodItems = remember(searchQuery, speciesFilter, isGerman) {
        viewModel.getFilteredFoodItems()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("food_nutrition_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp)
    ) {
        item {
            PawScreenHeader(
                eyebrow = if (isGerman) "NAHRUNG & SICHERHEIT" else "NUTRITION & SAFETY",
                title = stringResource(R.string.food_title),
                subtitle = stringResource(R.string.food_subtitle)
            )

            Spacer(modifier = Modifier.height(14.dp))

            PawSegmentedTabs(
                tabs = listOf(
                    stringResource(R.string.food_tab_checker),
                    stringResource(R.string.food_tab_calculator)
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
                PawCalloutStrip(
                    accentColor = semanticColors.statusDangerBar,
                    containerColor = semanticColors.statusDangerContainer,
                    title = stringResource(R.string.food_emergency_title),
                    body = stringResource(R.string.food_emergency_body),
                    footer = stringResource(R.string.food_disclaimer)
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("food_search_input"),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    },
                    placeholder = { Text(stringResource(R.string.food_search_hint)) },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = speciesFilter == null,
                        onClick = { viewModel.setSpeciesFilter(null) },
                        label = { Text(stringResource(R.string.filter_all), maxLines = 1) },
                        leadingIcon = if (speciesFilter == null) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = speciesFilter == PetSpecies.DOG,
                        onClick = {
                            viewModel.setSpeciesFilter(if (speciesFilter == PetSpecies.DOG) null else PetSpecies.DOG)
                        },
                        label = { Text(stringResource(R.string.species_dog_chip), maxLines = 1) },
                        leadingIcon = if (speciesFilter == PetSpecies.DOG) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = speciesFilter == PetSpecies.CAT,
                        onClick = {
                            viewModel.setSpeciesFilter(if (speciesFilter == PetSpecies.CAT) null else PetSpecies.CAT)
                        },
                        label = { Text(stringResource(R.string.species_cat_chip), maxLines = 1) },
                        leadingIcon = if (speciesFilter == PetSpecies.CAT) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val quickTerms = if (isGerman) {
                        listOf("Schokolade", "Zitrone", "Zwiebeln", "Xylit", "Trauben", "Kaffee", "Pizza", "Reis")
                    } else {
                        listOf("Chocolate", "Lemon", "Onions", "Xylitol", "Grapes", "Coffee", "Pizza", "Rice")
                    }
                    quickTerms.forEach { term ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setSearchQuery(term) }
                        ) {
                            Text(
                                text = term,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Show online lookup panel at the top when explicitly triggered from a card while search is empty
            val effectiveWikiQuery = activeWikiQuery ?: searchQuery.trim().takeIf { it.isNotEmpty() }
            val pinnedWikiQuery = activeWikiQuery
            if (pinnedWikiQuery != null && searchQuery.isBlank()) {
                item(key = "wiki_top_card") {
                    OnlineFoodKnowledgeCard(
                        searchQuery = pinnedWikiQuery,
                        effectiveSpecies = effectiveSpecies,
                        isLiveSearchEnabled = isLiveSearchEnabled,
                        wikiResult = wikiResult,
                        isSearching = isWikiSearching,
                        noResult = wikiNoResult,
                        onFetch = { viewModel.fetchOnlineKnowledge(pinnedWikiQuery) },
                        onOpenSettings = onOpenSettings,
                        onDismiss = { viewModel.clearOnlineKnowledge() }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (filteredFoodItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isGerman) {
                                "Kein lokales Lebensmittel gefunden für „$searchQuery“.\nNutze unten die DuckDuckGo-Suche oder frage im Zweifel den Tierarzt!"
                            } else {
                                "No local food match for “$searchQuery”.\nUse DuckDuckGo search below or ask your veterinarian when in doubt!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                items(filteredFoodItems, key = { it.id }) { item ->
                    FoodCard(
                        item = item,
                        effectiveSpecies = effectiveSpecies,
                        preferredSearchTerm = searchQuery.trim().takeIf { it.isNotEmpty() },
                        forceExpanded = searchQuery.isNotBlank() && filteredFoodItems.size == 1,
                        isLiveSearchEnabled = isLiveSearchEnabled,
                        onFetchWiki = { viewModel.fetchOnlineKnowledge(it) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            if (effectiveWikiQuery != null && searchQuery.isNotBlank()) {
                item(key = "wiki_bottom_card") {
                    Spacer(modifier = Modifier.height(6.dp))
                    OnlineFoodKnowledgeCard(
                        searchQuery = effectiveWikiQuery,
                        effectiveSpecies = effectiveSpecies,
                        isLiveSearchEnabled = isLiveSearchEnabled,
                        wikiResult = wikiResult,
                        isSearching = isWikiSearching,
                        noResult = wikiNoResult,
                        onFetch = { viewModel.fetchOnlineKnowledge(effectiveWikiQuery) },
                        onOpenSettings = onOpenSettings,
                        onDismiss = if (wikiResult != null || wikiNoResult) {
                            { viewModel.clearOnlineKnowledge() }
                        } else null
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        } else {
            item(key = "food_calculator_section") {
                FoodCalculatorSection(
                    viewModel = viewModel,
                    onOpenSettings = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun FoodCard(
    item: ToxicFoodItem,
    effectiveSpecies: PetSpecies?,
    preferredSearchTerm: String? = null,
    forceExpanded: Boolean = false,
    isLiveSearchEnabled: Boolean = false,
    onFetchWiki: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val noBrowserMessage = stringResource(R.string.error_no_browser)
    var expanded by remember(item.id, forceExpanded) { mutableStateOf(forceExpanded) }
    var browserError by remember(item.id) { mutableStateOf<String?>(null) }

    val semanticColors = LocalPawSemanticColors.current
    val levelBg = when (item.level) {
        ToxicityLevel.TOXIC -> semanticColors.statusDangerContainer
        ToxicityLevel.CAUTION -> semanticColors.statusWarningContainer
        ToxicityLevel.SAFE -> semanticColors.statusSafeContainer
    }
    val levelBar = when (item.level) {
        ToxicityLevel.TOXIC -> semanticColors.statusDangerBar
        ToxicityLevel.CAUTION -> semanticColors.statusWarningBar
        ToxicityLevel.SAFE -> semanticColors.statusSafeBar
    }
    val levelColor = when (item.level) {
        ToxicityLevel.TOXIC -> semanticColors.statusOnDangerContainer
        ToxicityLevel.CAUTION -> semanticColors.statusOnWarningContainer
        ToxicityLevel.SAFE -> semanticColors.statusOnSafeContainer
    }

    PawHairlineCard(
        cornerRadius = 14.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PawSpeciesTag(species = item.appliesTo?.name)
                    Text(
                        text = item.nameGerman,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = levelBg,
                    border = BorderStroke(1.dp, levelColor.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (item.level) {
                                ToxicityLevel.TOXIC, ToxicityLevel.CAUTION -> Icons.Default.Warning
                                ToxicityLevel.SAFE -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            tint = levelColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.level.label(isGerman),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = levelColor
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isGerman) "Gefahrenstoff: ${item.toxicAgent}" else "Agent: ${item.toxicAgent}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isGerman) "Symptome & Vergiftungsbild: ${item.symptoms}" else "Symptoms & effects: ${item.symptoms}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PawCalloutStrip(
                        accentColor = levelBar,
                        containerColor = levelBg,
                        title = if (isGerman) "Tierärztliche Handlungsempfehlung" else "Veterinary recommendation",
                        body = item.emergencyAdvice
                    )
                    if (item.safeServingTip != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        PawCalloutStrip(
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            title = if (isGerman) "Zubereitung & sichere Portionsgröße" else "Preparation & safe serving",
                            body = item.safeServingTip
                        )
                    }
                    val cleanTerm = remember(item.nameGerman) {
                        item.nameGerman
                            .substringBefore('(')
                            .substringBefore('&')
                            .substringBefore(',')
                            .trim()
                    }
                    val ddgTerm = preferredSearchTerm?.takeIf { it.length >= 2 } ?: cleanTerm
                    val cardSpecies = effectiveSpecies ?: item.appliesTo
                    val ddgLabel = speciesDuckDuckGoLabel(cardSpecies, isGerman)
                    val ddgUrl = remember(ddgTerm, cardSpecies, isGerman) {
                        OpenSearchService.buildDuckDuckGoPetSearchUrl(ddgTerm, cardSpecies, isGerman)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (ddgUrl != null) {
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ddgUrl)))
                                }.isSuccess
                                browserError = if (opened) null else noBrowserMessage
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = ddgLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (browserError != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = browserError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    if (isLiveSearchEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedButton(
                            onClick = { onFetchWiki(cleanTerm) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isGerman) "Zutat allgemein nachschlagen (Wikipedia)" else "Look up ingredient on Wikipedia",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.food_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

@Composable
internal fun OnlineServicesStatusStrip(
    isEnabled: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalPawSemanticColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isEnabled) semanticColors.statusSafeContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            1.dp,
            if (isEnabled) semanticColors.statusSafeBar.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenSettings)
            .testTag("online_services_status_strip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = null,
                tint = if (isEnabled) semanticColors.statusOnSafeContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(
                    if (isEnabled) R.string.online_services_on_banner else R.string.online_services_off_banner
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (isEnabled) semanticColors.statusOnSafeContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun speciesDuckDuckGoLabel(species: PetSpecies?, isGerman: Boolean): String = if (isGerman) {
    when (species) {
        PetSpecies.DOG -> "DuckDuckGo-Suche (Hund)"
        PetSpecies.CAT -> "DuckDuckGo-Suche (Katze)"
        null -> "Bei DuckDuckGo suchen"
    }
} else {
    when (species) {
        PetSpecies.DOG -> "DuckDuckGo Search (Dog)"
        PetSpecies.CAT -> "DuckDuckGo Search (Cat)"
        null -> "Search on DuckDuckGo"
    }
}

@Composable
private fun OnlineFoodKnowledgeCard(
    searchQuery: String,
    effectiveSpecies: PetSpecies?,
    isLiveSearchEnabled: Boolean,
    wikiResult: OpenSearchResult?,
    isSearching: Boolean,
    noResult: Boolean,
    onFetch: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onDismiss: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val noBrowserMessage = stringResource(R.string.error_no_browser)
    var browserError by remember(searchQuery) { mutableStateOf<String?>(null) }
    val ddgQueryText = remember(searchQuery, effectiveSpecies, isGerman) {
        OpenSearchService.buildDuckDuckGoFoodQuery(searchQuery, effectiveSpecies, isGerman)
    }
    val ddgUrl = remember(searchQuery, effectiveSpecies, isGerman) {
        OpenSearchService.buildDuckDuckGoPetSearchUrl(searchQuery, effectiveSpecies, isGerman)
    }
    val ddgButtonLabel = speciesDuckDuckGoLabel(effectiveSpecies, isGerman)

    PawHairlineCard(
        cornerRadius = 16.dp,
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (wikiResult != null) {
                            if (isGerman) "Allgemeine Info (Wikipedia)" else "General info (Wikipedia)"
                        } else {
                            if (isGerman) "Online nachschlagen" else "Look up online"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onDismiss != null) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.action_clear),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (ddgUrl != null && wikiResult == null) {
                Text(
                    text = if (isGerman) "Suche im Browser: „$ddgQueryText“" else "Browser search: “$ddgQueryText”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ddgUrl)))
                        }.isSuccess
                        browserError = if (opened) null else noBrowserMessage
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("duckduckgo_pet_search_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ddgButtonLabel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isLiveSearchEnabled) {
                Text(
                    text = stringResource(R.string.encyclopedia_live_search_disabled_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.action_open_settings),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (isSearching) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isGerman) "Lade allgemeine Infos zu „$searchQuery“…" else "Loading general info for “$searchQuery”…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (wikiResult != null) {
                Text(
                    text = wikiResult.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val imageUrl = wikiResult.imageUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                if (imageUrl != null) {
                    val imageRequest = remember(imageUrl, context) {
                        ImageRequest.Builder(context)
                            .data(imageUrl)
                            .setHeader("User-Agent", OpenSearchService.USER_AGENT)
                            .crossfade(true)
                            .build()
                    }
                    SubcomposeAsyncImage(
                        model = imageRequest,
                        contentDescription = wikiResult.title,
                        contentScale = ContentScale.Crop,
                        loading = {},
                        error = {},
                        success = {
                            SubcomposeAsyncImageContent(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 160.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    )
                }

                Text(
                    text = wikiResult.summaryGerman,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = if (isGerman) {
                        "Hinweis: Wikipedia beschreibt nur die Zutat allgemein – nicht, ob sie für dein Tier verträglich ist. Für echte Tier-Ratgeber nutze die DuckDuckGo-Suche."
                    } else {
                        "Note: Wikipedia only describes the ingredient in general — not whether it is safe for pets. Use DuckDuckGo search for pet-specific guidance."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (ddgUrl != null) {
                    Button(
                        onClick = {
                            val opened = runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ddgUrl)))
                            }.isSuccess
                            browserError = if (opened) null else noBrowserMessage
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("duckduckgo_pet_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ddgButtonLabel,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGerman) "Quelle: ${wikiResult.sourceName}" else "Source: ${wikiResult.sourceName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val safeWebUrl = wikiResult.webUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                    if (safeWebUrl != null) {
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeWebUrl)))
                                }.isSuccess
                                browserError = if (opened) null else noBrowserMessage
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isGerman) "Artikel öffnen" else "Open article",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (noResult) {
                Text(
                    text = if (isGerman) {
                        "Kein Wikipedia-Eintrag für „$searchQuery“ gefunden (oder offline). Nutze oben die DuckDuckGo-Suche für tierbezogene Treffer."
                    } else {
                        "No Wikipedia entry found for “$searchQuery” (or offline). Use DuckDuckGo search above for pet-specific results."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onFetch,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isGerman) "Wikipedia erneut prüfen" else "Retry Wikipedia",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onFetch,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGerman) "Zutat allgemein bei Wikipedia laden" else "Load general info on Wikipedia",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (browserError != null) {
                Text(
                    text = browserError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
