package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.PetPhotoStore
import com.example.data.pro.ProFeatureReason
import com.example.ui.viewmodel.PetProfileViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProfileHealthScreen(
    viewModel: PetProfileViewModel,
    onOpenScannerWithPet: (PetProfileEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val petPhotoStore = remember(context) { PetPhotoStore(context) }
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val selectedPet by viewModel.selectedPet.collectAsStateWithLifecycle()
    val healthEntries by viewModel.petHealthEntries.collectAsStateWithLifecycle()
    val vetContact by viewModel.vetContact.collectAsStateWithLifecycle()
    val operationMessage by viewModel.operationMessage.collectAsStateWithLifecycle()
    val operationIsError by viewModel.operationIsError.collectAsStateWithLifecycle()
    val photoVersion by viewModel.photoVersion.collectAsStateWithLifecycle()
    val proState by viewModel.proState.collectAsStateWithLifecycle()

    var showAddPetDialog by remember { mutableStateOf(false) }
    var petToEdit by remember { mutableStateOf<PetProfileEntity?>(null) }
    var showAddEntryDialog by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<HealthEntryEntity?>(null) }
    var petToDelete by remember { mutableStateOf<PetProfileEntity?>(null) }
    val entryDateFmt = remember { SimpleDateFormat("dd. MMMM yyyy", Locale.GERMANY) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Graceful no-op if denied; entry is still saved locally. */ }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPetPassportPdf(uri)
        }
    }

    val petPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val pet = selectedPet
        if (uri != null && pet != null) {
            viewModel.savePetPhoto(pet.id, uri)
        }
    }

    LaunchedEffect(profiles) {
        if (selectedPet == null && profiles.isNotEmpty()) {
            viewModel.selectPet(profiles.first())
        } else if (selectedPet != null && profiles.none { it.id == selectedPet?.id } && profiles.isNotEmpty()) {
            viewModel.selectPet(profiles.first())
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_health_screen"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedPet != null) {
                FloatingActionButton(
                    onClick = {
                        if (viewModel.canAddHealthEntry(healthEntries.size)) {
                            showAddEntryDialog = true
                        } else {
                            viewModel.openProPrompt(ProFeatureReason.UNLIMITED_HEALTH_ENTRIES)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_health_entry_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.profile_add_entry_cd))
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_profile),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.profile_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (viewModel.canCreatePetProfile(profiles.size)) {
                                showAddPetDialog = true
                            } else {
                                viewModel.openProPrompt(ProFeatureReason.UNLIMITED_PETS)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_pet_profile_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_new), maxLines = 1)
                    }
                }
            }

            if (operationMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (operationIsError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = operationMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (operationIsError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearOperationMessage() }) {
                                Text(stringResource(R.string.action_ok))
                            }
                        }
                    }
                }
            }

            // Emergency Vet Contact Card
            item {
                VetEmergencyCard(
                    vetContact = vetContact,
                    onSave = { viewModel.saveVetContact(it) }
                )
            }

            // Pet Profile Selector Row
            item {
                if (profiles.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = stringResource(R.string.profile_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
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
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.selectPet(pet) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PetAvatar(
                                        petId = pet.id,
                                        species = pet.species,
                                        photoVersion = photoVersion,
                                        size = 34.dp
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
            }

            // Selected Pet Detail Card
            item {
                selectedPet?.let { pet ->
                    PetProfileDetailCard(
                        pet = pet,
                        photoVersion = photoVersion,
                        petPhotoStore = petPhotoStore,
                        onPickPhoto = {
                            petPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemovePhoto = { viewModel.removePetPhoto(pet.id) },
                        onEditProfile = { petToEdit = pet },
                        onDeleteProfile = { petToDelete = pet },
                        onOpenScanner = { onOpenScannerWithPet(pet) },
                        onExportPdf = {
                            if (proState.isPro) {
                                val safeFileName = pet.name
                                    .replace(Regex("[^A-Za-z0-9_-]"), "_")
                                    .ifBlank { "Tier" }
                                pdfExportLauncher.launch("PawLens_Tierpass_$safeFileName.pdf")
                            } else {
                                viewModel.openProPrompt(ProFeatureReason.PDF_EXPORT)
                            }
                        }
                    )
                }
            }

            // Upcoming reminders countdown
            if (selectedPet != null) {
                item {
                    UpcomingRemindersCard(
                        entries = healthEntries,
                        isPro = proState.isPro,
                        onUnlockPro = { viewModel.openProPrompt(ProFeatureReason.WEIGHT_CHART_AND_REMINDERS) },
                        onEntryClick = { entryToEdit = it }
                    )
                }
            }

            // Weight progression chart
            selectedPet?.let { pet ->
                item {
                    WeightChartCard(
                        entries = healthEntries,
                        currentWeightKg = pet.weightKg,
                        isPro = proState.isPro,
                        onUnlockPro = { viewModel.openProPrompt(ProFeatureReason.WEIGHT_CHART_AND_REMINDERS) }
                    )
                }
            }

            // Health Entries List Header
            item {
                Text(
                    text = "Gesundheitseinträge (${healthEntries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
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
                            text = stringResource(R.string.profile_entries_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                items(healthEntries, key = { it.id }) { entry ->
                    HealthEntryItemCard(
                        entry = entry,
                        dateFmt = entryDateFmt,
                        onEdit = { entryToEdit = entry },
                        onDelete = { viewModel.deleteHealthEntry(entry) }
                    )
                }
            }
        }
    }

    // Add or Edit Pet Profile Dialog
    if (showAddPetDialog || petToEdit != null) {
        PetProfileEditorDialog(
            initial = petToEdit,
            onDismiss = {
                showAddPetDialog = false
                petToEdit = null
            },
            onSave = { saved ->
                viewModel.saveProfile(saved)
                showAddPetDialog = false
                petToEdit = null
            }
        )
    }

    // Add or Edit Health Entry Dialog
    val currentPet = selectedPet
    if ((showAddEntryDialog || entryToEdit != null) && currentPet != null) {
        HealthEntryEditorDialog(
            petName = currentPet.name,
            petId = currentPet.id,
            initial = entryToEdit,
            onDismiss = {
                showAddEntryDialog = false
                entryToEdit = null
            },
            onSave = { saved ->
                if (saved.nextDueDate != null) {
                    requestNotificationPermissionIfNeeded()
                }
                if (saved.id == 0L) {
                    viewModel.addHealthEntry(saved)
                } else {
                    viewModel.updateHealthEntry(saved)
                }
                showAddEntryDialog = false
                entryToEdit = null
            }
        )
    }

    petToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { petToDelete = null },
            title = { Text("Profil „${target.name}“ löschen?") },
            text = { Text(stringResource(R.string.profile_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProfile(target)
                        petToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { petToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
