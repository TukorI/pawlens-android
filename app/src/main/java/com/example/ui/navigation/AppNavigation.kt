package com.example.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    SCANNER("Dolmetscher", Icons.Filled.Psychology, Icons.Outlined.Psychology, "nav_scanner"),
    FOOD("Ernährung", Icons.Filled.Fastfood, Icons.Outlined.Fastfood, "nav_food"),
    PROFILE("Tier-Pass", Icons.Filled.Pets, Icons.Outlined.Pets, "nav_profile"),
    ENCYCLOPEDIA("Lexikon", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_encyclopedia"),
    SETTINGS("Datenschutz", Icons.Filled.Security, Icons.Outlined.Security, "nav_settings")
}

@Composable
fun AppNavigation(
    scannerViewModel: ScannerViewModel,
    foodViewModel: FoodNutritionViewModel,
    profileViewModel: PetProfileViewModel,
    encyclopediaViewModel: EncyclopediaViewModel,
    modifier: Modifier = Modifier
) {
    var currentDestination by remember { mutableStateOf(NavDestination.SCANNER) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                tonalElevation = 6.dp
            ) {
                NavDestination.entries.forEach { dest ->
                    val isSelected = currentDestination == dest
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentDestination = dest },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.title
                            )
                        },
                        label = { Text(dest.title) },
                        modifier = Modifier.testTag(dest.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        when (currentDestination) {
            NavDestination.SCANNER -> ScannerScreen(
                viewModel = scannerViewModel,
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.FOOD -> FoodNutritionScreen(
                viewModel = foodViewModel,
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.PROFILE -> ProfileHealthScreen(
                viewModel = profileViewModel,
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.ENCYCLOPEDIA -> EncyclopediaScreen(
                viewModel = encyclopediaViewModel,
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.SETTINGS -> SettingsPrivacyScreen(
                profileViewModel = profileViewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
