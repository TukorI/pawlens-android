package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

internal data class DueCountdown(
    val daysDelta: Int,
    val label: String,
    val isOverdue: Boolean,
    val isDueSoon: Boolean
)

internal fun computeDueCountdown(
    dueDateMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    isGerman: Boolean = AppLanguageStore.isGerman()
): DueCountdown {
    val startOfToday = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val startOfDueDay = Calendar.getInstance().apply {
        timeInMillis = dueDateMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val diffMillis = startOfDueDay - startOfToday
    val days = Math.round(diffMillis.toDouble() / TimeUnit.DAYS.toMillis(1).toDouble()).toInt()
    val label = if (isGerman) {
        when {
            days < -1 -> "Überfällig (${-days} Tage)"
            days == -1 -> "Seit gestern überfällig"
            days == 0 -> "Heute fällig"
            days == 1 -> "Morgen fällig"
            else -> "in $days Tagen"
        }
    } else {
        when {
            days < -1 -> "Overdue (${-days} days)"
            days == -1 -> "Overdue since yesterday"
            days == 0 -> "Due today"
            days == 1 -> "Due tomorrow"
            else -> "in $days days"
        }
    }
    return DueCountdown(
        daysDelta = days,
        label = label,
        isOverdue = days < 0,
        isDueSoon = days in 0..14
    )
}

internal fun localizedHealthCategoryLabel(category: String, isGerman: Boolean): String =
    when (category.uppercase(Locale.ROOT)) {
        "IMPFUNG" -> if (isGerman) "Impfung" else "Vaccination"
        "GEWICHT" -> if (isGerman) "Gewicht" else "Weight"
        "TIERARZT" -> if (isGerman) "Tierarzt" else "Vet visit"
        "WURMKUR" -> if (isGerman) "Wurmkur" else "Deworming"
        "MEDIKAMENT" -> if (isGerman) "Medikament" else "Medication"
        else -> {
            val locale = if (isGerman) Locale.GERMANY else Locale.US
            category.lowercase(locale).replaceFirstChar { it.titlecase(locale) }
        }
    }

@Composable
internal fun UpcomingRemindersCard(
    entries: List<HealthEntryEntity>,
    onEntryClick: (HealthEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
    onRepeatEntry: ((HealthEntryEntity) -> Unit)? = null,
    onExportAllIcs: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") isPro: Boolean = true,
    @Suppress("UNUSED_PARAMETER") onUnlockPro: () -> Unit = {}
) {

    val upcoming = remember(entries) {
        entries
            .filter { it.nextDueDate != null }
            .sortedBy { it.nextDueDate }
            .take(3)
    }
    if (upcoming.isEmpty()) return

    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val dateFmt = remember(isGerman) {
        if (isGerman) SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
        else SimpleDateFormat("MMM d, yyyy", Locale.US)
    }
    val semanticColors = LocalPawSemanticColors.current

    PawHairlineCard(
        modifier = modifier.testTag("upcoming_reminders_card"),
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                PawEyebrow(text = stringResource(R.string.reminders_card_eyebrow))
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.profile_upcoming_reminders),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.reminders_auto_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        val todayBucket = System.currentTimeMillis() / 86_400_000L
        upcoming.forEach { entry ->
            val dueMillis = entry.nextDueDate ?: return@forEach
            val countdown = remember(dueMillis, todayBucket, isGerman) {
                computeDueCountdown(dueMillis, isGerman = isGerman)
            }
            val badgeBg = when {
                countdown.isOverdue || countdown.daysDelta == 0 -> semanticColors.statusDangerContainer
                countdown.isDueSoon -> semanticColors.statusWarningContainer
                else -> semanticColors.statusSafeContainer
            }
            val badgeFg = when {
                countdown.isOverdue || countdown.daysDelta == 0 -> semanticColors.statusOnDangerContainer
                countdown.isDueSoon -> semanticColors.statusOnWarningContainer
                else -> semanticColors.statusOnSafeContainer
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { onEntryClick(entry) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${localizedHealthCategoryLabel(entry.category, isGerman)} • ${dateFmt.format(Date(dueMillis))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = countdown.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (onRepeatEntry != null) {
                    IconButton(
                        onClick = { onRepeatEntry(entry) },
                        modifier = Modifier.testTag("upcoming_repeat_entry_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventRepeat,
                            contentDescription = stringResource(R.string.reminder_repeat_done_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (onExportAllIcs != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            OutlinedButton(
                onClick = onExportAllIcs,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("export_all_reminders_ics_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.calendar_export_all_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
