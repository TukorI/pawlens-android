package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import com.example.R
import com.example.data.local.PetProfileEntity
import com.example.model.PetSpecies
import com.example.ui.components.GlobalPetSwitcherBar
import com.example.ui.screens.EmergencyModeSheet
import com.example.ui.screens.EncyclopediaScreen
import com.example.ui.screens.FoodNutritionScreen
import com.example.ui.screens.ProfileHealthScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.viewmodel.EncyclopediaViewModel
import com.example.ui.viewmodel.FoodNutritionViewModel
import com.example.ui.viewmodel.PetProfileViewModel
import com.example.ui.viewmodel.ScannerViewModel

enum class NavDestination(
    @StringRes val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    SCANNER(R.string.nav_scanner, Icons.Filled.Visibility, Icons.Outlined.Visibility, "nav_scanner"),
    FOOD(R.string.nav_food, Icons.Filled.Restaurant, Icons.Outlined.Restaurant, "nav_food"),
    PROFILE(R.string.nav_profile, Icons.Filled.Pets, Icons.Outlined.Pets, "nav_profile"),
    ENCYCLOPEDIA(
        R.string.nav_encyclopedia,
        Icons.AutoMirrored.Filled.MenuBook,
        Icons.AutoMirrored.Outlined.MenuBook,
        "nav_encyclopedia"
    ),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun AppNavigation(
    scannerViewModel: ScannerViewModel,
    foodViewModel: FoodNutritionViewModel,
    profileViewModel: PetProfileViewModel,
    encyclopediaViewModel: EncyclopediaViewModel,
    modifier: Modifier = Modifier
) {
    var currentDestination by rememberSaveable { mutableStateOf(NavDestination.SCANNER) }
    var showGlobalEmergency by rememberSaveable { mutableStateOf(false) }
    val photoVersion by profileViewModel.photoVersion.collectAsStateWithLifecycle()
    val dataResetCount by profileViewModel.dataResetCount.collectAsStateWithLifecycle()
    val profiles by profileViewModel.profiles.collectAsStateWithLifecycle()
    val selectedPet by profileViewModel.selectedPet.collectAsStateWithLifecycle()
    val vetContact by profileViewModel.vetContact.collectAsStateWithLifecycle()

    var initialPetSynced by rememberSaveable { mutableStateOf(false) }
    var lastSyncedPet by remember { mutableStateOf<PetProfileEntity?>(null) }

    val onSelectGlobalPet: (PetProfileEntity) -> Unit = { pet ->
        profileViewModel.selectPet(pet)
        scannerViewModel.setActivePet(pet)
        foodViewModel.applyPetProfile(pet)
        foodViewModel.setSpeciesFilter(if (pet.species == "CAT") PetSpecies.CAT else PetSpecies.DOG)
        lastSyncedPet = pet
        initialPetSynced = true
    }

    LaunchedEffect(profiles, selectedPet, dataResetCount) {
        if (profiles.isEmpty()) {
            initialPetSynced = false
            lastSyncedPet = null
            if (selectedPet != null) {
                profileViewModel.selectPet(null)
            }
            return@LaunchedEffect
        }

        val target = when {
            selectedPet == null -> profiles.first()
            else -> profiles.firstOrNull { it.id == selectedPet?.id } ?: profiles.first()
        }

        if (target != selectedPet) {
            profileViewModel.selectPet(target)
        }

        if (!initialPetSynced) {
            onSelectGlobalPet(target)
        } else {
            val previous = lastSyncedPet
            if (previous == null ||
                previous.id != target.id ||
                previous.species != target.species
            ) {
                foodViewModel.applyPetProfile(target)
                foodViewModel.setSpeciesFilter(if (target.species == "CAT") PetSpecies.CAT else PetSpecies.DOG)
                if (previous?.id != target.id) {
                    scannerViewModel.setActivePet(target)
                }
                lastSyncedPet = target
            } else if (previous.weightKg != target.weightKg) {
                foodViewModel.setCalcWeight(target.weightKg)
                lastSyncedPet = target
            }
        }
    }

    val showGlobalSwitcher = profiles.isNotEmpty() && currentDestination != NavDestination.SETTINGS

    LaunchedEffect(dataResetCount) {
        if (dataResetCount > 0) {
            scannerViewModel.resetAfterDataClear()
            foodViewModel.resetAfterDataClear()
            encyclopediaViewModel.resetAfterDataClear()
        }
    }

    LaunchedEffect(photoVersion) {
        if (photoVersion > 0) {
            scannerViewModel.refreshHeroBanner()
        }
    }

    LaunchedEffect(currentDestination) {
        when (currentDestination) {
            NavDestination.SCANNER -> scannerViewModel.refreshVisionStatus()
            NavDestination.FOOD -> foodViewModel.refreshPrivacySettings()
            NavDestination.PROFILE -> profileViewModel.refreshPrivacySettings()
            NavDestination.ENCYCLOPEDIA -> encyclopediaViewModel.refreshPrivacySettings()
            else -> Unit
        }
    }

    BackHandler(enabled = currentDestination != NavDestination.SCANNER) {
        currentDestination = NavDestination.SCANNER
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                ) {
                    NavDestination.entries.forEach { dest ->
                        val isSelected = currentDestination == dest
                        val label = stringResource(dest.titleRes)
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { currentDestination = dest },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
                VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 840.dp)
                        ) {
                            if (showGlobalSwitcher) {
                                GlobalPetSwitcherBar(
                                    profiles = profiles,
                                    selectedPetId = selectedPet?.id,
                                    photoVersion = photoVersion,
                                    onSelectPet = onSelectGlobalPet,
                                    onOpenEmergency = { showGlobalEmergency = true }
                                )
                            }
                            CurrentDestinationContent(
                                currentDestination = currentDestination,
                                scannerViewModel = scannerViewModel,
                                foodViewModel = foodViewModel,
                                profileViewModel = profileViewModel,
                                encyclopediaViewModel = encyclopediaViewModel,
                                photoVersion = photoVersion,
                                dataResetCount = dataResetCount,
                                showProfilePetSwitcher = !showGlobalSwitcher,
                                onSelectGlobalPet = onSelectGlobalPet,
                                onNavigateTo = { currentDestination = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            NavDestination.entries.forEach { dest ->
                                val isSelected = currentDestination == dest
                                val label = stringResource(dest.titleRes)
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                ) {
                    if (showGlobalSwitcher) {
                        GlobalPetSwitcherBar(
                            profiles = profiles,
                            selectedPetId = selectedPet?.id,
                            photoVersion = photoVersion,
                            onSelectPet = onSelectGlobalPet,
                            onOpenEmergency = { showGlobalEmergency = true }
                        )
                    }
                    CurrentDestinationContent(
                        currentDestination = currentDestination,
                        scannerViewModel = scannerViewModel,
                        foodViewModel = foodViewModel,
                        profileViewModel = profileViewModel,
                        encyclopediaViewModel = encyclopediaViewModel,
                        photoVersion = photoVersion,
                        dataResetCount = dataResetCount,
                        showProfilePetSwitcher = !showGlobalSwitcher,
                        onSelectGlobalPet = onSelectGlobalPet,
                        onNavigateTo = { currentDestination = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showGlobalEmergency) {
        EmergencyModeSheet(
            pet = selectedPet,
            vetContact = vetContact,
            onDismiss = { showGlobalEmergency = false },
            onOpenVetSettings = {
                showGlobalEmergency = false
                profileViewModel.requestOpenVetEditor()
                currentDestination = NavDestination.PROFILE
            }
        )
    }
}

@Composable
private fun CurrentDestinationContent(
    currentDestination: NavDestination,
    scannerViewModel: ScannerViewModel,
    foodViewModel: FoodNutritionViewModel,
    profileViewModel: PetProfileViewModel,
    encyclopediaViewModel: EncyclopediaViewModel,
    photoVersion: Int,
    dataResetCount: Int,
    showProfilePetSwitcher: Boolean,
    onSelectGlobalPet: (PetProfileEntity) -> Unit,
    onNavigateTo: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    when (currentDestination) {
        NavDestination.SCANNER -> ScannerScreen(
            viewModel = scannerViewModel,
            photoVersion = photoVersion,
            dataResetCount = dataResetCount,
            onOpenTierpass = { pet ->
                if (pet != null) {
                    onSelectGlobalPet(pet)
                }
                onNavigateTo(NavDestination.PROFILE)
            },
            onSaveActivePetPhoto = { petId, uri, onResult ->
                profileViewModel.savePetPhoto(petId, uri, onResult)
            },
            onOpenSettings = { onNavigateTo(NavDestination.SETTINGS) },
            modifier = modifier
        )
        NavDestination.FOOD -> FoodNutritionScreen(
            viewModel = foodViewModel,
            onOpenSettings = { onNavigateTo(NavDestination.SETTINGS) },
            modifier = modifier
        )
        NavDestination.PROFILE -> ProfileHealthScreen(
            viewModel = profileViewModel,
            showPetSwitcher = showProfilePetSwitcher,
            onOpenScannerWithPet = { pet ->
                onSelectGlobalPet(pet)
                onNavigateTo(NavDestination.SCANNER)
            },
            onOpenSettings = { onNavigateTo(NavDestination.SETTINGS) },
            modifier = modifier
        )
        NavDestination.ENCYCLOPEDIA -> EncyclopediaScreen(
            viewModel = encyclopediaViewModel,
            onOpenSettings = { onNavigateTo(NavDestination.SETTINGS) },
            modifier = modifier
        )
        NavDestination.SETTINGS -> SettingsPrivacyScreen(
            profileViewModel = profileViewModel,
            modifier = modifier
        )
    }
}
