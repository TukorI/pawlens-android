package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.LocalEthologyAiRepository
import com.example.data.local.AppDatabase
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.AppThemeMode
import com.example.data.pro.ProAccessManager
import com.example.data.repository.PetRepository
import com.example.ui.navigation.AppNavigation
import com.example.ui.theme.PawLensTheme
import com.example.ui.viewmodel.EncyclopediaViewModel
import com.example.ui.viewmodel.FoodNutritionViewModel
import com.example.ui.viewmodel.PetProfileViewModel
import com.example.ui.viewmodel.ScannerViewModel

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguageStore.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContext = applicationContext
        val database = AppDatabase.getInstance(appContext)
        val petRepository = PetRepository(
            petDao = database.petDao(),
            scanDao = database.behaviorScanDao(),
            healthDao = database.healthEntryDao(),
            foodDao = database.foodDao()
        )
        val proAccessManager = ProAccessManager(appContext)

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(ScannerViewModel::class.java) -> {
                        ScannerViewModel(
                            petRepository = petRepository,
                            aiRepository = LocalEthologyAiRepository(appContext),
                            context = appContext,
                            proAccessManager = proAccessManager
                        ) as T
                    }
                    modelClass.isAssignableFrom(FoodNutritionViewModel::class.java) -> {
                        FoodNutritionViewModel(
                            foodDao = database.foodDao(),
                            petRepository = petRepository,
                            context = appContext
                        ) as T
                    }
                    modelClass.isAssignableFrom(PetProfileViewModel::class.java) -> {
                        PetProfileViewModel(
                            petRepository = petRepository,
                            context = appContext,
                            proAccessManager = proAccessManager
                        ) as T
                    }
                    modelClass.isAssignableFrom(EncyclopediaViewModel::class.java) -> {
                        EncyclopediaViewModel(LocalEthologyAiRepository(appContext), context = appContext) as T
                    }
                    else -> throw IllegalArgumentException("Unbekanntes ViewModel: ${modelClass.name}")
                }
            }
        }

        val provider = ViewModelProvider(this, factory)
        val scannerViewModel = provider[ScannerViewModel::class.java]
        val foodViewModel = provider[FoodNutritionViewModel::class.java]
        val profileViewModel = provider[PetProfileViewModel::class.java]
        val encyclopediaViewModel = provider[EncyclopediaViewModel::class.java]

        scannerViewModel.refreshLanguage()
        foodViewModel.refreshLanguage()
        profileViewModel.refreshLanguage()
        encyclopediaViewModel.refreshLanguage()

        setContent {
            val themeMode by profileViewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            PawLensTheme(darkTheme = darkTheme) {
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
