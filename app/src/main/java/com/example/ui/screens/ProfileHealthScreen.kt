package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HealthEntryEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.PetPhotoStore
import com.example.data.reminders.CalendarIcsExporter
import com.example.data.reminders.RecurringReminderHelper
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawScreenHeader
import com.example.ui.viewmodel.PetProfileViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat

@Composable
fun ProfileHealthScreen(
    viewModel: PetProfileViewModel,
    modifier: Modifier = Modifier,
    showPetSwitcher: Boolean = true,
    onOpenScannerWithPet: (PetProfileEntity) -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val petPhotoStore = remember(context) { PetPhotoStore(context) }
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val selectedPet by viewModel.selectedPet.collectAsStateWithLifecycle()
    val healthEntries by viewModel.petHealthEntries.collectAsStateWithLifecycle()
    val medications by viewModel.petMedications.collectAsStateWithLifecycle()
    val vetContact by viewModel.vetContact.collectAsStateWithLifecycle()
    val operationMessage by viewModel.operationMessage.collectAsStateWithLifecycle()
    val operationIsError by viewModel.operationIsError.collectAsStateWithLifecycle()
    val photoVersion by viewModel.photoVersion.collectAsStateWithLifecycle()
    val tierpassScanState by viewModel.tierpassScanState.collectAsStateWithLifecycle()
    val isLiveSearchEnabled by viewModel.isLiveSearchEnabled.collectAsStateWithLifecycle()
    val nearbyPlaces by viewModel.nearbyPlaces.collectAsStateWithLifecycle()
    val nearbyLocationLabel by viewModel.nearbyLocationLabel.collectAsStateWithLifecycle()
    val nearbyError by viewModel.nearbyError.collectAsStateWithLifecycle()
    val isSearchingNearby by viewModel.isSearchingNearby.collectAsStateWithLifecycle()
    val savedWeatherQuery by viewModel.savedWeatherQuery.collectAsStateWithLifecycle()
    val walkWeatherReport by viewModel.walkWeatherReport.collectAsStateWithLifecycle()
    val walkWeatherError by viewModel.walkWeatherError.collectAsStateWithLifecycle()
    val isLoadingWeather by viewModel.isLoadingWeather.collectAsStateWithLifecycle()

    val openVetEditorRequest by viewModel.openVetEditorRequest.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshPrivacySettings()
    }

    var showAddPetDialog by remember { mutableStateOf(false) }
    var petToEdit by remember { mutableStateOf<PetProfileEntity?>(null) }
    var showAddEntryDialog by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<HealthEntryEntity?>(null) }
    var entryToRepeat by remember { mutableStateOf<HealthEntryEntity?>(null) }
    var showAddMedicationDialog by remember { mutableStateOf(false) }
    var medicationToEdit by remember { mutableStateOf<MedicationEntity?>(null) }
    var petToDelete by remember { mutableStateOf<PetProfileEntity?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCropIsAppend by remember { mutableStateOf(false) }
    var showEmergencySheet by remember { mutableStateOf(false) }
    var showVetEditorDialog by remember { mutableStateOf(false) }
    var showVaccinationTemplatesSheet by remember { mutableStateOf(false) }
    var pendingIcsEntries by remember { mutableStateOf<Pair<PetProfileEntity, List<HealthEntryEntity>>?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val entryDateFmt = remember(isGerman, locale) {
        SimpleDateFormat(if (isGerman) "dd. MMMM yyyy" else "MMM d, yyyy", locale)
    }

    LaunchedEffect(openVetEditorRequest) {
        if (openVetEditorRequest) {
            showVetEditorDialog = true
            viewModel.consumeOpenVetEditorRequest()
        }
    }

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

    val icsSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        val pending = pendingIcsEntries
        pendingIcsEntries = null
        if (uri != null && pending != null) {
            viewModel.exportEntriesToIcsUri(uri, pending.first, pending.second)
        }
    }

    fun exportAppointmentsToCalendar(pet: PetProfileEntity, entries: List<HealthEntryEntity>) {
        if (entries.isEmpty()) return
        val safePet = pet.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Pet" }
        val fileName = if (entries.size == 1) {
            val safeTitle = entries.first().title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
            val fallbackTitle = if (isGerman) "Termin" else "Event"
            "PawLens_${safePet}_${safeTitle.ifBlank { fallbackTitle }}.ics"
        } else {
            val suffix = if (isGerman) "Termine" else "Calendar"
            "PawLens_${safePet}_$suffix.ics"
        }
        coroutineScope.launch {
            val ics = CalendarIcsExporter.buildIcsForEntries(
                pet = pet,
                entries = entries,
                isGerman = isGerman
            )
            val cacheResult = CalendarIcsExporter.writeIcsToShareCache(context, fileName, ics)
            val cachedFile = cacheResult.getOrNull()
            if (cachedFile != null) {
                val contentUri = runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cachedFile)
                }.getOrNull()
                if (contentUri != null) {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "text/calendar")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val opened = runCatching {
                        context.startActivity(viewIntent)
                    }.isSuccess
                    if (opened) return@launch
                }
            }
            // Fallback to SAF document save if no calendar app handles text/calendar
            pendingIcsEntries = pet to entries
            try {
                icsSaveLauncher.launch(fileName)
            } catch (_: ActivityNotFoundException) {
                pendingIcsEntries = null
                viewModel.showOperationError(
                    if (isGerman) "Auf diesem Gerät wurde keine Kalender-App oder Dateiverwaltung gefunden."
                    else "No calendar app or file manager was found on this device."
                )
            }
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

    val tierpassPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    fun launchTierpassScanner(appendToCurrentReview: Boolean = false) {
        pendingCropIsAppend = appendToCurrentReview
        try {
            tierpassPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            pendingCropIsAppend = false
            viewModel.showOperationError(
                if (isGerman) "Auf diesem Gerät ist keine Foto-Auswahl verfügbar."
                else "No photo picker is available on this device."
            )
        }
    }

    LaunchedEffect(profiles, selectedPet) {
        if (profiles.isEmpty()) {
            if (selectedPet != null) {
                viewModel.selectPet(null)
            }
        } else {
            val current = selectedPet
            val matching = current?.let { sel -> profiles.firstOrNull { it.id == sel.id } }
            when {
                matching == null -> viewModel.selectPet(profiles.first())
                matching != current -> viewModel.selectPet(matching)
            }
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
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedPet != null) {
                FloatingActionButton(
                    onClick = { showAddEntryDialog = true },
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
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                PawScreenHeader(
                    eyebrow = stringResource(R.string.profile_header_eyebrow),
                    title = stringResource(R.string.nav_profile),
                    subtitle = stringResource(R.string.profile_subtitle),
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showEmergencySheet = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("profile_emergency_button")
                            ) {
                                Icon(
                                    Icons.Default.Emergency,
                                    contentDescription = stringResource(R.string.emergency_button_cd),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.emergency_button_label), maxLines = 1)
                            }
                            Button(
                                onClick = { showAddPetDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("add_pet_profile_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_new), maxLines = 1)
                            }
                        }
                    }
                )
            }

            if (operationMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (operationIsError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(
                            1.dp,
                            if (operationIsError) MaterialTheme.colorScheme.error.copy(alpha = 0.3f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        ),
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

            // Hybrid Paper Passport Scanner Entry Card
            item {
                PawHairlineCard(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f),
                    modifier = Modifier.testTag("tierpass_scanner_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PawEyebrow(
                            text = if (isGerman) "OFFLINE-OCR + VISION-KOMBI" else "OFFLINE OCR + VISION HYBRID",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = stringResource(R.string.tierpass_scan_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.tierpass_scan_card_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { launchTierpassScanner() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scan_paper_tierpass_button")
                        ) {
                            Icon(
                                Icons.Default.DocumentScanner,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.tierpass_scan_button), maxLines = 1)
                        }
                    }
                }
            }

            // Pet Profile Selector Row
            item {
                if (profiles.isEmpty()) {
                    PawHairlineCard(
                        cornerRadius = 16.dp,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PawEyebrow(text = stringResource(R.string.profile_empty_eyebrow))
                            Text(
                                text = stringResource(R.string.profile_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.profile_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showAddPetDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("empty_state_create_pet_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.profile_empty_create_btn), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { launchTierpassScanner() },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("empty_state_scan_tierpass_button")
                                ) {
                                    Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.profile_empty_scan_btn), maxLines = 1)
                                }
                            }
                        }
                    }
                } else if (showPetSwitcher) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(profiles, key = { it.id }) { pet ->
                            val isSelected = pet.id == selectedPet?.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectPet(pet) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PetAvatar(
                                        petId = pet.id,
                                        species = pet.species,
                                        photoVersion = photoVersion,
                                        size = 32.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = pet.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        val speciesFallback = stringResource(
                                            if (pet.species == "DOG") R.string.species_dog_chip else R.string.species_cat_chip
                                        )
                                        Text(
                                            text = pet.breed.ifBlank { speciesFallback },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Pet Detail Card (Passport Layout)
            item {
                selectedPet?.let { pet ->
                    PetProfileDetailCard(
                        pet = pet,
                        photoVersion = photoVersion,
                        petPhotoStore = petPhotoStore,
                        onPickPhoto = {
                            try {
                                petPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } catch (_: ActivityNotFoundException) {
                                viewModel.showOperationError(
                                    if (isGerman) "Auf diesem Gerät ist keine Foto-Auswahl verfügbar."
                                    else "No photo picker is available on this device."
                                )
                            }
                        },
                        onRemovePhoto = { viewModel.removePetPhoto(pet.id) },
                        onEditProfile = { petToEdit = pet },
                        onDeleteProfile = { petToDelete = pet },
                        onOpenScanner = { onOpenScannerWithPet(pet) },
                        onExportPdf = {
                            val safeFileName = pet.name
                                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                                .ifBlank { if (isGerman) "Tier" else "Pet" }
                            try {
                                val prefix = if (isGerman) "PawLens_Tierpass_" else "PawLens_Passport_"
                                pdfExportLauncher.launch("$prefix$safeFileName.pdf")
                            } catch (_: ActivityNotFoundException) {
                                viewModel.showOperationError(
                                    if (isGerman) "Auf diesem Gerät wurde kein Dateimanager zum Speichern gefunden."
                                    else "No file manager was found on this device to save the PDF."
                                )
                            }
                        }
                    )
                }
            }

            // Vaccination Traffic-Light Status Card
            if (selectedPet != null) {
                item {
                    VaccinationStatusCard(
                        entries = healthEntries,
                        onEntryClick = { entryToEdit = it },
                        onOpenScheduleTemplates = { showVaccinationTemplatesSheet = true }
                    )
                }

                // Recurring Medication & Dosage Planner Card
                item {
                    MedicationPlannerCard(
                        medications = medications,
                        onAddClick = { showAddMedicationDialog = true },
                        onEditClick = { medicationToEdit = it },
                        onDeleteClick = { viewModel.deleteMedication(it) },
                        onToggleSlot = { med, slot -> viewModel.toggleMedicationSlot(med, slot) }
                    )
                }
            }

            // Emergency Vet Contact Card
            item {
                VetEmergencyCard(
                    vetContact = vetContact,
                    onSave = { viewModel.saveVetContact(it) }
                )
            }

            // Opt-in Open-Meteo Walk Weather & Paw Protection Warnings
            item {
                WalkWeatherCard(
                    isLiveSearchEnabled = isLiveSearchEnabled,
                    savedLocationQuery = savedWeatherQuery,
                    report = walkWeatherReport,
                    errorMessage = walkWeatherError,
                    isLoading = isLoadingWeather,
                    onSearch = { query -> viewModel.searchWalkWeather(query) },
                    onClear = { viewModel.clearWalkWeather(clearSavedQuery = true) },
                    onOpenSettings = onOpenSettings
                )
            }

            // Opt-in OpenStreetMap Nearby Vets, Clinics & Dog Parks
            item {
                NearbyPlacesCard(
                    isLiveSearchEnabled = isLiveSearchEnabled,
                    places = nearbyPlaces,
                    locationLabel = nearbyLocationLabel,
                    errorMessage = nearbyError,
                    isSearching = isSearchingNearby,
                    hasExistingVetContact = vetContact.hasAnyInfo,
                    onSearch = { query, radiusMeters, category ->
                        viewModel.searchNearbyPlaces(query, radiusMeters, category)
                    },
                    onClearResults = { viewModel.clearNearbyResults() },
                    onSaveAsVetContact = { viewModel.saveVetContact(it) },
                    onOpenSettings = onOpenSettings
                )
            }

            // Upcoming reminders countdown
            selectedPet?.let { pet ->
                val upcomingForExport = healthEntries.filter { it.nextDueDate != null }
                item {
                    UpcomingRemindersCard(
                        entries = healthEntries,
                        onEntryClick = { entryToEdit = it },
                        onRepeatEntry = { entryToRepeat = it },
                        onExportAllIcs = if (upcomingForExport.isNotEmpty()) {
                            { exportAppointmentsToCalendar(pet, upcomingForExport) }
                        } else null
                    )
                }
            }

            // Weight progression chart & yearly vet cost overview
            selectedPet?.let { pet ->
                item {
                    WeightChartCard(
                        entries = healthEntries,
                        currentWeightKg = pet.weightKg
                    )
                }
                item {
                    VetCostSummaryCard(entries = healthEntries)
                }
            }

            // Health Entries List Header
            if (selectedPet != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            PawEyebrow(text = stringResource(R.string.profile_history_eyebrow))
                            Text(
                                text = if (isGerman) {
                                    "Gesundheitseinträge (${healthEntries.size})"
                                } else {
                                    "Health entries (${healthEntries.size})"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (healthEntries.isEmpty()) {
                    item {
                        PawHairlineCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_entries_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(healthEntries, key = { it.id }) { entry ->
                        val activePetForIcs = selectedPet
                        HealthEntryItemCard(
                            entry = entry,
                            dateFmt = entryDateFmt,
                            onEdit = { entryToEdit = entry },
                            onDelete = { viewModel.deleteHealthEntry(entry) },
                            onRepeatDone = if (entry.nextDueDate != null) {
                                { entryToRepeat = entry }
                            } else null,
                            onExportIcs = if (activePetForIcs != null && (entry.nextDueDate != null || entry.category != "GEWICHT")) {
                                { exportAppointmentsToCalendar(activePetForIcs, listOf(entry)) }
                            } else null
                        )
                    }
                }
            }
        }
    }

    TierpassScanSheet(
        scanState = tierpassScanState,
        existingProfiles = profiles,
        currentSelectedPet = selectedPet,
        onDismiss = { viewModel.dismissTierpassScan() },
        onRetryPickPhoto = { launchTierpassScanner(appendToCurrentReview = false) },
        onAddAnotherPage = { launchTierpassScanner(appendToCurrentReview = true) },
        onCommitImport = { targetExistingPet, draft, entries ->
            if (entries.any { it.nextDueDateMillis != null }) {
                requestNotificationPermissionIfNeeded()
            }
            viewModel.commitTierpassImport(targetExistingPet, draft, entries)
        }
    )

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

    // Add or Edit Medication Dialog
    if ((showAddMedicationDialog || medicationToEdit != null) && currentPet != null) {
        MedicationEditorDialog(
            petName = currentPet.name,
            petId = currentPet.id,
            initial = medicationToEdit,
            onDismiss = {
                showAddMedicationDialog = false
                medicationToEdit = null
            },
            onSave = { saved ->
                viewModel.saveMedication(saved)
                showAddMedicationDialog = false
                medicationToEdit = null
            }
        )
    }

    petToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { petToDelete = null },
            title = {
                Text(
                    if (isGerman) "Profil „${target.name}“ löschen?"
                    else "Delete profile “${target.name}”?"
                )
            },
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

    pendingCropUri?.let { cropUri ->
        val appendMode = pendingCropIsAppend
        TierpassCropSheet(
            imageUri = cropUri,
            onDismiss = {
                pendingCropUri = null
                pendingCropIsAppend = false
            },
            onScan = { rotationDegrees, cropRect ->
                pendingCropUri = null
                pendingCropIsAppend = false
                if (appendMode) {
                    viewModel.appendTierpassPageScan(cropUri, rotationDegrees, cropRect)
                } else {
                    viewModel.scanTierpassPhoto(cropUri, rotationDegrees, cropRect)
                }
            }
        )
    }

    if (showEmergencySheet) {
        EmergencyModeSheet(
            pet = selectedPet,
            vetContact = vetContact,
            onDismiss = { showEmergencySheet = false },
            onOpenVetSettings = {
                showEmergencySheet = false
                showVetEditorDialog = true
            }
        )
    }

    if (showVaccinationTemplatesSheet && currentPet != null) {
        VaccinationTemplateSheet(
            pet = currentPet,
            existingEntries = healthEntries,
            onDismiss = { showVaccinationTemplatesSheet = false },
            onApply = { chosenItems, baseDateMillis ->
                requestNotificationPermissionIfNeeded()
                viewModel.applyVaccinationTemplate(currentPet, chosenItems, baseDateMillis)
                showVaccinationTemplatesSheet = false
            }
        )
    }

    if (showVetEditorDialog) {
        VetContactEditorDialog(
            vetContact = vetContact,
            onDismiss = { showVetEditorDialog = false },
            onSave = { updated ->
                viewModel.saveVetContact(updated)
                showVetEditorDialog = false
            }
        )
    }

    entryToRepeat?.let { targetEntry ->
        AlertDialog(
            onDismissRequest = { entryToRepeat = null },
            title = { Text(stringResource(R.string.reminder_repeat_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.reminder_repeat_dialog_body, targetEntry.title),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RecurringReminderHelper.STANDARD_INTERVAL_MONTHS.forEach { months ->
                        OutlinedButton(
                            onClick = {
                                requestNotificationPermissionIfNeeded()
                                viewModel.completeAndScheduleRecurringReminder(targetEntry, months)
                                entryToRepeat = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("repeat_interval_${months}m_button")
                        ) {
                            Text(
                                text = RecurringReminderHelper.formatIntervalLabel(months, isGerman),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { entryToRepeat = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
