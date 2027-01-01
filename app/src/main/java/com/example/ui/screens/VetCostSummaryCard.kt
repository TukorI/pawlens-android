package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import com.example.data.local.HealthEntryEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.reminders.MedicationPlannerHelper
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard

@Composable
internal fun VetCostSummaryCard(
    entries: List<HealthEntryEntity>
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val summary = remember(entries) {
        MedicationPlannerHelper.computeVetCostSummary(entries)
    }

    if (!summary.hasAnyCosts) return

    PawHairlineCard(
        cornerRadius = 16.dp,
        modifier = Modifier.testTag("vet_cost_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                PawEyebrow(
                    text = stringResource(R.string.vet_cost_eyebrow),
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = stringResource(R.string.vet_cost_card_title, summary.year),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.vet_cost_this_year, summary.year),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MedicationPlannerHelper.formatEuro(summary.yearTotalEuro, isGerman, locale),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("vet_cost_year_total")
                    )
                    Text(
                        text = if (summary.yearEntryCount == 1) {
                            stringResource(R.string.vet_cost_entries_count_one)
                        } else {
                            stringResource(R.string.vet_cost_entries_count_many, summary.yearEntryCount)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        text = stringResource(R.string.vet_cost_all_time),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MedicationPlannerHelper.formatEuro(summary.allTimeTotalEuro, isGerman, locale),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("vet_cost_all_time_total")
                    )
                    Text(
                        text = if (summary.allTimeEntryCount == 1) {
                            stringResource(R.string.vet_cost_entries_count_one)
                        } else {
                            stringResource(R.string.vet_cost_entries_count_many, summary.allTimeEntryCount)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (summary.categoryTotalsForYear.isNotEmpty() && summary.yearTotalEuro > 0.0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.categoryTotalsForYear.forEach { (category, amount) ->
                        val ratio = (amount / summary.yearTotalEuro).toFloat().coerceIn(0.05f, 1f)
                        val categoryLabel = when (category) {
                            "IMPFUNG" -> if (isGerman) "Impfungen" else "Vaccinations"
                            "TIERARZT" -> if (isGerman) "Tierarztbesuche" else "Vet visits"
                            "WURMKUR" -> if (isGerman) "Wurmkur & Parasiten" else "Deworming & parasites"
                            "GEWICHT" -> if (isGerman) "Gewicht & Check" else "Weight & check"
                            else -> category
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = categoryLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = MedicationPlannerHelper.formatEuro(amount, isGerman, locale),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
