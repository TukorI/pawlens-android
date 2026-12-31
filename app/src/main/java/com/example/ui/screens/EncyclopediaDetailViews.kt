package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.breed.BreedInfo
import com.example.data.encyclopedia.EncyclopediaArticle
import com.example.data.network.OpenSearchResult
import com.example.data.privacy.AppLanguageStore
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawSpeciesTag
import com.example.ui.theme.LocalPawSemanticColors

@Composable
internal fun ArticleDetailView(
    article: EncyclopediaArticle,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val semanticColors = LocalPawSemanticColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.encyclopedia_back_overview),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PawSpeciesTag(species = article.species.name)
                PawEyebrow(text = article.category, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = article.titleGerman,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = article.subtitleGerman,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            PawHairlineCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    PawEyebrow(text = if (isGerman) "BIOLOGISCHER HINTERGRUND" else "BIOLOGICAL BACKGROUND")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = article.fullExplanation,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    PawCalloutStrip(
                        accentColor = semanticColors.statusSafeBar,
                        containerColor = semanticColors.statusSafeContainer.copy(alpha = 0.7f),
                        title = if (isGerman) "Praxistipp für Halter" else "Practical tip for owners",
                        body = article.practicalTip
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    PawCalloutStrip(
                        accentColor = semanticColors.statusDangerBar,
                        containerColor = semanticColors.statusDangerContainer.copy(alpha = 0.65f),
                        title = if (isGerman) "Medizinischer Hinweis" else "Medical notice",
                        body = if (isGerman) {
                            "Dieser Artikel ersetzt keine tierärztliche Diagnose oder Behandlung."
                        } else {
                            "This article does not replace veterinary diagnosis or treatment."
                        },
                        footer = "${article.sourceLabel} • ${article.lastReviewed} • ${article.reviewStatus}"
                    )
                }
            }
        }
    }
}

@Composable
internal fun BreedDetailView(
    breed: BreedInfo,
    isLiveSearchEnabled: Boolean,
    isSearchingLive: Boolean,
    liveSearchResult: OpenSearchResult?,
    onBack: () -> Unit,
    onFetchWikipedia: (String) -> Unit,
    modifier: Modifier = Modifier,
    liveSearchNoResult: Boolean = false,
    onOpenSettings: () -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.encyclopedia_back_breeds),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PawSpeciesTag(species = breed.species.name)
                PawEyebrow(text = "${breed.originCountry} • ${breed.category}")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = breed.nameGerman,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            PawHairlineCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    PawEyebrow(text = if (isGerman) "CHARAKTER & WESEN" else "TEMPERAMENT & CHARACTER")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = breed.temperamentDescription,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "${if (isGerman) "Haupteigenschaften" else "Key traits"}: ${breed.characterTraits.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(if (isGerman) "Energielevel" else "Energy level", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { breed.energyLevel / 5f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    if (isGerman) "${breed.energyLevel} von 5" else "${breed.energyLevel} of 5",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(if (isGerman) "Fellverlust" else "Shedding", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { breed.sheddingLevel / 5f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    if (isGerman) "${breed.sheddingLevel} von 5" else "${breed.sheddingLevel} of 5",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    PawCalloutStrip(
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        title = if (isGerman) "Typische Körpersprache-Eigenheiten" else "Typical body-language traits",
                        body = breed.typicalBodyLanguageQuirks
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    BreedDetailFactRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = if (isGerman) "Typische Lautäußerungen" else "Typical vocalizations",
                        value = breed.typicalVocalizations
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BreedDetailFactRow(
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        label = if (isGerman) "Auslastung & Bewegung" else "Exercise & activity",
                        value = breed.exerciseNeedsGerman
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BreedDetailFactRow(
                        icon = Icons.Default.ContentCut,
                        label = if (isGerman) "Fellpflege" else "Grooming",
                        value = breed.groomingNeedsGerman
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isGerman) "Gesundheitliche Prädispositionen" else "Health predispositions",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    breed.healthPredispositions.forEach { h ->
                        Text(text = "• $h", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            PawHairlineCard(
                cornerRadius = 14.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.encyclopedia_wiki_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (!isLiveSearchEnabled) {
                        Text(
                            text = stringResource(R.string.encyclopedia_wiki_disabled),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.action_open_settings))
                        }
                    } else if (isSearchingLive) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else if (liveSearchResult != null) {
                        Text(
                            text = liveSearchResult.summaryGerman,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isGerman) {
                                "Quelle: ${liveSearchResult.sourceName} (frei und ohne Tracking)"
                            } else {
                                "Source: ${liveSearchResult.sourceName} (free & tracking-free)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        if (liveSearchNoResult) {
                            Text(
                                text = stringResource(R.string.encyclopedia_live_search_no_result),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Button(
                            onClick = { onFetchWikipedia(breed.wikipediaTitle) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.encyclopedia_wiki_fetch))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreedDetailFactRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
