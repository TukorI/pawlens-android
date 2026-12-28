package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.data.ai.LocalEthologyAiRepository
import com.example.data.local.AppDatabase
import com.example.data.repository.PetRepository
import com.example.ui.navigation.AppNavigation
import com.example.ui.theme.PawLensTheme
import com.example.ui.viewmodel.EncyclopediaViewModel
import com.example.ui.viewmodel.FoodNutritionViewModel
import com.example.ui.viewmodel.PetProfileViewModel
import com.example.ui.viewmodel.ScannerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val petRepository = PetRepository(
            petDao = database.petDao(),
            scanDao = database.behaviorScanDao(),
            healthDao = database.healthEntryDao()
        )
        val aiRepository = LocalEthologyAiRepository(applicationContext)

        val scannerViewModel = ScannerViewModel(petRepository, aiRepository, applicationContext)
        val foodViewModel = FoodNutritionViewModel()
        val profileViewModel = PetProfileViewModel(petRepository, applicationContext)
        val encyclopediaViewModel = EncyclopediaViewModel(aiRepository, context = applicationContext)

        setContent {
            PawLensTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(
                        scannerViewModel = scannerViewModel,
                        foodViewModel = foodViewModel,
                        profileViewModel = profileViewModel,
                        encyclopediaViewModel = encyclopediaViewModel
                    )
                }
            }
        }
    }
}
