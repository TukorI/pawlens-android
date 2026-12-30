package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.HeroBannerMode
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeroBannerPickerSheet(
    mode: HeroBannerMode,
    activePet: PetProfileEntity?,
    activePetPhotoFile: File?,
    hasCustomHeroPhoto: Boolean,
    customHeroFileState: File?,
    heroPhotoVersion: Int,
    heroMessage: String?,
    onDismiss: () -> Unit,
    onDismissHeroMessage: () -> Unit,
    onSelectMode: (HeroBannerMode) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onRemoveCustomHeroPhoto: () -> Unit,
    onPickActivePetPhoto: () -> Unit
) {
    val context = LocalContext.current
    val isGerman = remember(context) { AppLanguageStore.isGerman(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.hero_picker_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.hero_picker_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (heroMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = heroMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissHeroMessage) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.hero_dismiss_cd),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 1. Dynamic mode option
            val isDynamicSelected = mode == HeroBannerMode.DYNAMIC
            Surface(
                onClick = {
                    onSelectMode(HeroBannerMode.DYNAMIC)
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                color = if (isDynamicSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                border = if (isDynamicSelected) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_mode_dynamic")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.hero_mode_dynamic_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.hero_mode_dynamic_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isDynamicSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.hero_selected_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. Bundled photography thumbnails
            Text(
                text = stringResource(R.string.hero_section_presets),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroPresetCard(
                    title = stringResource(R.string.hero_preset_dog_cat),
                    resId = R.drawable.img_hero_dog_cat,
                    selected = mode == HeroBannerMode.DOG_AND_CAT,
                    onClick = {
                        onSelectMode(HeroBannerMode.DOG_AND_CAT)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hero_mode_dog_cat")
                )
                HeroPresetCard(
                    title = stringResource(R.string.hero_preset_dog),
                    resId = R.drawable.img_hero_dog,
                    selected = mode == HeroBannerMode.DOG,
                    onClick = {
                        onSelectMode(HeroBannerMode.DOG)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hero_mode_dog")
                )
                HeroPresetCard(
                    title = stringResource(R.string.hero_preset_cat),
                    resId = R.drawable.img_hero_cat,
                    selected = mode == HeroBannerMode.CAT,
                    onClick = {
                        onSelectMode(HeroBannerMode.CAT)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hero_mode_cat")
                )
            }

            // 3. Own photo options
            Text(
                text = stringResource(R.string.hero_section_own_photo),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            if (hasCustomHeroPhoto && customHeroFileState != null) {
                val isCustomSelected = mode == HeroBannerMode.CUSTOM_PHOTO
                Surface(
                    onClick = {
                        onSelectMode(HeroBannerMode.CUSTOM_PHOTO)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCustomSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = if (isCustomSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_mode_custom")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(customHeroFileState)
                                .memoryCacheKey("hero_custom_thumb_$heroPhotoVersion")
                                .diskCacheKey("hero_custom_thumb_$heroPhotoVersion")
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.hero_custom_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(72.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hero_custom_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(
                                    if (isCustomSelected) R.string.hero_custom_active else R.string.hero_custom_tap
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onRemoveCustomHeroPhoto,
                            modifier = Modifier.testTag("hero_remove_custom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.hero_custom_delete_cd),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onPickCustomPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_pick_gallery_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (hasCustomHeroPhoto) R.string.hero_pick_other else R.string.hero_pick_gallery
                    )
                )
            }

            if (activePet != null) {
                OutlinedButton(
                    onClick = onPickActivePetPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_set_active_pet_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pets,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activePetPhotoFile != null) {
                            if (isGerman) "Tierfoto von „${activePet.name}“ ändern" else "Change photo for \"${activePet.name}\""
                        } else {
                            if (isGerman) "Foto für „${activePet.name}“ setzen" else "Set photo for \"${activePet.name}\""
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPresetCard(
    title: String,
    @DrawableRes resId: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = modifier
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(resId).crossfade(true).build(),
                    contentDescription = title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.hero_selected_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .size(20.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .align(Alignment.CenterHorizontally)
            )
        }
    }
}
