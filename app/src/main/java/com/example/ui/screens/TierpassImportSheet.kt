package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.data.breed.BreedDatabase
import com.example.model.PetSpecies
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.local.PetProfileEntity
import com.example.data.passport.ParsedPassportEntry
import com.example.data.passport.TierpassScanSource
import com.example.data.privacy.AppLanguageStore
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors
import com.example.ui.viewmodel.TierpassScanUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TierpassScanSheet(
    scanState: TierpassScanUiState,
    existingProfiles: List<PetProfileEntity>,
    currentSelectedPet: PetProfileEntity?,
    onDismiss: () -> Unit,
    onRetryPickPhoto: () -> Unit,
    onAddAnotherPage: () -> Unit = {},
    onCommitImport: (
        targetExistingPet: PetProfileEntity?,
        petProfileDraft: PetProfileEntity,
        selectedEntries: List<ParsedPassportEntry>
    ) -> Unit
) {
    if (scanState is TierpassScanUiState.Idle) return
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("tierpass_scan_sheet")
    ) {
        when (scanState) {
            TierpassScanUiState.Idle -> Unit
            TierpassScanUiState.Scanning -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.tierpass_scan_loading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isGerman) {
                            "Offline-Texterkennung (Tesseract) prüft dein Foto direkt auf dem Gerät. Falls aktiviert, gleicht zusätzlich dein Vision-Dienst Handschrift und Impfaufkleber ab."
                        } else {
                            "Offline text recognition (Tesseract) scans your photo directly on-device. If enabled, your configured vision service also cross-checks handwriting and vaccine stickers."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is TierpassScanUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PawCalloutStrip(
                        accentColor = MaterialTheme.colorScheme.error,
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        title = if (isGerman) "Tierpass konnte nicht gelesen werden" else "Could not read pet passport",
                        body = scanState.message
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Button(onClick = onRetryPickPhoto, modifier = Modifier.weight(1f)) {
                            Text(if (isGerman) "Anderes Foto" else "Other photo")
                        }
                    }
                }
            }
            is TierpassScanUiState.Review -> {
                TierpassReviewContent(
                    scanResult = scanState.result,
                    isAppendingPage = scanState.isAppendingPage,
                    existingProfiles = existingProfiles,
                    currentSelectedPet = currentSelectedPet,
                    onDismiss = onDismiss,
                    onAddAnotherPage = onAddAnotherPage,
                    onCommitImport = onCommitImport
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TierpassReviewContent(
    scanResult: com.example.data.passport.ParsedTierpassResult,
    isAppendingPage: Boolean,
    existingProfiles: List<PetProfileEntity>,
    currentSelectedPet: PetProfileEntity?,
    onDismiss: () -> Unit,
    onAddAnotherPage: () -> Unit,
    onCommitImport: (
        targetExistingPet: PetProfileEntity?,
        petProfileDraft: PetProfileEntity,
        selectedEntries: List<ParsedPassportEntry>
    ) -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val semanticColors = LocalPawSemanticColors.current
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val dateFmt = remember(isGerman, locale) {
        SimpleDateFormat(if (isGerman) "dd.MM.yyyy" else "MMM d, yyyy", locale)
    }

    var targetExistingPetId by remember {
        val trimmedScannedName = scanResult.petName.trim()
        val matchedByName = if (trimmedScannedName.isNotEmpty()) {
            existingProfiles.firstOrNull { it.name.equals(trimmedScannedName, ignoreCase = true) }
        } else {
            null
        }
        mutableStateOf(
            when {
                matchedByName != null -> matchedByName.id
                existingProfiles.isNotEmpty() && trimmedScannedName.isEmpty() ->
                    currentSelectedPet?.id ?: existingProfiles.first().id
                else -> null
            }
        )
    }
    val selectedExistingPet = existingProfiles.firstOrNull { it.id == targetExistingPetId }

    var petName by remember {
        mutableStateOf(scanResult.petName.ifBlank { selectedExistingPet?.name.orEmpty() })
    }
    var species by remember { mutableStateOf(scanResult.species) }
    var breed by remember { mutableStateOf(scanResult.breed) }
    var birthYearText by remember {
        mutableStateOf((scanResult.birthYear ?: (currentYear - 2).coerceAtLeast(1990)).toString())
    }
    var birthYearEdited by remember { mutableStateOf(false) }
    var weightText by remember(locale) {
        mutableStateOf(
            scanResult.weightKg?.let { String.format(locale, "%.1f", it) }
                ?: if (scanResult.species == "CAT") {
                    if (isGerman) "4,5" else "4.5"
                } else {
                    if (isGerman) "10,0" else "10.0"
                }
        )
    }
    var weightEdited by remember { mutableStateOf(false) }
    var chipNumber by remember { mutableStateOf(scanResult.chipNumber) }
    var showRawOcr by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var breedDropdownExpanded by remember { mutableStateOf(false) }

    val petSpeciesEnum = if (species == "DOG") PetSpecies.DOG else PetSpecies.CAT
    val mixedBreedLabel = if (isGerman) "Mischling" else "Mixed breed"
    val breedSuggestions = remember(breed, petSpeciesEnum, isGerman) {
        val matches = BreedDatabase.searchBreeds(breed.trim(), petSpeciesEnum, isGerman = isGerman)
            .map { it.nameGerman }
            .distinct()
        val withMix = if (breed.isBlank() || mixedBreedLabel.contains(breed.trim(), ignoreCase = true) || "mischling".contains(breed.trim(), ignoreCase = true)) {
            listOf(mixedBreedLabel) + matches
        } else {
            matches
        }
        withMix.take(8)
    }

    var nextManualId by remember { mutableLongStateOf(5000L) }
    val seenIncomingIds = remember {
        mutableStateListOf<Long>().apply {
            addAll(scanResult.entries.map { it.tempId })
        }
    }
    val editableEntries = remember {
        mutableStateListOf<ParsedPassportEntry>().apply {
            addAll(scanResult.entries)
        }
    }

    // Merge newly scanned pages into the editable review state without wiping manual edits or deleted entries
    androidx.compose.runtime.LaunchedEffect(scanResult.scannedPageCount, scanResult.entries.size) {
        val hadNoIdentity = petName.isBlank() && breed.isBlank() && chipNumber.isBlank()
        if (petName.isBlank() && scanResult.petName.isNotBlank()) petName = scanResult.petName
        if (breed.isBlank() && scanResult.breed.isNotBlank()) breed = scanResult.breed
        if (chipNumber.isBlank() && scanResult.chipNumber.isNotBlank()) chipNumber = scanResult.chipNumber
        if (!birthYearEdited && scanResult.birthYear != null) {
            birthYearText = scanResult.birthYear.toString()
        }
        if (!weightEdited && scanResult.weightKg != null) {
            weightText = String.format(locale, "%.1f", scanResult.weightKg)
        }
        if (hadNoIdentity && (scanResult.petName.isNotBlank() || scanResult.breed.isNotBlank())) {
            species = scanResult.species
        }
        val knownIds = seenIncomingIds.toSet()
        scanResult.entries.forEach { incoming ->
            if (incoming.tempId !in knownIds) {
                seenIncomingIds.add(incoming.tempId)
                editableEntries.add(incoming)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                PawEyebrow(
                    text = when (scanResult.source) {
                        TierpassScanSource.COMBINED_OCR_AND_VISION -> if (isGerman) {
                            "KOMBI: OFFLINE-OCR + ${scanResult.providerLabel.orEmpty()}"
                        } else {
                            "HYBRID: OFFLINE OCR + ${scanResult.providerLabel.orEmpty()}"
                        }
                        TierpassScanSource.LOCAL_OCR_FALLBACK -> if (isGerman) {
                            "OFFLINE-OCR (VISION-RÜCKFALL)"
                        } else {
                            "OFFLINE OCR (VISION FALLBACK)"
                        }
                        TierpassScanSource.LOCAL_OCR -> if (isGerman) {
                            "100 % OFFLINE-OCR (TESSERACT)"
                        } else {
                            "100% OFFLINE OCR (TESSERACT)"
                        }
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.tierpass_scan_review_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_cancel))
            }
        }

        // Multi-page scan badge & action row
        PawHairlineCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (scanResult.scannedPageCount <= 1) {
                            stringResource(R.string.tierpass_pages_badge_single)
                        } else {
                            stringResource(R.string.tierpass_pages_badge_multi, scanResult.scannedPageCount)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    if (isAppendingPage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                text = stringResource(R.string.tierpass_append_loading),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onAddAnotherPage,
                    enabled = !isAppendingPage,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("tierpass_add_another_page_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.tierpass_add_page_button), maxLines = 1)
                }
            }
        }

        if (!scanResult.warningMessage.isNullOrBlank()) {
            PawCalloutStrip(
                accentColor = semanticColors.statusWarningBar,
                containerColor = semanticColors.statusWarningContainer,
                title = if (isGerman) "Hinweis zur Erkennung" else "Recognition notice",
                body = scanResult.warningMessage
            )
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = semanticColors.statusSafeContainer,
                border = BorderStroke(1.dp, semanticColors.statusSafeBar.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = semanticColors.statusOnSafeContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGerman) {
                            "Bitte prüfe alle erkannten Felder vor dem Speichern."
                        } else {
                            "Please review all detected fields before saving."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = semanticColors.statusOnSafeContainer
                    )
                }
            }
        }

        if (existingProfiles.isNotEmpty()) {
            Text(
                text = if (isGerman) "Ziel im Tierpass" else "Passport destination",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = targetExistingPetId == null,
                    onClick = { targetExistingPetId = null },
                    label = { Text(if (isGerman) "Neues Profil anlegen" else "Create new profile") }
                )
                existingProfiles.forEach { existing ->
                    FilterChip(
                        selected = targetExistingPetId == existing.id,
                        onClick = { targetExistingPetId = existing.id },
                        label = { Text(if (isGerman) "Zu ${existing.name}" else "Add to ${existing.name}") }
                    )
                }
            }
        }

        if (targetExistingPetId == null) {
            PawHairlineCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PawEyebrow(text = if (isGerman) "STAMMDATEN" else "PET DETAILS")
                    OutlinedTextField(
                        value = petName,
                        onValueChange = {
                            petName = it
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
                                .testTag("tierpass_breed_input")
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = birthYearText,
                            onValueChange = {
                                birthYearText = it
                                birthYearEdited = true
                                validationError = null
                            },
                            label = { Text(stringResource(R.string.profile_birth_year_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = {
                                weightText = it
                                weightEdited = true
                                validationError = null
                            },
                            label = { Text(if (isGerman) "Gewicht (kg)" else "Weight (kg)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = chipNumber,
                        onValueChange = { chipNumber = it },
                        label = { Text(if (isGerman) "Chip- / Transponder-Nr." else "Microchip / transponder no.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            val existingPet = selectedExistingPet
            PawHairlineCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PawEyebrow(
                        text = if (isGerman) {
                            "ERGÄNZUNG FÜR ${existingPet?.name.orEmpty()}"
                        } else {
                            "ADD TO ${existingPet?.name.orEmpty()}"
                        }
                    )
                    if (existingPet != null && existingPet.chipNumber.isNotBlank()) {
                        Text(
                            text = if (isGerman) {
                                "Chipnummer (bereits hinterlegt): ${existingPet.chipNumber}"
                            } else {
                                "Microchip (already saved): ${existingPet.chipNumber}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedTextField(
                            value = chipNumber,
                            onValueChange = { chipNumber = it },
                            label = {
                                Text(
                                    if (isGerman) "Fehlende Chipnummer ergänzen (leer = offen lassen)"
                                    else "Add missing microchip (blank = skip)"
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (existingPet != null && existingPet.breed.isNotBlank()) {
                        val localizedExistingBreed = BreedDatabase.displayBreedName(
                            rawBreed = existingPet.breed,
                            speciesCode = existingPet.species,
                            isGerman = isGerman
                        )
                        Text(
                            text = if (isGerman) {
                                "Rasse (bereits hinterlegt): $localizedExistingBreed"
                            } else {
                                "Breed (already saved): $localizedExistingBreed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedTextField(
                            value = breed,
                            onValueChange = { breed = it },
                            label = {
                                Text(
                                    if (isGerman) "Fehlende Rasse ergänzen (leer = offen lassen)"
                                    else "Add missing breed (blank = skip)"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (existingPet != null && existingPet.chipNumber.isNotBlank() && existingPet.breed.isNotBlank()) {
                        Text(
                            text = if (isGerman) {
                                "Vorhandene Stammdaten bleiben unverändert – nur ausgewählte Einträge werden ergänzt."
                            } else {
                                "Existing pet details stay unchanged — only selected entries will be added."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isGerman) {
                    "Erkannte Impfungen & Einträge (${editableEntries.count { it.selected }})"
                } else {
                    "Detected vaccinations & entries (${editableEntries.count { it.selected }})"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = {
                    editableEntries += ParsedPassportEntry(
                        tempId = nextManualId++,
                        selected = true,
                        category = "IMPFUNG",
                        title = if (isGerman) "Impfung" else "Vaccination",
                        recordedDateMillis = System.currentTimeMillis(),
                        nextDueDateMillis = null,
                        notes = ""
                    )
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isGerman) "Eintrag" else "Entry")
            }
        }

        if (editableEntries.isEmpty()) {
            PawHairlineCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) {
                Text(
                    text = if (isGerman) {
                        "Keine Impfzeilen automatisch erkannt. Tippe oben auf „+ Eintrag“, um Impfungen manuell zu ergänzen, oder übernimm nur die Stammdaten."
                    } else {
                        "No vaccination lines detected automatically. Tap \"+ Entry\" above to add vaccinations manually, or import only the pet details."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            editableEntries.forEach { entry ->
                PawHairlineCard(
                    containerColor = if (entry.selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = entry.selected,
                                onCheckedChange = { checked ->
                                    val targetIdx = editableEntries.indexOfFirst { it.tempId == entry.tempId }
                                    if (targetIdx != -1) {
                                        editableEntries[targetIdx] = entry.copy(selected = checked)
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                PawEyebrow(
                                    text = localizedHealthCategoryLabel(entry.category, isGerman),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                val datePrefix = if (isGerman) "Datum" else "Date"
                                val nextPrefix = if (isGerman) "Nächste" else "Next"
                                Text(
                                    text = "$datePrefix: ${dateFmt.format(Date(entry.recordedDateMillis))}" +
                                        (entry.nextDueDateMillis?.let { " • $nextPrefix: ${dateFmt.format(Date(it))}" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                editableEntries.removeAll { it.tempId == entry.tempId }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        OutlinedTextField(
                            value = entry.title,
                            onValueChange = { updated ->
                                val targetIdx = editableEntries.indexOfFirst { it.tempId == entry.tempId }
                                if (targetIdx != -1) {
                                    editableEntries[targetIdx] = entry.copy(title = updated)
                                }
                            },
                            label = { Text(if (isGerman) "Bezeichnung" else "Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (scanResult.rawOcrText.isNotBlank()) {
            PawHairlineCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { showRawOcr = !showRawOcr }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isGerman) "Erkannten OCR-Rohtext anzeigen" else "Show raw OCR text",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = if (showRawOcr) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }
                    AnimatedVisibility(visible = showRawOcr) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = scanResult.rawOcrText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }

        if (validationError != null) {
            Text(
                text = validationError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = {
                val chosenEntries = editableEntries.filter { it.selected && it.title.isNotBlank() }
                if (selectedExistingPet == null) {
                    val trimmedName = petName.trim()
                    val parsedYear = birthYearText.trim().toIntOrNull()
                    val parsedWeight = weightText.trim().replace(',', '.').toDoubleOrNull()
                    when {
                        trimmedName.isEmpty() -> {
                            validationError = if (isGerman) {
                                "Bitte einen Namen für das Tier eingeben."
                            } else {
                                "Please enter a name for the pet."
                            }
                            return@Button
                        }
                        parsedYear == null || parsedYear !in 1990..currentYear -> {
                            validationError = if (isGerman) {
                                "Bitte ein gültiges Geburtsjahr (1990–$currentYear) eingeben."
                            } else {
                                "Please enter a valid birth year (1990–$currentYear)."
                            }
                            return@Button
                        }
                        parsedWeight == null || !parsedWeight.isFinite() || parsedWeight !in 0.1..150.0 -> {
                            validationError = if (isGerman) {
                                "Bitte ein gültiges Gewicht (0,1–150 kg) eingeben."
                            } else {
                                "Please enter a valid weight (0.1–150 kg)."
                            }
                            return@Button
                        }
                        else -> {
                            onCommitImport(
                                null,
                                PetProfileEntity(
                                    name = trimmedName,
                                    species = species,
                                    breed = breed.trim(),
                                    birthYear = parsedYear,
                                    weightKg = parsedWeight,
                                    notes = scanResult.notes.trim(),
                                    chipNumber = chipNumber.trim()
                                ),
                                chosenEntries
                            )
                        }
                    }
                } else {
                    onCommitImport(
                        selectedExistingPet,
                        selectedExistingPet.copy(
                            breed = selectedExistingPet.breed.ifBlank { breed.trim() },
                            chipNumber = selectedExistingPet.chipNumber.ifBlank { chipNumber.trim() }
                        ),
                        chosenEntries
                    )
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("commit_tierpass_import_button")
        ) {
            Text(stringResource(R.string.tierpass_scan_save_button), fontWeight = FontWeight.Bold)
        }
    }
}
