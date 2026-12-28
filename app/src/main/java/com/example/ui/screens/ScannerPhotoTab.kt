package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.VisionStatus
import com.example.data.pro.ProAccessState

@Composable
internal fun ScannerPhotoSituationTab(
    visionStatus: VisionStatus,
    proState: ProAccessState,
    pickedImageUri: String?,
    pickedPreviewBitmap: ImageBitmap?,
    photoDescriptionInput: String,
    isAnalyzing: Boolean,
    onDescriptionChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onAnalyze: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (visionStatus.hasAnyVisionEngine) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("photo_status_notice")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = if (visionStatus.hasAnyVisionEngine) Icons.Default.CheckCircle else Icons.Default.Info,
                    contentDescription = null,
                    tint = if (visionStatus.hasAnyVisionEngine) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Foto-Status: ${visionStatus.shortBadgeDe}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (visionStatus.hasAnyVisionEngine) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        }
                    )
                    Text(
                        text = when {
                            visionStatus.isRemoteVisionReady ->
                                "Gewählte Fotos werden verkleinert direkt an ${visionStatus.remoteProviderLabel} gesendet (nicht an Google). Mischlinge wie Cockapoo werden offen beschrieben."
                            visionStatus.isLocalModelReady ->
                                "Auswertung läuft vollständig offline mit ${visionStatus.localModelName}. Bei niedriger Sicherheit weist die App auf mögliche Mischlinge hin."
                            else ->
                                "Unter „Privat“ kannst du ein lokales .tflite-Rassenmodell importieren (offline) oder optional Ollama, OpenRouter, Mistral Pixtral bzw. Hugging Face aktivieren."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (visionStatus.hasAnyVisionEngine) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        }
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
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
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Text(
                    text = stringResource(R.string.scanner_photo_pick_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.scanner_photo_pick_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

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

                if (pickedImageUri != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                visionStatus.isRemoteVisionReady -> "Foto bereit für ${visionStatus.remoteProviderLabel}"
                                visionStatus.isLocalModelReady -> "Foto bereit für lokale Prüfung"
                                else -> "Foto lokal geöffnet (kein Bildmodell aktiv)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.scanner_typical_situations),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val presets = listOf(
                "Spielaufforderung mit Vorbeugen",
                "Gähnen und Lippenlecken bei Besuch",
                "Seitlich angelegte Ohren beim Kraulen",
                "Fixierender Blick und steife Rute",
                "Aufgerichteter Schwanz mit leichter Spitze"
            )
            items(presets) { preset ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.clickable { onDescriptionChange(preset) }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                pickedImageUri != null && !visionStatus.hasAnyVisionEngine ->
                    "Hinweis: Ohne lokales .tflite-Modell oder aktivierten Bilddienst unter „Privat“ wird keine automatische Bilderkennung durchgeführt. Entferne das Foto, um nur die Textbeschreibung einzuordnen."
                pickedImageUri != null && visionStatus.isRemoteVisionReady ->
                    "Beim Tippen wird dein verkleinertes Foto direkt an ${visionStatus.remoteProviderLabel} gesendet."
                pickedImageUri != null && visionStatus.isLocalModelReady ->
                    "Die Bildprüfung läuft vollständig offline auf deinem Gerät."
                else ->
                    "Die Verhaltensdeutung basiert auf deiner Situationsbeschreibung bzw. den Angaben im Tab „Merkmale“."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!proState.isPro) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("photo_scan_quota_banner")
            ) {
                Text(
                    text = stringResource(
                        R.string.pro_quota_banner,
                        proState.weeklyScansUsed,
                        proState.weeklyScansLimit
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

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
                Icon(Icons.Default.Psychology, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        pickedImageUri != null && visionStatus.isRemoteVisionReady ->
                            "Foto analysieren (${visionStatus.remoteProviderLabel})"
                        pickedImageUri != null && visionStatus.isLocalModelReady ->
                            "Foto lokal analysieren"
                        pickedImageUri != null ->
                            "Foto-Status prüfen"
                        else ->
                            "Situation einordnen"
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
