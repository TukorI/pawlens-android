package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.food.ToxicFoodDatabase
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import com.example.model.PetSpecies
import com.example.model.ToxicityLevel
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors

/**
 * High-contrast, calm 1-tap emergency sheet combining active pet dosing facts (weight, chip),
 * direct vet call button, instant offline toxic-food check, and a concise first-aid checklist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyModeSheet(
    pet: PetProfileEntity?,
    vetContact: VetContact,
    onDismiss: () -> Unit,
    onOpenVetSettings: () -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalPawSemanticColors.current

    var toxicQuery by remember { mutableStateOf("") }
    var dialError by remember { mutableStateOf<String?>(null) }
    var chipCopied by remember { mutableStateOf(false) }

    val noDialerMsg = stringResource(R.string.error_no_dialer)
    val speciesFilter = remember(pet?.species) {
        when (pet?.species) {
            "CAT" -> PetSpecies.CAT
            "DOG" -> PetSpecies.DOG
            else -> null
        }
    }
    val toxicResult = remember(toxicQuery, speciesFilter, isGerman) {
        val trimmed = toxicQuery.trim()
        if (trimmed.length >= 2) {
            ToxicFoodDatabase.evaluateFoodQuery(trimmed, speciesFilter, isGerman = isGerman)
        } else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("emergency_mode_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Emergency,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }
                Column {
                    PawEyebrow(
                        text = stringResource(R.string.emergency_eyebrow),
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = stringResource(R.string.emergency_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 1. Direct Vet Call Card
            PawHairlineCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = vetContact.clinicName.ifBlank { stringResource(R.string.emergency_vet_missing_title) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (vetContact.emergencyNote.isNotBlank()) {
                        Text(
                            text = vetContact.emergencyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (vetContact.phoneNumber.isNotBlank()) {
                        Button(
                            onClick = {
                                val opened = runCatching {
                                    val dialNumber = VetContactStore.sanitizePhone(vetContact.phoneNumber)
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", dialNumber, null))
                                    )
                                }.isSuccess
                                dialError = if (opened) null else noDialerMsg
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emergency_call_vet_button")
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.emergency_call_vet_label, vetContact.phoneNumber),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenVetSettings()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.emergency_add_vet_button))
                        }
                    }
                    dialError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 2. Key Pet Data (for dosing & clinic intake)
            if (pet != null) {
                PawHairlineCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PawEyebrow(text = stringResource(R.string.emergency_pet_facts_eyebrow))
                        val speciesLabel = stringResource(
                            if (pet.species == "CAT") R.string.species_cat_chip else R.string.species_dog_chip
                        )
                        val shownBreed = com.example.data.breed.BreedDatabase
                            .displayBreedName(pet.breed, pet.species, isGerman)
                            .takeIf { it.isNotBlank() }
                            ?.let { " ($it)" }
                            .orEmpty()
                        Text(
                            text = "${pet.name} • $speciesLabel$shownBreed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.emergency_weight_for_dosing),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${String.format(locale, "%.1f", pet.weightKg)} kg",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.profile_chip_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = pet.chipNumber.ifBlank { stringResource(R.string.profile_chip_empty) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (pet.chipNumber.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(
                                                    ClipData.newPlainText(
                                                        if (isGerman) "Chipnummer" else "Microchip",
                                                        pet.chipNumber
                                                    )
                                                )
                                                chipCopied = true
                                            },
                                            modifier = Modifier.testTag("emergency_copy_chip_button")
                                        ) {
                                            Icon(
                                                imageVector = if (chipCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                contentDescription = stringResource(R.string.emergency_copy_chip_cd),
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (chipCopied) {
                            Text(
                                text = stringResource(R.string.emergency_chip_copied),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (pet.notes.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = stringResource(R.string.emergency_notes_prefix, pet.notes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. Quick Offline Toxic-Food Check
            PawHairlineCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PawEyebrow(text = stringResource(R.string.emergency_toxic_eyebrow))
                    OutlinedTextField(
                        value = toxicQuery,
                        onValueChange = { toxicQuery = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text(stringResource(R.string.emergency_toxic_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_toxic_search_input")
                    )
                    toxicResult?.let { item ->
                        val (bg, fg, label) = when (item.level) {
                            ToxicityLevel.TOXIC -> Triple(
                                semanticColors.statusDangerContainer,
                                semanticColors.statusOnDangerContainer,
                                item.level.label(isGerman)
                            )
                            ToxicityLevel.CAUTION -> Triple(
                                semanticColors.statusWarningContainer,
                                semanticColors.statusOnWarningContainer,
                                item.level.label(isGerman)
                            )
                            ToxicityLevel.SAFE -> Triple(
                                semanticColors.statusSafeContainer,
                                semanticColors.statusOnSafeContainer,
                                item.level.label(isGerman)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${item.nameGerman} • $label",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Text(
                                    text = item.symptoms,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg
                                )
                                if (item.level != ToxicityLevel.SAFE) {
                                    Text(
                                        text = item.emergencyAdvice,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Concise First-Aid Checklist
            PawHairlineCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PawEyebrow(text = stringResource(R.string.emergency_first_aid_eyebrow))
                    val items = listOf(
                        stringResource(R.string.emergency_tip_poison),
                        stringResource(R.string.emergency_tip_heat),
                        stringResource(R.string.emergency_tip_bleeding),
                        stringResource(R.string.emergency_tip_bloat)
                    )
                    items.forEachIndexed { idx, tip ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("emergency_close_button")
            ) {
                Text(stringResource(R.string.action_back))
            }
        }
    }
}
