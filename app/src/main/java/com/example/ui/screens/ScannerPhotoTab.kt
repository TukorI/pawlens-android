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
    val semanticColors = LocalPawSemanticColors.current

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
            title = visionStatus.shortBadgeDe,
            body = when {
                visionStatus.isRemoteVisionReady ->
                    "Ausgewählte Fotos werden verkleinert direkt an ${visionStatus.remoteProviderLabel} gesendet. Mischlinge und Verhalten werden dort ausführlich beschrieben."
                visionStatus.isLocalModelReady ->
                    "Fotos werden direkt auf deinem Gerät ausgewertet – ohne Internet. Bei unsicherer Erkennung weist die App offen auf mögliche Mischlinge hin."
                else ->
                    "Du kannst in den Einstellungen optional eine lokale Rassen-Erkennung einrichten oder einen eigenen Bilddienst verbinden. Bis dahin hilft dir der Tab „Merkmale“ sofort weiter."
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
                Text("Fotoerkennung in Einstellungen einrichten", maxLines = 1, overflow = TextOverflow.Ellipsis)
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

        PawEyebrow(text = stringResource(R.string.scanner_typical_situations))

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
                pickedImageUri != null && !visionStatus.hasAnyVisionEngine ->
                    "Hinweis: Ohne eingerichtete Fotoerkennung in den Einstellungen wird das Foto nicht automatisch ausgewertet. Entferne das Foto, um nur deine Beschreibung einzuordnen."
                pickedImageUri != null && visionStatus.isRemoteVisionReady ->
                    "Beim Tippen wird dein verkleinertes Foto direkt an ${visionStatus.remoteProviderLabel} gesendet."
                pickedImageUri != null && visionStatus.isLocalModelReady ->
                    "Die Bildprüfung läuft vollständig offline auf deinem Gerät. Verhalten und Stimmung kannst du am besten im Tab „Merkmale“ einordnen."
                else ->
                    "Die Verhaltensdeutung basiert auf deiner Situationsbeschreibung bzw. den Angaben im Tab „Merkmale“."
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
