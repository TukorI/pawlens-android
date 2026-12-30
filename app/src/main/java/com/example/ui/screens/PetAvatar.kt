package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.PetPhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun PetAvatar(
    petId: Long,
    species: String,
    photoVersion: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val store = remember(context) { PetPhotoStore(context) }

    val photoFile by produceState<File?>(
        initialValue = null,
        key1 = petId,
        key2 = photoVersion
    ) {
        value = if (!isInspection && petId > 0L) {
            withContext(Dispatchers.IO) { store.getPhotoFile(petId) }
        } else {
            null
        }
    }

    val isDog = species == "DOG"
    val containerColor = if (isDog) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val iconTint = if (isDog) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.25f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            val currentFile = photoFile
            if (currentFile != null) {
                val cacheKey = "pet_avatar_${petId}_$photoVersion"
                val request = remember(currentFile, cacheKey, context) {
                    ImageRequest.Builder(context)
                        .data(currentFile)
                        .memoryCacheKey(cacheKey)
                        .diskCacheKey(cacheKey)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = stringResource(R.string.pet_avatar_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val isGerman = remember(context) { AppLanguageStore.isGerman(context) }
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = if (isDog) {
                        if (isGerman) "Hund" else "Dog"
                    } else {
                        if (isGerman) "Katze" else "Cat"
                    },
                    tint = iconTint,
                    modifier = Modifier.size((size * 0.54f).coerceIn(12.dp, 28.dp))
                )
            }
        }
    }
}
