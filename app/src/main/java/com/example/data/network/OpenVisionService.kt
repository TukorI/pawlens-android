package com.example.data.network

import android.content.Context
import android.net.Uri
import com.example.data.ai.BreedLabelMapper
import com.example.data.ai.VisionConfig
import com.example.data.ai.VisionProvider
import com.example.data.breed.BreedDatabase
import com.example.data.privacy.ImageProcessingUtils
import com.example.model.BehaviorAnalysisResult
import com.example.model.PetSpecies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.concurrent.TimeUnit

data class ValidatedUrlResult(
    val normalizedUrl: String? = null,
    val errorGerman: String? = null
)

class OpenVisionService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()
) {

    fun validateEndpointUrl(
        rawUrl: String,
        provider: VisionProvider,
        allowLocalHttp: Boolean,
        isGerman: Boolean = true
    ): ValidatedUrlResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return ValidatedUrlResult(
                errorGerman = if (isGerman) "Bitte eine gültige Server-URL eingeben." else "Please enter a valid server URL."
            )
        }

        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return ValidatedUrlResult(
                errorGerman = if (isGerman) "Die eingegebene URL hat kein gültiges Format." else "The entered URL does not have a valid format."
            )

        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()

        if (host.isBlank()) {
            return ValidatedUrlResult(
                errorGerman = if (isGerman) "In der URL fehlt ein gültiger Hostname." else "The URL is missing a valid hostname."
            )
        }
        if (!uri.userInfo.isNullOrBlank()) {
            return ValidatedUrlResult(
                errorGerman = if (isGerman) "Aus Sicherheitsgründen dürfen keine Zugangsdaten in der URL stehen." else "For security reasons, credentials are not allowed in the URL."
            )
        }

        val isLoopback = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        when (scheme) {
            "https" -> {
                // Allowed for all providers.
            }
            "http" -> {
                if (!provider.supportsLocalHttp) {
                    return ValidatedUrlResult(
                        errorGerman = if (isGerman) {
                            "${provider.labelDe} erfordert eine verschlüsselte HTTPS-Verbindung."
                        } else {
                            "${provider.labelEn} requires an encrypted HTTPS connection."
                        }
                    )
                }
                if (!allowLocalHttp) {
                    return ValidatedUrlResult(
                        errorGerman = if (isGerman) {
                            "Unverschlüsseltes HTTP ist deaktiviert. Nutze HTTPS oder aktiviere lokales HTTP."
                        } else {
                            "Unencrypted HTTP is disabled. Use HTTPS or enable local HTTP."
                        }
                    )
                }
                if (!isLoopback) {
                    return ValidatedUrlResult(
                        errorGerman = if (isGerman) {
                            "Unverschlüsseltes HTTP ist nur für localhost, 127.0.0.1 oder 10.0.2.2 freigegeben. Für andere Server bitte HTTPS (z. B. Reverse Proxy oder Tailscale) nutzen."
                        } else {
                            "Unencrypted HTTP is only allowed for localhost, 127.0.0.1, or 10.0.2.2. For other servers, please use HTTPS (e.g. reverse proxy or Tailscale)."
                        }
                    )
                }
            }
            else -> {
                return ValidatedUrlResult(
                    errorGerman = if (isGerman) {
                        "Es sind nur https://- (und lokal optional http://-) URLs erlaubt."
                    } else {
                        "Only https:// (and optionally local http://) URLs are allowed."
                    }
                )
            }
        }

        val normalized = when {
            provider == VisionProvider.OLLAMA && (uri.path.isNullOrBlank() || uri.path == "/") -> {
                "${trimmed.trimEnd('/')}/api/chat"
            }
            provider == VisionProvider.CUSTOM && (uri.path.isNullOrBlank() || uri.path == "/") -> {
                "${trimmed.trimEnd('/')}/v1/chat/completions"
            }
            else -> trimmed
        }
        return ValidatedUrlResult(normalizedUrl = normalized)
    }

    suspend fun testConnection(
        config: VisionConfig,
        apiKey: String,
        isGerman: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        if (config.provider == VisionProvider.NONE) {
            return@withContext Result.failure(
                IllegalStateException(if (isGerman) "Bitte zuerst einen Anbieter auswählen." else "Please select a provider first.")
            )
        }
        val urlCheck = validateEndpointUrl(config.endpointUrl, config.provider, config.allowLocalHttp, isGerman)
        val endpoint = urlCheck.normalizedUrl
            ?: return@withContext Result.failure(
                IllegalArgumentException(urlCheck.errorGerman ?: if (isGerman) "Ungültige URL." else "Invalid URL.")
            )

        if (config.provider.requiresApiKey && apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isGerman) "Bitte einen eigenen API-Schlüssel eingeben." else "Please enter your API key.")
            )
        }
        if (config.modelName.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isGerman) "Bitte einen Modellnamen angeben." else "Please enter a model name.")
            )
        }

        try {
            val request = if (config.provider == VisionProvider.OLLAMA) {
                val baseUri = URI(endpoint)
                val portPart = if (baseUri.port != -1) ":${baseUri.port}" else ""
                val tagsUrl = "${baseUri.scheme}://${baseUri.host}$portPart/api/tags"
                Request.Builder()
                    .url(tagsUrl)
                    .get()
                    .header("User-Agent", USER_AGENT)
                    .apply {
                        if (apiKey.isNotBlank()) header("Authorization", "Bearer ${apiKey.trim()}")
                    }
                    .build()
            } else {
                val payload = JSONObject().apply {
                    put("model", config.modelName.trim())
                    put("max_tokens", 16)
                    put(
                        "messages",
                        JSONArray().put(
                            JSONObject().apply {
                                put("role", "user")
                                put("content", if (isGerman) "Antworte nur mit OK." else "Reply only with OK.")
                            }
                        )
                    )
                }
                buildJsonPostRequest(endpoint, payload, config.provider, apiKey)
            }

            client.newCall(request).execute().use { response ->
                if (response.code in 300..399) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) {
                                "Weiterleitungen (HTTP ${response.code}) werden aus Sicherheitsgründen blockiert. Bitte die direkte Ziel-URL eingeben."
                            } else {
                                "Redirects (HTTP ${response.code}) are blocked for security reasons. Please enter the direct target URL."
                            }
                        )
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) {
                                "Server antwortete mit HTTP ${response.code}. Bitte URL, Modellname und Schlüssel prüfen."
                            } else {
                                "Server responded with HTTP ${response.code}. Please check URL, model name, and API key."
                            }
                        )
                    )
                }
                val providerLabel = config.provider.label(isGerman)
                Result.success(
                    if (isGerman) {
                        "Verbindung zu $providerLabel erfolgreich geprüft (ohne Foto-Upload)."
                    } else {
                        "Connection to $providerLabel verified successfully (without uploading any photo)."
                    }
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    if (isGerman) {
                        "Verbindung fehlgeschlagen (${e.javaClass.simpleName}). Bitte URL und Netzwerk prüfen."
                    } else {
                        "Connection failed (${e.javaClass.simpleName}). Please check the URL and network connection."
                    }
                )
            )
        }
    }

    suspend fun analyzePetImage(
        context: Context,
        config: VisionConfig,
        apiKey: String,
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri,
        isGerman: Boolean = true
    ): Result<BehaviorAnalysisResult> = withContext(Dispatchers.IO) {
        val urlCheck = validateEndpointUrl(config.endpointUrl, config.provider, config.allowLocalHttp, isGerman)
        val endpoint = urlCheck.normalizedUrl
            ?: return@withContext Result.failure(
                IllegalArgumentException(urlCheck.errorGerman ?: if (isGerman) "Ungültige URL." else "Invalid URL.")
            )

        if (config.provider.requiresApiKey && apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isGerman) "Es ist kein API-Schlüssel hinterlegt." else "No API key is stored.")
            )
        }
        if (config.modelName.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isGerman) "Es ist kein Modellname konfiguriert." else "No model name is configured.")
            )
        }

        val imageBase64 = encodeResizedJpegBase64(context, imageUri)
            ?: return@withContext Result.failure(
                IllegalArgumentException(
                    if (isGerman) "Das Foto konnte nicht für den Versand vorbereitet werden."
                    else "Could not prepare the photo for upload."
                )
            )

        val prompt = buildVisionPrompt(species, imageDescription, isGerman)
        val providerLabel = config.provider.label(isGerman)

        try {
            val payload = if (config.provider == VisionProvider.OLLAMA) {
                buildOllamaPayload(config.modelName.trim(), prompt, imageBase64)
            } else {
                buildOpenAiCompatiblePayload(config.modelName.trim(), prompt, imageBase64)
            }

            val request = buildJsonPostRequest(endpoint, payload, config.provider, apiKey)
            client.newCall(request).execute().use { response ->
                if (response.code in 300..399) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) {
                                "Weiterleitungen (HTTP ${response.code}) werden aus Sicherheitsgründen blockiert. Bitte die direkte Ziel-URL eingeben."
                            } else {
                                "Redirects (HTTP ${response.code}) are blocked for security reasons. Please enter the direct target URL."
                            }
                        )
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) {
                                "Der Bilddienst antwortete mit HTTP ${response.code}. Bitte Einstellungen und Schlüssel prüfen."
                            } else {
                                "The vision service responded with HTTP ${response.code}. Please check settings and key."
                            }
                        )
                    )
                }
                val rawBody = readResponseBounded(response, MAX_RESPONSE_BYTES)
                    ?: return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) {
                                "Die Antwort des Bilddienstes war zu groß und wurde aus Sicherheitsgründen verworfen."
                            } else {
                                "The vision service response was too large and was discarded for safety."
                            }
                        )
                    )
                val modelText = extractAssistantContent(rawBody, config.provider)
                if (modelText.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Der Bilddienst lieferte keine lesbare Antwort zurück."
                            else "The vision service did not return a readable answer."
                        )
                    )
                }
                Result.success(parseVisionJsonResponse(modelText, providerLabel, isGerman))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    if (isGerman) {
                        "Fehler bei der Bildanalyse über $providerLabel (${e.javaClass.simpleName}). Bitte Verbindung und Einstellungen prüfen."
                    } else {
                        "Image analysis error via $providerLabel (${e.javaClass.simpleName}). Please check connection and settings."
                    }
                )
            )
        }
    }

    suspend fun analyzePetPassportRaw(
        context: Context,
        config: VisionConfig,
        apiKey: String,
        imageUri: Uri,
        ocrTextHint: String,
        isGerman: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        val urlCheck = validateEndpointUrl(config.endpointUrl, config.provider, config.allowLocalHttp, isGerman)
        val endpoint = urlCheck.normalizedUrl
            ?: return@withContext Result.failure(
                IllegalArgumentException(urlCheck.errorGerman ?: if (isGerman) "Ungültige URL." else "Invalid URL.")
            )

        if (config.provider.requiresApiKey && apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isGerman) "Es ist kein API-Schlüssel hinterlegt." else "No API key is stored.")
            )
        }
        if (config.modelName.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(if (isGerman) "Es ist kein Modellname konfiguriert." else "No model name is configured.")
            )
        }

        val imageBase64 = encodeResizedJpegBase64(context, imageUri, MAX_PASSPORT_DIMENSION_PX)
            ?: return@withContext Result.failure(
                IllegalArgumentException(
                    if (isGerman) "Das Tierpass-Foto konnte nicht für den Versand vorbereitet werden."
                    else "Could not prepare the passport photo for upload."
                )
            )

        val prompt = buildPassportPrompt(ocrTextHint, isGerman)
        val providerLabel = config.provider.label(isGerman)

        try {
            val payload = if (config.provider == VisionProvider.OLLAMA) {
                buildOllamaPayload(config.modelName.trim(), prompt, imageBase64)
            } else {
                buildOpenAiCompatiblePayload(config.modelName.trim(), prompt, imageBase64, maxTokens = 1100)
            }

            val request = buildJsonPostRequest(endpoint, payload, config.provider, apiKey)
            client.newCall(request).execute().use { response ->
                if (response.code in 300..399) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) {
                                "Weiterleitungen (HTTP ${response.code}) werden aus Sicherheitsgründen blockiert."
                            } else {
                                "Redirects (HTTP ${response.code}) are blocked for security reasons."
                            }
                        )
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Der Bilddienst antwortete mit HTTP ${response.code}."
                            else "The vision service responded with HTTP ${response.code}."
                        )
                    )
                }
                val rawBody = readResponseBounded(response, MAX_RESPONSE_BYTES)
                    ?: return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Die Antwort des Bilddienstes war zu groß und wurde verworfen."
                            else "The vision service response was too large and was discarded."
                        )
                    )
                val modelText = extractAssistantContent(rawBody, config.provider)
                if (modelText.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Der Bilddienst lieferte keine lesbare Antwort zurück."
                            else "The vision service did not return a readable answer."
                        )
                    )
                }
                Result.success(modelText)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    if (isGerman) {
                        "Fehler beim Auslesen über $providerLabel (${e.javaClass.simpleName})."
                    } else {
                        "Error reading passport via $providerLabel (${e.javaClass.simpleName})."
                    }
                )
            )
        }
    }

    private fun buildJsonPostRequest(
        endpoint: String,
        payload: JSONObject,
        provider: VisionProvider,
        apiKey: String
    ): Request {
        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        return Request.Builder()
            .url(endpoint)
            .post(body)
            .header("User-Agent", USER_AGENT)
            .header("Content-Type", "application/json")
            .apply {
                if (apiKey.isNotBlank()) {
                    header("Authorization", "Bearer ${apiKey.trim()}")
                }
                if (provider == VisionProvider.OPENROUTER) {
                    header("X-Title", "PawLens Android")
                }
            }
            .build()
    }

    private fun buildOllamaPayload(model: String, prompt: String, imageBase64: String): JSONObject {
        return JSONObject().apply {
            put("model", model)
            put("stream", false)
            put("format", "json")
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                        put("images", JSONArray().put(imageBase64))
                    }
                )
            )
        }
    }

    private fun buildOpenAiCompatiblePayload(
        model: String,
        prompt: String,
        imageBase64: String,
        maxTokens: Int = 700
    ): JSONObject {
        val contentArray = JSONArray()
            .put(
                JSONObject().apply {
                    put("type", "text")
                    put("text", prompt)
                }
            )
            .put(
                JSONObject().apply {
                    put("type", "image_url")
                    put(
                        "image_url",
                        JSONObject().apply {
                            put("url", "data:image/jpeg;base64,$imageBase64")
                        }
                    )
                }
            )

        return JSONObject().apply {
            put("model", model)
            put("max_tokens", maxTokens)
            put("temperature", 0.2)
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", contentArray)
                    }
                )
            )
        }
    }

    private fun buildVisionPrompt(
        species: PetSpecies,
        imageDescription: String,
        isGerman: Boolean = true
    ): String {
        val userHint = sanitizePromptHint(imageDescription, isGerman)
        return if (isGerman) {
            """
Du bist eine sachliche, deutschsprachige Hilfefunktion für Hunde- und Katzenhalter.
Analysiere das beigefügte Foto ehrlich und vorsichtig.

Wichtige Regeln:
- Antworte ausschließlich auf natürlichem, klarem Deutsch.
- Wenn du einen Mischling oder eine Kreuzung (z. B. Cockapoo = Cocker Spaniel + Pudel, Labradoodle, Maltipoo) erkennst oder dir unsicher bist, schreibe das offen hin – erfinde niemals eine reinrassige Zuordnung.
- Ein einzelnes Standfoto zeigt keine Bewegung und keinen Ton. Wenn das Verhalten nicht eindeutig erkennbar ist, setze emotionCategory auf "UNKLAR" und stressLevel auf 0.
- Stelle keine medizinische Diagnose.
- Hinweis der nutzenden Person: Tierart-Vorauswahl "${species.germanName}", Beschreibung: "$userHint".

Antworte ausschließlich als gültiges JSON-Objekt mit genau diesen Feldern:
{
  "species": "Hund" oder "Katze" oder "Unklar",
  "breed": "wahrscheinliche Rasse oder Mischling (auf Deutsch)",
  "confidencePercent": 0 bis 100,
  "emotionTitle": "kurzer Titel auf Deutsch",
  "emotionCategory": "WOHLBEFINDEN" | "SPIEL_AUFREGUNG" | "STRESS_BESCHWICHTIGUNG" | "WARNUNG_DISTANZ" | "UNKLAR",
  "stressLevel": 0 bis 10,
  "summaryGerman": "1-2 klare Sätze zu Rasse/Optik und sichtbarer Stimmung",
  "detailedMeaning": "kurze, ehrliche Erklärung inkl. Grenzen eines Standbilds",
  "whatToDo": ["max 3 konkrete Tipps"],
  "whatToAvoid": ["max 2 konkrete Hinweise"],
  "expertBioInsight": "kurzer, sachlicher Zusatzhinweis"
}
            """.trimIndent()
        } else {
            """
You are a clear, objective assistant for dog and cat owners.
Analyze the attached photo honestly and carefully.

Important rules:
- Reply exclusively in natural, clear English.
- If you recognize a mixed breed or cross (e.g. Cockapoo = Cocker Spaniel + Poodle, Labradoodle, Maltipoo) or feel uncertain, state that openly — never invent a purebred match.
- A single still photo shows no motion or sound. If behavior cannot be reliably read, set emotionCategory to "UNKLAR" and stressLevel to 0.
- Do not make a medical diagnosis.
- User context: preselected species "${species.localizedName(false)}", description: "$userHint".

Reply exclusively as a valid JSON object with these exact keys:
{
  "species": "Dog" or "Cat" or "Unclear",
  "breed": "probable breed or mixed breed (in English)",
  "confidencePercent": 0 to 100,
  "emotionTitle": "short title in English",
  "emotionCategory": "WOHLBEFINDEN" | "SPIEL_AUFREGUNG" | "STRESS_BESCHWICHTIGUNG" | "WARNUNG_DISTANZ" | "UNKLAR",
  "stressLevel": 0 to 10,
  "summaryGerman": "1-2 clear sentences on breed/appearance and visible mood",
  "detailedMeaning": "brief honest explanation including limitations of a still image",
  "whatToDo": ["max 3 practical tips"],
  "whatToAvoid": ["max 2 practical cautions"],
  "expertBioInsight": "brief, helpful extra note"
}
            """.trimIndent()
        }
    }

    private fun buildPassportPrompt(ocrTextHint: String, isGerman: Boolean = true): String {
        val fallbackOcrText = if (isGerman) "kein OCR-Vortext" else "no OCR pre-text"
        val sanitizedOcr = ocrTextHint
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .replace("\"", "'")
            .trim()
            .take(1500)
            .ifBlank { fallbackOcrText }

        return if (isGerman) {
            """
Du liest ein Foto eines deutschen bzw. europäischen Heimtierausweises / Impfpasses aus.
Ergänze und korrigiere handschriftliche Einträge, Aufkleber und Tabellen (auch "Gültig bis"-Spalten).
Erfinde niemals Daten, die nicht sichtbar sind. Lasse unbekannte Felder einfach leer ("" oder null).

Vorab-Text der lokalen Offline-OCR als Orientierung:
"$sanitizedOcr"

Antworte ausschließlich als gültiges JSON-Objekt mit genau diesem Schema:
{
  "petName": "Name des Tieres oder leer",
  "species": "Hund" oder "Katze" oder "Unklar",
  "breed": "Rasse auf Deutsch oder leer",
  "birthYear": 2021 oder null,
  "chipNumber": "15-stellige Transpondernummer ohne Leerzeichen oder leer",
  "weightKg": 12.5 oder null,
  "notes": "kurzer Hinweis (z. B. Fellfarbe, Praxis) oder leer",
  "entries": [
    {
      "category": "IMPFUNG" | "WURMKUR" | "GEWICHT" | "TIERARZT",
      "title": "z. B. Tollwut-Impfung oder SHPPi + L4",
      "date": "YYYY-MM-DD oder DD.MM.YYYY",
      "nextDueDate": "YYYY-MM-DD oder DD.MM.YYYY oder leer",
      "notes": "Impfstoff / Charge / Praxis oder leer"
    }
  ]
}
            """.trimIndent()
        } else {
            """
You are extracting data from a photo of a pet passport / vaccination booklet.
Fill in and clean up handwritten entries, vaccine stickers, and tables (including "Valid until" columns).
Never invent data that is not visible. Leave unknown fields empty ("" or null).

Preliminary text from offline OCR for orientation:
"$sanitizedOcr"

Reply exclusively as a valid JSON object matching this exact schema:
{
  "petName": "pet name or empty",
  "species": "Dog" or "Cat" or "Unclear",
  "breed": "breed in English or empty",
  "birthYear": 2021 or null,
  "chipNumber": "15-digit microchip number without spaces or empty",
  "weightKg": 12.5 or null,
  "notes": "short note (e.g. coat color, vet clinic) or empty",
  "entries": [
    {
      "category": "IMPFUNG" | "WURMKUR" | "GEWICHT" | "TIERARZT",
      "title": "e.g. Rabies vaccination or DHPPi + L4 (in English)",
      "date": "YYYY-MM-DD or DD.MM.YYYY",
      "nextDueDate": "YYYY-MM-DD or DD.MM.YYYY or empty",
      "notes": "vaccine / batch / clinic or empty"
    }
  ]
}
            """.trimIndent()
        }
    }

    internal fun extractAssistantContent(rawBody: String, provider: VisionProvider): String {
        return runCatching {
            val json = JSONObject(rawBody)
            if (provider == VisionProvider.OLLAMA) {
                json.optJSONObject("message")?.optString("content").orEmpty()
                    .ifBlank { json.optString("response") }
            } else {
                val choices = json.optJSONArray("choices")
                val firstMessage = choices?.optJSONObject(0)?.optJSONObject("message")
                val contentNode = firstMessage?.opt("content")
                when (contentNode) {
                    is String -> contentNode
                    is JSONArray -> buildString {
                        for (i in 0 until contentNode.length()) {
                            val part = contentNode.optJSONObject(i)
                            val text = part?.optString("text").orEmpty()
                            if (text.isNotBlank()) append(text)
                        }
                    }
                    else -> ""
                }
            }
        }.getOrDefault("")
    }

    internal fun parseVisionJsonResponse(
        modelText: String,
        providerLabel: String,
        isGerman: Boolean = true
    ): BehaviorAnalysisResult {
        val cleaned = modelText
            .trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val jsonStart = cleaned.indexOf('{')
        val jsonEnd = cleaned.lastIndexOf('}')
        val jsonCandidate = if (jsonStart >= 0 && jsonEnd > jsonStart) {
            cleaned.substring(jsonStart, jsonEnd + 1)
        } else null

        val parsed = jsonCandidate?.let { runCatching { JSONObject(it) }.getOrNull() }
        if (parsed == null) {
            return BehaviorAnalysisResult(
                emotionTitle = if (isGerman) "Antwort von $providerLabel" else "Response from $providerLabel",
                emotionCategory = "UNKLAR",
                confidencePercent = 0,
                stressLevel = 0,
                summaryGerman = cleaned.take(450).ifBlank {
                    if (isGerman) "Es wurde keine auswertbare Textantwort empfangen."
                    else "No readable text response was received."
                },
                detailedMeaning = if (isGerman) {
                    "Das gewählte Modell hat nicht im erwarteten JSON-Format geantwortet. Die Texteinschätzung wird daher direkt und ohne Stress-Skala angezeigt."
                } else {
                    "The selected model did not reply in the expected JSON format. The plain-text assessment is shown directly without a stress scale."
                },
                whatToDo = if (isGerman) listOf(
                    "Die Haltung zusätzlich im Tab „Merkmale“ gegenchecken.",
                    "Bei Unsicherheit oder Stresssymptomen fachlichen Rat einholen."
                ) else listOf(
                    "Cross-check posture cues in the Features tab.",
                    "Seek professional advice if uncertain or if stress signs persist."
                ),
                whatToAvoid = if (isGerman) listOf(
                    "Die Antwort eines externen Sprachmodells nicht als Diagnose verstehen."
                ) else listOf(
                    "Do not treat an external language model's response as a diagnosis."
                ),
                expertBioInsight = if (isGerman) {
                    "Quelle: $providerLabel (von dir aktiviert, nicht Google)."
                } else {
                    "Source: $providerLabel (enabled by you, not Google)."
                },
                isOfflineEngine = false
            )
        }

        val breedRaw = parsed.optString("breed").trim().ifBlank { null }
        val matchedBreed = breedRaw?.let { BreedLabelMapper.matchBreed(it) }?.let {
            BreedDatabase.localize(it, isGerman)
        }
        val validCategories = setOf(
            "WOHLBEFINDEN",
            "SPIEL_AUFREGUNG",
            "STRESS_BESCHWICHTIGUNG",
            "WARNUNG_DISTANZ",
            "UNKLAR"
        )
        val rawCategory = parsed.optString("emotionCategory", "UNKLAR").uppercase()
        val emotionCategory = if (rawCategory in validCategories) rawCategory else "UNKLAR"
        val confidence = parsed.optInt("confidencePercent", 0).coerceIn(0, 100)
        val stress = if (emotionCategory == "UNKLAR") 0 else parsed.optInt("stressLevel", 0).coerceIn(0, 10)

        val whatToDo = jsonArrayToList(parsed.optJSONArray("whatToDo"))
            .ifEmpty {
                listOf(
                    if (isGerman) "Beobachte Ohren, Rute und Blick zusätzlich in Bewegung."
                    else "Also observe ears, tail, and gaze while in motion."
                )
            }
        val whatToAvoid = jsonArrayToList(parsed.optJSONArray("whatToAvoid"))
            .ifEmpty {
                listOf(
                    if (isGerman) "Nicht allein aus einem Einzelfoto auf Stress oder Sicherheit schließen."
                    else "Do not conclude stress or safety from a single photo alone."
                )
            }

        val summaryBase = parsed.optString("summaryGerman")
            .ifBlank {
                if (isGerman) "Einschätzung durch $providerLabel abgeschlossen."
                else "Assessment completed by $providerLabel."
            }
        val fullSummary = buildString {
            if (breedRaw != null) {
                append(
                    if (isGerman) "Mögliche Rasse lt. $providerLabel: $breedRaw\n\n"
                    else "Possible breed per $providerLabel: $breedRaw\n\n"
                )
            }
            append(summaryBase)
            if (matchedBreed != null) {
                append(
                    if (isGerman) "\n\nRasse-Hinweis (${matchedBreed.nameGerman}): ${matchedBreed.typicalBodyLanguageQuirks}"
                    else "\n\nBreed note (${matchedBreed.nameGerman}): ${matchedBreed.typicalBodyLanguageQuirks}"
                )
            }
        }

        return BehaviorAnalysisResult(
            emotionTitle = parsed.optString("emotionTitle").ifBlank {
                if (isGerman) "Einschätzung ($providerLabel)" else "Assessment ($providerLabel)"
            },
            emotionCategory = emotionCategory,
            confidencePercent = confidence,
            stressLevel = stress,
            summaryGerman = fullSummary,
            detailedMeaning = parsed.optString("detailedMeaning")
                .ifBlank {
                    if (isGerman) {
                        "Hinweis: Ein einzelnes Standfoto kann Bewegung, Lautäußerungen und Kontext nicht vollständig abbilden."
                    } else {
                        "Note: A single still photo cannot fully capture movement, vocalizations, and context."
                    }
                },
            whatToDo = whatToDo,
            whatToAvoid = whatToAvoid,
            expertBioInsight = parsed.optString("expertBioInsight")
                .ifBlank {
                    if (isGerman) "Ausgewertet über $providerLabel (von dir aktiviert, ohne Google)."
                    else "Evaluated via $providerLabel (enabled by you, without Google)."
                },
            isOfflineEngine = false,
            breedName = matchedBreed?.nameGerman ?: breedRaw,
            breedQuirks = matchedBreed?.typicalBodyLanguageQuirks
        )
    }

    private fun jsonArrayToList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun encodeResizedJpegBase64(
        context: Context,
        imageUri: Uri,
        maxDimensionPx: Int = MAX_UPLOAD_DIMENSION_PX
    ): String? {
        val bitmap = ImageProcessingUtils.decodeSampledOrientedBitmap(
            context = context,
            uri = imageUri,
            maxDimensionPx = maxDimensionPx
        ) ?: return null
        return try {
            ImageProcessingUtils.encodeBitmapAsJpegBase64(bitmap, JPEG_QUALITY)
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        private const val USER_AGENT = "PawLensAndroid/1.0 (Privacy-First OpenSource)"
        private const val MAX_UPLOAD_DIMENSION_PX = 1024
        private const val MAX_PASSPORT_DIMENSION_PX = 1400
        private const val JPEG_QUALITY = 80
        private const val MAX_RESPONSE_BYTES = 1024 * 1024
        private const val MAX_PROMPT_HINT_CHARS = 500

        internal fun sanitizePromptHint(raw: String, isGerman: Boolean = true): String {
            return raw
                .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
                .replace("\"", "'")
                .trim()
                .take(MAX_PROMPT_HINT_CHARS)
                .ifBlank { if (isGerman) "keine zusätzliche Beschreibung" else "no additional description" }
        }

        internal fun readResponseBounded(response: okhttp3.Response, maxBytes: Int): String? {
            val source = response.body?.byteStream() ?: return ""
            return source.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) return@use null
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        }
    }
}
