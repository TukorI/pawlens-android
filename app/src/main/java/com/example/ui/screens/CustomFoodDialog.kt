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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.food.PetFoodCatalog
import com.example.model.PetSpecies
import java.util.Locale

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
    var name by remember(initialDraft) { mutableStateOf(initialDraft.name) }
    var species by remember(initialDraft) {
        mutableStateOf(initialDraft.species.ifBlank { defaultSpecies.name })
    }
    var foodType by remember(initialDraft) { mutableStateOf(initialDraft.foodType) }
    var kcalText by remember(initialDraft) {
        mutableStateOf(
            initialDraft.kcalPer100g?.let { String.format(Locale.GERMANY, "%.0f", it) }.orEmpty()
        )
    }
    var notes by remember(initialDraft) { mutableStateOf(initialDraft.notes) }

    // Optional FEDIAF analytical-constituents estimator (for packages without kcal printed)
    var showAnalyticsEstimator by remember(initialDraft) {
        mutableStateOf(initialDraft.kcalPer100g == null && initialDraft.proteinPercent != null)
    }
    var proteinText by remember(initialDraft) {
        mutableStateOf(initialDraft.proteinPercent?.let { String.format(Locale.GERMANY, "%.1f", it) }.orEmpty())
    }
    var fatText by remember(initialDraft) {
        mutableStateOf(initialDraft.fatPercent?.let { String.format(Locale.GERMANY, "%.1f", it) }.orEmpty())
    }
    var fiberText by remember(initialDraft) {
        mutableStateOf(if (initialDraft.foodType == "Nassfutter") "0,5" else "2,5")
    }
    var ashText by remember(initialDraft) {
        mutableStateOf(if (initialDraft.foodType == "Nassfutter") "2,2" else "7,0")
    }
    var moistureText by remember(initialDraft) {
        mutableStateOf(if (initialDraft.foodType == "Nassfutter") "79,0" else "9,0")
    }

    val parsedKcal = kcalText.replace(',', '.').toDoubleOrNull()
    val isValid = name.trim().isNotEmpty() && parsedKcal != null && parsedKcal in 10.0..1000.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Eigenes Futter speichern",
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
                    label = { Text("Marke & Sorte") },
                    placeholder = { Text("z. B. Josera SensiPlus") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_food_name_input")
                )

                Text(
                    text = "Tierart",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("DOG" to "Hund", "CAT" to "Katze", "BOTH" to "Beide").forEach { (key, label) ->
                        FilterChip(
                            selected = species == key,
                            onClick = { species = key },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                Text(
                    text = "Futterart",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Trockenfutter", "Nassfutter", "Snack").forEach { type ->
                        FilterChip(
                            selected = foodType == type,
                            onClick = {
                                foodType = type
                                if (type == "Nassfutter") {
                                    moistureText = "79,0"
                                    ashText = "2,2"
                                    fiberText = "0,5"
                                } else if (type == "Trockenfutter") {
                                    moistureText = "9,0"
                                    ashText = "7,0"
                                    fiberText = "2,5"
                                }
                            },
                            label = { Text(type, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = { Text("Energie (kcal pro 100 g)") },
                    placeholder = { Text(if (foodType == "Nassfutter") "z. B. 105" else "z. B. 365") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    supportingText = {
                        Text("Richtwert: Nassfutter ~80–120 kcal, Trockenfutter ~320–420 kcal")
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
                            "Analytik-Rechner ausblenden"
                        } else {
                            "Keine kcal auf Packung? Aus Rohprotein/Fett berechnen"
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
                                text = "FEDIAF-Formel aus analytischen Bestandteilen (%)",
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
                                    label = { Text("Rohprotein %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = fatText,
                                    onValueChange = { fatText = it },
                                    label = { Text("Rohfett %") },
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
                                    label = { Text("Rohfaser %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = ashText,
                                    onValueChange = { ashText = it },
                                    label = { Text("Rohasche %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = moistureText,
                                onValueChange = { moistureText = it },
                                label = { Text("Feuchtigkeit % (Trocken ~9 %, Nass ~79 %)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val p = proteinText.replace(',', '.').toDoubleOrNull()
                            val f = fatText.replace(',', '.').toDoubleOrNull()
                            val fib = fiberText.replace(',', '.').toDoubleOrNull() ?: 2.0
                            val ash = ashText.replace(',', '.').toDoubleOrNull() ?: 5.0
                            val moist = moistureText.replace(',', '.').toDoubleOrNull()
                                ?: if (foodType == "Nassfutter") 79.0 else 9.0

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
                                        kcalText = String.format(Locale.GERMANY, "%.0f", est)
                                    }
                                },
                                enabled = p != null && f != null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("kcal / 100 g berechnen & übernehmen")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notiz (optional)") },
                    placeholder = { Text("z. B. 400 g Dose, gut verträglich") },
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
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
