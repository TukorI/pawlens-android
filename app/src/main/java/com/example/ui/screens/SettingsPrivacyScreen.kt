package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.privacy.AppThemeMode
import com.example.data.privacy.PrivacyPreferences
import com.example.data.pro.ProFeatureReason
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawScreenHeader
import com.example.ui.theme.LocalPawSemanticColors
import com.example.ui.viewmodel.PetProfileViewModel

@Composable
fun SettingsPrivacyScreen(
    profileViewModel: PetProfileViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val privacyPreferences = remember(context) { PrivacyPreferences(context) }
    var liveSearchEnabled by remember {
        mutableStateOf(privacyPreferences.liveSearchEnabled)
    }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var browserError by remember { mutableStateOf<String?>(null) }
    val dataResetCount by profileViewModel.dataResetCount.collectAsStateWithLifecycle()
    val themeMode by profileViewModel.themeMode.collectAsStateWithLifecycle()
    val backupMessage by profileViewModel.backupMessage.collectAsStateWithLifecycle()
    val backupIsError by profileViewModel.backupIsError.collectAsStateWithLifecycle()
    val proState by profileViewModel.proState.collectAsStateWithLifecycle()
    val semanticColors = LocalPawSemanticColors.current
    val supportUrl = stringResource(R.string.support_url)
    val noBrowserMessage = stringResource(R.string.error_no_browser)

    LaunchedEffect(dataResetCount) {
        liveSearchEnabled = privacyPreferences.liveSearchEnabled
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            profileViewModel.exportJsonBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            profileViewModel.importJsonBackup(uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_privacy_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PawScreenHeader(
                eyebrow = "DATENSCHUTZ & PROJEKT",
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_subtitle)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Section: Support & Pro
        item {
            PawEyebrow(text = "UNTERSTÜTZUNG & PRO")
        }

        item {
            PawHairlineCard(
                modifier = Modifier.testTag("support_project_card"),
                containerColor = semanticColors.supportCardBg,
                borderColor = semanticColors.supportAccent.copy(alpha = 0.45f),
                cornerRadius = 16.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semanticColors.supportAccent
                        ) {
                            Icon(
                                Icons.Default.Coffee,
                                contentDescription = null,
                                tint = semanticColors.supportOnAccent,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_support_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.supportTitle
                            )
                            Text(
                                text = stringResource(R.string.settings_support_meta),
                                style = MaterialTheme.typography.labelSmall,
                                color = semanticColors.supportMeta
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.settings_support_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = semanticColors.supportBody,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val opened = runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(supportUrl))
                                context.startActivity(intent)
                            }.isSuccess
                            browserError = if (opened) null else noBrowserMessage
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.supportAccent,
                            contentColor = semanticColors.supportOnAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buy_me_a_coffee_button")
                    ) {
                        Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_support_button),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    if (browserError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = browserError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            ProStatusSettingsCard(
                proState = proState,
                onOpenProSheet = { profileViewModel.openProPrompt(ProFeatureReason.GENERAL) }
            )
        }

        if (proState.isDebugBuild) {
            item {
                DebugProTestCard(
                    proState = proState,
                    onToggleDebugPro = { profileViewModel.setDebugProEnabled(it) },
                    onTestProSheet = { profileViewModel.openProPrompt(ProFeatureReason.GENERAL) },
                    onResetWeeklyQuota = { profileViewModel.resetWeeklyPhotoScans() }
                )
            }
        }

        // Section: Privacy & Search & Vision
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PawEyebrow(text = "DATENSCHUTZ, SUCHE & BILDERKENNUNG")
        }

        item {
            PawHairlineCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semanticColors.statusSafeContainer,
                            border = BorderStroke(1.dp, semanticColors.statusSafeBar.copy(alpha = 0.25f))
                        ) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = semanticColors.statusOnSafeContainer,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_privacy_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.settings_privacy_subtitle),
                                style = MaterialTheme.typography.labelMedium,
                                color = semanticColors.statusOnSafeContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val points = listOf(
                        "• Lokal gespeichert: Profile, Gewichtsdaten und Einschätzungen bleiben auf deinem Gerät.",
                        "• Keine Werbung: Die App blendet keine Anzeigen ein und erstellt keine Nutzerprofile.",
                        "• Optionale Suche: Wikipedia und DuckDuckGo werden erst nach dem Einschalten unten angefragt.",
                        "• Kein automatisches Backup: Gesundheitsdaten werden nicht in Cloud-Sicherungen exportiert.",
                        "• Einzelfoto-Auswahl: Die App öffnet nur das Foto, das du selbst auswählst – ohne Galerie-Zugriff.",
                        "• Offen einsehbar: Der Quellcode ist unter Apache 2.0 frei verfügbar."
                    )

                    points.forEach { pt ->
                        Text(
                            text = pt,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }

        item {
            PawHairlineCard(
                cornerRadius = 16.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_open_search_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_open_search_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            LocalModelSettingsCard(resetVersion = dataResetCount)
        }

        item {
            RemoteVisionSettingsCard(resetVersion = dataResetCount)
        }

        item {
            PawHairlineCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_live_search_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.settings_live_search_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = liveSearchEnabled,
                        onCheckedChange = {
                            liveSearchEnabled = it
                            privacyPreferences.liveSearchEnabled = it
                        }
                    )
                }
            }
        }

        // Section: Appearance & Data
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PawEyebrow(text = "DARSTELLUNG & DATENSICHERUNG")
        }

        item {
            PawHairlineCard(
                modifier = Modifier.testTag("theme_selector_card"),
                cornerRadius = 16.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_theme_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppThemeMode.entries.forEach { option ->
                            val icon = when (option) {
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                            }
                            FilterChip(
                                selected = themeMode == option,
                                onClick = { profileViewModel.setThemeMode(option) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(option.labelGerman, maxLines = 1) },
                                modifier = Modifier.testTag("theme_mode_${option.storageKey.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item {
            PawHairlineCard(
                modifier = Modifier.testTag("local_backup_card"),
                cornerRadius = 16.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_backup_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.settings_backup_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (backupMessage != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = backupMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (backupIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { profileViewModel.clearBackupMessage() }) {
                                Text(stringResource(R.string.action_ok))
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (proState.isPro) {
                                    exportBackupLauncher.launch("pawlens_backup.json")
                                } else {
                                    profileViewModel.openProPrompt(ProFeatureReason.JSON_BACKUP)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("export_json_backup_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_export), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (proState.isPro) {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                                } else {
                                    profileViewModel.openProPrompt(ProFeatureReason.JSON_BACKUP)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("import_json_backup_button")
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_import), maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            PawHairlineCard(
                cornerRadius = 16.dp,
                containerColor = semanticColors.statusDangerContainer.copy(alpha = 0.75f),
                borderColor = semanticColors.statusDangerBar.copy(alpha = 0.35f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_delete_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = semanticColors.statusOnDangerContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_delete_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = semanticColors.statusOnDangerContainer.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showDeleteDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.settings_delete_button))
                    }
                }
            }
        }

        item {
            PawHairlineCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("App", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Version", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "${BuildConfig.VERSION_NAME} (Open Source)",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Unterstützen", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "buymeacoffee.com/tukori",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.settings_delete_dialog_title)) },
            text = { Text(stringResource(R.string.settings_delete_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        profileViewModel.clearAllPersonalData()
                        showDeleteDialog = false
                    }
                ) {
                    Text(stringResource(R.string.settings_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
