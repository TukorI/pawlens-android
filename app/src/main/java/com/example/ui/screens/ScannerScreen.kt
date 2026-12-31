package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.breed.BreedDatabase
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.ImageProcessingUtils
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.TailPosture
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawScreenHeader
import com.example.ui.components.PawSegmentedTabs
import com.example.ui.viewmodel.ScannerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    modifier: Modifier = Modifier,
    photoVersion: Int = 0,
    dataResetCount: Int = 0,
    onOpenTierpass: (PetProfileEntity?) -> Unit = {},
    onSaveActivePetPhoto: (Long, Uri, (Boolean, String?) -> Unit) -> Unit = { _, _, _ -> },
    onOpenSettings: () -> Unit = {}
) {
    val species by viewModel.species.collectAsStateWithLifecycle()
    val observation by viewModel.observation.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val analysisResult by viewModel.analysisResult.collectAsStateWithLifecycle()
    val scanHistory by viewModel.scanHistory.collectAsStateWithLifecycle()
    val savedScanSuccess by viewModel.savedScanSuccess.collectAsStateWithLifecycle()
    val allProfiles by viewModel.allProfiles.collectAsStateWithLifecycle()
    val activePet by viewModel.activePet.collectAsStateWithLifecycle()
    val selectedBreed by viewModel.selectedBreed.collectAsStateWithLifecycle()
    val heroBannerMode by viewModel.heroBannerMode.collectAsStateWithLifecycle()
    val hasCustomHeroPhoto by viewModel.hasCustomHeroPhoto.collectAsStateWithLifecycle()
    val heroPhotoVersion by viewModel.heroPhotoVersion.collectAsStateWithLifecycle()
    val hasExplicitSpeciesSelection by viewModel.hasExplicitSpeciesSelection.collectAsStateWithLifecycle()
    val heroMessage by viewModel.heroMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Merkmale, 1 = Foto & Text
    var showHistorySheet by remember { mutableStateOf(false) }
    var showBreedPickerSheet by remember { mutableStateOf(false) }
    var photoDescriptionInput by remember { mutableStateOf("") }
    var pickedImageUri by remember { mutableStateOf<String?>(null) }
    var pickedPreviewBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var pickedPreviewError by remember { mutableStateOf<String?>(null) }
    var breedSearchText by remember { mutableStateOf("") }
    val visionStatus by viewModel.visionStatus.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshVisionStatus()
    }

    LaunchedEffect(dataResetCount) {
        if (dataResetCount > 0) {
            pickedImageUri = null
            pickedPreviewBitmap = null
            pickedPreviewError = null
            photoDescriptionInput = ""
            breedSearchText = ""
            showHistorySheet = false
            showBreedPickerSheet = false
        }
    }

    LaunchedEffect(pickedImageUri) {
        val uriString = pickedImageUri
        if (uriString == null) {
            pickedPreviewBitmap = null
            pickedPreviewError = null
            return@LaunchedEffect
        }
        pickedPreviewError = null
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                ImageProcessingUtils.decodeSampledOrientedBitmapOrThrow(
                    context = context,
                    uri = Uri.parse(uriString),
                    maxDimensionPx = 1024
                ).asImageBitmap()
            }
        }
        pickedPreviewBitmap = decoded.getOrNull()
        pickedPreviewError = decoded.exceptionOrNull()?.message
            ?: if (decoded.isFailure) {
                if (isGerman) "Die Vorschau für dieses Foto konnte nicht geladen werden."
                else "Could not load the preview for this photo."
            } else null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedImageUri = uri.toString()
            viewModel.resetSavedScanFlag()
        }
    }

    val sheetState = rememberModalBottomSheetState()
    val breedSheetState = rememberModalBottomSheetState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("scanner_screen"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Framed Editorial Hero Banner
        item {
            DynamicHeroBanner(
                mode = heroBannerMode,
                species = species,
                activePet = activePet,
                selectedBreed = selectedBreed,
                hasExplicitSpeciesSelection = hasExplicitSpeciesSelection,
                hasCustomHeroPhoto = hasCustomHeroPhoto,
                petPhotoVersion = photoVersion,
                heroPhotoVersion = heroPhotoVersion,
                heroMessage = heroMessage,
                onSelectMode = { viewModel.setHeroBannerMode(it) },
                onPickCustomHeroPhoto = { viewModel.saveCustomHeroPhoto(it) },
                onRemoveCustomHeroPhoto = { viewModel.removeCustomHeroPhoto() },
                onSaveActivePetPhoto = onSaveActivePetPhoto,
                onHeroError = { viewModel.showHeroMessage(it) },
                onDismissHeroMessage = { viewModel.clearHeroMessage() },
                onOpenHistory = { showHistorySheet = true }
            )
        }

        // Active Pet Selector & Header Section
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PawEyebrow(
                        text = stringResource(R.string.scanner_profile_optional_label),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onOpenTierpass(activePet) },
                        modifier = Modifier.testTag("quick_switch_tierpass_button")
                    ) {
                        Icon(Icons.Default.Pets, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (activePet != null) R.string.nav_profile else R.string.scanner_to_tierpass
                            ),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = activePet == null && selectedBreed == null,
                            onClick = { viewModel.setActivePet(null) },
                            label = {
                                Text(
                                    text = stringResource(R.string.scanner_no_profile),
                                    fontWeight = if (activePet == null && selectedBreed == null) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("no_profile_chip")
                        )
                    }

                    items(allProfiles, key = { it.id }) { pet ->
                        val isCurrent = activePet?.id == pet.id
                        FilterChip(
                            selected = isCurrent,
                            onClick = { viewModel.setActivePet(pet) },
                            leadingIcon = {
                                PetAvatar(
                                    petId = pet.id,
                                    species = pet.species,
                                    photoVersion = photoVersion,
                                    size = 20.dp
                                )
                            },
                            label = {
                                val fallbackBreed = if (isGerman) "Mischling" else "Mixed breed"
                                val shownBreed = BreedDatabase.displayBreedName(pet.breed, pet.species, isGerman)
                                    .ifBlank { fallbackBreed }
                                Text(
                                    text = "${pet.name} ($shownBreed)",
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }

                    item {
                        FilterChip(
                            selected = selectedBreed != null && activePet == null,
                            onClick = { showBreedPickerSheet = true },
                            label = {
                                Text(
                                    selectedBreed?.let { BreedDatabase.localize(it, isGerman).nameGerman }
                                        ?: stringResource(R.string.scanner_pick_breed)
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }

                // Breed Active Notice Strip
                val currentBreed = selectedBreed?.let { BreedDatabase.localize(it, isGerman) }
                    ?: activePet?.let { pet ->
                        BreedDatabase.findBreedByName(
                            pet.breed,
                            isGerman = isGerman,
                            species = if (pet.species == "CAT") PetSpecies.CAT else PetSpecies.DOG
                        )
                    }
                if (currentBreed != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    PawCalloutStrip(
                        accentColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        title = "${currentBreed.species.localizedName(isGerman)} • ${currentBreed.nameGerman}",
                        body = currentBreed.typicalBodyLanguageQuirks,
                        footer = if (isGerman) {
                            "Manuell gewähltes Rasseprofil (nicht automatisch aus Foto erkannt)"
                        } else {
                            "Manually selected breed profile (not automatically detected from photo)"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                PawScreenHeader(
                    eyebrow = if (isGerman) "VERHALTENSANALYSE" else "BEHAVIOR ANALYSIS",
                    title = stringResource(R.string.scanner_title),
                    subtitle = stringResource(R.string.scanner_subtitle)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Species Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = species == PetSpecies.DOG,
                        onClick = { viewModel.setSpecies(PetSpecies.DOG) },
                        label = { Text(stringResource(R.string.species_dog_chip), fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("species_dog_chip"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = species == PetSpecies.CAT,
                        onClick = { viewModel.setSpecies(PetSpecies.CAT) },
                        label = { Text(stringResource(R.string.species_cat_chip), fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("species_cat_chip"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                PawSegmentedTabs(
                    tabs = listOf(
                        stringResource(R.string.scanner_tab_features),
                        stringResource(R.string.scanner_tab_photo)
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    testTags = listOf("tab_features", "tab_photo_situation")
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // TAB 0: Unified Numbered Observation Checklist Card
        if (selectedTab == 0) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PawHairlineCard(cornerRadius = 16.dp) {
                        PostureChecklistRow(
                            stepNumber = 1,
                            title = if (isGerman) "OHRENSTELLUNG" else "EAR POSTURE",
                            selectedLabel = observation.ears.label(isGerman),
                            description = observation.ears.description(isGerman),
                            options = EarPosture.entries.map { it.label(isGerman) to it.description(isGerman) },
                            onSelectIndex = { viewModel.updateEars(EarPosture.entries[it]) },
                            showBottomDivider = true
                        )
                        PostureChecklistRow(
                            stepNumber = 2,
                            title = if (isGerman) "RUTE / SCHWANZ" else "TAIL POSITION",
                            selectedLabel = observation.tail.label(isGerman),
                            description = observation.tail.description(isGerman),
                            options = TailPosture.entries.map { it.label(isGerman) to it.description(isGerman) },
                            onSelectIndex = { viewModel.updateTail(TailPosture.entries[it]) },
                            showBottomDivider = true
                        )
                        PostureChecklistRow(
                            stepNumber = 3,
                            title = if (isGerman) "AUGEN & BLICK" else "EYES & GAZE",
                            selectedLabel = observation.eyes.label(isGerman),
                            description = observation.eyes.description(isGerman),
                            options = EyePosture.entries.map { it.label(isGerman) to it.description(isGerman) },
                            onSelectIndex = { viewModel.updateEyes(EyePosture.entries[it]) },
                            showBottomDivider = true
                        )
                        PostureChecklistRow(
                            stepNumber = 4,
                            title = if (isGerman) "MAUL & SCHNAUZE" else "MOUTH & MUZZLE",
                            selectedLabel = observation.mouth.label(isGerman),
                            description = observation.mouth.description(isGerman),
                            options = MouthPosture.entries.map { it.label(isGerman) to it.description(isGerman) },
                            onSelectIndex = { viewModel.updateMouth(MouthPosture.entries[it]) },
                            showBottomDivider = true
                        )
                        PostureChecklistRow(
                            stepNumber = 5,
                            title = if (isGerman) "KÖRPERHALTUNG" else "BODY POSTURE",
                            selectedLabel = observation.body.label(isGerman),
                            description = observation.body.description(isGerman),
                            options = BodyPosture.entries.map { it.label(isGerman) to it.description(isGerman) },
                            onSelectIndex = { viewModel.updateBody(BodyPosture.entries[it]) },
                            showBottomDivider = false
                        )
                    }

                    Button(
                        onClick = { viewModel.runAnalysis() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("analyze_behavior_button"),
                        shape = RoundedCornerShape(14.dp),
                        enabled = !isAnalyzing
                    ) {
                        if (isAnalyzing) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(stringResource(R.string.scanner_analyzing))
                        } else {
                            Icon(Icons.Default.Visibility, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.scanner_analyze_behavior),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        } else {
            // TAB 1: Photo and Situational Check
            item {
                ScannerPhotoSituationTab(
                    visionStatus = visionStatus,
                    pickedImageUri = pickedImageUri,
                    pickedPreviewBitmap = pickedPreviewBitmap,
                    pickedPreviewError = pickedPreviewError,
                    photoDescriptionInput = photoDescriptionInput,
                    isAnalyzing = isAnalyzing,
                    onDescriptionChange = { photoDescriptionInput = it },
                    onPickPhoto = {
                        try {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } catch (_: ActivityNotFoundException) {
                            pickedPreviewError = if (isGerman) {
                                "Auf diesem Gerät ist keine Foto-Auswahl verfügbar."
                            } else {
                                "No photo picker is available on this device."
                            }
                        }
                    },
                    onClearPhoto = {
                        pickedImageUri = null
                        pickedPreviewBitmap = null
                        pickedPreviewError = null
                        viewModel.clearPickedPhoto()
                    },
                    onAnalyze = {
                        val fallbackDesc = if (isGerman) "Entspanntes Haustier" else "Relaxed pet"
                        viewModel.analyzePhotoUpload(
                            description = photoDescriptionInput.ifBlank { fallbackDesc },
                            photoUriString = pickedImageUri
                        )
                    },
                    onOpenSettings = onOpenSettings
                )
            }
        }

        // ANALYSIS RESULT CARD
        item {
            AnimatedVisibility(visible = analysisResult != null) {
                analysisResult?.let { res ->
                    ScannerAnalysisResultCard(
                        result = res,
                        savedScanSuccess = savedScanSuccess,
                        onSaveScan = { viewModel.saveCurrentScan() }
                    )
                }
            }
        }
    }

    if (showBreedPickerSheet) {
        BreedPickerBottomSheet(
            sheetState = breedSheetState,
            species = species,
            selectedBreed = selectedBreed,
            breedSearchText = breedSearchText,
            onSearchTextChange = { breedSearchText = it },
            onSelectBreed = { breed ->
                viewModel.setSelectedBreed(breed)
                breedSearchText = ""
                showBreedPickerSheet = false
            },
            onDismiss = {
                breedSearchText = ""
                showBreedPickerSheet = false
            }
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ScanHistorySheetContent(
                scanHistory = scanHistory,
                onDeleteScan = { viewModel.deleteScan(it) }
            )
        }
    }
}
