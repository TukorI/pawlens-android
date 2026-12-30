package com.example.data.network

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class NearbyPlaceCategory(val labelDe: String, val labelEn: String) {
    VET("Tierarzt / Klinik", "Vet / Clinic"),
    DOG_PARK("Hundewiese", "Dog Park");

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
}

data class NearbyPlace(
    val id: String,
    val name: String,
    val category: NearbyPlaceCategory,
    val lat: Double,
    val lon: Double,
    val distanceKm: Double,
    val address: String? = null,
    val phone: String? = null,
    val openingHours: String? = null,
    val website: String? = null,
    val isEmergencyOrClinic: Boolean = false
)

data class GeocodedLocation(
    val displayName: String,
    val lat: Double,
    val lon: Double
)

data class NearbySearchResult(
    val location: GeocodedLocation,
    val places: List<NearbyPlace>
)

/**
 * Freie OpenStreetMap-Integration (Nominatim + Overpass API).
 * Kein API-Key, keine GPS-Standortberechtigung (rein über manuelle PLZ/Ort-Eingabe),
 * kein Tracking, 100 % Opt-in über die Einstellungen.
 */
class OpenStreetMapService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .build()

    suspend fun searchNearby(
        locationQuery: String,
        radiusMeters: Int = 5_000,
        categoryFilter: NearbyPlaceCategory? = null,
        isGerman: Boolean = com.example.data.privacy.AppLanguageStore.isGerman()
    ): Result<NearbySearchResult> = withContext(Dispatchers.IO) {
        val cleaned = OpenSearchService.sanitizeQuery(locationQuery)
        if (cleaned.length < 2) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    if (isGerman) "Bitte gib eine Postleitzahl oder einen Ortsnamen ein."
                    else "Please enter a postal code or city name."
                )
            )
        }
        val safeRadius = radiusMeters.coerceIn(1_000, 30_000)

        try {
            val location = geocodeLocation(cleaned, isGerman)
                ?: return@withContext Result.failure(
                    IllegalStateException(
                        if (isGerman) "Ort „$cleaned“ wurde bei OpenStreetMap nicht gefunden."
                        else "Location “$cleaned” was not found on OpenStreetMap."
                    )
                )
            val places = fetchOverpassPlaces(
                lat = location.lat,
                lon = location.lon,
                radiusMeters = safeRadius,
                categoryFilter = categoryFilter,
                isGerman = isGerman
            )
            Result.success(NearbySearchResult(location = location, places = places))
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            Log.w("OpenStreetMapService", "No host resolution")
            Result.failure(
                IOException(
                    if (isGerman) "Keine Internetverbindung – OpenStreetMap konnte nicht erreicht werden."
                    else "No internet connection – could not reach OpenStreetMap."
                )
            )
        } catch (e: SocketTimeoutException) {
            Log.w("OpenStreetMapService", "Timeout")
            Result.failure(
                IOException(
                    if (isGerman) "Zeitüberschreitung bei OpenStreetMap. Bitte gleich noch einmal versuchen."
                    else "OpenStreetMap request timed out. Please try again in a moment."
                )
            )
        } catch (e: JSONException) {
            Log.w("OpenStreetMapService", "Invalid JSON from OSM")
            Result.failure(
                IllegalStateException(
                    if (isGerman) "OpenStreetMap hat eine unerwartete Antwort gesendet. Bitte später erneut versuchen."
                    else "OpenStreetMap returned an unexpected response. Please try again later."
                )
            )
        } catch (e: Exception) {
            Log.w("OpenStreetMapService", "Nearby search failed: ${e.javaClass.simpleName}")
            Result.failure(
                IllegalStateException(
                    e.message?.takeIf { it.isNotBlank() && !it.contains("openstreetmap", ignoreCase = false) }
                        ?: if (isGerman) "OpenStreetMap ist gerade nicht erreichbar. Bitte später erneut versuchen."
                        else "OpenStreetMap is currently unavailable. Please try again later."
                )
            )
        }
    }

    suspend fun geocode(
        locationQuery: String,
        isGerman: Boolean = com.example.data.privacy.AppLanguageStore.isGerman()
    ): Result<GeocodedLocation> = withContext(Dispatchers.IO) {
        val cleaned = OpenSearchService.sanitizeQuery(locationQuery)
        if (cleaned.length < 2) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    if (isGerman) "Bitte gib eine Postleitzahl oder einen Ortsnamen ein."
                    else "Please enter a postal code or city name."
                )
            )
        }
        try {
            val location = geocodeLocation(cleaned, isGerman)
                ?: return@withContext Result.failure(
                    IllegalStateException(
                        if (isGerman) "Ort „$cleaned“ wurde nicht gefunden."
                        else "Location “$cleaned” could not be found."
                    )
                )
            Result.success(location)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            Log.w("OpenStreetMapService", "No host resolution during geocode")
            Result.failure(
                IOException(
                    if (isGerman) "Keine Internetverbindung – der Ort konnte nicht aufgelöst werden."
                    else "No internet connection – could not look up location."
                )
            )
        } catch (e: SocketTimeoutException) {
            Log.w("OpenStreetMapService", "Timeout during geocode")
            Result.failure(
                IOException(
                    if (isGerman) "Zeitüberschreitung bei der Ortssuche. Bitte gleich erneut versuchen."
                    else "Location lookup timed out. Please try again shortly."
                )
            )
        } catch (e: Exception) {
            Log.w("OpenStreetMapService", "Geocode failed: ${e.javaClass.simpleName}")
            Result.failure(
                IllegalStateException(
                    if (isGerman) "Der Ort konnte gerade nicht gesucht werden. Bitte später erneut versuchen."
                    else "Could not search for this location right now. Please try again later."
                )
            )
        }
    }

    private fun geocodeLocation(query: String, isGerman: Boolean): GeocodedLocation? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val lang = if (isGerman) "de" else "en"
        val url = when {
            isGerman && query.matches(Regex("^\\d{5}$")) ->
                "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&accept-language=$lang&postalcode=$encoded&countrycodes=de"
            isGerman && query.matches(Regex("^\\d{4}$")) ->
                "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&accept-language=$lang&postalcode=$encoded&countrycodes=at,ch"
            else ->
                "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&accept-language=$lang&q=$encoded"
        }

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(
                    if (isGerman) "Nominatim antwortete mit Status ${response.code}."
                    else "Nominatim responded with status ${response.code}."
                )
            }
            val body = readResponseBounded(response, MAX_RESPONSE_BYTES) ?: return@use null
            parseNominatimJson(body)
        }
    }

    private fun fetchOverpassPlaces(
        lat: Double,
        lon: Double,
        radiusMeters: Int,
        categoryFilter: NearbyPlaceCategory?,
        isGerman: Boolean
    ): List<NearbyPlace> {
        val queryBody = buildOverpassQuery(lat, lon, radiusMeters, categoryFilter)
        val payload = "data=" + URLEncoder.encode(queryBody, "UTF-8")
        val request = Request.Builder()
            .url(OVERPASS_ENDPOINT)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .post(payload.toRequestBody("application/x-www-form-urlencoded".toMediaType()))
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(
                    if (isGerman) "Overpass API antwortete mit Status ${response.code}."
                    else "Overpass API responded with status ${response.code}."
                )
            }
            val body = readResponseBounded(response, MAX_RESPONSE_BYTES) ?: return@use emptyList()
            parseOverpassJson(body, lat, lon, categoryFilter, isGerman)
        }
    }

    companion object {
        private const val USER_AGENT = "PawLensAndroid/1.0 (https://github.com/TukorI/pawlens-android; Apache-2.0)"
        private const val OVERPASS_ENDPOINT = "https://overpass-api.de/api/interpreter"
        private const val MAX_RESPONSE_BYTES = 1024 * 1024

        internal fun buildOverpassQuery(
            lat: Double,
            lon: Double,
            radiusMeters: Int,
            categoryFilter: NearbyPlaceCategory?
        ): String {
            val clauses = buildList {
                if (categoryFilter == null || categoryFilter == NearbyPlaceCategory.VET) {
                    add("  nwr[\"amenity\"=\"veterinary\"](around:$radiusMeters,$lat,$lon);")
                }
                if (categoryFilter == null || categoryFilter == NearbyPlaceCategory.DOG_PARK) {
                    add("  nwr[\"leisure\"=\"dog_park\"](around:$radiusMeters,$lat,$lon);")
                }
            }.joinToString("\n")
            return "[out:json][timeout:12];\n(\n$clauses\n);\nout center 40;"
        }

        internal fun parseNominatimJson(rawJson: String): GeocodedLocation? {
            val trimmed = rawJson.trim()
            if (!trimmed.startsWith("[")) return null
            val array = runCatching { JSONArray(trimmed) }.getOrNull() ?: return null
            if (array.length() == 0) return null
            val first = array.optJSONObject(0) ?: return null
            val lat = first.optString("lat").toDoubleOrNull() ?: return null
            val lon = first.optString("lon").toDoubleOrNull() ?: return null
            if (!lat.isFinite() || !lon.isFinite()) return null
            val rawName = first.optString("display_name").trim()
            val shortName = rawName.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(3)
                .joinToString(", ")
                .ifBlank { String.format(Locale.US, "%.4f, %.4f", lat, lon) }
            return GeocodedLocation(displayName = shortName, lat = lat, lon = lon)
        }

        internal fun parseOverpassJson(
            rawJson: String,
            originLat: Double,
            originLon: Double,
            categoryFilter: NearbyPlaceCategory? = null,
            isGerman: Boolean = com.example.data.privacy.AppLanguageStore.isGerman()
        ): List<NearbyPlace> {
            val root = JSONObject(rawJson)
            val elements = root.optJSONArray("elements") ?: return emptyList()
            val results = mutableListOf<NearbyPlace>()
            val seenIds = mutableSetOf<String>()

            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val type = el.optString("type", "node")
                val idNum = el.optLong("id", -1L)
                if (idNum <= 0L) continue
                val uniqueId = "${type}_$idNum"
                if (!seenIds.add(uniqueId)) continue

                val tags = el.optJSONObject("tags") ?: continue
                val category = when {
                    tags.optString("amenity") == "veterinary" -> NearbyPlaceCategory.VET
                    tags.optString("leisure") == "dog_park" -> NearbyPlaceCategory.DOG_PARK
                    else -> continue
                }
                if (categoryFilter != null && category != categoryFilter) continue

                val centerObj = el.optJSONObject("center")
                val lat = el.optDouble("lat").takeIf { it.isFinite() }
                    ?: centerObj?.optDouble("lat")?.takeIf { it.isFinite() }
                    ?: continue
                val lon = el.optDouble("lon").takeIf { it.isFinite() }
                    ?: centerObj?.optDouble("lon")?.takeIf { it.isFinite() }
                    ?: continue

                val name = tags.optString("name").trim().ifBlank {
                    when (category) {
                        NearbyPlaceCategory.VET -> if (isGerman) "Tierarztpraxis" else "Veterinary Clinic"
                        NearbyPlaceCategory.DOG_PARK -> if (isGerman) "Hundewiese" else "Dog Park"
                    }
                }
                val street = listOfNotNull(
                    tags.optString("addr:street").trim().ifBlank { null },
                    tags.optString("addr:housenumber").trim().ifBlank { null }
                ).joinToString(" ").ifBlank { null }
                val cityLine = listOfNotNull(
                    tags.optString("addr:postcode").trim().ifBlank { null },
                    tags.optString("addr:city").trim().ifBlank { null }
                ).joinToString(" ").ifBlank { null }
                val address = listOfNotNull(street, cityLine).joinToString(", ").ifBlank { null }

                val rawPhone = tags.optString("phone").trim().ifBlank { null }
                    ?: tags.optString("contact:phone").trim().ifBlank { null }
                val phone = rawPhone?.let { extractPrimaryPhone(it) }
                val openingHours = tags.optString("opening_hours").trim().ifBlank { null }
                val website = tags.optString("website").trim().ifBlank { null }
                    ?: tags.optString("contact:website").trim().ifBlank { null }
                    ?: ""
                val safeWebsite = website.takeIf { it.startsWith("https://") || it.startsWith("http://") }

                val lowerName = name.lowercase(Locale.ROOT)
                val isEmergencyOrClinic = category == NearbyPlaceCategory.VET && (
                    tags.optString("emergency").equals("yes", ignoreCase = true) ||
                        lowerName.contains("klinik") ||
                        lowerName.contains("notdienst") ||
                        lowerName.contains("notfall") ||
                        lowerName.contains("clinic") ||
                        lowerName.contains("hospital") ||
                        lowerName.contains("emergency") ||
                        lowerName.contains("24h")
                    )

                results.add(
                    NearbyPlace(
                        id = uniqueId,
                        name = name,
                        category = category,
                        lat = lat,
                        lon = lon,
                        distanceKm = haversineKm(originLat, originLon, lat, lon),
                        address = address,
                        phone = phone,
                        openingHours = openingHours,
                        website = safeWebsite,
                        isEmergencyOrClinic = isEmergencyOrClinic
                    )
                )
            }

            return results.sortedBy { it.distanceKm }
        }

        internal fun extractPrimaryPhone(raw: String): String? {
            val first = raw.split(';', '\n', ',')
                .map { it.trim() }
                .firstOrNull { candidate -> candidate.count { it.isDigit() } >= 3 }
                ?: return null
            return first.take(40)
        }

        internal fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val earthRadiusKm = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
            return ((earthRadiusKm * c) * 10.0).roundToInt() / 10.0
        }

        private fun readResponseBounded(response: Response, maxBytes: Int): String? {
            val stream = response.body?.byteStream() ?: return null
            stream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) return null
                    out.write(buf, 0, read)
                }
                return out.toString(Charsets.UTF_8.name())
            }
        }
    }
}
