package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.network.WalkSafetyLevel
import com.example.data.network.WalkWeatherReport
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors
import kotlin.math.roundToInt

@Composable
fun WalkWeatherCard(
    isLiveSearchEnabled: Boolean,
    savedLocationQuery: String,
    report: WalkWeatherReport?,
    errorMessage: String?,
    isLoading: Boolean,
    onSearch: (String) -> Unit,
    onClear: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalPawSemanticColors.current
    var expanded by rememberSaveable { mutableStateOf(report != null) }
    var locationInput by rememberSaveable { mutableStateOf(savedLocationQuery) }

    LaunchedEffect(savedLocationQuery) {
        if (savedLocationQuery.isNotBlank() && locationInput.isBlank()) {
            locationInput = savedLocationQuery
        } else if (savedLocationQuery.isBlank() && report == null) {
            locationInput = ""
        }
    }

    val triggerSearch = {
        onSearch(locationInput)
    }

    PawHairlineCard(
        modifier = modifier.testTag("walk_weather_card"),
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .testTag("walk_weather_toggle_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val headerIcon = when {
                        report == null -> Icons.Default.WbSunny
                        report.weatherCode in setOf(95, 96, 99) -> Icons.Default.Thunderstorm
                        report.weatherCode in setOf(56, 57, 66, 67, 71, 73, 75, 77, 85, 86) ||
                            report.temperatureC <= 2.0 -> Icons.Default.AcUnit
                        report.windSpeedKmh >= 50.0 -> Icons.Default.Air
                        report.safetyLevel == WalkSafetyLevel.DANGER -> Icons.Default.Warning
                        report.weatherCode in setOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> Icons.Default.Umbrella
                        report.safetyLevel == WalkSafetyLevel.SAFE -> Icons.Default.CheckCircle
                        else -> Icons.Default.WbSunny
                    }
                    val headerTint = when (report?.safetyLevel) {
                        WalkSafetyLevel.DANGER -> semanticColors.statusOnDangerContainer
                        WalkSafetyLevel.CAUTION -> semanticColors.statusOnWarningContainer
                        WalkSafetyLevel.SAFE -> semanticColors.statusOnSafeContainer
                        null -> MaterialTheme.colorScheme.primary
                    }
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = headerTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        PawEyebrow(text = stringResource(R.string.weather_card_eyebrow))
                        Text(
                            text = stringResource(R.string.weather_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = report?.let {
                                "${it.temperatureC.roundToInt()} °C • ${it.headlineDe}"
                            } ?: stringResource(R.string.weather_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_collapse else R.string.action_expand
                    ),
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
                            text = stringResource(R.string.weather_disabled_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_open_settings_button")
                        ) {
                            Text(stringResource(R.string.action_open_settings))
                        }
                    } else {
                        OutlinedTextField(
                            value = locationInput,
                            onValueChange = { locationInput = it },
                            label = { Text(stringResource(R.string.osm_location_label)) },
                            placeholder = { Text(stringResource(R.string.weather_location_hint)) },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                            trailingIcon = {
                                if (locationInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            locationInput = ""
                                            onClear()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Clear,
                                            contentDescription = stringResource(R.string.action_clear)
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_location_input")
                        )

                        Button(
                            onClick = triggerSearch,
                            enabled = !isLoading && locationInput.trim().length >= 2,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_search_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.weather_loading))
                            } else {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.weather_check_btn))
                            }
                        }

                        errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        report?.let { current ->
                            WalkWeatherReportContent(
                                report = current,
                                onClear = {
                                    locationInput = ""
                                    onClear()
                                }
                            )
                        }

                        Text(
                            text = stringResource(R.string.weather_source_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkWeatherReportContent(
    report: WalkWeatherReport,
    onClear: () -> Unit
) {
    val semanticColors = LocalPawSemanticColors.current
    val (accent, container, onContainer) = when (report.safetyLevel) {
        WalkSafetyLevel.DANGER -> Triple(
            semanticColors.statusDangerBar,
            semanticColors.statusDangerContainer,
            semanticColors.statusOnDangerContainer
        )
        WalkSafetyLevel.CAUTION -> Triple(
            semanticColors.statusWarningBar,
            semanticColors.statusWarningContainer,
            semanticColors.statusOnWarningContainer
        )
        WalkSafetyLevel.SAFE -> Triple(
            semanticColors.statusSafeBar,
            semanticColors.statusSafeContainer,
            semanticColors.statusOnSafeContainer
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.locationLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.weather_feels_like,
                        report.temperatureC.roundToInt(),
                        report.apparentTempC.roundToInt(),
                        report.conditionLabelDe
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(onClick = onClear) {
                Text(stringResource(R.string.action_clear))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeatherMetricPill(
                label = stringResource(R.string.weather_pill_wind),
                value = "${report.windSpeedKmh.roundToInt()} km/h",
                icon = Icons.Default.Air,
                modifier = Modifier.weight(1f)
            )
            if (report.tempMinC != null && report.tempMaxC != null) {
                WeatherMetricPill(
                    label = stringResource(R.string.weather_pill_today),
                    value = "${report.tempMinC.roundToInt()}° / ${report.tempMaxC.roundToInt()}°",
                    icon = Icons.Default.WbSunny,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        PawCalloutStrip(
            accentColor = accent,
            containerColor = container,
            title = report.headlineDe,
            body = report.adviceDe,
            modifier = Modifier.testTag("walk_weather_safety_strip")
        )

        if (report.warningsDe.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                report.warningsDe.forEach { warning ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = onContainer,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(14.dp)
                        )
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun WeatherMetricPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
