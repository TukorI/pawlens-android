package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.food.BrandFoodItem
import com.example.data.food.PetFoodCatalog
import com.example.data.local.CustomFoodEntity
import com.example.data.network.OpenPetFoodProduct
import com.example.model.PetSpecies
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.viewmodel.FoodNutritionViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun FoodCalculatorSection(
    viewModel: FoodNutritionViewModel,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {}
) {
    val calcSpecies by viewModel.calcSpecies.collectAsStateWithLifecycle()
    val calcWeightKg by viewModel.calcWeightKg.collectAsStateWithLifecycle()
    val calcActivityFactor by viewModel.calcActivityFactor.collectAsStateWithLifecycle()
    val lifeStageFactor by viewModel.lifeStageFactor.collectAsStateWithLifecycle()
    val mealsPerDay by viewModel.mealsPerDay.collectAsStateWithLifecycle()
    val selectedFood by viewModel.selectedFood.collectAsStateWithLifecycle()
    val customFoods by viewModel.customFoods.collectAsStateWithLifecycle()
    val petProfiles by viewModel.petProfiles.collectAsStateWithLifecycle()
    val brandSearchQuery by viewModel.brandSearchQuery.collectAsStateWithLifecycle()
    val brandTypeFilter by viewModel.brandTypeFilter.collectAsStateWithLifecycle()
    val opffResults by viewModel.opffResults.collectAsStateWithLifecycle()
    val isOpffSearching by viewModel.isOpffSearching.collectAsStateWithLifecycle()
    val opffStatusMessage by viewModel.opffStatusMessage.collectAsStateWithLifecycle()
    val isLiveSearchEnabled by viewModel.isLiveSearchEnabled.collectAsStateWithLifecycle()

    var dialogDraft by remember { mutableStateOf<CustomFoodDraft?>(null) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var lastScannedOfflineCode by remember { mutableStateOf<String?>(null) }

    val result = remember(calcSpecies, calcWeightKg, calcActivityFactor, lifeStageFactor) {
        viewModel.getNutritionCalculation()
    }
    val filteredBrands = remember(calcSpecies, brandSearchQuery, brandTypeFilter) {
        viewModel.getFilteredBrandFoods()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. FEDIAF Parameter Card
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

                // Quick-select saved Tierpass pets if available
                if (petProfiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Aus Tierpass übernehmen",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        petProfiles.forEach { pet ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.applyPetProfile(pet) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Pets,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "${pet.name} (${String.format(Locale.GERMANY, "%.1f", pet.weightKg)} kg)",
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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

                val maxWeight = if (calcSpecies == PetSpecies.DOG) 80f else 15f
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
                    listOf("Wachstum" to 1.2, "Erwachsen" to 1.0, "Senior" to 0.9).forEach { (label, factor) ->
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
                        "Kastriert / Senior (Faktor 1,2)" to 1.2,
                        "Normal aktiv (Faktor 1,6)" to 1.6,
                        "Sport- / Arbeitshund (Faktor 2,0)" to 2.0
                    )
                } else {
                    listOf(
                        "Wohnungskatze kastriert (1,2)" to 1.2,
                        "Freigänger aktiv (1,4)" to 1.4,
                        "Seniorkatze ruhig (1,1)" to 1.1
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

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Mahlzeiten pro Tag",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { count ->
                        FilterChip(
                            selected = mealsPerDay == count,
                            onClick = { viewModel.setMealsPerDay(count) },
                            label = { Text("${count}x täglich", maxLines = 1) }
                        )
                    }
                }
            }
        }

        // 2. Results Card (shows exact selected brand/custom food portion + general wet/dry baseline)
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

                selectedFood?.let { food ->
                    val dailyGrams = PetFoodCatalog.calculateDailyGrams(result.totalDailyKcal, food.kcalPer100g)
                    val perMealGrams = (dailyGrams.toDouble() / mealsPerDay).roundToInt()

                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("selected_food_portion_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    PawEyebrow(
                                        text = "GEWÄHLTES FUTTER • ${food.foodType.uppercase()}",
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = food.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { viewModel.clearSelectedFood() }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Futterauswahl entfernen",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tagesportion",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "~$dailyGrams g / Tag",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                VerticalDivider(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pro Mahlzeit (${mealsPerDay}x)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "~$perMealGrams g",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Basis: ${String.format(Locale.GERMANY, "%.0f", food.kcalPer100g)} kcal / 100 g (${food.sourceLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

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

        // 3. My Custom Saved Foods (Room DB)
        PawHairlineCard(cornerRadius = 16.dp) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PawEyebrow(text = "EIGENE FUTTERMITTEL")
                        Text(
                            text = "Mein Futter (${customFoods.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            dialogDraft = CustomFoodDraft(
                                species = calcSpecies.name,
                                foodType = "Trockenfutter"
                            )
                        },
                        modifier = Modifier.testTag("add_custom_food_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Anlegen")
                    }
                }

                if (customFoods.isEmpty()) {
                    Text(
                        text = "Lege das genaue Futter deines Tieres an (inkl. kcal/100 g oder berechnet aus Rohprotein & Rohfett) – oder wähle unten direkt eine Marke aus dem Katalog.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customFoods.forEach { customFood ->
                        CustomFoodRow(
                            food = customFood,
                            dailyKcal = result.totalDailyKcal,
                            mealsPerDay = mealsPerDay,
                            isSelected = selectedFood?.id == "custom_${customFood.id}",
                            onSelect = { viewModel.selectCustomFood(customFood) },
                            onDelete = { viewModel.deleteCustomFood(customFood) }
                        )
                    }
                }
            }
        }

        // 4. Brand Catalog (Offline 40+ Brands) + Open Pet Food Facts Online Search
        PawHairlineCard(cornerRadius = 16.dp) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PawEyebrow(text = "MARKENKATALOG & OPEN PET FOOD FACTS")
                Text(
                    text = "Futtermarke auswählen oder suchen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Wähle eine Marke aus dem Offline-Katalog oder suche zusätzlich in der freien Open-Pet-Food-Facts-Datenbank nach Namen oder EAN-Barcode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = brandSearchQuery,
                    onValueChange = { viewModel.setBrandSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brand_food_search_input"),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (brandSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        viewModel.setBrandSearchQuery("")
                                        viewModel.clearOpffResults()
                                        lastScannedOfflineCode = null
                                    }
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                                }
                            }
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier.testTag("scan_food_barcode_button")
                            ) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = stringResource(R.string.barcode_scan_button_cd),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    placeholder = { Text("Marke, Sorte oder Barcode (z. B. Josera, Carny)") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                lastScannedOfflineCode?.let { code ->
                    Text(
                        text = stringResource(R.string.barcode_enable_online_notice, code),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(null to "Alle", "Trockenfutter" to "Trocken", "Nassfutter" to "Nass", "Halbfeucht" to "Halbfeucht").forEach { (type, label) ->
                        FilterChip(
                            selected = brandTypeFilter == type,
                            onClick = { viewModel.setBrandTypeFilter(type) },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                // Online OpenPetFoodFacts trigger when user typed a search query
                if (brandSearchQuery.trim().length >= 2) {
                    if (isLiveSearchEnabled) {
                        OutlinedButton(
                            onClick = { viewModel.searchOpenPetFoodFacts(brandSearchQuery) },
                            enabled = !isOpffSearching,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("opff_search_button")
                        ) {
                            if (isOpffSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Suche in Open Pet Food Facts…")
                            } else {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Online bei Open Pet Food Facts nach „${brandSearchQuery.trim()}“ suchen")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("opff_enable_online_button")
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Online-Suche (Open Pet Food Facts) in Einstellungen aktivieren")
                        }
                    }
                }

                // Open Pet Food Facts results
                if (opffStatusMessage != null || opffResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Open Pet Food Facts (Online)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                TextButton(onClick = { viewModel.clearOpffResults() }) {
                                    Text("Schließen")
                                }
                            }
                            opffStatusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            opffResults.take(6).forEach { product ->
                                OpenPetFoodResultRow(
                                    product = product,
                                    dailyKcal = result.totalDailyKcal,
                                    onAdopt = {
                                        dialogDraft = CustomFoodDraft(
                                            name = product.displayTitle,
                                            species = calcSpecies.name,
                                            foodType = product.guessedFoodType,
                                            kcalPer100g = product.kcalPer100g,
                                            proteinPercent = product.proteinPercent,
                                            fatPercent = product.fatPercent,
                                            notes = listOfNotNull(
                                                product.quantity?.let { "Packung: $it" },
                                                if (product.kcalEstimated) "kcal geschätzt aus Protein/Fett – bitte Packung prüfen" else null,
                                                if (product.code.isNotBlank()) "EAN: ${product.code}" else null
                                            ).joinToString(" • ")
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = if (calcSpecies == PetSpecies.DOG) {
                        "Beliebte Hundemarken (${filteredBrands.size})"
                    } else {
                        "Beliebte Katzenmarken (${filteredBrands.size})"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                if (filteredBrands.isEmpty()) {
                    Text(
                        text = "Kein Katalogeintrag für „$brandSearchQuery“ gefunden. Nutze oben die Open-Pet-Food-Facts-Suche oder lege das Futter direkt selbst an.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    filteredBrands.forEach { item ->
                        BrandFoodRow(
                            item = item,
                            dailyKcal = result.totalDailyKcal,
                            isSelected = selectedFood?.id == "brand_${item.id}",
                            onSelect = { viewModel.selectBrandFood(item) },
                            onSaveAsCustom = {
                                viewModel.addCustomFood(
                                    name = item.displayName,
                                    species = item.species.name,
                                    kcalPer100g = item.kcalPer100g,
                                    foodType = item.foodType,
                                    notes = item.notes
                                )
                            }
                        )
                    }
                }

                Text(
                    text = "Hinweis: Katalogwerte sind typische Richtwerte laut Herstellerdeklaration. Rezepturen können sich ändern – bei Abweichungen einfach als eigenes Futter mit dem exakten Packungswert speichern.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }

    dialogDraft?.let { draft ->
        AddCustomFoodDialog(
            initialDraft = draft,
            defaultSpecies = calcSpecies,
            onDismiss = { dialogDraft = null },
            onSave = { name, species, kcal, foodType, notes ->
                viewModel.addCustomFood(name, species, kcal, foodType, notes)
                dialogDraft = null
            }
        )
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            onDismiss = { showBarcodeScanner = false },
            onBarcodeDetected = { code ->
                showBarcodeScanner = false
                viewModel.setBrandSearchQuery(code)
                if (isLiveSearchEnabled) {
                    lastScannedOfflineCode = null
                    viewModel.searchOpenPetFoodFacts(code)
                } else {
                    lastScannedOfflineCode = code
                }
            }
        )
    }
}

@Composable
private fun CustomFoodRow(
    food: CustomFoodEntity,
    dailyKcal: Int,
    mealsPerDay: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val dailyGrams = PetFoodCatalog.calculateDailyGrams(dailyKcal, food.kcalPer100g)
    val perMeal = (dailyGrams.toDouble() / mealsPerDay).roundToInt()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val speciesLabel = when (food.species) {
                    "DOG" -> "Hund"
                    "CAT" -> "Katze"
                    else -> "Hund & Katze"
                }
                Text(
                    text = "$speciesLabel • ${food.foodType} • ${String.format(Locale.GERMANY, "%.0f", food.kcalPer100g)} kcal/100 g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "~$dailyGrams g/Tag (~$perMeal g pro Mahlzeit)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (food.notes.isNotBlank()) {
                    Text(
                        text = food.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Futter löschen",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BrandFoodRow(
    item: BrandFoodItem,
    dailyKcal: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onSaveAsCustom: () -> Unit
) {
    val dailyGrams = PetFoodCatalog.calculateDailyGrams(dailyKcal, item.kcalPer100g)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val macros = buildList {
                    add(item.foodType)
                    add("${String.format(Locale.GERMANY, "%.0f", item.kcalPer100g)} kcal/100 g")
                    item.proteinPercent?.let { add("Prot ${String.format(Locale.GERMANY, "%.0f", it)} %") }
                    item.fatPercent?.let { add("Fett ${String.format(Locale.GERMANY, "%.0f", it)} %") }
                }.joinToString(" • ")
                Text(
                    text = macros,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Ration: ~$dailyGrams g / Tag",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onSaveAsCustom) {
                Icon(
                    imageVector = Icons.Default.BookmarkAdd,
                    contentDescription = "Zu meinem Futter speichern",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun OpenPetFoodResultRow(
    product: OpenPetFoodProduct,
    dailyKcal: Int,
    onAdopt: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.displayTitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val infoLine = when {
                    product.kcalPer100g != null -> {
                        val grams = PetFoodCatalog.calculateDailyGrams(dailyKcal, product.kcalPer100g)
                        val suffix = if (product.kcalEstimated) " (geschätzt)" else ""
                        "${String.format(Locale.GERMANY, "%.0f", product.kcalPer100g)} kcal/100 g$suffix • ~$grams g/Tag"
                    }
                    else -> "Keine kcal in Open Pet Food Facts hinterlegt – beim Übernehmen eintragbar"
                }
                Text(
                    text = infoLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (product.kcalPer100g != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onAdopt) {
                Text("Übernehmen", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
