package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.ui.viewmodel.PetProfileViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ProfileHealthScreen(
    viewModel: PetProfileViewModel,
    modifier: Modifier = Modifier
) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val selectedPet by viewModel.selectedPet.collectAsStateWithLifecycle()
    val healthEntries by viewModel.petHealthEntries.collectAsStateWithLifecycle()

    var showAddPetDialog by remember { mutableStateOf(false) }
    var showAddEntryDialog by remember { mutableStateOf(false) }

    // Auto-select first pet if none selected
    LaunchedEffect(profiles) {
        if (selectedPet == null && profiles.isNotEmpty()) {
            viewModel.selectPet(profiles.first())
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_health_screen"),
        floatingActionButton = {
            if (selectedPet != null) {
                FloatingActionButton(
                    onClick = { showAddEntryDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_health_entry_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Eintrag hinzufügen")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Screen Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Tier-Pass & Gesundheit",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Impfungen, Tierarzt-Termine & Gewichtsverlauf",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { showAddPetDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_pet_profile_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Neues Tier")
                    }
                }
            }

            // Pet Profile Selector Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(profiles, key = { it.id }) { pet ->
                        val isSelected = pet.id == selectedPet?.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .clickable { viewModel.selectPet(pet) }
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (pet.species == "DOG") "🐕" else "🐈",
                                    fontSize = 20.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = pet.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = pet.breed.ifBlank { if (pet.species == "DOG") "Hund" else "Katze" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Pet Detail Card
            item {
                selectedPet?.let { pet ->
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                    val age = (currentYear - pet.birthYear).coerceAtLeast(0)

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (pet.species == "DOG") "🐕" else "🐈",
                                            fontSize = 26.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = pet.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${pet.breed} • $age Jahre alt",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                IconButton(onClick = { viewModel.deleteProfile(pet) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Profil löschen",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Gewicht", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        Text("${pet.weightKg} kg", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Geburtsjahr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        Text("${pet.birthYear}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Chip-Nr.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        Text(pet.chipNumber.ifBlank { "Keine" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (pet.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Notizen: ${pet.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Health Entries List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gesundheits-Historie (${healthEntries.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (healthEntries.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Noch keine Einträge für dieses Tier.\nTippe unten auf '+' um eine Impfung, Wurmkur oder ein Gewicht zu erfassen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                items(healthEntries, key = { it.id }) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                val (icon, tint) = when (entry.category) {
                                    "IMPFUNG" -> Icons.Default.Vaccines to MaterialTheme.colorScheme.primary
                                    "GEWICHT" -> Icons.Default.MonitorWeight to MaterialTheme.colorScheme.secondary
                                    else -> Icons.Default.MedicalServices to MaterialTheme.colorScheme.tertiary
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(tint.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(entry.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    if (entry.weightValue != null) {
                                        Text("Gemessen: ${entry.weightValue} kg", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (entry.notes.isNotBlank()) {
                                        Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (entry.nextDueDate != null) {
                                        Text(
                                            "Fällig: " + SimpleDateFormat("dd. MMMM yyyy", Locale.GERMANY).format(Date(entry.nextDueDate)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        SimpleDateFormat("dd. MMMM yyyy", Locale.GERMANY).format(Date(entry.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            IconButton(onClick = { viewModel.deleteHealthEntry(entry) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Add New Pet
    if (showAddPetDialog) {
        var name by remember { mutableStateOf("") }
        var species by remember { mutableStateOf("DOG") }
        var breed by remember { mutableStateOf("") }
        var birthYear by remember { mutableStateOf("2023") }
        var weight by remember { mutableStateOf("10.0") }
        var notes by remember { mutableStateOf("") }
        var chipNumber by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddPetDialog = false },
            title = { Text("Neues Haustier anlegen", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name des Tieres*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = species == "DOG",
                            onClick = { species = "DOG" },
                            label = { Text("🐕 Hund") }
                        )
                        FilterChip(
                            selected = species == "CAT",
                            onClick = { species = "CAT" },
                            label = { Text("🐈 Katze") }
                        )
                    }

                    OutlinedTextField(
                        value = breed,
                        onValueChange = { breed = it },
                        label = { Text("Rasse") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val petSpeciesEnum = if (species == "DOG") com.example.model.PetSpecies.DOG else com.example.model.PetSpecies.CAT
                    val popularBreeds = com.example.data.breed.BreedDatabase.breeds.filter { it.species == petSpeciesEnum }.take(4)
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(popularBreeds) { b ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { breed = b.nameGerman }
                            ) {
                                Text(
                                    text = b.nameGerman,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = birthYear,
                            onValueChange = { birthYear = it },
                            label = { Text("Geburtsjahr") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it },
                            label = { Text("Gewicht (kg)") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Besonderheiten / Notizen") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chipNumber,
                        onValueChange = { chipNumber = it },
                        label = { Text("Chipnummer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.saveProfile(
                                PetProfileEntity(
                                    name = name.trim(),
                                    species = species,
                                    breed = breed.trim(),
                                    birthYear = birthYear.toIntOrNull() ?: 2023,
                                    weightKg = weight.toDoubleOrNull() ?: 10.0,
                                    notes = notes.trim(),
                                    chipNumber = chipNumber.trim()
                                )
                            )
                            showAddPetDialog = false
                        }
                    }
                ) {
                    Text("Speichern")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPetDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // Dialog: Add Health Entry
    if (showAddEntryDialog && selectedPet != null) {
        var category by remember { mutableStateOf("IMPFUNG") }
        var title by remember { mutableStateOf("") }
        var weightVal by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var dueDateText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddEntryDialog = false },
            title = { Text("Gesundheits-Eintrag für ${selectedPet?.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = category == "IMPFUNG",
                            onClick = { category = "IMPFUNG" },
                            label = { Text("Impfung") }
                        )
                        FilterChip(
                            selected = category == "GEWICHT",
                            onClick = { category = "GEWICHT" },
                            label = { Text("Gewicht") }
                        )
                        FilterChip(
                            selected = category == "TIERARZT",
                            onClick = { category = "TIERARZT" },
                            label = { Text("Tierarzt") }
                        )
                        FilterChip(
                            selected = category == "WURMKUR",
                            onClick = { category = "WURMKUR" },
                            label = { Text("Wurmkur") }
                        )
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Titel (z.B. Tollwut-Impfung, Jahres-Check)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (category == "GEWICHT") {
                        OutlinedTextField(
                            value = weightVal,
                            onValueChange = { weightVal = it },
                            label = { Text("Gewicht in kg") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notizen / Befund") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dueDateText,
                        onValueChange = { dueDateText = it },
                        label = { Text("Nächster Termin/Jahr (dd.MM.yyyy)") },
                        placeholder = { Text("31.12.2027") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val petId = selectedPet?.id ?: return@Button
                        if (title.isNotBlank() || category == "GEWICHT") {
                            val w = weightVal.toDoubleOrNull()
                            val dueDate = dueDateText.takeIf { it.isNotBlank() }?.let {
                                runCatching {
                                    SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).parse(it)?.time
                                }.getOrNull()
                            }
                            viewModel.addHealthEntry(
                                HealthEntryEntity(
                                    petId = petId,
                                    category = category,
                                    title = if (title.isBlank() && category == "GEWICHT") "Gewichts-Messung" else title.trim(),
                                    weightValue = w,
                                    notes = notes.trim(),
                                    nextDueDate = dueDate
                                )
                            )
                            showAddEntryDialog = false
                        }
                    }
                ) {
                    Text("Hinzufügen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEntryDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}
