package com.example.data.network

import android.util.Log
import com.example.model.PetSpecies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OpenSearchResult(
    val title: String,
    val summaryGerman: String,
    val sourceName: String, // "Wikipedia (Freie Enzyklopädie)" or "DuckDuckGo (Privatsphäre-Suche)"
    val webUrl: String? = null,
    val imageUrl: String? = null
)

class OpenSearchService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun searchWikipedia(pageTitleOrQuery: String): OpenSearchResult? = withContext(Dispatchers.IO) {
        val cleaned = sanitizeQuery(pageTitleOrQuery)
        if (cleaned.isEmpty()) return@withContext null
        try {
            val encoded = URLEncoder.encode(cleaned.replace(" ", "_"), "UTF-8").replace("+", "%20")
            val url = "https://de.wikipedia.org/api/rest_v1/page/summary/$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = readResponseBounded(response, MAX_RESPONSE_BYTES) ?: return@withContext null
                val json = JSONObject(body)

                val title = json.optString("title", cleaned)
                val extract = json.optString("extract", "")
                val pageUrl = json.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page", "https://de.wikipedia.org/wiki/$encoded")

                val thumb = json.optJSONObject("thumbnail")?.optString("source")

                val safePageUrl = pageUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                val safeThumb = thumb?.takeIf { it.startsWith("https://") || it.startsWith("http://") }

                if (extract.isNotBlank()) {
                    OpenSearchResult(
                        title = title,
                        summaryGerman = extract,
                        sourceName = "Wikipedia (Freies Wissen)",
                        webUrl = safePageUrl,
                        imageUrl = safeThumb
                    )
                } else null
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("OpenSearchService", "Wikipedia request failed: ${e.javaClass.simpleName}")
            null
        }
    }

    suspend fun searchDuckDuckGo(query: String): OpenSearchResult? = withContext(Dispatchers.IO) {
        val cleaned = sanitizeQuery(query)
        if (cleaned.isEmpty()) return@withContext null
        try {
            val encoded = URLEncoder.encode(cleaned, "UTF-8")
            val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = readResponseBounded(response, MAX_RESPONSE_BYTES) ?: return@withContext null
                val json = JSONObject(body)

                val heading = json.optString("Heading", cleaned)
                val abstractText = json.optString("AbstractText", "")
                val sourceUrl = json.optString("AbstractURL", "")

                val safeSourceUrl = sourceUrl.takeIf { it.startsWith("https://") || it.startsWith("http://") }

                if (abstractText.isNotBlank()) {
                    OpenSearchResult(
                        title = heading,
                        summaryGerman = abstractText,
                        sourceName = "DuckDuckGo (Freie Privatsphäre-Suche)",
                        webUrl = safeSourceUrl
                    )
                } else null
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("OpenSearchService", "DuckDuckGo request failed: ${e.javaClass.simpleName}")
            null
        }
    }

    suspend fun searchLiveInfo(query: String): OpenSearchResult? {
        // Try Wikipedia first (clean structured German encyclopedia), fallback to DuckDuckGo Instant Answer
        return searchWikipedia(query) ?: searchDuckDuckGo(query)
    }

    companion object {
        const val USER_AGENT = "PawLensAndroid/1.0 (Privacy-First OpenSource Pet Companion)"
        private const val MAX_RESPONSE_BYTES = 512 * 1024
        private const val MAX_QUERY_CHARS = 120

        fun buildDuckDuckGoFoodQuery(rawTerm: String, species: PetSpecies?): String {
            val cleaned = sanitizeQuery(rawTerm).ifBlank { return "" }
            return when (species) {
                PetSpecies.DOG -> "dürfen Hunde $cleaned essen"
                PetSpecies.CAT -> "dürfen Katzen $cleaned essen"
                null -> "dürfen Hunde Katzen $cleaned essen"
            }
        }

        fun buildDuckDuckGoPetSearchUrl(rawTerm: String, species: PetSpecies?): String? {
            val petQuery = buildDuckDuckGoFoodQuery(rawTerm, species)
            if (petQuery.isBlank()) return null
            val encoded = URLEncoder.encode(petQuery, "UTF-8")
            return "https://duckduckgo.com/?q=$encoded"
        }

        internal fun sanitizeQuery(raw: String): String {
            return raw
                .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
                .replace("..", "")
                .replace("/", " ")
                .replace("\\", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(MAX_QUERY_CHARS)
        }

        private fun readResponseBounded(response: Response, maxBytes: Int): String? {
            val stream = response.body?.byteStream() ?: return null
            return stream.use { input ->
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
