package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.network.NearbyPlace
import com.example.data.network.NearbyPlaceCategory
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors
import java.util.Locale

@Composable
fun NearbyPlacesCard(
    isLiveSearchEnabled: Boolean,
    places: List<NearbyPlace>,
    locationLabel: String?,
    errorMessage: String?,
    isSearching: Boolean,
    onSearch: (query: String, radiusMeters: Int, category: NearbyPlaceCategory?) -> Unit,
    onClearResults: () -> Unit,
    onSaveAsVetContact: (VetContact) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    hasExistingVetContact: Boolean = false
) {
    val context = LocalContext.current
    val semanticColors = LocalPawSemanticColors.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var locationInput by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<NearbyPlaceCategory?>(null) }
    var radiusKm by rememberSaveable { mutableIntStateOf(5) }
    var showAllResults by remember { mutableStateOf(false) }
    var pendingVetToSave by remember { mutableStateOf<VetContact?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    val triggerSearch = {
        actionError = null
        showAllResults = false
        onSearch(locationInput, radiusKm * 1000, selectedCategory)
    }

    PawHairlineCard(
        modifier = modifier.testTag("nearby_osm_card"),
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .testTag("nearby_osm_toggle_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        PawEyebrow(text = "OPENSTREETMAP • OHNE GPS")
                        Text(
                            text = stringResource(R.string.osm_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.osm_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Einklappen" else "Ausklappen",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (!isLiveSearchEnabled) {
                        Text(
                            text = stringResource(R.string.osm_disabled_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("osm_open_settings_button")
                        ) {
                            Text(stringResource(R.string.action_open_settings))
                        }
                    } else {
                        OutlinedTextField(
                            value = locationInput,
                            onValueChange = { locationInput = it },
                            label = { Text("PLZ oder Ort") },
                            placeholder = { Text("z. B. 10115 oder München") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                            trailingIcon = {
                                if (locationInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            locationInput = ""
                                            onClearResults()
                                        }
                                    ) {
                                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("osm_location_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                null to "Alle",
                                NearbyPlaceCategory.VET to "Tierärzte",
                                NearbyPlaceCategory.DOG_PARK to "Hundewiesen"
                            ).forEach { (cat, label) ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        if (selectedCategory != cat) {
                                            selectedCategory = cat
                                            if (locationLabel != null && locationInput.trim().length >= 2) {
                                                showAllResults = false
                                                onSearch(locationInput, radiusKm * 1000, cat)
                                            }
                                        }
                                    },
                                    label = { Text(label, maxLines = 1) }
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(5, 10, 20).forEach { km ->
                                FilterChip(
                                    selected = radiusKm == km,
                                    onClick = {
                                        if (radiusKm != km) {
                                            radiusKm = km
                                            if (locationLabel != null && locationInput.trim().length >= 2) {
                                                showAllResults = false
                                                onSearch(locationInput, km * 1000, selectedCategory)
                                            }
                                        }
                                    },
                                    label = { Text("$km km", maxLines = 1) }
                                )
                            }
                        }

                        Button(
                            onClick = triggerSearch,
                            enabled = !isSearching && locationInput.trim().length >= 2,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("osm_search_button")
                        ) {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Suche bei OpenStreetMap…")
                            } else {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("In der Nähe suchen")
                            }
                        }

                        errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        actionError?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (locationLabel != null && places.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${places.size} Treffer um $locationLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = onClearResults) {
                                    Text(stringResource(R.string.action_clear))
                                }
                            }

                            val displayedPlaces = if (showAllResults) places else places.take(15)
                            displayedPlaces.forEach { place ->
                                NearbyPlaceRow(
                                    place = place,
                                    isVet = place.category == NearbyPlaceCategory.VET,
                                    emergencyBg = semanticColors.statusDangerContainer,
                                    emergencyFg = semanticColors.statusOnDangerContainer,
                                    onOpenMap = {
                                        val safeLabel = Uri.encode(place.name.replace("(", " ").replace(")", " ").trim())
                                        val geoUri = Uri.parse("geo:${place.lat},${place.lon}?q=${place.lat},${place.lon}($safeLabel)")
                                        val openedGeo = runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                        }.isSuccess
                                        if (!openedGeo) {
                                            val webUri = Uri.parse("https://www.openstreetmap.org/?mlat=${place.lat}&mlon=${place.lon}#map=16/${place.lat}/${place.lon}")
                                            val openedWeb = runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                                            }.isSuccess
                                            actionError = if (openedWeb) null else "Keine Karten-App oder Browser gefunden."
                                        } else {
                                            actionError = null
                                        }
                                    },
                                    onCall = { phone ->
                                        val dialNumber = VetContactStore.sanitizePhone(phone)
                                        val telUri = Uri.fromParts("tel", dialNumber, null)
                                        val opened = runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, telUri))
                                        }.isSuccess
                                        actionError = if (opened) null else "Keine Telefon-App gefunden."
                                    },
                                    onSaveAsVet = {
                                        val noteParts = listOfNotNull(
                                            place.address,
                                            place.openingHours?.let { "Öffnungszeiten: $it" }
                                        )
                                        val candidate = VetContact(
                                            clinicName = place.name,
                                            phoneNumber = place.phone.orEmpty(),
                                            emergencyNote = noteParts.joinToString(" • ")
                                        )
                                        if (hasExistingVetContact || candidate.phoneNumber.isBlank()) {
                                            pendingVetToSave = candidate
                                        } else {
                                            onSaveAsVetContact(candidate)
                                        }
                                    }
                                )
                            }

                            if (!showAllResults && places.size > 15) {
                                OutlinedButton(
                                    onClick = { showAllResults = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Alle ${places.size} Treffer anzeigen")
                                }
                            }
                        }

                        Text(
                            text = "Datenquelle: © OpenStreetMap-Mitwirkende (ODbL). Es werden keine GPS-Koordinaten vom Gerät ausgelesen.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }

    pendingVetToSave?.let { candidate ->
        val warningText = buildString {
            if (hasExistingVetContact) {
                append("Dein bisheriger Tierarzt-Notfallkontakt wird durch „${candidate.clinicName}“ ersetzt.")
            } else {
                append("„${candidate.clinicName}“ als Notfallkontakt speichern?")
            }
            if (candidate.phoneNumber.isBlank()) {
                append("\n\nHinweis: Bei OpenStreetMap ist für diese Praxis keine Telefonnummer hinterlegt. Du kannst sie danach manuell ergänzen.")
            }
        }
        AlertDialog(
            onDismissRequest = { pendingVetToSave = null },
            title = { Text("Notfallkontakt übernehmen?", fontWeight = FontWeight.Bold) },
            text = { Text(warningText) },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAsVetContact(candidate)
                        pendingVetToSave = null
                    }
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingVetToSave = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun NearbyPlaceRow(
    place: NearbyPlace,
    isVet: Boolean,
    emergencyBg: androidx.compose.ui.graphics.Color,
    emergencyFg: androidx.compose.ui.graphics.Color,
    onOpenMap: () -> Unit,
    onCall: (String) -> Unit,
    onSaveAsVet: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isVet) Icons.Default.LocalHospital else Icons.Default.Park,
                        contentDescription = null,
                        tint = if (place.isEmergencyOrClinic) emergencyFg else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (place.isEmergencyOrClinic) emergencyBg else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${String.format(Locale.GERMANY, "%.1f", place.distanceKm)} km",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (place.isEmergencyOrClinic) emergencyFg else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            if (place.isEmergencyOrClinic) {
                Text(
                    text = "Klinik / Notdienst-Hinweis",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = emergencyFg
                )
            }

            place.address?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            place.openingHours?.let {
                Text(
                    text = "Zeiten: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenMap,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Karte", style = MaterialTheme.typography.labelSmall)
                }
                place.phone?.let { phone ->
                    OutlinedButton(
                        onClick = { onCall(phone) },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Anrufen", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (isVet) {
                    TextButton(onClick = onSaveAsVet) {
                        Text("Als Notfallkontakt", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
