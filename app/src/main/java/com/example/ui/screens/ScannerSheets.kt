package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.breed.BreedDatabase
import com.example.data.breed.BreedInfo
import com.example.data.privacy.AppLanguageStore
import com.example.model.BehaviorAnalysisResult
import com.example.model.PetSpecies
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawSpeciesTag
import com.example.ui.theme.LocalPawSemanticColors

@Composable
internal fun ScannerAnalysisResultCard(
    result: BehaviorAnalysisResult,
    savedScanSuccess: Boolean,
    onSaveScan: () -> Unit
) {
    val context = LocalContext.current
    val isGerman = remember(context) { AppLanguageStore.isGerman(context) }
    val semanticColors = LocalPawSemanticColors.current
    val isUnclear = result.emotionCategory == "UNKLAR"
    val badgeBg = when {
        isUnclear -> MaterialTheme.colorScheme.surfaceVariant
        result.stressLevel >= 7 -> semanticColors.statusDangerContainer
        result.stressLevel >= 4 -> semanticColors.statusWarningContainer
        else -> semanticColors.statusSafeContainer
    }
    val badgeFg = when {
        isUnclear -> MaterialTheme.colorScheme.onSurfaceVariant
        result.stressLevel >= 7 -> semanticColors.statusOnDangerContainer
        result.stressLevel >= 4 -> semanticColors.statusOnWarningContainer
        else -> semanticColors.statusOnSafeContainer
    }
    val progressColor = when {
        result.stressLevel >= 7 -> semanticColors.statusDangerBar
        result.stressLevel >= 4 -> semanticColors.statusWarningBar
        else -> semanticColors.statusSafeBar
    }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .animateContentSize()
    ) {
        PawHairlineCard(
            modifier = Modifier.testTag("analysis_result_card"),
            cornerRadius = 16.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                PawEyebrow(text = if (isGerman) "EINSCHÄTZUNG" else "ASSESSMENT")
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg,
                        border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = result.emotionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    if (!isUnclear || result.confidencePercent > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUnclear) {
                                    if (isGerman) "${result.confidencePercent}% Tierklasse" else "${result.confidencePercent}% species match"
                                } else {
                                    if (isGerman) "${result.confidencePercent}% Sicherheit" else "${result.confidencePercent}% confidence"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!isUnclear && result.stressLevel > 0) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isGerman) {
                            "Stress- und Erregungspegel: ${result.stressLevel} / 10"
                        } else {
                            "Stress & arousal level: ${result.stressLevel} / 10"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (result.stressLevel / 10f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = progressColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = result.summaryGerman,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = result.detailedMeaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (result.whatToDo.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    PawCalloutStrip(
                        accentColor = semanticColors.statusSafeBar,
                        containerColor = semanticColors.statusSafeContainer.copy(alpha = 0.7f),
                        title = stringResource(R.string.scanner_recommended_actions),
                        body = result.whatToDo.joinToString("\n") { "• $it" }
                    )
                }

                if (result.whatToAvoid.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    PawCalloutStrip(
                        accentColor = semanticColors.statusDangerBar,
                        containerColor = semanticColors.statusDangerContainer.copy(alpha = 0.7f),
                        title = stringResource(R.string.scanner_avoid_actions),
                        body = result.whatToAvoid.joinToString("\n") { "• $it" }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = result.expertBioInsight,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.scanner_local_device_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSaveScan,
                        enabled = !savedScanSuccess,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("save_scan_button")
                    ) {
                        Icon(
                            if (savedScanSuccess) Icons.Default.Done else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(if (savedScanSuccess) R.string.action_saved else R.string.action_save),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BreedPickerBottomSheet(
    sheetState: SheetState,
    species: PetSpecies,
    selectedBreed: BreedInfo?,
    breedSearchText: String,
    onSearchTextChange: (String) -> Unit,
    onSelectBreed: (BreedInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isGerman = remember(context) { AppLanguageStore.isGerman(context) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            PawEyebrow(text = if (isGerman) "RASSEPROFIL" else "BREED PROFILE")
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.scanner_breed_picker_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.scanner_breed_picker_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = breedSearchText,
                onValueChange = onSearchTextChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (breedSearchText.isNotEmpty()) {
                        IconButton(onClick = { onSearchTextChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                        }
                    }
                },
                placeholder = { Text(stringResource(R.string.scanner_breed_picker_hint)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            val breedMatches = BreedDatabase.searchBreeds(breedSearchText, species)

            if (breedMatches.isEmpty()) {
                PawHairlineCard(
                    cornerRadius = 12.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = if (isGerman) {
                            "Keine passende Rasse für „$breedSearchText“ in dieser Tierart gefunden."
                        } else {
                            "No matching breed found for \"$breedSearchText\" in this species."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(breedMatches, key = { it.id }) { breed ->
                    val isSelected = selectedBreed?.id == breed.id
                    PawHairlineCard(
                        cornerRadius = 12.dp,
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        borderColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectBreed(breed) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = breed.nameGerman,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                PawSpeciesTag(species = breed.species.name)
                            }
                            PawEyebrow(text = breed.category, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "${if (isGerman) "Charakter" else "Temperament"}: ${breed.characterTraits.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
