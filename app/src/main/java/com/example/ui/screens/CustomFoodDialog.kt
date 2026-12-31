package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.food.PetFoodCatalog
import com.example.data.privacy.AppLanguageStore
import com.example.model.PetSpecies

data class CustomFoodDraft(
    val name: String = "",
    val species: String = "DOG",
    val foodType: String = "Trockenfutter",
    val kcalPer100g: Double? = null,
    val proteinPercent: Double? = null,
    val fatPercent: Double? = null,
    val notes: String = ""
)

@Composable
internal fun AddCustomFoodDialog(
    initialDraft: CustomFoodDraft,
    defaultSpecies: PetSpecies,
    onDismiss: () -> Unit,
    onSave: (name: String, species: String, kcalPer100g: Double, foodType: String, notes: String) -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)

    var name by remember(initialDraft) { mutableStateOf(initialDraft.name) }
    var species by remember(initialDraft) {
        mutableStateOf(initialDraft.species.ifBlank { defaultSpecies.name })
    }
    var foodType by remember(initialDraft) { mutableStateOf(initialDraft.foodType) }
    var kcalText by remember(initialDraft, locale) {
        mutableStateOf(
            initialDraft.kcalPer100g?.let { String.format(locale, "%.0f", it) }.orEmpty()
        )
    }
    var notes by remember(initialDraft) { mutableStateOf(initialDraft.notes) }

    // Optional FEDIAF analytical-constituents estimator (for packages without kcal printed)
    var showAnalyticsEstimator by remember(initialDraft) {
        mutableStateOf(initialDraft.kcalPer100g == null && initialDraft.proteinPercent != null)
    }
    var proteinText by remember(initialDraft, locale) {
        mutableStateOf(initialDraft.proteinPercent?.let { String.format(locale, "%.1f", it) }.orEmpty())
    }
    var fatText by remember(initialDraft, locale) {
        mutableStateOf(initialDraft.fatPercent?.let { String.format(locale, "%.1f", it) }.orEmpty())
    }
    var fiberText by remember(initialDraft, locale) {
        mutableStateOf(String.format(locale, "%.1f", if (initialDraft.foodType == "Nassfutter") 0.5 else 2.5))
    }
    var ashText by remember(initialDraft, locale) {
        mutableStateOf(String.format(locale, "%.1f", if (initialDraft.foodType == "Nassfutter") 2.2 else 7.0))
    }
    var moistureText by remember(initialDraft, locale) {
        mutableStateOf(String.format(locale, "%.1f", if (initialDraft.foodType == "Nassfutter") 79.0 else 9.0))
    }

    val parsedKcal = kcalText.replace(',', '.').toDoubleOrNull()
    val isValid = name.trim().isNotEmpty() && parsedKcal != null && parsedKcal in 10.0..1000.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGerman) "Eigenes Futter speichern" else "Save custom food",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isGerman) "Marke & Sorte" else "Brand & variety") },
                    placeholder = { Text(if (isGerman) "z. B. Josera SensiPlus" else "e.g. Josera SensiPlus") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_food_name_input")
                )

                Text(
                    text = if (isGerman) "Tierart" else "Species",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "DOG" to stringResource(R.string.species_dog_chip),
                        "CAT" to stringResource(R.string.species_cat_chip),
                        "BOTH" to stringResource(R.string.species_both_chip)
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = species == key,
                            onClick = { species = key },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                Text(
                    text = if (isGerman) "Futterart" else "Food type",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "Trockenfutter" to if (isGerman) "Trockenfutter" else "Dry food",
                        "Nassfutter" to if (isGerman) "Nassfutter" else "Wet food",
                        "Halbfeucht" to if (isGerman) "Halbfeucht" else "Semi-moist",
                        "Snack" to "Snack"
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = foodType == type,
                            onClick = {
                                foodType = type
                                when (type) {
                                    "Nassfutter" -> {
                                        moistureText = String.format(locale, "%.1f", 79.0)
                                        ashText = String.format(locale, "%.1f", 2.2)
                                        fiberText = String.format(locale, "%.1f", 0.5)
                                    }
                                    "Trockenfutter" -> {
                                        moistureText = String.format(locale, "%.1f", 9.0)
                                        ashText = String.format(locale, "%.1f", 7.0)
                                        fiberText = String.format(locale, "%.1f", 2.5)
                                    }
                                    "Halbfeucht" -> {
                                        moistureText = String.format(locale, "%.1f", 19.0)
                                        ashText = String.format(locale, "%.1f", 6.0)
                                        fiberText = String.format(locale, "%.1f", 2.5)
                                    }
                                    "Snack" -> {
                                        moistureText = String.format(locale, "%.1f", 12.0)
                                        ashText = String.format(locale, "%.1f", 5.0)
                                        fiberText = String.format(locale, "%.1f", 2.0)
                                    }
                                }
                            },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = { Text(if (isGerman) "Energie (kcal pro 100 g)" else "Energy (kcal per 100 g)") },
                    placeholder = {
                        Text(
                            if (foodType == "Nassfutter") {
                                if (isGerman) "z. B. 105" else "e.g. 105"
                            } else {
                                if (isGerman) "z. B. 365" else "e.g. 365"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    supportingText = {
                        Text(
                            if (isGerman) "Richtwert: Nassfutter ~80–120 kcal, Trockenfutter ~320–420 kcal"
                            else "Typical: wet food ~80–120 kcal, dry food ~320–420 kcal"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_food_kcal_input")
                )

                OutlinedButton(
                    onClick = { showAnalyticsEstimator = !showAnalyticsEstimator },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAnalyticsEstimator) {
                            if (isGerman) "Analytik-Rechner ausblenden" else "Hide guaranteed-analysis estimator"
                        } else {
                            if (isGerman) "Keine kcal auf Packung? Aus Rohprotein/Fett berechnen"
                            else "No kcal on label? Estimate from protein/fat"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                AnimatedVisibility(visible = showAnalyticsEstimator) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isGerman) "FEDIAF-Formel aus analytischen Bestandteilen (%)"
                                else "FEDIAF formula from analytical constituents (%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = proteinText,
                                    onValueChange = { proteinText = it },
                                    label = { Text(if (isGerman) "Rohprotein %" else "Crude protein %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = fatText,
                                    onValueChange = { fatText = it },
                                    label = { Text(if (isGerman) "Rohfett %" else "Crude fat %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = fiberText,
                                    onValueChange = { fiberText = it },
                                    label = { Text(if (isGerman) "Rohfaser %" else "Crude fiber %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = ashText,
                                    onValueChange = { ashText = it },
                                    label = { Text(if (isGerman) "Rohasche %" else "Crude ash %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = moistureText,
                                onValueChange = { moistureText = it },
                                label = {
                                    Text(
                                        if (isGerman) "Feuchtigkeit % (Trocken ~9 %, Nass ~79 %)"
                                        else "Moisture % (Dry ~9%, Wet ~79%)"
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val p = proteinText.replace(',', '.').toDoubleOrNull()
                            val f = fatText.replace(',', '.').toDoubleOrNull()
                            val fib = fiberText.replace(',', '.').toDoubleOrNull() ?: when (foodType) {
                                "Nassfutter" -> 0.5
                                "Halbfeucht" -> 2.5
                                else -> 2.0
                            }
                            val ash = ashText.replace(',', '.').toDoubleOrNull() ?: when (foodType) {
                                "Nassfutter" -> 2.2
                                "Halbfeucht" -> 6.0
                                "Snack" -> 5.0
                                else -> 7.0
                            }
                            val moist = moistureText.replace(',', '.').toDoubleOrNull() ?: when (foodType) {
                                "Nassfutter" -> 79.0
                                "Halbfeucht" -> 19.0
                                "Snack" -> 12.0
                                else -> 9.0
                            }

                            Button(
                                onClick = {
                                    if (p != null && f != null) {
                                        val est = PetFoodCatalog.estimateKcalPer100gFromAnalytics(
                                            proteinPercent = p,
                                            fatPercent = f,
                                            fiberPercent = fib,
                                            ashPercent = ash,
                                            moisturePercent = moist
                                        )
                                        kcalText = String.format(locale, "%.0f", est)
                                    }
                                },
                                enabled = p != null && f != null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (isGerman) "kcal / 100 g berechnen & übernehmen"
                                    else "Calculate & apply kcal / 100 g"
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isGerman) "Notiz (optional)" else "Notes (optional)") },
                    placeholder = { Text(if (isGerman) "z. B. 400 g Dose, gut verträglich" else "e.g. 400 g can, well tolerated") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kcal = parsedKcal ?: return@Button
                    onSave(name.trim(), species, kcal, foodType, notes.trim())
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_custom_food_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
