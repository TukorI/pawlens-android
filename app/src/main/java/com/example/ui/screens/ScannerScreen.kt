package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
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
import com.example.data.privacy.ImageProcessingUtils
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.TailPosture
import com.example.ui.viewmodel.ScannerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    photoVersion: Int = 0,
    onOpenTierpass: (PetProfileEntity?) -> Unit = {},
    onSaveActivePetPhoto: (Long, Uri) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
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
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Körpermerkmale, 1 = Foto & Situation
    var showHistorySheet by remember { mutableStateOf(false) }
    var showBreedPickerSheet by remember { mutableStateOf(false) }
    var photoDescriptionInput by remember { mutableStateOf("") }
    var pickedImageUri by remember { mutableStateOf<String?>(null) }
    var pickedPreviewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var breedSearchText by remember { mutableStateOf("") }
    val visionStatus by viewModel.visionStatus.collectAsStateWithLifecycle()
    val proState by viewModel.proState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshVisionStatus()
    }

    LaunchedEffect(pickedImageUri) {
        val uriString = pickedImageUri
        if (uriString == null) {
            pickedPreviewBitmap = null
            return@LaunchedEffect
        }
        pickedPreviewBitmap = withContext(Dispatchers.IO) {
            ImageProcessingUtils.decodeSampledOrientedBitmap(
                context = context,
                uri = Uri.parse(uriString),
                maxDimensionPx = 1024
            )?.asImageBitmap()
        }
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
        // Dynamic & Customizable Hero Banner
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
                onDismissHeroMessage = { viewModel.clearHeroMessage() },
                onOpenHistory = { showHistorySheet = true }
            )
        }

        // Active Pet Selector Section
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.scanner_profile_optional_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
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
                                Text(
                                    text = "${pet.name} (${pet.breed.ifBlank { "Mischling" }})",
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
                            label = { Text(selectedBreed?.nameGerman ?: stringResource(R.string.scanner_pick_breed)) },
                            leadingIcon = { Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }

                // Breed Active Notice Banner
                val currentBreed = selectedBreed ?: activePet?.breed?.let { BreedDatabase.findBreedByName(it) }
                if (currentBreed != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = if (currentBreed.species == PetSpecies.DOG) "🐕" else "🐈", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ausgewählte Rasse (nicht aus Foto erkannt): ${currentBreed.nameGerman}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = currentBreed.typicalBodyLanguageQuirks,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.scanner_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.scanner_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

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

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                stringResource(R.string.scanner_tab_features),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = { Icon(Icons.Default.Pets, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                stringResource(R.string.scanner_tab_photo),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("tab_photo_situation"),
                        icon = { Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // TAB 0: Interactive Feature Selectors
        if (selectedTab == 0) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PostureDropdownCard(
                        title = "1. Ohrenstellung",
                        selectedLabel = observation.ears.labelDe,
                        description = observation.ears.descriptionDe,
                        options = EarPosture.entries.map { it.labelDe to it.descriptionDe },
                        onSelectIndex = { viewModel.updateEars(EarPosture.entries[it]) }
                    )

                    PostureDropdownCard(
                        title = "2. Rute / Schwanz",
                        selectedLabel = observation.tail.labelDe,
                        description = observation.tail.descriptionDe,
                        options = TailPosture.entries.map { it.labelDe to it.descriptionDe },
                        onSelectIndex = { viewModel.updateTail(TailPosture.entries[it]) }
                    )

                    PostureDropdownCard(
                        title = "3. Augen & Blick",
                        selectedLabel = observation.eyes.labelDe,
                        description = observation.eyes.descriptionDe,
                        options = EyePosture.entries.map { it.labelDe to it.descriptionDe },
                        onSelectIndex = { viewModel.updateEyes(EyePosture.entries[it]) }
                    )

                    PostureDropdownCard(
                        title = "4. Maul & Schnauze",
                        selectedLabel = observation.mouth.labelDe,
                        description = observation.mouth.descriptionDe,
                        options = MouthPosture.entries.map { it.labelDe to it.descriptionDe },
                        onSelectIndex = { viewModel.updateMouth(MouthPosture.entries[it]) }
                    )

                    PostureDropdownCard(
                        title = "5. Körperhaltung",
                        selectedLabel = observation.body.labelDe,
                        description = observation.body.descriptionDe,
                        options = BodyPosture.entries.map { it.labelDe to it.descriptionDe },
                        onSelectIndex = { viewModel.updateBody(BodyPosture.entries[it]) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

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
                            Icon(Icons.Default.Psychology, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.scanner_analyze_behavior), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        } else {
            // TAB 1: Photo and Situational Check
            item {
                ScannerPhotoSituationTab(
                    visionStatus = visionStatus,
                    proState = proState,
                    pickedImageUri = pickedImageUri,
                    pickedPreviewBitmap = pickedPreviewBitmap,
                    photoDescriptionInput = photoDescriptionInput,
                    isAnalyzing = isAnalyzing,
                    onDescriptionChange = { photoDescriptionInput = it },
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearPhoto = {
                        pickedImageUri = null
                        pickedPreviewBitmap = null
                        viewModel.clearPickedPhoto()
                    },
                    onAnalyze = {
                        viewModel.analyzePhotoUpload(
                            description = photoDescriptionInput.ifBlank { "Entspanntes Haustier" },
                            photoUriString = pickedImageUri
                        )
                    }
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

    // Modal Bottom Sheet for Breed Picker
    if (showBreedPickerSheet) {
        BreedPickerBottomSheet(
            sheetState = breedSheetState,
            species = species,
            selectedBreed = selectedBreed,
            breedSearchText = breedSearchText,
            onSearchTextChange = { breedSearchText = it },
            onSelectBreed = { breed ->
                viewModel.setSelectedBreed(breed)
                showBreedPickerSheet = false
            },
            onDismiss = { showBreedPickerSheet = false }
        )
    }

    // Modal Bottom Sheet for Scan History
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState
        ) {
            ScanHistorySheetContent(
                scanHistory = scanHistory,
                onDeleteScan = { viewModel.deleteScan(it) }
            )
        }
    }
}
