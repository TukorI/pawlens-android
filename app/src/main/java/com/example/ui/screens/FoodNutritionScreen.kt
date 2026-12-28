package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.PetSpecies
import com.example.model.ToxicFoodItem
import com.example.model.ToxicityLevel
import com.example.ui.viewmodel.FoodNutritionViewModel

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

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Gift-Prüfer, 1 = Futter-Rechner

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("food_nutrition_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp)
    ) {
        // Top Header
        item {
            Text(
                text = "Giftstoff-Prüfer & Ernährung",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Sofort-Check: Was dürfen Hunde und Katzen fressen und wie viel?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Gift- & Snack-Prüfer", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Fastfood, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Portions-Rechner", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (selectedTab == 0) {
            // Emergency Quick Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Emergency,
                            contentDescription = null,
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Akuter Vergiftungs-Verdacht?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC62828)
                            )
                            Text(
                                text = "Tier niemals eigenmächtig zum Erbrechen bringen! Verpackung/Reste sichern und sofort den Tierarzt anrufen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF424242)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Hinweis: Die Werte sind eine allgemeine Orientierung. Krankheitszustände, Gewichtszunahme/-verlust, Trächtigkeit, Kastration und das konkrete Futterkcal-Werk erfordern eine individuelle tierärztliche Anpassung.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Search Bar & Filter Chips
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
                                Icon(Icons.Default.Clear, contentDescription = "Löschen")
                            }
                        }
                    },
                    placeholder = { Text("Zutat suchen (z.B. Schokolade, Xylit, Karotte)") },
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
                        label = { Text("Alle Tiere") }
                    )
                    FilterChip(
                        selected = speciesFilter == PetSpecies.DOG,
                        onClick = { viewModel.setSpeciesFilter(PetSpecies.DOG) },
                        label = { Text("🐕 Hund") }
                    )
                    FilterChip(
                        selected = speciesFilter == PetSpecies.CAT,
                        onClick = { viewModel.setSpeciesFilter(PetSpecies.CAT) },
                        label = { Text("🐈 Katze") }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Food Items List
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
            // TAB 1: Veterinary Nutrition & Calorie Calculator
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "FEDIAF Bedarfsrechner",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Wissenschaftliche Formel basierend auf dem Ruheenergiebedarf (RER = 70 × kg^0,75)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Species switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = calcSpecies == PetSpecies.DOG,
                                    onClick = { viewModel.setCalcSpecies(PetSpecies.DOG) },
                                    label = { Text("🐕 Hund") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = calcSpecies == PetSpecies.CAT,
                                    onClick = { viewModel.setCalcSpecies(PetSpecies.CAT) },
                                    label = { Text("🐈 Katze") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Weight slider
                            val maxWeight = if (calcSpecies == PetSpecies.DOG) 60f else 12f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Gewicht deines Tieres:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${String.format(java.util.Locale.US, "%.1f", calcWeightKg)} kg",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = calcWeightKg.toFloat(),
                                onValueChange = { viewModel.setCalcWeight(it.toDouble()) },
                                valueRange = 1f..maxWeight,
                                steps = 50,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Lebensphase:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val stages = listOf(
                                    "Wachstum" to 1.2,
                                    "Erwachsen" to 1.0,
                                    "Senior" to 0.9
                                )
                                stages.forEach { (label, factor) ->
                                    FilterChip(
                                        selected = kotlin.math.abs(lifeStageFactor - factor) < 0.05,
                                        onClick = { viewModel.setLifeStageFactor(factor) },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Activity factor
                            Text(
                                text = "Aktivität & Lebensphase:",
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
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setCalcActivity(factor) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isSelected = kotlin.math.abs(calcActivityFactor - factor) < 0.05
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Calculation Results Card
                    val result = viewModel.getNutritionCalculation()
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nutrition_result_card"),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Empfohlene Tagesration:",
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
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "🥩 Nassfutter",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "~${result.wetFoodGrams} g / Tag",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "bei ~90 kcal/100g",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "🥣 Trockenfutter",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "~${result.dryFoodGrams} g / Tag",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "bei ~360 kcal/100g",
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
}

@Composable
private fun FoodCard(item: ToxicFoodItem) {
    var expanded by remember { mutableStateOf(false) }

    val levelBg = when (item.level) {
        ToxicityLevel.TOXIC -> Color(0xFFFFEBEE)
        ToxicityLevel.CAUTION -> Color(0xFFFFF3E0)
        ToxicityLevel.SAFE -> Color(0xFFE8F5E9)
    }

    val levelColor = when (item.level) {
        ToxicityLevel.TOXIC -> Color(0xFFC62828)
        ToxicityLevel.CAUTION -> Color(0xFFE65100)
        ToxicityLevel.SAFE -> Color(0xFF2E7D32)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.nameGerman,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Gilt für: ${if (item.appliesTo == null) "Hunde & Katzen" else item.appliesTo.germanName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = levelBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (item.level) {
                                ToxicityLevel.TOXIC -> Icons.Default.Warning
                                ToxicityLevel.CAUTION -> Icons.Default.Warning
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
                Column(modifier = Modifier.padding(top = 10.dp)) {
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
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = levelBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.emergencyAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = levelColor,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    if (item.safeServingTip != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "💡 Zubereitungs-Tipp: ${item.safeServingTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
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
