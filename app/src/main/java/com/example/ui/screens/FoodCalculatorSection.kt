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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.food.BrandFoodItem
import com.example.data.food.PetFoodCatalog
import com.example.data.food.PetFoodCatalogEnglishData
import com.example.data.local.CustomFoodEntity
import com.example.data.network.OpenPetFoodProduct
import com.example.data.privacy.AppLanguageStore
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
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)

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

    val effectiveFactor = remember(calcSpecies, calcActivityFactor, lifeStageFactor) {
        viewModel.getEffectiveMerFactor()
    }
    val result = remember(calcSpecies, calcWeightKg, calcActivityFactor, lifeStageFactor) {
        viewModel.getNutritionCalculation()
    }
    val filteredBrands = remember(calcSpecies, brandSearchQuery, brandTypeFilter, isGerman) {
        viewModel.getFilteredBrandFoods()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. FEDIAF Parameter Card
        PawHairlineCard(cornerRadius = 16.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                PawEyebrow(text = if (isGerman) "FEDIAF-BEDARFSRECHNER" else "FEDIAF NUTRITION CALCULATOR")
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
                        text = if (isGerman) "Aus Tierpass übernehmen" else "Apply from pet passport",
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
                                        text = "${pet.name} (${String.format(locale, "%.1f", pet.weightKg)} kg)",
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

                val maxWeight = if (calcSpecies == PetSpecies.DOG) 100f else 15f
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
                        text = "${String.format(locale, "%.1f", calcWeightKg)} kg",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Slider(
                    value = calcWeightKg.toFloat().coerceIn(0.5f, maxWeight),
                    onValueChange = { raw ->
                        val snapped = kotlin.math.round(raw * 2.0) / 2.0
                        viewModel.setCalcWeight(snapped.coerceIn(0.5, maxWeight.toDouble()))
                    },
                    valueRange = 0.5f..maxWeight,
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
                    val stages = if (isGerman) {
                        listOf("Wachstum" to 2.0, "Erwachsen" to 1.0, "Senior" to 0.9)
                    } else {
                        listOf("Growth" to 2.0, "Adult" to 1.0, "Senior" to 0.9)
                    }
                    stages.forEach { (label, factor) ->
                        FilterChip(
                            selected = kotlin.math.abs(lifeStageFactor - factor) < 0.05,
                            onClick = { viewModel.setLifeStageFactor(factor) },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val isGrowthStage = lifeStageFactor >= 1.8
                Text(
                    text = stringResource(R.string.food_calc_activity),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isGrowthStage) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (isGrowthStage) {
                    Text(
                        text = if (isGerman) {
                            if (calcSpecies == PetSpecies.CAT) {
                                "Wachstum nutzt den festen FEDIAF-Aufzuchtfaktor (2,5× RER) unabhängig von der Erwachsenen-Aktivität."
                            } else {
                                "Wachstum nutzt den festen FEDIAF-Aufzuchtfaktor (2,0× RER) unabhängig von der Erwachsenen-Aktivität."
                            }
                        } else {
                            if (calcSpecies == PetSpecies.CAT) {
                                "Growth uses the fixed FEDIAF kitten factor (2.5× RER) instead of adult activity."
                            } else {
                                "Growth uses the fixed FEDIAF puppy factor (2.0× RER) instead of adult activity."
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                val activities = if (calcSpecies == PetSpecies.DOG) {
                    if (isGerman) {
                        listOf(
                            "Kastriert / ruhig (Faktor 1,2)" to 1.2,
                            "Normal aktiv (Faktor 1,6)" to 1.6,
                            "Sport- / Arbeitshund (Faktor 2,0)" to 2.0
                        )
                    } else {
                        listOf(
                            "Neutered / calm (factor 1.2)" to 1.2,
                            "Normal activity (factor 1.6)" to 1.6,
                            "Active / Working dog (factor 2.0)" to 2.0
                        )
                    }
                } else {
                    if (isGerman) {
                        listOf(
                            "Ruhige Wohnungskatze (1,1)" to 1.1,
                            "Wohnungskatze kastriert (1,2)" to 1.2,
                            "Freigänger aktiv (1,4)" to 1.4
                        )
                    } else {
                        listOf(
                            "Calm indoor cat (1.1)" to 1.1,
                            "Indoor cat neutered (1.2)" to 1.2,
                            "Active outdoor cat (1.4)" to 1.4
                        )
                    }
                }

                activities.forEach { (label, factor) ->
                    val isSelected = !isGrowthStage && kotlin.math.abs(calcActivityFactor - factor) < 0.05
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = !isGrowthStage) { viewModel.setCalcActivity(factor) }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                isGrowthStage -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isGerman) "Mahlzeiten pro Tag" else "Meals per day",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { count ->
                        FilterChip(
                            selected = mealsPerDay == count,
                            onClick = { viewModel.setMealsPerDay(count) },
                            label = { Text(if (isGerman) "${count}x täglich" else "${count}x / day", maxLines = 1) }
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
                PawEyebrow(text = if (isGerman) "ENERGIEBEDARF" else "DAILY ENERGY")
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.food_calc_result_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = if (isGerman) "${result.totalDailyKcal} kcal / Tag" else "${result.totalDailyKcal} kcal / day",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                val formattedFactor = String.format(locale, "%.2f", effectiveFactor)
                Text(
                    text = if (isGerman) {
                        "Ruhebedarf (RER): ${result.rerKcal} kcal • Faktor $formattedFactor×"
                    } else {
                        "Resting energy (RER): ${result.rerKcal} kcal • Factor $formattedFactor×"
                    },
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
                                        text = if (isGerman) {
                                            "GEWÄHLTES FUTTER • ${localizedFoodType(food.foodType, true).uppercase(locale)}"
                                        } else {
                                            "SELECTED FOOD • ${localizedFoodType(food.foodType, false).uppercase(locale)}"
                                        },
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
                                        contentDescription = stringResource(R.string.action_clear),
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
                                        text = if (isGerman) "Tagesportion" else "Daily portion",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isGerman) "~$dailyGrams g / Tag" else "~$dailyGrams g / day",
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
                                        text = if (isGerman) "Pro Mahlzeit (${mealsPerDay}x)" else "Per meal (${mealsPerDay}x)",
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
                                text = "${if (isGerman) "Basis" else "Based on"}: ${String.format(locale, "%.0f", food.kcalPer100g)} kcal / 100 g (${food.sourceLabel})",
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
                        PawEyebrow(text = if (isGerman) "EIGENE FUTTERMITTEL" else "CUSTOM FOODS")
                        Text(
                            text = if (isGerman) "Mein Futter (${customFoods.size})" else "My foods (${customFoods.size})",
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
                        Text(stringResource(R.string.action_add))
                    }
                }

                if (customFoods.isEmpty()) {
                    Text(
                        text = if (isGerman) {
                            "Lege das genaue Futter deines Tieres an (inkl. kcal/100 g oder berechnet aus Rohprotein & Rohfett) – oder wähle unten direkt eine Marke aus dem Katalog."
                        } else {
                            "Add your pet's exact food (with kcal/100 g or estimated from crude protein & fat) — or pick a brand from the catalog below."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customFoods.forEach { customFood ->
                        CustomFoodRow(
                            food = customFood,
                            isGerman = isGerman,
                            locale = locale,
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
                PawEyebrow(text = if (isGerman) "MARKENKATALOG & OPEN PET FOOD FACTS" else "BRAND CATALOG & OPEN PET FOOD FACTS")
                Text(
                    text = if (isGerman) "Futtermarke auswählen oder suchen" else "Pick or search a food brand",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isGerman) {
                        "Wähle eine Marke aus dem Offline-Katalog oder suche zusätzlich in der freien Open-Pet-Food-Facts-Datenbank nach Namen oder EAN-Barcode."
                    } else {
                        "Select a brand from the offline catalog or search the open Open Pet Food Facts database by name or EAN/UPC barcode."
                    },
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
                    placeholder = {
                        Text(
                            if (isGerman) "Marke, Sorte oder Barcode (z. B. Josera, Carny)"
                            else "Brand, variety, or barcode (e.g. Josera, Carny)"
                        )
                    },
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
                    val typeChips = if (isGerman) {
                        listOf(null to "Alle", "Trockenfutter" to "Trocken", "Nassfutter" to "Nass", "Halbfeucht" to "Halbfeucht")
                    } else {
                        listOf(null to "All", "Trockenfutter" to "Dry", "Nassfutter" to "Wet", "Halbfeucht" to "Semi-moist")
                    }
                    typeChips.forEach { (type, label) ->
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
                                Text(if (isGerman) "Suche in Open Pet Food Facts…" else "Searching Open Pet Food Facts…")
                            } else {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (isGerman) "Online bei Open Pet Food Facts nach „${brandSearchQuery.trim()}“ suchen"
                                    else "Search Open Pet Food Facts for “${brandSearchQuery.trim()}”"
                                )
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
                            Text(
                                if (isGerman) "Online-Suche (Open Pet Food Facts) in den Einstellungen aktivieren"
                                else "Enable online search (Open Pet Food Facts) in Settings"
                            )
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
                                    Text(stringResource(R.string.action_clear))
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
                                    isGerman = isGerman,
                                    locale = locale,
                                    dailyKcal = result.totalDailyKcal,
                                    onAdopt = {
                                        dialogDraft = CustomFoodDraft(
                                            name = product.localizedDisplayTitle(isGerman),
                                            species = calcSpecies.name,
                                            foodType = product.guessedFoodType,
                                            kcalPer100g = product.kcalPer100g,
                                            proteinPercent = product.proteinPercent,
                                            fatPercent = product.fatPercent,
                                            notes = listOfNotNull(
                                                product.quantity?.let {
                                                    if (isGerman) "Packung: $it" else "Pack: $it"
                                                },
                                                if (product.kcalEstimated) {
                                                    if (isGerman) "kcal geschätzt aus Protein/Fett – bitte Packung prüfen"
                                                    else "kcal estimated from protein/fat – please verify label"
                                                } else null,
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
                        if (isGerman) "Beliebte Hundemarken (${filteredBrands.size})" else "Popular dog brands (${filteredBrands.size})"
                    } else {
                        if (isGerman) "Beliebte Katzenmarken (${filteredBrands.size})" else "Popular cat brands (${filteredBrands.size})"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                if (filteredBrands.isEmpty()) {
                    Text(
                        text = if (isGerman) {
                            "Kein Katalogeintrag für „$brandSearchQuery“ gefunden. Nutze oben die Open-Pet-Food-Facts-Suche oder lege das Futter direkt selbst an."
                        } else {
                            "No catalog entry found for “$brandSearchQuery”. Use Open Pet Food Facts search above or add your own custom food."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    filteredBrands.forEach { item ->
                        BrandFoodRow(
                            item = item,
                            isGerman = isGerman,
                            locale = locale,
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
                    text = if (isGerman) {
                        "Hinweis: Katalogwerte sind typische Richtwerte laut Herstellerdeklaration. Rezepturen können sich ändern – bei Abweichungen einfach als eigenes Futter mit dem exakten Packungswert speichern."
                    } else {
                        "Note: Catalog values are typical manufacturer declarations. Formulas may change — save as a custom food with the exact label value if needed."
                    },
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

private fun localizedFoodType(foodType: String, isGerman: Boolean): String =
    PetFoodCatalogEnglishData.localizeFoodType(foodType, isGerman)

@Composable
private fun CustomFoodRow(
    food: CustomFoodEntity,
    isGerman: Boolean,
    locale: Locale,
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
                    "DOG" -> stringResource(R.string.species_dog_chip)
                    "CAT" -> stringResource(R.string.species_cat_chip)
                    else -> if (isGerman) "Hund & Katze" else "Dog & Cat"
                }
                Text(
                    text = "$speciesLabel • ${localizedFoodType(food.foodType, isGerman)} • ${String.format(locale, "%.0f", food.kcalPer100g)} kcal/100 g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isGerman) "~$dailyGrams g/Tag (~$perMeal g pro Mahlzeit)" else "~$dailyGrams g/day (~$perMeal g per meal)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (food.notes.isNotBlank()) {
                    Text(
                        text = PetFoodCatalogEnglishData.localizeNotes(food.notes, isGerman),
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
                    contentDescription = stringResource(R.string.action_delete),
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
    isGerman: Boolean,
    locale: Locale,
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
                    add(localizedFoodType(item.foodType, isGerman))
                    add("${String.format(locale, "%.0f", item.kcalPer100g)} kcal/100 g")
                    item.proteinPercent?.let {
                        add("${if (isGerman) "Prot" else "Protein"} ${String.format(locale, "%.0f", it)}%")
                    }
                    item.fatPercent?.let {
                        add("${if (isGerman) "Fett" else "Fat"} ${String.format(locale, "%.0f", it)}%")
                    }
                }.joinToString(" • ")
                Text(
                    text = macros,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.notes.isNotBlank()) {
                    Text(
                        text = PetFoodCatalogEnglishData.localizeNotes(item.notes, isGerman),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (isGerman) "Ration: ~$dailyGrams g / Tag" else "Ration: ~$dailyGrams g / day",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onSaveAsCustom) {
                Icon(
                    imageVector = Icons.Default.BookmarkAdd,
                    contentDescription = if (isGerman) "Zu meinem Futter speichern" else "Save to my foods",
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
    isGerman: Boolean,
    locale: Locale,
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
                    text = product.localizedDisplayTitle(isGerman),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val infoLine = when {
                    product.kcalPer100g != null -> {
                        val grams = PetFoodCatalog.calculateDailyGrams(dailyKcal, product.kcalPer100g)
                        val suffix = if (product.kcalEstimated) {
                            if (isGerman) " (geschätzt)" else " (est.)"
                        } else ""
                        val perDay = if (isGerman) "g/Tag" else "g/day"
                        "${String.format(locale, "%.0f", product.kcalPer100g)} kcal/100 g$suffix • ~$grams $perDay"
                    }
                    else -> if (isGerman) {
                        "Keine kcal in Open Pet Food Facts hinterlegt – beim Übernehmen eintragbar"
                    } else {
                        "No kcal listed on Open Pet Food Facts – enter manually after applying"
                    }
                }
                Text(
                    text = infoLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (product.kcalPer100g != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onAdopt) {
                Text(stringResource(R.string.action_apply), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
