package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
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
    modifier: Modifier = Modifier,
    emojiFontSizeSp: Float = (size.value * 0.52f).coerceIn(12f, 28f)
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

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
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
            Text(
                text = if (species == "DOG") "🐕" else "🐈",
                fontSize = emojiFontSizeSp.sp
            )
        }
    }
}
