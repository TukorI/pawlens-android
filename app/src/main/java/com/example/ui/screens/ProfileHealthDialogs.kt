package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.breed.BreedDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.reminders.RecurringReminderHelper
import com.example.model.PetSpecies
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PetProfileEditorDialog(
    initial: PetProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (PetProfileEntity) -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val isEditing = initial != null
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var species by remember(initial) { mutableStateOf(initial?.species ?: "DOG") }
    var breed by remember(initial) { mutableStateOf(initial?.breed.orEmpty()) }
    var breedDropdownExpanded by remember { mutableStateOf(false) }
    var birthYear by remember(initial) { mutableStateOf((initial?.birthYear ?: (currentYear - 2).coerceAtLeast(1990)).toString()) }
    var weight by remember(initial, locale) {
        mutableStateOf(
            String.format(locale, "%.1f", initial?.weightKg ?: 10.0)
        )
    }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var chipNumber by remember(initial) { mutableStateOf(initial?.chipNumber.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val petSpeciesEnum = if (species == "DOG") PetSpecies.DOG else PetSpecies.CAT
    val mixLabel = if (isGerman) "Mischling" else "Mixed breed"
    val breedSuggestions = remember(breed, petSpeciesEnum, isGerman) {
        val matches = BreedDatabase.searchBreeds(breed.trim(), petSpeciesEnum, isGerman = isGerman)
            .map { it.nameGerman }
            .distinct()
        val withMix = if (
            breed.isBlank() ||
            "mischling".contains(breed.trim(), ignoreCase = true) ||
            "mixed breed".contains(breed.trim(), ignoreCase = true)
        ) {
            listOf(mixLabel) + matches
        } else {
            matches
        }
        withMix.take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isEditing) {
                    if (isGerman) "Tierprofil bearbeiten" else "Edit pet profile"
                } else {
                    if (isGerman) "Neues Haustier anlegen" else "Add new pet"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text(if (isGerman) "Name des Tieres*" else "Pet name*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = species == "DOG",
                        onClick = { species = "DOG" },
                        label = { Text(stringResource(R.string.species_dog_chip)) }
                    )
                    FilterChip(
                        selected = species == "CAT",
                        onClick = { species = "CAT" },
                        label = { Text(stringResource(R.string.species_cat_chip)) }
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = breedDropdownExpanded && breedSuggestions.isNotEmpty(),
                    onExpandedChange = { breedDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = breed,
                        onValueChange = {
                            breed = it
                            breedDropdownExpanded = true
                        },
                        label = { Text(if (isGerman) "Rasse" else "Breed") },
                        placeholder = { Text(if (isGerman) "Tippen für Vorschläge …" else "Type for suggestions…") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = breedDropdownExpanded && breedSuggestions.isNotEmpty()
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("pet_breed_input")
                    )

                    ExposedDropdownMenu(
                        expanded = breedDropdownExpanded && breedSuggestions.isNotEmpty(),
                        onDismissRequest = { breedDropdownExpanded = false }
                    ) {
                        breedSuggestions.forEach { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                onClick = {
                                    breed = suggestion
                                    breedDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                val popularBreeds = remember(petSpeciesEnum, isGerman) {
                    BreedDatabase.searchBreeds("", petSpeciesEnum, isGerman = isGerman).take(4)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(popularBreeds) { b ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { breed = b.nameGerman }
                        ) {
                            Text(
                                text = b.nameGerman,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = birthYear,
                        onValueChange = {
                            birthYear = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.profile_birth_year_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weight,
                        onValueChange = {
                            weight = it
                            validationError = null
                        },
                        label = { Text(if (isGerman) "Gewicht (kg)" else "Weight (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isGerman) "Besonderheiten / Notizen" else "Notes / Special details") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chipNumber,
                    onValueChange = { chipNumber = it },
                    label = { Text(stringResource(R.string.profile_chip_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val parsedYear = birthYear.trim().toIntOrNull()
                    val parsedWeight = weight.trim().replace(',', '.').toDoubleOrNull()
                    when {
                        trimmedName.isEmpty() -> {
                            validationError = if (isGerman) {
                                "Bitte einen Namen für das Tier eingeben."
                            } else {
                                "Please enter a name for your pet."
                            }
                        }
                        parsedYear == null || parsedYear !in 1990..currentYear -> {
                            validationError = if (isGerman) {
                                "Bitte ein gültiges Geburtsjahr (1990–$currentYear) eingeben."
                            } else {
                                "Please enter a valid birth year (1990–$currentYear)."
                            }
                        }
                        parsedWeight == null || !parsedWeight.isFinite() || parsedWeight !in 0.1..150.0 -> {
                            validationError = if (isGerman) {
                                "Bitte ein gültiges Gewicht zwischen 0,1 und 150 kg eingeben."
                            } else {
                                "Please enter a valid weight between 0.1 and 150 kg."
                            }
                        }
                        else -> {
                            onSave(
                                PetProfileEntity(
                                    id = initial?.id ?: 0L,
                                    name = trimmedName,
                                    species = species,
                                    breed = breed.trim(),
                                    birthYear = parsedYear,
                                    weightKg = parsedWeight,
                                    notes = notes.trim(),
                                    chipNumber = chipNumber.trim()
                                )
                            )
                        }
                    }
                }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthEntryEditorDialog(
    petName: String,
    petId: Long,
    initial: HealthEntryEntity?,
    onDismiss: () -> Unit,
    onSave: (HealthEntryEntity) -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val isEditing = initial != null
    val displayDateFmt = remember(isGerman, locale) {
        SimpleDateFormat(if (isGerman) "dd. MMMM yyyy" else "MMM d, yyyy", locale)
    }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "IMPFUNG") }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var weightVal by remember(initial, locale) {
        mutableStateOf(
            initial?.weightValue?.let { String.format(locale, "%.1f", it) }.orEmpty()
        )
    }
    var costVal by remember(initial, locale) {
        mutableStateOf(
            initial?.costEuro?.takeIf { it.isFinite() && it > 0.0 }?.let { String.format(locale, "%.2f", it) }.orEmpty()
        )
    }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var selectedDueDateMillis by remember(initial) { mutableStateOf(initial?.nextDueDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var entryError by remember { mutableStateOf<String?>(null) }
    val costInputErrorText = stringResource(R.string.vet_cost_input_error)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isEditing) {
                    if (isGerman) "Eintrag bearbeiten" else "Edit entry"
                } else {
                    if (isGerman) "Eintrag für $petName" else "Entry for $petName"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            "IMPFUNG" to if (isGerman) "Impfung" else "Vaccination",
                            "GEWICHT" to if (isGerman) "Gewicht" else "Weight",
                            "TIERARZT" to if (isGerman) "Tierarzt" else "Vet visit",
                            "WURMKUR" to if (isGerman) "Wurmkur" else "Deworming"
                        )
                    ) { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = {
                                category = key
                                entryError = null
                            },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        entryError = null
                    },
                    label = { Text(if (isGerman) "Titel (z. B. Tollwut-Impfung)" else "Title (e.g. Rabies vaccine)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (category == "GEWICHT") {
                    OutlinedTextField(
                        value = weightVal,
                        onValueChange = {
                            weightVal = it
                            entryError = null
                        },
                        label = { Text(if (isGerman) "Gewicht in kg" else "Weight in kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = costVal,
                    onValueChange = {
                        costVal = it
                        entryError = null
                    },
                    label = { Text(stringResource(R.string.vet_cost_input_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_entry_cost_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isGerman) "Notizen / Befund" else "Notes / Findings") },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showDatePicker = true }
                        .testTag("open_due_date_picker_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isGerman) "Erinnerung / Nächster Termin" else "Reminder / Next due date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedDueDateMillis?.let { displayDateFmt.format(Date(it)) }
                                        ?: if (isGerman) "Datum per Kalender wählen" else "Pick date from calendar",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selectedDueDateMillis != null) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selectedDueDateMillis != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        if (selectedDueDateMillis != null) {
                            IconButton(
                                onClick = { selectedDueDateMillis = null },
                                modifier = Modifier.testTag("clear_due_date_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isGerman) "Termin entfernen" else "Clear due date"
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.reminder_quick_interval_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurringReminderHelper.STANDARD_INTERVAL_MONTHS) { months ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedDueDateMillis = RecurringReminderHelper.computeNextRecurringDueDate(
                                    baseMillis = System.currentTimeMillis(),
                                    intervalMonths = months
                                )
                            },
                            label = { Text(RecurringReminderHelper.formatIntervalLabel(months, isGerman), maxLines = 1) },
                            modifier = Modifier.testTag("quick_interval_${months}m_chip")
                        )
                    }
                }

                if (entryError != null) {
                    Text(
                        text = entryError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty() && category != "GEWICHT") {
                        entryError = if (isGerman) "Bitte einen Titel eingeben." else "Please enter a title."
                        return@Button
                    }
                    val weightInput = weightVal.trim().replace(',', '.')
                    val parsedWeight = if (category == "GEWICHT" && weightInput.isNotEmpty()) {
                        weightInput.toDoubleOrNull()
                    } else null
                    if (category == "GEWICHT" && (parsedWeight == null || !parsedWeight.isFinite() || parsedWeight !in 0.1..150.0)) {
                        entryError = if (isGerman) {
                            "Bitte ein gültiges Gewicht zwischen 0,1 und 150 kg eingeben."
                        } else {
                            "Please enter a valid weight between 0.1 and 150 kg."
                        }
                        return@Button
                    }
                    val costInput = costVal.trim().replace(',', '.')
                    val parsedCost = if (costInput.isNotEmpty()) {
                        costInput.toDoubleOrNull()
                    } else null
                    if (costInput.isNotEmpty() && (parsedCost == null || !parsedCost.isFinite() || parsedCost !in 0.01..100000.0)) {
                        entryError = costInputErrorText
                        return@Button
                    }
                    val defaultWeightTitle = if (isGerman) "Gewichtsmessung" else "Weight check"
                    onSave(
                        HealthEntryEntity(
                            id = initial?.id ?: 0L,
                            petId = initial?.petId ?: petId,
                            timestamp = initial?.timestamp ?: System.currentTimeMillis(),
                            category = category,
                            title = if (trimmedTitle.isEmpty() && category == "GEWICHT") defaultWeightTitle else trimmedTitle,
                            weightValue = parsedWeight,
                            notes = notes.trim(),
                            nextDueDate = selectedDueDateMillis,
                            costEuro = parsedCost
                        )
                    )
                }
            ) {
                Text(stringResource(if (isEditing) R.string.action_save else R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )

    if (showDatePicker) {
        val initialUtcMillis = remember(selectedDueDateMillis) {
            selectedDueDateMillis?.let { localMillis ->
                val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
                Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    clear()
                    set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH))
                }.timeInMillis
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcMillis = datePickerState.selectedDateMillis
                        if (utcMillis != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            // Schedule reminders for 09:00 local time on the selected date.
                            selectedDueDateMillis = Calendar.getInstance().apply {
                                clear()
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    9,
                                    0,
                                    0
                                )
                            }.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
