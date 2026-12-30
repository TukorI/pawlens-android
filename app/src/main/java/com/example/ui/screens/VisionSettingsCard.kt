package com.example.ui.screens

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ai.LocalModelManager
import com.example.data.ai.LocalModelSource
import com.example.data.ai.VisionConfig
import com.example.data.ai.VisionProvider
import com.example.data.ai.VisionSettingsStore
import com.example.data.network.OpenVisionService
import com.example.data.privacy.AppLanguageStore
import com.example.ui.components.PawCalloutStrip
import com.example.ui.components.PawHairlineCard
import com.example.ui.theme.LocalPawSemanticColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LocalModelSettingsCard(
    modifier: Modifier = Modifier,
    resetVersion: Int = 0
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val scope = rememberCoroutineScope()
    val modelManager = remember(context) { LocalModelManager(context) }

    var activeModel by remember { mutableStateOf(modelManager.getActiveModel()) }
    var isImporting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(resetVersion) {
        if (resetVersion > 0) {
            activeModel = modelManager.getActiveModel()
            statusMessage = null
            isError = false
        }
    }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImporting = true
                statusMessage = null
                val result = withContext(Dispatchers.IO) {
                    modelManager.importModel(uri)
                }
                result.onSuccess { info ->
                    activeModel = info
                    isError = false
                    statusMessage = if (isGerman) {
                        "Modell „${info.displayName}“ erfolgreich importiert und geprüft."
                    } else {
                        "Model \"${info.displayName}\" imported and verified."
                    }
                }.onFailure { err ->
                    isError = true
                    statusMessage = err.message ?: if (isGerman) {
                        "Das Modell konnte nicht importiert werden."
                    } else {
                        "Could not import the model."
                    }
                }
                isImporting = false
            }
        }
    }

    PawHairlineCard(
        modifier = modifier.testTag("local_model_settings_card"),
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isGerman) "Lokales .tflite-Rassenmodell" else "Local .tflite Breed Model",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isGerman) "100 % offline und privat auf dem Gerät" else "100% offline and private on-device",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (val model = activeModel) {
                        null -> if (isGerman) {
                            "Kein lokales Modell installiert. Kompatibel sind Bildklassifikations-Modelle im .tflite-Format mit eingebetteten Metadaten (z. B. trainiert auf Stanford Dogs oder Oxford-IIIT Pet)."
                        } else {
                            "No local model installed. Compatible with .tflite image classification models containing embedded metadata (e.g. trained on Stanford Dogs or Oxford-IIIT Pet)."
                        }
                        else -> {
                            val origin = if (model.source == LocalModelSource.BUNDLED_ASSET) {
                                if (isGerman) "integriert" else "bundled"
                            } else {
                                if (isGerman) "importiert" else "imported"
                            }
                            val base = "${if (isGerman) "Aktiv" else "Active"} ($origin): ${model.displayName}"
                            if (model.displayName.contains("efficientnet", ignoreCase = true) ||
                                model.displayName.contains("imagenet", ignoreCase = true)
                            ) {
                                if (isGerman) {
                                    "$base\nHinweis: Dieses Modell ist allgemein trainiert (nicht speziell für Haustierrassen oder Mischlinge) und liefert daher oft ungenaue Treffer. Ein reines Rassenmodell oder ein optionaler Bilddienst liefert deutlich bessere Ergebnisse."
                                } else {
                                    "$base\nNote: This is a general-purpose model (not specialized for pet breeds or mixes) and may produce inaccurate matches. A dedicated breed model or an optional vision service provides better results."
                                }
                            } else {
                                base
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Text(
                text = if (isGerman) {
                    "Lizenz-Tipp: Für öffentliche Apps eignen sich Modelle auf Basis von Oxford-IIIT Pet (CC BY-SA 4.0). Modelle aus Stanford Dogs sind nur für private/nicht-kommerzielle Tests gedacht."
                } else {
                    "License tip: For public apps, models trained on Oxford-IIIT Pet (CC BY-SA 4.0) are suitable. Stanford Dogs models are intended for private/non-commercial testing only."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (statusMessage != null) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        try {
                            modelPickerLauncher.launch(arrayOf("*/*"))
                        } catch (_: ActivityNotFoundException) {
                            isError = true
                            statusMessage = if (isGerman) {
                                "Auf diesem Gerät wurde kein Dateimanager zum Auswählen gefunden."
                            } else {
                                "No file manager was found on this device."
                            }
                        }
                    },
                    enabled = !isImporting,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("import_tflite_button")
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isGerman) "Prüfe …" else "Checking…", maxLines = 1)
                    } else {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isGerman) ".tflite importieren" else "Import .tflite", maxLines = 1)
                    }
                }

                if (activeModel?.source == LocalModelSource.USER_IMPORTED) {
                    OutlinedButton(
                        onClick = {
                            modelManager.removeImportedModel()
                            activeModel = modelManager.getActiveModel()
                            isError = false
                            statusMessage = if (isGerman) "Importiertes Modell entfernt." else "Imported model removed."
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isGerman) "Entfernen" else "Remove", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun RemoteVisionSettingsCard(
    modifier: Modifier = Modifier,
    resetVersion: Int = 0
) {
    val context = LocalContext.current
    val isGerman = AppLanguageStore.isGerman(context)
    val scope = rememberCoroutineScope()
    val settingsStore = remember(context) { VisionSettingsStore(context) }
    val visionService = remember { OpenVisionService() }
    val semanticColors = LocalPawSemanticColors.current

    val initialConfig = remember { settingsStore.loadConfig() }
    var remoteEnabled by remember { mutableStateOf(initialConfig.remoteEnabled) }
    var selectedProvider by remember {
        mutableStateOf(if (initialConfig.provider == VisionProvider.NONE) VisionProvider.OLLAMA else initialConfig.provider)
    }
    var endpointUrl by remember {
        mutableStateOf(
            if (initialConfig.provider == VisionProvider.NONE) {
                selectedProvider.defaultEndpoint
            } else {
                initialConfig.endpointUrl.ifBlank { selectedProvider.defaultEndpoint }
            }
        )
    }
    var modelName by remember {
        mutableStateOf(
            if (initialConfig.provider == VisionProvider.NONE) {
                selectedProvider.defaultModel
            } else {
                initialConfig.modelName.ifBlank { selectedProvider.defaultModel }
            }
        )
    }
    var allowLocalHttp by remember { mutableStateOf(initialConfig.allowLocalHttp) }
    var apiKeyInput by remember { mutableStateOf("") }
    var storedKeyProvider by remember { mutableStateOf(initialConfig.storedKeyProvider) }
    var showApiKey by remember { mutableStateOf(false) }

    var isTesting by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val hasKeyForSelected = storedKeyProvider == selectedProvider

    LaunchedEffect(resetVersion) {
        if (resetVersion > 0) {
            val fresh = settingsStore.loadConfig()
            remoteEnabled = fresh.remoteEnabled
            selectedProvider = if (fresh.provider == VisionProvider.NONE) VisionProvider.OLLAMA else fresh.provider
            endpointUrl = fresh.endpointUrl.ifBlank { selectedProvider.defaultEndpoint }
            modelName = fresh.modelName.ifBlank { selectedProvider.defaultModel }
            allowLocalHttp = fresh.allowLocalHttp
            apiKeyInput = ""
            storedKeyProvider = fresh.storedKeyProvider
            feedbackText = null
            feedbackIsError = false
        }
    }

    val configurableProviders = remember {
        VisionProvider.entries.filter { it != VisionProvider.NONE }
    }

    PawHairlineCard(
        modifier = modifier.testTag("remote_vision_settings_card"),
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isGerman) "Optionale offene Bilderkennung" else "Optional Open Vision Service",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isGerman) {
                                "Ollama, OpenRouter, Mistral Pixtral oder Hugging Face"
                            } else {
                                "Ollama, OpenRouter, Mistral Pixtral, or Hugging Face"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = remoteEnabled,
                    onCheckedChange = { enabled ->
                        remoteEnabled = enabled
                        if (!enabled) {
                            settingsStore.saveConfig(
                                remoteEnabled = false,
                                provider = selectedProvider,
                                endpointUrl = endpointUrl,
                                modelName = modelName,
                                allowLocalHttp = allowLocalHttp,
                                newApiKey = null
                            )
                            feedbackIsError = false
                            feedbackText = if (isGerman) {
                                "Externe Bilderkennung deaktiviert – Fotos bleiben rein lokal."
                            } else {
                                "External vision disabled – photos remain strictly local."
                            }
                        } else {
                            val check = visionService.validateEndpointUrl(endpointUrl, selectedProvider, allowLocalHttp, isGerman = isGerman)
                            val keyReady = !selectedProvider.requiresApiKey || hasKeyForSelected || apiKeyInput.isNotBlank()
                            if (check.normalizedUrl != null && modelName.isNotBlank() && keyReady) {
                                val savedOk = settingsStore.saveConfig(
                                    remoteEnabled = true,
                                    provider = selectedProvider,
                                    endpointUrl = check.normalizedUrl,
                                    modelName = modelName,
                                    allowLocalHttp = allowLocalHttp,
                                    newApiKey = apiKeyInput.takeIf { it.isNotBlank() }
                                )
                                endpointUrl = check.normalizedUrl
                                if (savedOk && apiKeyInput.isNotBlank()) {
                                    storedKeyProvider = selectedProvider
                                    apiKeyInput = ""
                                }
                                if (!savedOk) {
                                    feedbackIsError = true
                                    feedbackText = if (isGerman) {
                                        "Der API-Schlüssel konnte nicht im Android Keystore verschlüsselt werden."
                                    } else {
                                        "Could not encrypt the API key in Android Keystore."
                                    }
                                } else {
                                    feedbackIsError = false
                                    feedbackText = if (isGerman) {
                                        "Aktiviert für ${selectedProvider.label(true)}."
                                    } else {
                                        "Enabled for ${selectedProvider.label(false)}."
                                    }
                                }
                            } else {
                                feedbackIsError = false
                                feedbackText = if (isGerman) {
                                    "Bitte Anbieter, URL und ggf. API-Schlüssel prüfen und auf „Speichern“ tippen."
                                } else {
                                    "Please check provider, URL, and API key (if required) and tap Save."
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("remote_vision_switch")
                )
            }

            PawCalloutStrip(
                accentColor = semanticColors.statusWarningBar,
                containerColor = semanticColors.statusWarningContainer.copy(alpha = 0.7f),
                title = if (isGerman) "Datenschutz-Hinweis zu Vision-Diensten" else "Vision Service Privacy Notice",
                body = if (isGerman) {
                    "Nur auf deinen Wunsch aktiv: Ein gewähltes Foto wird verkleinert (max. 1024 px) und direkt an den hier eingestellten Dienst gesendet – nicht an Google oder den Entwickler."
                } else {
                    "Only active on request: a chosen photo is resized (max 1024 px) and sent directly to the service configured here – never to Google or the developer."
                }
            )

            if (remoteEnabled) {
                Text(
                    text = if (isGerman) "Anbieter wählen:" else "Choose provider:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(configurableProviders) { provider ->
                        FilterChip(
                            selected = selectedProvider == provider,
                            onClick = {
                                if (selectedProvider != provider) {
                                    selectedProvider = provider
                                    endpointUrl = provider.defaultEndpoint
                                    modelName = provider.defaultModel
                                    apiKeyInput = ""
                                    feedbackIsError = false
                                    feedbackText = if (storedKeyProvider != null && storedKeyProvider != provider) {
                                        if (isGerman) {
                                            "Hinweis: Der gespeicherte Schlüssel gehört zu ${storedKeyProvider?.label(true)} und wird nicht an ${provider.label(true)} gesendet."
                                        } else {
                                            "Note: The stored key belongs to ${storedKeyProvider?.label(false)} and will not be sent to ${provider.label(false)}."
                                        }
                                    } else {
                                        null
                                    }
                                }
                            },
                            label = { Text(provider.label(isGerman)) }
                        )
                    }
                }

                Text(
                    text = selectedProvider.helperHint(isGerman),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = endpointUrl,
                    onValueChange = { endpointUrl = it },
                    label = { Text(if (isGerman) "Server-URL" else "Server URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text(if (isGerman) "Modellname" else "Model name") },
                    placeholder = {
                        Text(selectedProvider.defaultModel.ifBlank { if (isGerman) "z. B. qwen2.5vl" else "e.g. qwen2.5vl" })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                if (selectedProvider.supportsLocalHttp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGerman) "Lokales HTTP erlauben" else "Allow local HTTP",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isGerman) {
                                    "Nur für localhost, 127.0.0.1 oder 10.0.2.2 (z. B. lokaler Dienst auf demselben Gerät oder im Heimnetz)."
                                } else {
                                    "Only for localhost, 127.0.0.1, or 10.0.2.2 (e.g. local service on this device or home network)."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = allowLocalHttp,
                            onCheckedChange = { allowLocalHttp = it }
                        )
                    }
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = {
                        Text(
                            when {
                                hasKeyForSelected -> if (isGerman) {
                                    "Neuer API-Schlüssel (für ${selectedProvider.label(true)} gespeichert)"
                                } else {
                                    "New API key (saved for ${selectedProvider.label(false)})"
                                }
                                selectedProvider.requiresApiKey -> if (isGerman) {
                                    "Eigener API-Schlüssel (erforderlich)"
                                } else {
                                    "Your API key (required)"
                                }
                                else -> if (isGerman) "API-Schlüssel (optional)" else "API key (optional)"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showApiKey) {
                                    if (isGerman) "Schlüssel verbergen" else "Hide key"
                                } else {
                                    if (isGerman) "Schlüssel anzeigen" else "Show key"
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                if (feedbackText != null) {
                    Text(
                        text = feedbackText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (feedbackIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val check = visionService.validateEndpointUrl(endpointUrl, selectedProvider, allowLocalHttp, isGerman = isGerman)
                            if (check.normalizedUrl == null) {
                                feedbackIsError = true
                                feedbackText = check.errorGerman ?: if (isGerman) "Ungültige URL." else "Invalid URL."
                                return@Button
                            }
                            if (modelName.isBlank()) {
                                feedbackIsError = true
                                feedbackText = if (isGerman) {
                                    "Bitte einen Modellnamen eingeben."
                                } else {
                                    "Please enter a model name."
                                }
                                return@Button
                            }
                            if (selectedProvider.requiresApiKey && apiKeyInput.isBlank() && !hasKeyForSelected) {
                                feedbackIsError = true
                                feedbackText = if (isGerman) {
                                    "Bitte einen API-Schlüssel für ${selectedProvider.label(true)} eingeben."
                                } else {
                                    "Please enter an API key for ${selectedProvider.label(false)}."
                                }
                                return@Button
                            }
                            val savedOk = settingsStore.saveConfig(
                                remoteEnabled = true,
                                provider = selectedProvider,
                                endpointUrl = check.normalizedUrl,
                                modelName = modelName,
                                allowLocalHttp = allowLocalHttp,
                                newApiKey = apiKeyInput.takeIf { it.isNotBlank() }
                            )
                            endpointUrl = check.normalizedUrl
                            if (!savedOk) {
                                feedbackIsError = true
                                feedbackText = if (isGerman) {
                                    "Der API-Schlüssel konnte nicht im Android Keystore verschlüsselt werden."
                                } else {
                                    "Could not encrypt the API key in Android Keystore."
                                }
                                return@Button
                            }
                            if (apiKeyInput.isNotBlank()) {
                                storedKeyProvider = selectedProvider
                                apiKeyInput = ""
                            }
                            feedbackIsError = false
                            feedbackText = if (hasKeyForSelected || storedKeyProvider == selectedProvider) {
                                if (isGerman) {
                                    "Einstellungen gespeichert (Schlüssel verschlüsselt im Android Keystore)."
                                } else {
                                    "Settings saved (key encrypted in Android Keystore)."
                                }
                            } else {
                                if (isGerman) "Einstellungen gespeichert." else "Settings saved."
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("save_vision_settings_button")
                    ) {
                        Text(if (isGerman) "Speichern" else "Save", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isTesting = true
                                feedbackText = null
                                val keyToUse = apiKeyInput.ifBlank { settingsStore.loadApiKeyFor(selectedProvider) }
                                val cfg = VisionConfig(
                                    remoteEnabled = true,
                                    provider = selectedProvider,
                                    endpointUrl = endpointUrl,
                                    modelName = modelName,
                                    allowLocalHttp = allowLocalHttp,
                                    hasApiKey = keyToUse.isNotBlank(),
                                    storedKeyProvider = if (keyToUse.isNotBlank()) selectedProvider else null
                                )
                                val testRes = visionService.testConnection(cfg, keyToUse, isGerman = isGerman)
                                testRes.onSuccess { msg ->
                                    feedbackIsError = false
                                    feedbackText = msg
                                }.onFailure { err ->
                                    feedbackIsError = true
                                    feedbackText = err.message ?: if (isGerman) {
                                        "Verbindungstest fehlgeschlagen."
                                    } else {
                                        "Connection test failed."
                                    }
                                }
                                isTesting = false
                            }
                        },
                        enabled = !isTesting,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("test_vision_connection_button")
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(if (isGerman) "Verbindung prüfen" else "Test connection", maxLines = 1)
                    }
                }

                if (storedKeyProvider != null) {
                    OutlinedButton(
                        onClick = {
                            settingsStore.clearApiKey()
                            storedKeyProvider = null
                            apiKeyInput = ""
                            feedbackIsError = false
                            feedbackText = if (isGerman) {
                                "Gespeicherter API-Schlüssel wurde gelöscht."
                            } else {
                                "Stored API key deleted."
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (isGerman) {
                                "Schlüssel löschen (${storedKeyProvider?.label(true)})"
                            } else {
                                "Delete key (${storedKeyProvider?.label(false)})"
                            }
                        )
                    }
                }
            }
        }
    }
}
