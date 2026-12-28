package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.PetSpecies
import com.example.model.ToxicFoodItem
import com.example.model.ToxicityLevel
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawScreenHeader
import com.example.ui.components.PawSegmentedTabs
import com.example.ui.components.PawSpeciesTag
import com.example.ui.theme.LocalPawSemanticColors
import com.example.ui.viewmodel.FoodNutritionViewModel
import java.util.Locale

@Composable
fun FoodNutritionScreen(
    viewModel: FoodNutritionViewModel,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val speciesFilter by viewModel.speciesFilter.collectAsStateWithLifecycle()
    val calcSpecies by viewModel.calcSpecies.collectAsStateWithLifecycle()
    val calcWeightKg by viewModel.calcWeightKg.collectAsStateWithLifecycle()
    val calcActivityFactor by viewModel.calcActivityFactor.collectAsStateWithLifecycle()
    val lifeStageFactor by viewModel.lifeStageFactor.collectAsStateWithLifecycle()
    val semanticColors = LocalPawSemanticColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Gift-Prüfer, 1 = Futterrechner

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("food_nutrition_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp)
    ) {
        item {
            PawScreenHeader(
                eyebrow = "NAHRUNG & SICHERHEIT",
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

            Spacer(modifier = Modifier.height(16.dp))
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

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = speciesFilter == null,
                        onClick = { viewModel.setSpeciesFilter(null) },
                        label = { Text(stringResource(R.string.filter_all), maxLines = 1) }
                    )
                    FilterChip(
                        selected = speciesFilter == PetSpecies.DOG,
                        onClick = { viewModel.setSpeciesFilter(PetSpecies.DOG) },
                        label = { Text(stringResource(R.string.species_dog_chip), maxLines = 1) }
                    )
                    FilterChip(
                        selected = speciesFilter == PetSpecies.CAT,
                        onClick = { viewModel.setSpeciesFilter(PetSpecies.CAT) },
                        label = { Text(stringResource(R.string.species_cat_chip), maxLines = 1) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            val items = viewModel.getFilteredFoodItems()
            if (items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Kein Lebensmittel gefunden für '$searchQuery'.\nIm Zweifel bitte vor der Fütterung den Tierarzt fragen!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                items(items, key = { it.id }) { item ->
                    FoodCard(item = item)
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        } else {
            item {
                val result = remember(calcSpecies, calcWeightKg, calcActivityFactor, lifeStageFactor) {
                    viewModel.getNutritionCalculation()
                }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PawHairlineCard(cornerRadius = 16.dp) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            PawEyebrow(text = "FEDIAF-BEDARFSRECHNER")
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.food_calc_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.food_calc_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = calcSpecies == PetSpecies.DOG,
                                    onClick = { viewModel.setCalcSpecies(PetSpecies.DOG) },
                                    label = { Text(stringResource(R.string.species_dog_chip)) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = calcSpecies == PetSpecies.CAT,
                                    onClick = { viewModel.setCalcSpecies(PetSpecies.CAT) },
                                    label = { Text(stringResource(R.string.species_cat_chip)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val maxWeight = if (calcSpecies == PetSpecies.DOG) 60f else 12f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.food_calc_weight_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${String.format(Locale.GERMANY, "%.1f", calcWeightKg)} kg",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = calcWeightKg.toFloat().coerceIn(1f, maxWeight),
                                onValueChange = { raw ->
                                    val snapped = kotlin.math.round(raw * 2.0) / 2.0
                                    viewModel.setCalcWeight(snapped.coerceIn(1.0, maxWeight.toDouble()))
                                },
                                valueRange = 1f..maxWeight,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = stringResource(R.string.food_calc_lifestage),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val stages = listOf(
                                    "Wachstum" to 1.2,
                                    "Erwachsen" to 1.0,
                                    "Senior" to 0.9
                                )
                                stages.forEach { (label, factor) ->
                                    FilterChip(
                                        selected = kotlin.math.abs(lifeStageFactor - factor) < 0.05,
                                        onClick = { viewModel.setLifeStageFactor(factor) },
                                        label = { Text(label, maxLines = 1) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = stringResource(R.string.food_calc_activity),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            val activities = if (calcSpecies == PetSpecies.DOG) {
                                listOf(
                                    "Kastriert / Senior (Faktor 1.2)" to 1.2,
                                    "Normal aktiv (Faktor 1.6)" to 1.6,
                                    "Sport- / Arbeitshund (Faktor 2.0)" to 2.0
                                )
                            } else {
                                listOf(
                                    "Wohnungskatze kastriert (1.2)" to 1.2,
                                    "Freigänger aktiv (1.4)" to 1.4,
                                    "Seniorkatze ruhig (1.1)" to 1.1
                                )
                            }

                            activities.forEach { (label, factor) ->
                                val isSelected = kotlin.math.abs(calcActivityFactor - factor) < 0.05
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { viewModel.setCalcActivity(factor) }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Calculation Results Hairline Card
                    PawHairlineCard(
                        modifier = Modifier.testTag("nutrition_result_card"),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        cornerRadius = 16.dp
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            PawEyebrow(text = "ENERGIEBEDARF")
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.food_calc_result_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${result.totalDailyKcal} kcal / Tag",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Ruhebedarf (RER): ${result.rerKcal} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.food_wet_title),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "~${result.wetFoodGrams} g",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stringResource(R.string.food_wet_unit),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                VerticalDivider(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 14.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.food_dry_title),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "~${result.dryFoodGrams} g",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stringResource(R.string.food_dry_unit),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodCard(item: ToxicFoodItem) {
    var expanded by remember { mutableStateOf(false) }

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
                            text = item.level.labelDe,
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
                        text = "Gefahrenstoff: ${item.toxicAgent}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Symptome: ${item.symptoms}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PawCalloutStrip(
                        accentColor = levelBar,
                        containerColor = levelBg,
                        title = "Handlungsempfehlung",
                        body = item.emergencyAdvice
                    )
                    if (item.safeServingTip != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        PawCalloutStrip(
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            title = "Zubereitungs-Hinweis",
                            body = item.safeServingTip
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Medizinischer Hinweis: Kein Ersatz für einen Tierarzt. ${item.sourceLabel}; ${item.lastReviewed}; ${item.reviewStatus}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
