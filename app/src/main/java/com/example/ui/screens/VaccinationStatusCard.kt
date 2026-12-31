package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HealthEntryEntity
import com.example.data.privacy.AppLanguageStore
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal enum class TrafficLightLevel {
    GREEN,
    AMBER,
    RED,
    UNKNOWN
}

internal data class VaccinationStatusRow(
    val label: String,
    val detail: String,
    val statusText: String,
    val level: TrafficLightLevel,
    val entry: HealthEntryEntity?
)

internal data class VaccinationTrafficLightSummary(
    val overallLevel: TrafficLightLevel,
    val rows: List<VaccinationStatusRow>
)

private enum class HealthBucket {
    RABIES,
    CORE_OTHER,
    LEPTO,
    DEWORM_PARASITES;

    fun label(isGerman: Boolean): String = when (this) {
        RABIES -> if (isGerman) "Tollwut" else "Rabies"
        CORE_OTHER -> if (isGerman) "Kombi-/Weitere Impfung" else "Core / Other Vaccine"
        LEPTO -> if (isGerman) "Leptospirose" else "Leptospirosis"
        DEWORM_PARASITES -> if (isGerman) "Wurmkur & Parasiten" else "Deworming & Parasites"
    }
}

private fun classifyHealthBucket(entry: HealthEntryEntity): HealthBucket? {
    val lowerTitle = entry.title.lowercase(Locale.ROOT)
    return when {
        lowerTitle.contains("tollwut") || lowerTitle.contains("rabies") -> HealthBucket.RABIES
        lowerTitle.contains("lepto") -> HealthBucket.LEPTO
        entry.category == "WURMKUR" ||
            lowerTitle.contains("wurmkur") ||
            lowerTitle.contains("entwurm") ||
            lowerTitle.contains("zecke") ||
            lowerTitle.contains("floh") ||
            lowerTitle.contains("deworm") ||
            lowerTitle.contains("worm") ||
            lowerTitle.contains("tick") ||
            lowerTitle.contains("flea") ||
            lowerTitle.contains("parasit") -> HealthBucket.DEWORM_PARASITES
        entry.category == "IMPFUNG" ||
            lowerTitle.contains("impf") ||
            lowerTitle.contains("vaccin") ||
            lowerTitle.contains("dhpp") ||
            lowerTitle.contains("shppi") ||
            lowerTitle.contains("fvrcp") -> HealthBucket.CORE_OTHER
        else -> null
    }
}

internal fun computeVaccinationTrafficLight(
    entries: List<HealthEntryEntity>,
    nowMillis: Long = System.currentTimeMillis(),
    isGerman: Boolean = AppLanguageStore.isGerman()
): VaccinationTrafficLightSummary {
    val dateFmt = if (isGerman) {
        SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    } else {
        SimpleDateFormat("MMM d, yyyy", Locale.US)
    }
    val relevant = entries.filter { classifyHealthBucket(it) != null }
    if (relevant.isEmpty()) {
        return VaccinationTrafficLightSummary(
            overallLevel = TrafficLightLevel.UNKNOWN,
            rows = emptyList()
        )
    }

    val grouped = relevant.groupBy { classifyHealthBucket(it) ?: HealthBucket.CORE_OTHER }
    val preferredOrder = listOf(
        HealthBucket.RABIES,
        HealthBucket.CORE_OTHER,
        HealthBucket.LEPTO,
        HealthBucket.DEWORM_PARASITES
    )
    val sortedKeys = grouped.keys.sortedBy { key ->
        val idx = preferredOrder.indexOf(key)
        if (idx >= 0) idx else preferredOrder.size
    }

    val rows = sortedKeys.map { bucket ->
        val bucketLabel = bucket.label(isGerman)
        val bucketEntries = grouped[bucket].orEmpty()
        // Prefer the entry with the latest recorded due date; otherwise latest timestamp.
        val primary = bucketEntries
            .filter { it.nextDueDate != null }
            .maxByOrNull { it.nextDueDate ?: 0L }
            ?: bucketEntries.maxByOrNull { it.timestamp }

        val due = primary?.nextDueDate
        if (due == null) {
            VaccinationStatusRow(
                label = bucketLabel,
                detail = primary?.let {
                    if (isGerman) {
                        "Erfasst am ${dateFmt.format(Date(it.timestamp))} (ohne Fälligkeit)"
                    } else {
                        "Logged ${dateFmt.format(Date(it.timestamp))} (no due date)"
                    }
                } ?: if (isGerman) "Kein Termin hinterlegt" else "No due date set",
                statusText = if (isGerman) "Offen" else "Open",
                level = TrafficLightLevel.UNKNOWN,
                entry = primary
            )
        } else {
            val countdown = computeDueCountdown(due, nowMillis, isGerman = isGerman)
            val level = when {
                countdown.daysDelta <= 0 -> TrafficLightLevel.RED
                countdown.daysDelta <= 30 -> TrafficLightLevel.AMBER
                else -> TrafficLightLevel.GREEN
            }
            val statusText = when {
                countdown.daysDelta < 0 -> if (isGerman) "Überfällig" else "Overdue"
                countdown.daysDelta == 0 -> if (isGerman) "Heute" else "Today"
                countdown.daysDelta <= 30 -> if (isGerman) "In ${countdown.daysDelta} T." else "In ${countdown.daysDelta} d"
                else -> if (isGerman) "Gültig" else "Valid"
            }
            VaccinationStatusRow(
                label = bucketLabel,
                detail = if (isGerman) {
                    "Nächster Termin: ${dateFmt.format(Date(due))}"
                } else {
                    "Next due: ${dateFmt.format(Date(due))}"
                },
                statusText = statusText,
                level = level,
                entry = primary
            )
        }
    }

    val overall = when {
        rows.any { it.level == TrafficLightLevel.RED } -> TrafficLightLevel.RED
        rows.any { it.level == TrafficLightLevel.AMBER } -> TrafficLightLevel.AMBER
        rows.any { it.level == TrafficLightLevel.GREEN } -> TrafficLightLevel.GREEN
        else -> TrafficLightLevel.UNKNOWN
    }

    return VaccinationTrafficLightSummary(overallLevel = overall, rows = rows)
}

@Composable
internal fun VaccinationStatusCard(
    entries: List<HealthEntryEntity>,
    onEntryClick: (HealthEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
    onOpenScheduleTemplates: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val todayBucket = System.currentTimeMillis() / 86_400_000L
    val summary = remember(entries, todayBucket, isGerman) {
        computeVaccinationTrafficLight(entries, isGerman = isGerman)
    }
    val semanticColors = LocalPawSemanticColors.current

    val (overallLabel, overallBg, overallFg) = when (summary.overallLevel) {
        TrafficLightLevel.GREEN -> Triple(
            stringResource(R.string.vax_status_green),
            semanticColors.statusSafeContainer,
            semanticColors.statusOnSafeContainer
        )
        TrafficLightLevel.AMBER -> Triple(
            stringResource(R.string.vax_status_amber),
            semanticColors.statusWarningContainer,
            semanticColors.statusOnWarningContainer
        )
        TrafficLightLevel.RED -> Triple(
            stringResource(R.string.vax_status_red),
            semanticColors.statusDangerContainer,
            semanticColors.statusOnDangerContainer
        )
        TrafficLightLevel.UNKNOWN -> Triple(
            stringResource(R.string.vax_status_unknown),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    PawHairlineCard(
        modifier = modifier.testTag("vaccination_status_card"),
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = overallFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        PawEyebrow(text = stringResource(R.string.vax_card_eyebrow))
                        Text(
                            text = stringResource(R.string.vax_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = overallBg,
                    border = BorderStroke(1.dp, overallFg.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(overallFg)
                        )
                        Text(
                            text = overallLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = overallFg,
                            maxLines = 1
                        )
                    }
                }
            }

            if (summary.rows.isEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(R.string.vax_card_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            } else {
                summary.rows.forEach { row ->
                    val (rowBg, rowFg) = when (row.level) {
                        TrafficLightLevel.GREEN -> semanticColors.statusSafeContainer to semanticColors.statusOnSafeContainer
                        TrafficLightLevel.AMBER -> semanticColors.statusWarningContainer to semanticColors.statusOnWarningContainer
                        TrafficLightLevel.RED -> semanticColors.statusDangerContainer to semanticColors.statusOnDangerContainer
                        TrafficLightLevel.UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = row.entry != null) {
                                row.entry?.let(onEntryClick)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(rowFg)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = row.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = row.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = rowBg
                        ) {
                            Text(
                                text = row.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = rowFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            if (onOpenScheduleTemplates != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedButton(
                    onClick = onOpenScheduleTemplates,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("open_vaccination_templates_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Vaccines,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.vax_template_open_button),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
