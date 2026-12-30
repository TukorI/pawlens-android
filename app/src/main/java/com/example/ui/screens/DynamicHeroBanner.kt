package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.breed.BreedInfo
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.HeroBannerMode
import com.example.data.privacy.HeroBannerStore
import com.example.data.privacy.PetPhotoStore
import com.example.model.PetSpecies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface ResolvedHeroVisual {
    val badgeLabel: String
    val contentDescription: String

    data class LocalFile(
        val file: File,
        val cacheKey: String,
        override val badgeLabel: String,
        override val contentDescription: String
    ) : ResolvedHeroVisual

    data class BundledDrawable(
        @DrawableRes val resId: Int,
        override val badgeLabel: String,
        override val contentDescription: String
    ) : ResolvedHeroVisual
}

@Composable
internal fun DynamicHeroBanner(
    mode: HeroBannerMode,
    species: PetSpecies,
    activePet: PetProfileEntity?,
    selectedBreed: BreedInfo?,
    hasExplicitSpeciesSelection: Boolean,
    hasCustomHeroPhoto: Boolean,
    petPhotoVersion: Int,
    heroPhotoVersion: Int,
    heroMessage: String?,
    onSelectMode: (HeroBannerMode) -> Unit,
    onPickCustomHeroPhoto: (Uri) -> Unit,
    onRemoveCustomHeroPhoto: () -> Unit,
    onSaveActivePetPhoto: (Long, Uri, (Boolean, String?) -> Unit) -> Unit,
    onHeroError: (String) -> Unit,
    onDismissHeroMessage: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isGerman = remember(context) { AppLanguageStore.isGerman(context) }
    val petPhotoStore = remember(context) { PetPhotoStore(context) }
    val heroBannerStore = remember(context) { HeroBannerStore(context) }
    var showPickerSheet by remember { mutableStateOf(false) }

    val activePetPhotoFile by produceState<File?>(
        initialValue = null,
        key1 = activePet?.id,
        key2 = petPhotoVersion
    ) {
        val petId = activePet?.id ?: 0L
        value = if (petId > 0L) {
            withContext(Dispatchers.IO) { petPhotoStore.getPhotoFile(petId) }
        } else {
            null
        }
    }

    val customHeroFileState by produceState<File?>(
        initialValue = null,
        key1 = hasCustomHeroPhoto,
        key2 = heroPhotoVersion
    ) {
        value = if (hasCustomHeroPhoto) {
            withContext(Dispatchers.IO) { heroBannerStore.getCustomPhotoFile() }
        } else {
            null
        }
    }

    val resolvedVisual = remember(
        mode,
        species,
        activePet?.id,
        activePet?.name,
        selectedBreed?.id,
        hasExplicitSpeciesSelection,
        activePetPhotoFile,
        petPhotoVersion,
        customHeroFileState,
        heroPhotoVersion,
        isGerman
    ) {
        resolveHeroVisual(
            mode = mode,
            species = species,
            activePet = activePet,
            selectedBreed = selectedBreed,
            hasExplicitSpeciesSelection = hasExplicitSpeciesSelection,
            activePetPhotoFile = activePetPhotoFile,
            petPhotoVersion = petPhotoVersion,
            customHeroPhotoFile = customHeroFileState,
            heroPhotoVersion = heroPhotoVersion,
            isGerman = isGerman
        )
    }

    val customBannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomHeroPhoto(uri)
        }
    }

    val activePetPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val pet = activePet
        if (uri != null && pet != null) {
            onSaveActivePetPhoto(pet.id, uri) { success, errorMessage ->
                if (success) {
                    onSelectMode(HeroBannerMode.DYNAMIC)
                } else {
                    onHeroError(
                        errorMessage ?: if (isGerman) {
                            "Das Tierfoto konnte nicht gespeichert werden."
                        } else {
                            "Could not save the pet photo."
                        }
                    )
                }
            }
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_dog_cat)
    } else {
        null
    }

    val imageRequest = remember(resolvedVisual, context) {
        val builder = ImageRequest.Builder(context).crossfade(350)
        when (resolvedVisual) {
            is ResolvedHeroVisual.LocalFile -> builder
                .data(resolvedVisual.file)
                .memoryCacheKey(resolvedVisual.cacheKey)
                .diskCacheKey(resolvedVisual.cacheKey)
                .build()
            is ResolvedHeroVisual.BundledDrawable -> builder
                .data(resolvedVisual.resId)
                .build()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(188.dp)
            .testTag("dynamic_hero_banner"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageRequest,
                contentDescription = resolvedVisual.contentDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Crisp editorial bottom scrim instead of muddy bleed-out
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.14f),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.48f)
                        )
                    )
            )

            // Bottom-start framed status pill
            Surface(
                onClick = { showPickerSheet = true },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("hero_badge_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (mode == HeroBannerMode.DYNAMIC) Icons.Default.AutoAwesome else Icons.Default.Pets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = resolvedVisual.badgeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Top-end framed quick actions: Change hero photo + Scan history
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showPickerSheet = true },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), CircleShape)
                        .testTag("hero_photo_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = stringResource(R.string.hero_change_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), CircleShape)
                        .testTag("history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = stringResource(R.string.hero_history_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (heroMessage != null && !showPickerSheet) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp)
                .testTag("hero_error_banner")
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = heroMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismissHeroMessage) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        }
    }

    if (showPickerSheet) {
        HeroBannerPickerSheet(
            mode = mode,
            activePet = activePet,
            activePetPhotoFile = activePetPhotoFile,
            hasCustomHeroPhoto = hasCustomHeroPhoto,
            customHeroFileState = customHeroFileState,
            heroPhotoVersion = heroPhotoVersion,
            heroMessage = heroMessage,
            onDismiss = {
                onDismissHeroMessage()
                showPickerSheet = false
            },
            onDismissHeroMessage = onDismissHeroMessage,
            onSelectMode = onSelectMode,
            onPickCustomPhoto = {
                try {
                    customBannerPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } catch (_: ActivityNotFoundException) {
                    onHeroError(
                        if (isGerman) "Auf diesem Gerät ist keine Foto-Auswahl verfügbar."
                        else "No photo picker is available on this device."
                    )
                }
            },
            onRemoveCustomHeroPhoto = onRemoveCustomHeroPhoto,
            onPickActivePetPhoto = {
                try {
                    activePetPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } catch (_: ActivityNotFoundException) {
                    onHeroError(
                        if (isGerman) "Auf diesem Gerät ist keine Foto-Auswahl verfügbar."
                        else "No photo picker is available on this device."
                    )
                }
            }
        )
    }
}

private fun resolveHeroVisual(
    mode: HeroBannerMode,
    species: PetSpecies,
    activePet: PetProfileEntity?,
    selectedBreed: BreedInfo?,
    hasExplicitSpeciesSelection: Boolean,
    activePetPhotoFile: File?,
    petPhotoVersion: Int,
    customHeroPhotoFile: File?,
    heroPhotoVersion: Int,
    isGerman: Boolean
): ResolvedHeroVisual {
    return when (mode) {
        HeroBannerMode.CUSTOM_PHOTO -> {
            if (customHeroPhotoFile != null) {
                ResolvedHeroVisual.LocalFile(
                    file = customHeroPhotoFile,
                    cacheKey = "hero_custom_$heroPhotoVersion",
                    badgeLabel = if (isGerman) "Eigenes Foto" else "Custom photo",
                    contentDescription = if (isGerman) "Eigenes PawLens Titelbild" else "Custom PawLens header photo"
                )
            } else {
                resolveDynamicHeroVisual(
                    species = species,
                    activePet = activePet,
                    selectedBreed = selectedBreed,
                    hasExplicitSpeciesSelection = hasExplicitSpeciesSelection,
                    activePetPhotoFile = activePetPhotoFile,
                    petPhotoVersion = petPhotoVersion,
                    isGerman = isGerman
                )
            }
        }
        HeroBannerMode.DOG_AND_CAT -> ResolvedHeroVisual.BundledDrawable(
            resId = R.drawable.img_hero_dog_cat,
            badgeLabel = if (isGerman) "Hund & Katze" else "Dog & Cat",
            contentDescription = if (isGerman) {
                "Hund und Katze ruhen friedlich nebeneinander"
            } else {
                "Dog and cat resting peacefully side by side"
            }
        )
        HeroBannerMode.DOG -> ResolvedHeroVisual.BundledDrawable(
            resId = R.drawable.img_hero_dog,
            badgeLabel = if (isGerman) "Hund" else "Dog",
            contentDescription = if (isGerman) {
                "Entspannter Hund im warmen Sonnenlicht"
            } else {
                "Relaxed dog in warm sunlight"
            }
        )
        HeroBannerMode.CAT -> ResolvedHeroVisual.BundledDrawable(
            resId = R.drawable.img_hero_cat,
            badgeLabel = if (isGerman) "Katze" else "Cat",
            contentDescription = if (isGerman) {
                "Ruhige Katze am sonnigen Fensterplatz"
            } else {
                "Calm cat resting by a sunny window"
            }
        )
        HeroBannerMode.DYNAMIC -> resolveDynamicHeroVisual(
            species = species,
            activePet = activePet,
            selectedBreed = selectedBreed,
            hasExplicitSpeciesSelection = hasExplicitSpeciesSelection,
            activePetPhotoFile = activePetPhotoFile,
            petPhotoVersion = petPhotoVersion,
            isGerman = isGerman
        )
    }
}

private fun resolveDynamicHeroVisual(
    species: PetSpecies,
    activePet: PetProfileEntity?,
    selectedBreed: BreedInfo?,
    hasExplicitSpeciesSelection: Boolean,
    activePetPhotoFile: File?,
    petPhotoVersion: Int,
    isGerman: Boolean
): ResolvedHeroVisual {
    if (activePet != null && activePetPhotoFile != null) {
        return ResolvedHeroVisual.LocalFile(
            file = activePetPhotoFile,
            cacheKey = "hero_pet_${activePet.id}_$petPhotoVersion",
            badgeLabel = activePet.name,
            contentDescription = if (isGerman) "Tierfoto von ${activePet.name}" else "Pet photo of ${activePet.name}"
        )
    }
    if (hasExplicitSpeciesSelection || activePet != null || selectedBreed != null) {
        return if (species == PetSpecies.DOG) {
            ResolvedHeroVisual.BundledDrawable(
                resId = R.drawable.img_hero_dog,
                badgeLabel = activePet?.name ?: if (isGerman) "Hund" else "Dog",
                contentDescription = if (isGerman) {
                    "Entspannter Hund im warmen Sonnenlicht"
                } else {
                    "Relaxed dog in warm sunlight"
                }
            )
        } else {
            ResolvedHeroVisual.BundledDrawable(
                resId = R.drawable.img_hero_cat,
                badgeLabel = activePet?.name ?: if (isGerman) "Katze" else "Cat",
                contentDescription = if (isGerman) {
                    "Ruhige Katze am sonnigen Fensterplatz"
                } else {
                    "Calm cat resting by a sunny window"
                }
            )
        }
    }
    return ResolvedHeroVisual.BundledDrawable(
        resId = R.drawable.img_hero_dog_cat,
        badgeLabel = if (isGerman) "Hund & Katze" else "Dog & Cat",
        contentDescription = if (isGerman) {
            "Hund und Katze ruhen friedlich nebeneinander"
        } else {
            "Dog and cat resting peacefully side by side"
        }
    )
}
