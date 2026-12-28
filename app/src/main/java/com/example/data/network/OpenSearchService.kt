package com.example.data.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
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
        try {
            val encoded = URLEncoder.encode(pageTitleOrQuery.replace(" ", "_"), "UTF-8")
            val url = "https://de.wikipedia.org/api/rest_v1/page/summary/$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PawLensAndroid/1.0 (Privacy-First OpenSource Pet Companion)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)

                val title = json.optString("title", pageTitleOrQuery)
                val extract = json.optString("extract", "")
                val pageUrl = json.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page", "https://de.wikipedia.org/wiki/$encoded")

                val thumb = json.optJSONObject("thumbnail")?.optString("source")

                if (extract.isNotBlank()) {
                    OpenSearchResult(
                        title = title,
                        summaryGerman = extract,
                        sourceName = "Wikipedia (Freies Wissen)",
                        webUrl = pageUrl,
                        imageUrl = thumb
                    )
                } else null
            }
        } catch (e: Exception) {
            Log.w("OpenSearchService", "Wikipedia request failed: ${e.message}")
            null
        }
    }

    suspend fun searchDuckDuckGo(query: String): OpenSearchResult? = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PawLensAndroid/1.0 (Privacy-First DuckDuckGo API)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)

                val heading = json.optString("Heading", query)
                val abstractText = json.optString("AbstractText", "")
                val sourceUrl = json.optString("AbstractURL", "")

                if (abstractText.isNotBlank()) {
                    OpenSearchResult(
                        title = heading,
                        summaryGerman = abstractText,
                        sourceName = "DuckDuckGo (Freie Privatsphäre-Suche)",
                        webUrl = sourceUrl.ifBlank { null }
                    )
                } else null
            }
        } catch (e: Exception) {
            Log.w("OpenSearchService", "DuckDuckGo request failed: ${e.message}")
            null
        }
    }

    suspend fun searchLiveInfo(query: String): OpenSearchResult? {
        // Try Wikipedia first (clean structured German encyclopedia), fallback to DuckDuckGo Instant Answer
        return searchWikipedia(query) ?: searchDuckDuckGo(query)
    }
}
