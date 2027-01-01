package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.PetPhotoStore
import com.example.data.reminders.MedicationPlannerHelper
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@Composable
internal fun PetProfileDetailCard(
    pet: PetProfileEntity,
    photoVersion: Int,
    petPhotoStore: PetPhotoStore,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onEditProfile: () -> Unit,
    onDeleteProfile: () -> Unit,
    onOpenScanner: () -> Unit,
    onExportPdf: () -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val age = (currentYear - pet.birthYear).coerceAtLeast(0)
    val hasSavedPhoto by produceState(initialValue = false, pet.id, photoVersion) {
        value = withContext(Dispatchers.IO) { petPhotoStore.hasPhoto(pet.id) }
    }

    PawHairlineCard(
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
        cornerRadius = 16.dp
    ) {
        // Passport Cobalt-Slate Header Band
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.tertiary)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onPickPhoto)
                            .testTag("pet_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        PetAvatar(
                            petId = pet.id,
                            species = pet.species,
                            photoVersion = photoVersion,
                            size = 58.dp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = stringResource(R.string.profile_change_photo_cd),
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        PawEyebrow(
                            text = if (isGerman) "DIGITALER TIERPASS" else "DIGITAL PET PASSPORT",
                            color = MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = pet.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val ageLabel = if (isGerman) {
                            if (age == 1) "1 Jahr" else "$age Jahre"
                        } else {
                            if (age == 1) "1 year" else "$age years"
                        }
                        val speciesFallback = stringResource(
                            if (pet.species == "DOG") R.string.species_dog_chip else R.string.species_cat_chip
                        )
                        val shownBreed = com.example.data.breed.BreedDatabase
                            .displayBreedName(pet.breed, pet.species, isGerman)
                            .ifBlank { speciesFallback }
                        Text(
                            text = "$shownBreed • $ageLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onEditProfile,
                        modifier = Modifier.testTag("edit_pet_profile_button")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(R.string.profile_edit_cd),
                            tint = MaterialTheme.colorScheme.onTertiary
                        )
                    }
                    IconButton(onClick = onDeleteProfile) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.profile_delete_cd),
                            tint = MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Structured Metadata Ledger Grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.profile_weight_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${String.format(locale, "%.1f", pet.weightKg)} kg",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.profile_birth_year_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${pet.birthYear}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.profile_chip_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = pet.chipNumber.ifBlank { stringResource(R.string.profile_chip_empty) },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (pet.notes.isNotBlank()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = stringResource(R.string.emergency_notes_prefix, pet.notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onOpenScanner,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("open_scanner_with_pet_button")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.profile_open_in_scanner), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("pick_pet_photo_button")
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (hasSavedPhoto) R.string.profile_photo_change else R.string.profile_photo_pick
                        ),
                        maxLines = 1
                    )
                }
                if (hasSavedPhoto) {
                    OutlinedButton(
                        onClick = onRemovePhoto,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("remove_pet_photo_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.profile_photo_remove), maxLines = 1)
                    }
                }
            }
            OutlinedButton(
                onClick = onExportPdf,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_pdf_passport_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.profile_export_pdf),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun HealthEntryItemCard(
    entry: HealthEntryEntity,
    dateFmt: SimpleDateFormat,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRepeatDone: (() -> Unit)? = null,
    onExportIcs: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val (icon, tint, catLabel) = when (entry.category) {
        "IMPFUNG" -> Triple(Icons.Default.Vaccines, MaterialTheme.colorScheme.tertiary, if (isGerman) "Impfung" else "Vaccination")
        "GEWICHT" -> Triple(Icons.Default.MonitorWeight, MaterialTheme.colorScheme.primary, if (isGerman) "Gewicht" else "Weight")
        "WURMKUR" -> Triple(Icons.Default.MedicalServices, MaterialTheme.colorScheme.secondary, if (isGerman) "Wurmkur" else "Deworming")
        else -> Triple(Icons.Default.MedicalServices, MaterialTheme.colorScheme.secondary, if (isGerman) "Tierarzt" else "Vet visit")
    }

    PawHairlineCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tint.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PawEyebrow(text = catLabel, color = tint)
                        Text(
                            text = "• ${dateFmt.format(Date(entry.timestamp))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = entry.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (entry.weightValue != null) {
                        val measuredPrefix = if (isGerman) "Gemessen" else "Recorded"
                        Text(
                            text = "$measuredPrefix: ${String.format(locale, "%.1f", entry.weightValue)} kg",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val cost = entry.costEuro
                    if (cost != null && cost.isFinite() && cost > 0.0) {
                        Text(
                            text = stringResource(
                                R.string.vet_cost_entry_prefix,
                                MedicationPlannerHelper.formatEuro(cost, isGerman, locale)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (entry.notes.isNotBlank()) {
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (entry.nextDueDate != null) {
                        val nextDuePrefix = if (isGerman) "Nächster Termin" else "Next due"
                        Text(
                            text = "$nextDuePrefix: ${dateFmt.format(Date(entry.nextDueDate))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onExportIcs != null) {
                    IconButton(
                        onClick = onExportIcs,
                        modifier = Modifier.testTag("export_ics_entry_button_${entry.id}")
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.calendar_export_entry_cd),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                if (entry.nextDueDate != null && onRepeatDone != null) {
                    IconButton(
                        onClick = onRepeatDone,
                        modifier = Modifier.testTag("repeat_health_entry_button_${entry.id}")
                    ) {
                        Icon(
                            Icons.Default.EventRepeat,
                            contentDescription = stringResource(R.string.reminder_repeat_done_cd),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_health_entry_button")
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
