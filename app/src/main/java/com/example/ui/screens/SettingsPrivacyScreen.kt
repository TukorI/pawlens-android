package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.privacy.AppLanguageMode
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.AppThemeMode
import com.example.data.privacy.PrivacyPreferences
import com.example.data.privacy.findActivity
import com.example.ui.components.PawEyebrow
import com.example.ui.components.PawHairlineCard
import com.example.ui.components.PawScreenHeader
import com.example.data.backup.BackupPreferencesStore
import com.example.ui.theme.LocalPawSemanticColors
import com.example.ui.viewmodel.PetProfileViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsPrivacyScreen(
    profileViewModel: PetProfileViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val privacyPreferences = remember(context) { PrivacyPreferences(context) }
    val languageStore = remember(context) { AppLanguageStore(context) }
    val isGerman = AppLanguageStore.isGerman(context)
    var liveSearchEnabled by remember {
        mutableStateOf(privacyPreferences.liveSearchEnabled)
    }
    var selectedLanguage by remember {
        mutableStateOf(languageStore.languageMode)
    }
    var showVisionDetails by rememberSaveable { mutableStateOf(false) }
    var showPrivacyDetails by rememberSaveable { mutableStateOf(false) }
    var includePhotosInBackup by rememberSaveable { mutableStateOf(true) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var browserError by remember { mutableStateOf<String?>(null) }

    val dataResetCount by profileViewModel.dataResetCount.collectAsStateWithLifecycle()
    val themeMode by profileViewModel.themeMode.collectAsStateWithLifecycle()
    val backupMessage by profileViewModel.backupMessage.collectAsStateWithLifecycle()
    val backupIsError by profileViewModel.backupIsError.collectAsStateWithLifecycle()
    val lastBackupTs by profileViewModel.lastBackupTimestampMillis.collectAsStateWithLifecycle()
    val lastBackupFmt by profileViewModel.lastBackupFormat.collectAsStateWithLifecycle()
    val pendingBackupImport by profileViewModel.pendingBackupImport.collectAsStateWithLifecycle()
    val semanticColors = LocalPawSemanticColors.current
    val backupDateFmt = remember(isGerman) {
        if (isGerman) SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
        else SimpleDateFormat("MMM d, yyyy", Locale.US)
    }
    val supportUrl = stringResource(R.string.support_url)
    val noBrowserMessage = stringResource(R.string.error_no_browser)
    val noFileManagerExportMsg = stringResource(R.string.settings_no_file_manager_export)
    val noFileManagerImportMsg = stringResource(R.string.settings_no_file_manager_import)

    LaunchedEffect(dataResetCount) {
        liveSearchEnabled = privacyPreferences.liveSearchEnabled
        selectedLanguage = languageStore.languageMode
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            profileViewModel.exportJsonBackup(uri)
        }
    }

    val exportZipBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            profileViewModel.exportZipBackup(uri, includePhotos = true)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            profileViewModel.inspectBackupForImport(uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_privacy_screen"),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PawScreenHeader(
                eyebrow = stringResource(R.string.settings_eyebrow),
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_subtitle)
            )
        }

        // 1. ONLINE SERVICES & VISION (Compact Master Card)
        item {
            PawEyebrow(text = stringResource(R.string.settings_section_online))
        }

        item {
            PawHairlineCard(
                cornerRadius = 16.dp,
                modifier = Modifier.testTag("online_services_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = if (liveSearchEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_live_search_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (liveSearchEnabled) semanticColors.statusSafeContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (liveSearchEnabled) R.string.settings_status_on
                                                else R.string.settings_status_off
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (liveSearchEnabled) semanticColors.statusOnSafeContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.settings_live_search_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = liveSearchEnabled,
                            onCheckedChange = {
                                liveSearchEnabled = it
                                privacyPreferences.liveSearchEnabled = it
                            },
                            modifier = Modifier.testTag("online_services_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { showVisionDetails = !showVisionDetails }
                            .padding(vertical = 4.dp)
                            .testTag("vision_settings_expand_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_vision_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.settings_vision_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showVisionDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = stringResource(
                                if (showVisionDetails) R.string.action_collapse else R.string.action_expand
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (showVisionDetails) {
            item(key = "local_model_settings") {
                LocalModelSettingsCard(resetVersion = dataResetCount)
            }
            item(key = "remote_vision_settings") {
                RemoteVisionSettingsCard(resetVersion = dataResetCount)
            }
        }

        // 2. APPEARANCE, LANGUAGE & DATA (Compact)
        item {
            PawEyebrow(text = stringResource(R.string.settings_section_appearance))
        }

        item {
            PawHairlineCard(
                modifier = Modifier.testTag("theme_selector_card"),
                cornerRadius = 16.dp
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_language_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val languageOptions = listOf(
                            AppLanguageMode.SYSTEM to R.string.settings_language_system,
                            AppLanguageMode.GERMAN to R.string.settings_language_german,
                            AppLanguageMode.ENGLISH to R.string.settings_language_english
                        )
                        languageOptions.forEach { (option, labelRes) ->
                            FilterChip(
                                selected = selectedLanguage == option,
                                onClick = {
                                    if (selectedLanguage != option) {
                                        selectedLanguage = option
                                        languageStore.languageMode = option
                                        context.findActivity()?.recreate()
                                    }
                                },
                                label = { Text(stringResource(labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("language_mode_${option.storageKey.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                label = { Text(option.label(isGerman), maxLines = 1) },
                                modifier = Modifier.testTag("theme_mode_${option.storageKey.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
                    val backupIsOverdue = remember(lastBackupTs) {
                        lastBackupTs <= 0L ||
                            (System.currentTimeMillis() - lastBackupTs).coerceAtLeast(0L) >=
                            BackupPreferencesStore.REMINDER_THRESHOLD_DAYS.toLong() * 86_400_000L
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (backupIsOverdue) semanticColors.statusWarningContainer else semanticColors.statusSafeContainer,
                        border = BorderStroke(
                            1.dp,
                            (if (backupIsOverdue) semanticColors.statusWarningBar else semanticColors.statusSafeBar).copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_status_reminder_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (backupIsOverdue) Icons.Default.WarningAmber else Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (backupIsOverdue) semanticColors.statusOnWarningContainer else semanticColors.statusOnSafeContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = when {
                                        lastBackupTs <= 0L -> stringResource(R.string.backup_status_never_title)
                                        backupIsOverdue -> stringResource(
                                            R.string.backup_status_overdue_title,
                                            BackupPreferencesStore.REMINDER_THRESHOLD_DAYS
                                        )
                                        else -> stringResource(
                                            R.string.backup_status_fresh_title,
                                            backupDateFmt.format(Date(lastBackupTs)),
                                            lastBackupFmt.ifBlank { "BACKUP" }
                                        )
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (backupIsOverdue) semanticColors.statusOnWarningContainer else semanticColors.statusOnSafeContainer
                                )
                                if (backupIsOverdue) {
                                    Text(
                                        text = stringResource(R.string.backup_status_reminder_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semanticColors.statusOnWarningContainer
                                    )
                                }
                            }
                        }
                    }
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { includePhotosInBackup = !includePhotosInBackup },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_backup_include_photos),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_backup_include_photos_desc),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = includePhotosInBackup,
                            onCheckedChange = { includePhotosInBackup = it },
                            modifier = Modifier.testTag("backup_include_photos_switch")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    if (includePhotosInBackup) {
                                        exportZipBackupLauncher.launch("pawlens_backup.zip")
                                    } else {
                                        exportBackupLauncher.launch("pawlens_backup.json")
                                    }
                                } catch (_: ActivityNotFoundException) {
                                    profileViewModel.showBackupError(noFileManagerExportMsg)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("export_json_backup_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(
                                    if (includePhotosInBackup) R.string.settings_backup_export_zip
                                    else R.string.action_export
                                ),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    importBackupLauncher.launch(
                                        arrayOf(
                                            "application/json",
                                            "application/zip",
                                            "application/x-zip-compressed",
                                            "text/plain",
                                            "application/octet-stream"
                                        )
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    profileViewModel.showBackupError(noFileManagerImportMsg)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("import_json_backup_button")
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_import), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("delete_all_data_button")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_delete_button), maxLines = 1)
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_backup_import_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. PRIVACY, SUPPORT & INFO (Compact)
        item {
            PawEyebrow(text = stringResource(R.string.settings_section_privacy))
        }

        item {
            PawHairlineCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { showPrivacyDetails = !showPrivacyDetails },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = semanticColors.statusSafeContainer,
                                border = BorderStroke(1.dp, semanticColors.statusSafeBar.copy(alpha = 0.25f))
                            ) {
                                Icon(
                                    Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = semanticColors.statusOnSafeContainer,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_privacy_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.settings_privacy_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semanticColors.statusOnSafeContainer
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showPrivacyDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = stringResource(
                                if (showPrivacyDetails) R.string.action_collapse else R.string.action_expand
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showPrivacyDetails) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            val points = listOf(
                                stringResource(R.string.settings_privacy_pt1),
                                stringResource(R.string.settings_privacy_pt2),
                                stringResource(R.string.settings_privacy_pt3),
                                stringResource(R.string.settings_privacy_pt4),
                                stringResource(R.string.settings_privacy_pt5),
                                stringResource(R.string.settings_privacy_pt6)
                            )
                            points.forEach { pt ->
                                Text(
                                    text = pt,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            PawHairlineCard(
                modifier = Modifier.testTag("support_project_card"),
                containerColor = semanticColors.supportCardBg,
                borderColor = semanticColors.supportAccent.copy(alpha = 0.45f),
                cornerRadius = 16.dp
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Coffee,
                            contentDescription = null,
                            tint = semanticColors.supportAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_support_title),
                                style = MaterialTheme.typography.titleSmall,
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
                    Text(
                        text = stringResource(R.string.settings_support_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = semanticColors.supportBody
                    )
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
                        Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_support_button),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                    if (browserError != null) {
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
            PawHairlineCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.settings_version_label), style = MaterialTheme.typography.bodySmall)
                    Text(
                        "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME} • Apache-2.0",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.settings_source_label), style = MaterialTheme.typography.bodySmall)
                    Text(
                        "github.com/TukorI/pawlens-android",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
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

    pendingBackupImport?.let { pending ->
        val p = pending.preview
        val dateText = p.exportedAtMillis?.let { backupDateFmt.format(Date(it)) }
            ?: if (isGerman) "Unbekannt" else "Unknown"
        AlertDialog(
            onDismissRequest = { profileViewModel.dismissBackupPreview() },
            title = { Text(stringResource(R.string.backup_preview_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isGerman) {
                            "Format: ${if (p.isZip) "ZIP (inkl. Fotos)" else "JSON"} • Datum: $dateText"
                        } else {
                            "Format: ${if (p.isZip) "ZIP (incl. photos)" else "JSON"} • Date: $dateText"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isGerman) {
                            "• ${p.profileCount} Tierprofile\n• ${p.healthEntryCount} Gesundheitseinträge\n• ${p.scanCount} Verhaltensscans\n• ${p.customFoodCount} eigene Futtermittel\n• ${p.photoCount} Fotos" +
                                if (p.hasVetContact) "\n• Tierarztkontakt enthalten" else ""
                        } else {
                            "• ${p.profileCount} pet profiles\n• ${p.healthEntryCount} health records\n• ${p.scanCount} behavior scans\n• ${p.customFoodCount} custom foods\n• ${p.photoCount} photos" +
                                if (p.hasVetContact) "\n• Vet contact included" else ""
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.backup_preview_warning),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = { profileViewModel.confirmBackupImport(replaceExisting = true) },
                        modifier = Modifier.testTag("backup_preview_replace_button")
                    ) {
                        Text(
                            stringResource(R.string.backup_preview_replace_button),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = { profileViewModel.confirmBackupImport(replaceExisting = false) },
                        modifier = Modifier.testTag("backup_preview_merge_button")
                    ) {
                        Text(stringResource(R.string.backup_preview_merge_button))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { profileViewModel.dismissBackupPreview() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
