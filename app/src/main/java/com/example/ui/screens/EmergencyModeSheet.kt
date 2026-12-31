package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.emergency.EmergencyCardGenerator
import com.example.data.food.DoseUrgency
import com.example.data.food.ToxicDoseCalculator
import com.example.data.food.ToxicFoodDatabase
import com.example.data.food.ToxicSubstanceId
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import com.example.data.privacy.findActivity
import com.example.model.PetSpecies
import com.example.model.ToxicityLevel
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * High-contrast, calm 1-tap emergency sheet combining active pet dosing facts (weight, chip),
 * direct vet call button, instant offline toxic-food check, and a concise first-aid checklist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyModeSheet(
    pet: PetProfileEntity?,
    vetContact: VetContact,
    onDismiss: () -> Unit,
    onOpenVetSettings: () -> Unit
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val locale = AppLanguageStore.resolveLocale(context)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalPawSemanticColors.current

    var toxicQuery by remember { mutableStateOf("") }
    var dialError by remember { mutableStateOf<String?>(null) }
    var mapError by remember { mutableStateOf<String?>(null) }
    var chipCopied by remember { mutableStateOf(false) }
    var boostBrightness by remember { mutableStateOf(pet != null) }
    var selectedSubstance by remember { mutableStateOf(ToxicSubstanceId.DARK_CHOCOLATE) }
    var doseAmountText by remember { mutableStateOf("") }
    var doseWeightText by remember(pet?.id, pet?.weightKg, isGerman) {
        mutableStateOf(
            pet?.weightKg?.let { String.format(locale, "%.1f", it) }
                ?: if (isGerman) "10,0" else "10.0"
        )
    }
    var cardStatusMessage by remember { mutableStateOf<String?>(null) }
    var cardStatusIsError by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val noDialerMsg = stringResource(R.string.error_no_dialer)
    val noMapsMsg = stringResource(R.string.emergency_clinic_no_maps)
    val cardSavedMsg = stringResource(R.string.emergency_card_saved)
    val cardErrorMsg = stringResource(R.string.emergency_card_error)
    val shareCardTitle = stringResource(R.string.emergency_card_share_button)

    DisposableEffect(boostBrightness) {
        val window = context.findActivity()?.window
        val previousBrightness = window?.attributes?.screenBrightness
        if (window != null && boostBrightness) {
            val attrs = window.attributes
            attrs.screenBrightness = 1.0f
            window.attributes = attrs
        }
        onDispose {
            if (window != null && previousBrightness != null && boostBrightness) {
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
        }
    }

    val saveLockscreenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null && pet != null) {
            coroutineScope.launch {
                val res = EmergencyCardGenerator.saveCardPngToUri(
                    context = context,
                    targetUri = uri,
                    pet = pet,
                    vetContact = vetContact,
                    isGerman = isGerman,
                    locale = locale
                )
                cardStatusIsError = res.isFailure
                cardStatusMessage = if (res.isSuccess) cardSavedMsg else (res.exceptionOrNull()?.message ?: cardErrorMsg)
            }
        }
    }

    val qrBitmap by produceState<Bitmap?>(initialValue = null, pet, vetContact, isGerman) {
        value = if (pet != null) {
            withContext(Dispatchers.Default) {
                runCatching {
                    val payload = EmergencyCardGenerator.buildEmergencyQrPayload(pet, vetContact, isGerman, locale)
                    EmergencyCardGenerator.generateQrBitmap(payload, sizePx = 420)
                }.getOrNull()
            }
        } else {
            null
        }
    }

    val speciesFilter = remember(pet?.species) {
        when (pet?.species) {
            "CAT" -> PetSpecies.CAT
            "DOG" -> PetSpecies.DOG
            else -> null
        }
    }
    val toxicResult = remember(toxicQuery, speciesFilter, isGerman) {
        val trimmed = toxicQuery.trim()
        if (trimmed.length >= 2) {
            ToxicFoodDatabase.evaluateFoodQuery(trimmed, speciesFilter, isGerman = isGerman)
        } else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("emergency_mode_sheet")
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
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Emergency,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }
                Column {
                    PawEyebrow(
                        text = stringResource(R.string.emergency_eyebrow),
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = stringResource(R.string.emergency_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 1. Direct Vet Call Card
            PawHairlineCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = vetContact.clinicName.ifBlank { stringResource(R.string.emergency_vet_missing_title) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (vetContact.emergencyNote.isNotBlank()) {
                        Text(
                            text = vetContact.emergencyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (vetContact.phoneNumber.isNotBlank()) {
                        Button(
                            onClick = {
                                val opened = runCatching {
                                    val dialNumber = VetContactStore.sanitizePhone(vetContact.phoneNumber)
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", dialNumber, null))
                                    )
                                }.isSuccess
                                dialError = if (opened) null else noDialerMsg
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emergency_call_vet_button")
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.emergency_call_vet_label, vetContact.phoneNumber),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenVetSettings()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.emergency_add_vet_button))
                        }
                    }
                    if (vetContact.clinicName.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    val geoUri = Uri.parse("geo:0,0?q=" + Uri.encode(vetContact.clinicName.trim()))
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                }.isSuccess
                                mapError = if (opened) null else noMapsMsg
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emergency_open_clinic_map_button")
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.emergency_clinic_map_button))
                        }
                    }
                    dialError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    mapError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 2. Key Pet Data (for dosing & clinic intake)
            if (pet != null) {
                PawHairlineCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PawEyebrow(text = stringResource(R.string.emergency_pet_facts_eyebrow))
                        val speciesLabel = stringResource(
                            if (pet.species == "CAT") R.string.species_cat_chip else R.string.species_dog_chip
                        )
                        val shownBreed = com.example.data.breed.BreedDatabase
                            .displayBreedName(pet.breed, pet.species, isGerman)
                            .takeIf { it.isNotBlank() }
                            ?.let { " ($it)" }
                            .orEmpty()
                        Text(
                            text = "${pet.name} • $speciesLabel$shownBreed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.emergency_weight_for_dosing),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${String.format(locale, "%.1f", pet.weightKg)} kg",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.profile_chip_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = pet.chipNumber.ifBlank { stringResource(R.string.profile_chip_empty) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (pet.chipNumber.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(
                                                    ClipData.newPlainText(
                                                        if (isGerman) "Chipnummer" else "Microchip",
                                                        pet.chipNumber
                                                    )
                                                )
                                                chipCopied = true
                                            },
                                            modifier = Modifier.testTag("emergency_copy_chip_button")
                                        ) {
                                            Icon(
                                                imageVector = if (chipCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                contentDescription = stringResource(R.string.emergency_copy_chip_cd),
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (chipCopied) {
                            Text(
                                text = stringResource(R.string.emergency_chip_copied),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (pet.notes.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = stringResource(R.string.emergency_notes_prefix, pet.notes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2b. Offline QR Code & Lockscreen Emergency Card Export
                PawHairlineCard(modifier = Modifier.testTag("emergency_qr_card")) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                PawEyebrow(text = stringResource(R.string.emergency_qr_eyebrow))
                                Text(
                                    text = stringResource(R.string.emergency_qr_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.emergency_qr_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val activeQr = qrBitmap
                        if (activeQr != null && !activeQr.isRecycled) {
                            val qrImageBitmap = remember(activeQr) { activeQr.asImageBitmap() }
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Image(
                                        bitmap = qrImageBitmap,
                                        contentDescription = stringResource(R.string.emergency_qr_cd, pet.name),
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(168.dp)
                                            .background(Color.White)
                                            .testTag("emergency_qr_image")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                FilterChip(
                                    selected = boostBrightness,
                                    onClick = { boostBrightness = !boostBrightness },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.BrightnessHigh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            stringResource(
                                                if (boostBrightness) R.string.emergency_brightness_boost_on
                                                else R.string.emergency_brightness_boost_off
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag("emergency_brightness_boost_chip")
                                )
                            }
                        }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val cached = EmergencyCardGenerator.writeCardPngToShareCache(
                                        context = context,
                                        pet = pet,
                                        vetContact = vetContact,
                                        isGerman = isGerman,
                                        locale = locale
                                    )
                                    val file = cached.getOrNull()
                                    if (file == null) {
                                        cardStatusIsError = true
                                        cardStatusMessage = cached.exceptionOrNull()?.message ?: cardErrorMsg
                                        return@launch
                                    }
                                    val shareOk = runCatching {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, shareCardTitle))
                                    }.isSuccess
                                    if (!shareOk) {
                                        cardStatusIsError = true
                                        cardStatusMessage = cardErrorMsg
                                    } else {
                                        cardStatusMessage = null
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emergency_share_card_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.emergency_card_share_button))
                        }
                        OutlinedButton(
                            onClick = {
                                val safeName = pet.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Pet" }
                                val prefix = if (isGerman) "PawLens_Notfallkarte_" else "PawLens_EmergencyCard_"
                                try {
                                    saveLockscreenLauncher.launch("$prefix$safeName.png")
                                } catch (_: ActivityNotFoundException) {
                                    cardStatusIsError = true
                                    cardStatusMessage = cardErrorMsg
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emergency_save_card_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.emergency_card_save_button))
                        }
                        cardStatusMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cardStatusIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 3. Quick Offline Toxic-Food Check
            PawHairlineCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PawEyebrow(text = stringResource(R.string.emergency_toxic_eyebrow))
                    OutlinedTextField(
                        value = toxicQuery,
                        onValueChange = { toxicQuery = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text(stringResource(R.string.emergency_toxic_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_toxic_search_input")
                    )
                    toxicResult?.let { item ->
                        val (bg, fg, label) = when (item.level) {
                            ToxicityLevel.TOXIC -> Triple(
                                semanticColors.statusDangerContainer,
                                semanticColors.statusOnDangerContainer,
                                item.level.label(isGerman)
                            )
                            ToxicityLevel.CAUTION -> Triple(
                                semanticColors.statusWarningContainer,
                                semanticColors.statusOnWarningContainer,
                                item.level.label(isGerman)
                            )
                            ToxicityLevel.SAFE -> Triple(
                                semanticColors.statusSafeContainer,
                                semanticColors.statusOnSafeContainer,
                                item.level.label(isGerman)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${item.nameGerman} • $label",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Text(
                                    text = item.symptoms,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg
                                )
                                if (item.level != ToxicityLevel.SAFE) {
                                    Text(
                                        text = item.emergencyAdvice,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3b. Weight-based Toxic Dose Estimator (First-Aid Orientation)
            PawHairlineCard(modifier = Modifier.testTag("emergency_dose_calculator_card")) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PawEyebrow(text = stringResource(R.string.emergency_dose_eyebrow))
                    Text(
                        text = stringResource(R.string.emergency_dose_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.emergency_dose_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ToxicSubstanceId.entries.forEach { substance ->
                            FilterChip(
                                selected = selectedSubstance == substance,
                                onClick = { selectedSubstance = substance },
                                label = { Text(substance.label(isGerman), maxLines = 1) },
                                modifier = Modifier.testTag("dose_substance_${substance.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = doseWeightText,
                            onValueChange = { doseWeightText = it },
                            label = { Text(stringResource(R.string.emergency_dose_weight_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dose_weight_input")
                        )
                        OutlinedTextField(
                            value = doseAmountText,
                            onValueChange = { doseAmountText = it },
                            label = { Text(selectedSubstance.unitLabel(isGerman)) },
                            placeholder = { Text(selectedSubstance.amountHint(isGerman)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("dose_amount_input")
                        )
                    }
                    val parsedDoseAmount = doseAmountText.trim().replace(',', '.').toDoubleOrNull()
                    val parsedDoseWeight = doseWeightText.trim().replace(',', '.').toDoubleOrNull()
                    val doseAssessment = remember(
                        selectedSubstance,
                        parsedDoseAmount,
                        parsedDoseWeight,
                        speciesFilter,
                        isGerman,
                        locale
                    ) {
                        if (parsedDoseAmount != null && parsedDoseWeight != null) {
                            ToxicDoseCalculator.evaluate(
                                substance = selectedSubstance,
                                amount = parsedDoseAmount,
                                weightKg = parsedDoseWeight,
                                species = speciesFilter ?: PetSpecies.DOG,
                                isGerman = isGerman,
                                locale = locale
                            )
                        } else null
                    }
                    doseAssessment?.let { assessment ->
                        val (bg, fg) = when (assessment.urgency) {
                            DoseUrgency.SEVERE_EMERGENCY ->
                                semanticColors.statusDangerContainer to semanticColors.statusOnDangerContainer
                            DoseUrgency.MODERATE_CALL_VET ->
                                semanticColors.statusWarningContainer to semanticColors.statusOnWarningContainer
                            DoseUrgency.LOW_MONITOR ->
                                semanticColors.statusSafeContainer to semanticColors.statusOnSafeContainer
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dose_result_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${assessment.headline} (${assessment.estimatedDosePerKgText})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Text(
                                    text = assessment.guidance,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }

            // 4. Concise First-Aid Checklist
            PawHairlineCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PawEyebrow(text = stringResource(R.string.emergency_first_aid_eyebrow))
                    val items = listOf(
                        stringResource(R.string.emergency_tip_poison),
                        stringResource(R.string.emergency_tip_heat),
                        stringResource(R.string.emergency_tip_bleeding),
                        stringResource(R.string.emergency_tip_bloat)
                    )
                    items.forEachIndexed { idx, tip ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("emergency_close_button")
            ) {
                Text(stringResource(R.string.action_back))
            }
        }
    }
}
