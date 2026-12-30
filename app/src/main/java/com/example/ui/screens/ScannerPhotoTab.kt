package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.VisionStatus
import com.example.data.privacy.AppLanguageStore
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors

@Composable
internal fun ScannerPhotoSituationTab(
    visionStatus: VisionStatus,
    pickedImageUri: String?,
    pickedPreviewBitmap: ImageBitmap?,
    pickedPreviewError: String? = null,
    photoDescriptionInput: String,
    isAnalyzing: Boolean,
    onDescriptionChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onAnalyze: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val isGerman = remember(context) { AppLanguageStore.isGerman(context) }
    val semanticColors = LocalPawSemanticColors.current

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val statusTitle = when {
            visionStatus.isRemoteVisionReady -> if (isGerman) {
                "Online-Fotoanalyse aktiv (${visionStatus.remoteProviderLabel})"
            } else {
                "Online photo analysis active (${visionStatus.remoteProviderLabel})"
            }
            visionStatus.isLocalModelReady -> if (isGerman) {
                "Lokale Fotoanalyse aktiv (Offline)"
            } else {
                "Local photo analysis active (Offline)"
            }
            else -> if (isGerman) {
                "Kein Foto-Analysemodell eingerichtet"
            } else {
                "No photo analysis model configured"
            }
        }
        PawCalloutStrip(
            accentColor = if (visionStatus.hasAnyVisionEngine) {
                semanticColors.statusSafeBar
            } else {
                semanticColors.statusWarningBar
            },
            containerColor = if (visionStatus.hasAnyVisionEngine) {
                semanticColors.statusSafeContainer
            } else {
                semanticColors.statusWarningContainer
            },
            title = statusTitle,
            body = when {
                visionStatus.isRemoteVisionReady -> if (isGerman) {
                    "Ausgewählte Fotos werden verkleinert direkt an ${visionStatus.remoteProviderLabel} gesendet. Mischlinge und Verhalten werden dort ausführlich beschrieben."
                } else {
                    "Selected photos are resized and sent directly to ${visionStatus.remoteProviderLabel}. Mixed breeds and behavior are described in detail."
                }
                visionStatus.isLocalModelReady -> if (isGerman) {
                    "Fotos werden direkt auf deinem Gerät ausgewertet – ohne Internet. Bei unsicherer Erkennung weist die App offen auf mögliche Mischlinge hin."
                } else {
                    "Photos are evaluated directly on your device without internet. When detection is uncertain, the app openly flags possible mixed breeds."
                }
                else -> if (isGerman) {
                    "Du kannst in den Einstellungen optional eine lokale Rassen-Erkennung einrichten oder einen eigenen Bilddienst verbinden. Bis dahin hilft dir der Tab „Merkmale“ sofort weiter."
                } else {
                    "In Settings you can optionally set up local breed recognition or connect your own image service. Until then, the Features tab works immediately."
                }
            },
            modifier = Modifier.testTag("photo_status_notice")
        )

        if (!visionStatus.hasAnyVisionEngine) {
            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_vision_settings_button")
            ) {
                Text(
                    if (isGerman) "Fotoerkennung in Einstellungen einrichten" else "Set up photo recognition in Settings",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        PawHairlineCard(
            cornerRadius = 16.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (pickedPreviewBitmap != null) {
                    Image(
                        bitmap = pickedPreviewBitmap,
                        contentDescription = stringResource(R.string.pet_avatar_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(13.dp)
                                .size(28.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = stringResource(R.string.scanner_photo_pick_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.scanner_photo_pick_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickPhoto,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.testTag("pick_photo_button")
                    ) {
                        Text(
                            stringResource(
                                if (pickedImageUri == null) R.string.scanner_photo_pick_btn else R.string.scanner_photo_change_btn
                            ),
                            maxLines = 1
                        )
                    }

                    if (pickedImageUri != null) {
                        OutlinedButton(
                            onClick = onClearPhoto,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_remove), maxLines = 1)
                        }
                    }
                }

                if (!pickedPreviewError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = pickedPreviewError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("photo_preview_error_text")
                    )
                }

                if (pickedImageUri != null && pickedPreviewBitmap != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                visionStatus.isRemoteVisionReady -> if (isGerman) {
                                    "Foto bereit für ${visionStatus.remoteProviderLabel}"
                                } else {
                                    "Photo ready for ${visionStatus.remoteProviderLabel}"
                                }
                                visionStatus.isLocalModelReady -> if (isGerman) {
                                    "Foto bereit für lokale Prüfung"
                                } else {
                                    "Photo ready for local analysis"
                                }
                                else -> if (isGerman) {
                                    "Foto lokal geöffnet (kein Bildmodell aktiv)"
                                } else {
                                    "Photo opened locally (no image model active)"
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        PawEyebrow(text = stringResource(R.string.scanner_typical_situations))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val presets = if (isGerman) {
                listOf(
                    "Spielaufforderung mit Vorbeugen",
                    "Gähnen und Lippenlecken bei Besuch",
                    "Seitlich angelegte Ohren beim Kraulen",
                    "Fixierender Blick und steife Rute",
                    "Aufgerichteter Schwanz mit leichter Spitze"
                )
            } else {
                listOf(
                    "Play bow leaning forward",
                    "Yawning and lip licking with visitors",
                    "Ears flattened sideways while being petted",
                    "Fixed stare and stiff tail",
                    "Upright tail with softly curved tip"
                )
            }
            items(presets) { preset ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDescriptionChange(preset) }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = photoDescriptionInput,
            onValueChange = onDescriptionChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("situation_input_field"),
            label = { Text(stringResource(R.string.scanner_describe_situation)) },
            placeholder = { Text(stringResource(R.string.scanner_describe_placeholder)) },
            minLines = 2,
            shape = RoundedCornerShape(12.dp)
        )
        Text(
            text = when {
                pickedImageUri != null && !visionStatus.hasAnyVisionEngine -> if (isGerman) {
                    "Hinweis: Ohne eingerichtete Fotoerkennung in den Einstellungen wird das Foto nicht automatisch ausgewertet. Entferne das Foto, um nur deine Beschreibung einzuordnen."
                } else {
                    "Note: Without photo recognition configured in Settings, the photo is not evaluated automatically. Remove the photo to assess only your text description."
                }
                pickedImageUri != null && visionStatus.isRemoteVisionReady -> if (isGerman) {
                    "Beim Tippen wird dein verkleinertes Foto direkt an ${visionStatus.remoteProviderLabel} gesendet."
                } else {
                    "Tapping analyzes your resized photo directly via ${visionStatus.remoteProviderLabel}."
                }
                pickedImageUri != null && visionStatus.isLocalModelReady -> if (isGerman) {
                    "Die Bildprüfung läuft vollständig offline auf deinem Gerät. Verhalten und Stimmung kannst du am besten im Tab „Merkmale“ einordnen."
                } else {
                    "Image analysis runs completely offline on your device. For behavior and mood, use the Features tab."
                }
                else -> if (isGerman) {
                    "Die Verhaltensdeutung basiert auf deiner Situationsbeschreibung bzw. den Angaben im Tab „Merkmale“."
                } else {
                    "Behavior assessment is based on your situation description or the selections in the Features tab."
                }
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = onAnalyze,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("analyze_photo_situation_button"),
            shape = RoundedCornerShape(14.dp),
            enabled = !isAnalyzing
        ) {
            if (isAnalyzing) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(Icons.Default.Visibility, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        pickedImageUri != null && visionStatus.isRemoteVisionReady -> if (isGerman) {
                            "Foto analysieren (${visionStatus.remoteProviderLabel})"
                        } else {
                            "Analyze photo (${visionStatus.remoteProviderLabel})"
                        }
                        pickedImageUri != null && visionStatus.isLocalModelReady -> if (isGerman) {
                            "Foto lokal analysieren"
                        } else {
                            "Analyze photo locally"
                        }
                        pickedImageUri != null -> if (isGerman) {
                            "Foto-Status prüfen"
                        } else {
                            "Check photo status"
                        }
                        else -> if (isGerman) {
                            "Situation einordnen"
                        } else {
                            "Assess situation"
                        }
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
