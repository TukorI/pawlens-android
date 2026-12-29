package com.example.data.network

import android.content.Context
import android.net.Uri
import com.example.data.ai.BreedLabelMapper
import com.example.data.ai.VisionConfig
import com.example.data.ai.VisionProvider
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
        allowLocalHttp: Boolean
    ): ValidatedUrlResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return ValidatedUrlResult(errorGerman = "Bitte eine gültige Server-URL eingeben.")
        }

        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return ValidatedUrlResult(errorGerman = "Die eingegebene URL hat kein gültiges Format.")

        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()

        if (host.isBlank()) {
            return ValidatedUrlResult(errorGerman = "In der URL fehlt ein gültiger Hostname.")
        }
        if (!uri.userInfo.isNullOrBlank()) {
            return ValidatedUrlResult(errorGerman = "Aus Sicherheitsgründen dürfen keine Zugangsdaten in der URL stehen.")
        }

        val isLoopback = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        when (scheme) {
            "https" -> {
                // Allowed for all providers.
            }
            "http" -> {
                if (!provider.supportsLocalHttp) {
                    return ValidatedUrlResult(
                        errorGerman = "${provider.labelDe} erfordert eine verschlüsselte HTTPS-Verbindung."
                    )
                }
                if (!allowLocalHttp) {
                    return ValidatedUrlResult(
                        errorGerman = "Unverschlüsseltes HTTP ist deaktiviert. Nutze HTTPS oder aktiviere lokales HTTP."
                    )
                }
                if (!isLoopback) {
                    return ValidatedUrlResult(
                        errorGerman = "Unverschlüsseltes HTTP ist nur für localhost, 127.0.0.1 oder 10.0.2.2 freigegeben. Für andere Server bitte HTTPS (z. B. Reverse Proxy oder Tailscale) nutzen."
                    )
                }
            }
            else -> {
                return ValidatedUrlResult(errorGerman = "Es sind nur https://- (und lokal optional http://-) URLs erlaubt.")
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

    suspend fun testConnection(config: VisionConfig, apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        if (config.provider == VisionProvider.NONE) {
            return@withContext Result.failure(IllegalStateException("Bitte zuerst einen Anbieter auswählen."))
        }
        val urlCheck = validateEndpointUrl(config.endpointUrl, config.provider, config.allowLocalHttp)
        val endpoint = urlCheck.normalizedUrl
            ?: return@withContext Result.failure(IllegalArgumentException(urlCheck.errorGerman ?: "Ungültige URL."))

        if (config.provider.requiresApiKey && apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Bitte einen eigenen API-Schlüssel eingeben."))
        }
        if (config.modelName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Bitte einen Modellnamen angeben."))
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
                                put("content", "Antworte nur mit OK.")
                            }
                        )
                    )
                }
                buildJsonPostRequest(endpoint, payload, config.provider, apiKey)
            }

            client.newCall(request).execute().use { response ->
                if (response.code in 300..399) {
                    return@withContext Result.failure(
                        IllegalStateException("Weiterleitungen (HTTP ${response.code}) werden aus Sicherheitsgründen blockiert. Bitte die direkte Ziel-URL eingeben.")
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Server antwortete mit HTTP ${response.code}. Bitte URL, Modellname und Schlüssel prüfen.")
                    )
                }
                Result.success("Verbindung zu ${config.provider.labelDe} erfolgreich geprüft (ohne Foto-Upload).")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Verbindung fehlgeschlagen (${e.javaClass.simpleName}). Bitte URL und Netzwerk prüfen."))
        }
    }

    suspend fun analyzePetImage(
        context: Context,
        config: VisionConfig,
        apiKey: String,
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri
    ): Result<BehaviorAnalysisResult> = withContext(Dispatchers.IO) {
        val urlCheck = validateEndpointUrl(config.endpointUrl, config.provider, config.allowLocalHttp)
        val endpoint = urlCheck.normalizedUrl
            ?: return@withContext Result.failure(IllegalArgumentException(urlCheck.errorGerman ?: "Ungültige URL."))

        if (config.provider.requiresApiKey && apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Es ist kein API-Schlüssel hinterlegt."))
        }
        if (config.modelName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Es ist kein Modellname konfiguriert."))
        }

        val imageBase64 = encodeResizedJpegBase64(context, imageUri)
            ?: return@withContext Result.failure(IllegalArgumentException("Das Foto konnte nicht für den Versand vorbereitet werden."))

        val prompt = buildGermanPrompt(species, imageDescription)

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
                        IllegalStateException("Weiterleitungen (HTTP ${response.code}) werden aus Sicherheitsgründen blockiert. Bitte die direkte Ziel-URL eingeben.")
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Der Bilddienst antwortete mit HTTP ${response.code}. Bitte Einstellungen und Schlüssel prüfen.")
                    )
                }
                val rawBody = readResponseBounded(response, MAX_RESPONSE_BYTES)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Die Antwort des Bilddienstes war zu groß und wurde aus Sicherheitsgründen verworfen.")
                    )
                val modelText = extractAssistantContent(rawBody, config.provider)
                if (modelText.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Der Bilddienst lieferte keine lesbare Antwort zurück.")
                    )
                }
                Result.success(parseVisionJsonResponse(modelText, config.provider.labelDe))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Fehler bei der Bildanalyse über ${config.provider.labelDe} (${e.javaClass.simpleName}). Bitte Verbindung und Einstellungen prüfen.")
            )
        }
    }

    suspend fun analyzePetPassportRaw(
        context: Context,
        config: VisionConfig,
        apiKey: String,
        imageUri: Uri,
        ocrTextHint: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val urlCheck = validateEndpointUrl(config.endpointUrl, config.provider, config.allowLocalHttp)
        val endpoint = urlCheck.normalizedUrl
            ?: return@withContext Result.failure(IllegalArgumentException(urlCheck.errorGerman ?: "Ungültige URL."))

        if (config.provider.requiresApiKey && apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Es ist kein API-Schlüssel hinterlegt."))
        }
        if (config.modelName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Es ist kein Modellname konfiguriert."))
        }

        val imageBase64 = encodeResizedJpegBase64(context, imageUri, MAX_PASSPORT_DIMENSION_PX)
            ?: return@withContext Result.failure(IllegalArgumentException("Das Tierpass-Foto konnte nicht für den Versand vorbereitet werden."))

        val prompt = buildPassportPrompt(ocrTextHint)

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
                        IllegalStateException("Weiterleitungen (HTTP ${response.code}) werden aus Sicherheitsgründen blockiert.")
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Der Bilddienst antwortete mit HTTP ${response.code}.")
                    )
                }
                val rawBody = readResponseBounded(response, MAX_RESPONSE_BYTES)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Die Antwort des Bilddienstes war zu groß und wurde verworfen.")
                    )
                val modelText = extractAssistantContent(rawBody, config.provider)
                if (modelText.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Der Bilddienst lieferte keine lesbare Antwort zurück.")
                    )
                }
                Result.success(modelText)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Fehler beim Auslesen über ${config.provider.labelDe} (${e.javaClass.simpleName}).")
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

    private fun buildGermanPrompt(species: PetSpecies, imageDescription: String): String {
        val userHint = sanitizePromptHint(imageDescription)
        return """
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
    }

    private fun buildPassportPrompt(ocrTextHint: String): String {
        val sanitizedOcr = ocrTextHint
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .replace("\"", "'")
            .trim()
            .take(1500)
            .ifBlank { "kein OCR-Vortext" }

        return """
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

    internal fun parseVisionJsonResponse(modelText: String, providerLabel: String): BehaviorAnalysisResult {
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
                emotionTitle = "Antwort von $providerLabel",
                emotionCategory = "UNKLAR",
                confidencePercent = 0,
                stressLevel = 0,
                summaryGerman = cleaned.take(450).ifBlank { "Es wurde keine auswertbare Textantwort empfangen." },
                detailedMeaning = "Das gewählte Modell hat nicht im erwarteten JSON-Format geantwortet. Die Texteinschätzung wird daher direkt und ohne Stress-Skala angezeigt.",
                whatToDo = listOf(
                    "Die Haltung zusätzlich im Tab „Merkmale“ gegenchecken.",
                    "Bei Unsicherheit oder Stresssymptomen fachlichen Rat einholen."
                ),
                whatToAvoid = listOf(
                    "Die Antwort eines externen Sprachmodells nicht als Diagnose verstehen."
                ),
                expertBioInsight = "Quelle: $providerLabel (von dir aktiviert, nicht Google).",
                isOfflineEngine = false
            )
        }

        val breedRaw = parsed.optString("breed").trim().ifBlank { null }
        val matchedBreed = breedRaw?.let { BreedLabelMapper.matchBreed(it) }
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
            .ifEmpty { listOf("Beobachte Ohren, Rute und Blick zusätzlich in Bewegung.") }
        val whatToAvoid = jsonArrayToList(parsed.optJSONArray("whatToAvoid"))
            .ifEmpty { listOf("Nicht allein aus einem Einzelfoto auf Stress oder Sicherheit schließen.") }

        val summaryBase = parsed.optString("summaryGerman")
            .ifBlank { "Einschätzung durch $providerLabel abgeschlossen." }
        val fullSummary = buildString {
            if (breedRaw != null) {
                append("Mögliche Rasse lt. $providerLabel: $breedRaw\n\n")
            }
            append(summaryBase)
            if (matchedBreed != null) {
                append("\n\nRasse-Hinweis (${matchedBreed.nameGerman}): ${matchedBreed.typicalBodyLanguageQuirks}")
            }
        }

        return BehaviorAnalysisResult(
            emotionTitle = parsed.optString("emotionTitle").ifBlank { "Einschätzung ($providerLabel)" },
            emotionCategory = emotionCategory,
            confidencePercent = confidence,
            stressLevel = stress,
            summaryGerman = fullSummary,
            detailedMeaning = parsed.optString("detailedMeaning")
                .ifBlank { "Hinweis: Ein einzelnes Standfoto kann Bewegung, Lautäußerungen und Kontext nicht vollständig abbilden." },
            whatToDo = whatToDo,
            whatToAvoid = whatToAvoid,
            expertBioInsight = parsed.optString("expertBioInsight")
                .ifBlank { "Ausgewertet über $providerLabel (von dir aktiviert, ohne Google)." },
            isOfflineEngine = false,
            breedName = breedRaw ?: matchedBreed?.nameGerman,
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

        internal fun sanitizePromptHint(raw: String): String {
            return raw
                .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
                .replace("\"", "'")
                .trim()
                .take(MAX_PROMPT_HINT_CHARS)
                .ifBlank { "keine zusätzliche Beschreibung" }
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
