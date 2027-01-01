package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MedicationEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.reminders.MedicationPlannerHelper
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors

@Composable
internal fun MedicationPlannerCard(
    medications: List<MedicationEntity>,
    onAddClick: () -> Unit,
    onEditClick: (MedicationEntity) -> Unit,
    onDeleteClick: (MedicationEntity) -> Unit,
    onToggleSlot: (MedicationEntity, String) -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val semanticColors = LocalPawSemanticColors.current
    val todayIso = remember { MedicationPlannerHelper.todayIsoDate() }
    val (doneCount, scheduledTotal) = remember(medications, todayIso) {
        MedicationPlannerHelper.countScheduledProgress(medications, todayIso)
    }

    PawHairlineCard(
        cornerRadius = 16.dp,
        modifier = Modifier.testTag("medication_planner_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PawEyebrow(
                        text = stringResource(R.string.medication_eyebrow),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (scheduledTotal > 0) {
                        val allDone = doneCount >= scheduledTotal
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (allDone) semanticColors.statusSafeContainer else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.testTag("medication_progress_badge")
                        ) {
                            Text(
                                text = stringResource(R.string.medication_progress_today, doneCount, scheduledTotal),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = if (allDone) semanticColors.statusOnSafeContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.medication_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_medication_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.medication_add_button), maxLines = 1)
                    }
                }
            }

            if (medications.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Medication,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.medication_empty_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                medications.forEachIndexed { index, med ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    MedicationItemRow(
                        medication = med,
                        todayIso = todayIso,
                        isGerman = isGerman,
                        onEdit = { onEditClick(med) },
                        onDelete = { onDeleteClick(med) },
                        onToggleSlot = { slot -> onToggleSlot(med, slot) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MedicationItemRow(
    medication: MedicationEntity,
    todayIso: String,
    isGerman: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleSlot: (String) -> Unit
) {
    val semanticColors = LocalPawSemanticColors.current
    val normalizedSchedule = MedicationPlannerHelper.normalizeSchedule(medication.schedule)
    val scheduleText = MedicationPlannerHelper.scheduleLabel(normalizedSchedule, isGerman)
    val isTwiceDaily = normalizedSchedule == MedicationPlannerHelper.SCHEDULE_TWICE_DAILY

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("medication_item_${medication.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (medication.dosage.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = medication.dosage,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = scheduleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (medication.notes.isNotBlank()) {
                    Text(
                        text = medication.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_medication_button_${medication.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.medication_edit_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_medication_button_${medication.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.medication_delete_cd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isTwiceDaily) {
                val morningGiven = MedicationPlannerHelper.isSlotGivenOnDate(
                    medication,
                    MedicationPlannerHelper.SLOT_MORNING,
                    todayIso
                )
                val eveningGiven = MedicationPlannerHelper.isSlotGivenOnDate(
                    medication,
                    MedicationPlannerHelper.SLOT_EVENING,
                    todayIso
                )
                MedicationSlotChip(
                    label = stringResource(R.string.medication_slot_morning),
                    checked = morningGiven,
                    safeContainer = semanticColors.statusSafeContainer,
                    onSafeContainer = semanticColors.statusOnSafeContainer,
                    onClick = { onToggleSlot(MedicationPlannerHelper.SLOT_MORNING) },
                    testTag = "med_toggle_morning_${medication.id}"
                )
                MedicationSlotChip(
                    label = stringResource(R.string.medication_slot_evening),
                    checked = eveningGiven,
                    safeContainer = semanticColors.statusSafeContainer,
                    onSafeContainer = semanticColors.statusOnSafeContainer,
                    onClick = { onToggleSlot(MedicationPlannerHelper.SLOT_EVENING) },
                    testTag = "med_toggle_evening_${medication.id}"
                )
            } else {
                val given = MedicationPlannerHelper.isMedicationCompleteForDate(medication, todayIso)
                MedicationSlotChip(
                    label = stringResource(
                        if (given) R.string.medication_given_today else R.string.medication_mark_given
                    ),
                    checked = given,
                    safeContainer = semanticColors.statusSafeContainer,
                    onSafeContainer = semanticColors.statusOnSafeContainer,
                    onClick = { onToggleSlot(MedicationPlannerHelper.SLOT_DONE) },
                    testTag = "med_toggle_done_${medication.id}"
                )
            }
        }
    }
}

@Composable
private fun MedicationSlotChip(
    label: String,
    checked: Boolean,
    safeContainer: androidx.compose.ui.graphics.Color,
    onSafeContainer: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = checked,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = safeContainer,
            selectedLabelColor = onSafeContainer,
            selectedLeadingIconColor = onSafeContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = checked,
            selectedBorderColor = onSafeContainer.copy(alpha = 0.35f)
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
internal fun MedicationEditorDialog(
    petName: String,
    petId: Long,
    initial: MedicationEntity?,
    onDismiss: () -> Unit,
    onSave: (MedicationEntity) -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val isEditing = initial != null
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var dosage by remember(initial) { mutableStateOf(initial?.dosage.orEmpty()) }
    var schedule by remember(initial) {
        mutableStateOf(
            MedicationPlannerHelper.normalizeSchedule(
                initial?.schedule ?: MedicationPlannerHelper.SCHEDULE_MORNING
            )
        )
    }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val nameRequiredMessage = stringResource(R.string.medication_name_error)

    val scheduleOptions = remember {
        listOf(
            MedicationPlannerHelper.SCHEDULE_MORNING,
            MedicationPlannerHelper.SCHEDULE_EVENING,
            MedicationPlannerHelper.SCHEDULE_TWICE_DAILY,
            MedicationPlannerHelper.SCHEDULE_WEEKLY,
            MedicationPlannerHelper.SCHEDULE_AS_NEEDED
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) {
                    stringResource(R.string.medication_edit_dialog_title)
                } else {
                    stringResource(R.string.medication_add_dialog_title, petName)
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.medication_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medication_name_input")
                )

                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text(stringResource(R.string.medication_dosage_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medication_dosage_input")
                )

                Text(
                    text = stringResource(R.string.medication_schedule_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(scheduleOptions) { option ->
                        FilterChip(
                            selected = schedule == option,
                            onClick = { schedule = option },
                            label = {
                                Text(
                                    text = MedicationPlannerHelper.scheduleLabel(option, isGerman),
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("medication_schedule_${option.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.medication_notes_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medication_notes_input")
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        validationError = nameRequiredMessage
                        return@Button
                    }
                    onSave(
                        MedicationEntity(
                            id = initial?.id ?: 0L,
                            petId = initial?.petId ?: petId,
                            name = trimmedName,
                            dosage = dosage.trim(),
                            schedule = schedule,
                            notes = notes.trim(),
                            lastGivenDate = initial?.lastGivenDate,
                            lastGivenSlots = initial?.lastGivenSlots.orEmpty(),
                            isActive = initial?.isActive ?: true
                        )
                    )
                },
                modifier = Modifier.testTag("medication_save_button")
            ) {
                Text(stringResource(if (isEditing) R.string.action_save else R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
