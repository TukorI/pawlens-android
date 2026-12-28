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
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.example.R
import com.example.ui.screens.EncyclopediaScreen
import com.example.ui.screens.FoodNutritionScreen
import com.example.ui.screens.ProPromptSheet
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
    SCANNER(R.string.nav_scanner, Icons.Filled.Psychology, Icons.Outlined.Psychology, "nav_scanner"),
    FOOD(R.string.nav_food, Icons.Filled.Fastfood, Icons.Outlined.Fastfood, "nav_food"),
    PROFILE(R.string.nav_profile, Icons.Filled.Pets, Icons.Outlined.Pets, "nav_profile"),
    ENCYCLOPEDIA(R.string.nav_encyclopedia, Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_encyclopedia"),
    SETTINGS(R.string.nav_settings, Icons.Filled.Security, Icons.Outlined.Security, "nav_settings")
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
    val photoVersion by profileViewModel.photoVersion.collectAsStateWithLifecycle()
    val dataResetCount by profileViewModel.dataResetCount.collectAsStateWithLifecycle()
    val proState by profileViewModel.proState.collectAsStateWithLifecycle()
    val proPromptReason by profileViewModel.proPromptReason.collectAsStateWithLifecycle()
    val proFeedback by profileViewModel.proActivationFeedback.collectAsStateWithLifecycle()

    LaunchedEffect(dataResetCount) {
        if (dataResetCount > 0) {
            scannerViewModel.refreshHeroBanner()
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
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
                Scaffold(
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
                        CurrentDestinationContent(
                            currentDestination = currentDestination,
                            scannerViewModel = scannerViewModel,
                            foodViewModel = foodViewModel,
                            profileViewModel = profileViewModel,
                            encyclopediaViewModel = encyclopediaViewModel,
                            photoVersion = photoVersion,
                            onNavigateTo = { currentDestination = it },
                            modifier = Modifier.widthIn(max = 840.dp)
                        )
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(tonalElevation = 6.dp) {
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
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                CurrentDestinationContent(
                    currentDestination = currentDestination,
                    scannerViewModel = scannerViewModel,
                    foodViewModel = foodViewModel,
                    profileViewModel = profileViewModel,
                    encyclopediaViewModel = encyclopediaViewModel,
                    photoVersion = photoVersion,
                    onNavigateTo = { currentDestination = it },
                    modifier = Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                )
            }
        }
    }

    proPromptReason?.let { reason ->
        ProPromptSheet(
            reason = reason,
            proState = proState,
            feedback = proFeedback,
            onActivateKey = { profileViewModel.activateProLicenseKey(it) },
            onRemoveKey = { profileViewModel.removeProLicenseKey() },
            onDismiss = { profileViewModel.dismissProPrompt() }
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
    onNavigateTo: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    when (currentDestination) {
        NavDestination.SCANNER -> ScannerScreen(
            viewModel = scannerViewModel,
            photoVersion = photoVersion,
            onOpenTierpass = { pet ->
                if (pet != null) {
                    profileViewModel.selectPet(pet)
                }
                onNavigateTo(NavDestination.PROFILE)
            },
            onSaveActivePetPhoto = { petId, uri ->
                profileViewModel.savePetPhoto(petId, uri)
            },
            modifier = modifier
        )
        NavDestination.FOOD -> FoodNutritionScreen(
            viewModel = foodViewModel,
            modifier = modifier
        )
        NavDestination.PROFILE -> ProfileHealthScreen(
            viewModel = profileViewModel,
            onOpenScannerWithPet = { pet ->
                scannerViewModel.setActivePet(pet)
                onNavigateTo(NavDestination.SCANNER)
            },
            modifier = modifier
        )
        NavDestination.ENCYCLOPEDIA -> EncyclopediaScreen(
            viewModel = encyclopediaViewModel,
            modifier = modifier
        )
        NavDestination.SETTINGS -> SettingsPrivacyScreen(
            profileViewModel = profileViewModel,
            modifier = modifier
        )
    }
}
