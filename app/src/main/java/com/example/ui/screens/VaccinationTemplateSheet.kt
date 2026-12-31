package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.reminders.VaccinationScheduleTemplates
import com.example.data.reminders.VaccineScheduleItem
import com.example.model.PetSpecies
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaccinationTemplateSheet(
    pet: PetProfileEntity,
    existingEntries: List<HealthEntryEntity>,
    onDismiss: () -> Unit,
    onApply: (items: List<VaccineScheduleItem>, baseDateMillis: Long) -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalPawSemanticColors.current

    val species = remember(pet.species) {
        if (pet.species == "CAT") PetSpecies.CAT else PetSpecies.DOG
    }
    val templates = remember(species) {
        VaccinationScheduleTemplates.templatesForSpecies(species)
    }
    val recommended = remember(pet.id, pet.species, pet.birthYear) {
        VaccinationScheduleTemplates.recommendedTemplateFor(pet)
    }

    var selectedTemplate by remember(pet.id, species) { mutableStateOf(recommended) }
    var baseDateMillis by remember(pet.id) { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val duplicateIds = remember(selectedTemplate, existingEntries) {
        VaccinationScheduleTemplates.findDuplicateItemIds(selectedTemplate, existingEntries)
    }
    var checkedIds by remember(selectedTemplate.id) {
        mutableStateOf(
            selectedTemplate.items
                .filter { it.id !in duplicateIds }
                .map { it.id }
                .toSet()
        )
    }
    LaunchedEffect(selectedTemplate.id) {
        checkedIds = selectedTemplate.items
            .filter { it.id !in duplicateIds }
            .map { it.id }
            .toSet()
    }

    val dateFmt = remember(isGerman) {
        if (isGerman) SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
        else SimpleDateFormat("MMM d, yyyy", Locale.US)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("vaccination_template_sheet")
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
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Vaccines,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
                Column {
                    PawEyebrow(
                        text = stringResource(R.string.vax_template_eyebrow),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "${stringResource(R.string.vax_template_title)} • ${pet.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.vax_template_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                templates.forEach { template ->
                    FilterChip(
                        selected = selectedTemplate.id == template.id,
                        onClick = { selectedTemplate = template },
                        label = { Text(template.localizedTitle(isGerman)) },
                        modifier = Modifier.testTag("vax_template_chip_${template.id.name.lowercase(Locale.ROOT)}")
                    )
                }
            }

            Text(
                text = selectedTemplate.localizedSubtitle(isGerman),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Base date row
            PawHairlineCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vax_template_base_date_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = dateFmt.format(Date(baseDateMillis)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("vax_template_pick_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.vax_template_change_date))
                    }
                }
            }

            // Template items checklist
            PawHairlineCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    selectedTemplate.items.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        val isChecked = item.id in checkedIds
                        val isDuplicate = item.id in duplicateIds
                        val dueMillis = remember(baseDateMillis, item.offsetDaysFromStart) {
                            VaccinationScheduleTemplates.computeDueDateMillis(
                                baseDateMillis = baseDateMillis,
                                offsetDays = item.offsetDaysFromStart
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    checkedIds = if (isChecked) {
                                        checkedIds - item.id
                                    } else {
                                        checkedIds + item.id
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    checkedIds = if (checked) {
                                        checkedIds + item.id
                                    } else {
                                        checkedIds - item.id
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.localizedTitle(isGerman),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (item.isCore) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = stringResource(R.string.vax_template_core_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isGerman) {
                                        "Fällig am: ${dateFmt.format(Date(dueMillis))}"
                                    } else {
                                        "Due on: ${dateFmt.format(Date(dueMillis))}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.localizedNotes(isGerman),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isDuplicate) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = semanticColors.statusWarningContainer
                                    ) {
                                        Text(
                                            text = stringResource(R.string.vax_template_already_planned),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semanticColors.statusOnWarningContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val chosenItems = selectedTemplate.items.filter { it.id in checkedIds }

            Button(
                onClick = { onApply(chosenItems, baseDateMillis) },
                enabled = chosenItems.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_vaccination_template_button")
            ) {
                Text(
                    text = stringResource(R.string.vax_template_apply_button, chosenItems.size),
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    }

    if (showDatePicker) {
        val initialPickerUtcMillis = remember(baseDateMillis) {
            val localCal = Calendar.getInstance().apply { timeInMillis = baseDateMillis }
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCal.get(Calendar.YEAR),
                    localCal.get(Calendar.MONTH),
                    localCal.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialPickerUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                clear()
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    9,
                                    0,
                                    0
                                )
                            }
                            baseDateMillis = localCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
