package com.example.data.network

import android.util.Log
import com.example.data.food.PetFoodCatalog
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
import kotlin.math.roundToInt

data class OpenPetFoodProduct(
    val code: String,
    val brand: String,
    val productName: String,
    val quantity: String?,
    val kcalPer100g: Double?,
    val kcalEstimated: Boolean,
    val proteinPercent: Double?,
    val fatPercent: Double?,
    val guessedFoodType: String
) {
    val displayTitle: String
        get() = localizedDisplayTitle(isGerman = true)

    fun localizedDisplayTitle(isGerman: Boolean): String = when {
        brand.isNotBlank() && productName.isNotBlank() &&
            !productName.lowercase().startsWith(brand.lowercase()) -> "$brand – $productName"
        productName.isNotBlank() -> productName
        brand.isNotBlank() -> brand
        else -> if (isGerman) "Produkt ($code)" else "Product ($code)"
    }
}

/**
 * Freie, gemeinnützige Haustierfutter-Datenbank (Open Pet Food Facts – world.openpetfoodfacts.org).
 * Kein API-Key, kein Tracking, vollständig F-Droid-kompatibel.
 */
class OpenPetFoodFactsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun searchProducts(
        query: String,
        isGerman: Boolean = true
    ): Result<List<OpenPetFoodProduct>> = withContext(Dispatchers.IO) {
        val cleaned = OpenSearchService.sanitizeQuery(query)
        if (cleaned.isEmpty()) return@withContext Result.success(emptyList())

        // If user entered a pure barcode (8–14 digits), query product endpoint directly
        if (cleaned.matches(Regex("^\\d{8,14}$"))) {
            return@withContext lookupBarcode(cleaned, isGerman = isGerman).map { product ->
                if (product != null) listOf(product) else emptyList()
            }
        }

        try {
            val encoded = URLEncoder.encode(cleaned, "UTF-8")
            val url = "https://world.openpetfoodfacts.org/cgi/search.pl" +
                "?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=12" +
                "&fields=code,product_name,product_name_de,product_name_en,brands,quantity,nutriments,categories_tags"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Open Pet Food Facts antwortete mit Status ${response.code}."
                            else "Open Pet Food Facts responded with status ${response.code}."
                        )
                    )
                }
                val body = readResponseBounded(response, MAX_RESPONSE_BYTES)
                    ?: return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Antwort zu groß oder leer." else "Response too large or empty."
                        )
                    )
                Result.success(parseSearchResponse(body, isGerman = isGerman))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("OpenPetFoodFacts", "Search failed: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    suspend fun lookupBarcode(
        barcode: String,
        isGerman: Boolean = true
    ): Result<OpenPetFoodProduct?> = withContext(Dispatchers.IO) {
        val cleanCode = barcode.filter { it.isDigit() }
        if (cleanCode.length !in 8..14) return@withContext Result.success(null)

        try {
            val url = "https://world.openpetfoodfacts.org/api/v2/product/$cleanCode.json" +
                "?fields=code,product_name,product_name_de,product_name_en,brands,quantity,nutriments,categories_tags"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) return@withContext Result.success(null)
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Barcode-Abfrage fehlgeschlagen (Status ${response.code})."
                            else "Barcode lookup failed (status ${response.code})."
                        )
                    )
                }
                val body = readResponseBounded(response, MAX_RESPONSE_BYTES) ?: return@withContext Result.success(null)
                val root = runCatching { JSONObject(body) }.getOrNull() ?: return@withContext Result.success(null)
                if (root.optInt("status", 0) != 1) return@withContext Result.success(null)
                val productObj = root.optJSONObject("product") ?: return@withContext Result.success(null)
                Result.success(parseProductJson(productObj, isGerman = isGerman))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("OpenPetFoodFacts", "Barcode lookup failed: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    companion object {
        private const val USER_AGENT = "PawLensAndroid/1.0 (OpenSource Pet Companion; Apache-2.0)"
        private const val MAX_RESPONSE_BYTES = 512 * 1024

        internal fun parseSearchResponse(rawJson: String, isGerman: Boolean = true): List<OpenPetFoodProduct> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val arr = root.optJSONArray("products") ?: return emptyList()
            val results = mutableListOf<OpenPetFoodProduct>()
            val seenTitles = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = parseProductJson(obj, isGerman = isGerman) ?: continue
                val dedupKey = parsed.displayTitle.lowercase()
                if (seenTitles.add(dedupKey)) {
                    results.add(parsed)
                }
            }
            // Prefer products that already have kcal values on top
            return results.sortedByDescending {
                when {
                    it.kcalPer100g != null && !it.kcalEstimated -> 2
                    it.kcalPer100g != null -> 1
                    else -> 0
                }
            }
        }

        internal fun parseProductJson(obj: JSONObject, isGerman: Boolean = true): OpenPetFoodProduct? {
            val code = obj.optString("code", "").trim()
            val brand = obj.optString("brands", "").split(",").firstOrNull().orEmpty().trim()
            val nameDe = obj.optString("product_name_de", "").trim()
            val nameEn = obj.optString("product_name_en", "").trim()
            val nameGeneric = obj.optString("product_name", "").trim()
            val productName = if (isGerman) {
                nameDe.ifBlank { nameGeneric }.ifBlank { nameEn }
            } else {
                nameEn.ifBlank { nameGeneric }.ifBlank { nameDe }
            }
            if (productName.isBlank() && brand.isBlank()) return null

            val quantity = obj.optString("quantity", "").trim().ifBlank { null }
            val nutriments = obj.optJSONObject("nutriments")

            val rawKcal = nutriments?.optPositiveDouble("energy-kcal_100g")
            val rawKj = nutriments?.optPositiveDouble("energy-kj_100g")
            val protein = nutriments?.optPositiveDouble("proteins_100g")
            val fat = nutriments?.optPositiveDouble("fat_100g")
            val fiber = nutriments?.optPositiveDouble("fiber_100g")

            val directKcal = when {
                rawKcal != null && rawKcal in 25.0..750.0 -> (rawKcal * 10.0).roundToInt() / 10.0
                rawKj != null && (rawKj / 4.184) in 25.0..750.0 -> ((rawKj / 4.184) * 10.0).roundToInt() / 10.0
                else -> null
            }

            val categoriesLower = buildString {
                val tags = obj.optJSONArray("categories_tags")
                if (tags != null) {
                    for (j in 0 until tags.length()) {
                        append(tags.optString(j).lowercase()).append(' ')
                    }
                }
                append(productName.lowercase())
            }

            val guessedType = when {
                categoriesLower.contains("wet") || categoriesLower.contains("nass") ||
                    categoriesLower.contains("paté") || categoriesLower.contains("pate") ||
                    categoriesLower.contains("dose") || categoriesLower.contains("gelee") ||
                    categoriesLower.contains("sauce") || categoriesLower.contains("soße") ||
                    (directKcal != null && directKcal < 190.0) -> "Nassfutter"
                categoriesLower.contains("snack") || categoriesLower.contains("treat") ||
                    categoriesLower.contains("leckerli") || categoriesLower.contains("kau") -> "Snack"
                else -> "Trockenfutter"
            }

            var finalKcal = directKcal
            var isEstimated = false
            if (finalKcal == null && protein != null && fat != null) {
                val isWet = guessedType == "Nassfutter" || (protein < 16.0 && fat < 10.0)
                val est = PetFoodCatalog.estimateKcalPer100gFromAnalytics(
                    proteinPercent = protein,
                    fatPercent = fat,
                    fiberPercent = fiber ?: if (isWet) 0.5 else 2.5,
                    ashPercent = if (isWet) 2.2 else 7.0,
                    moisturePercent = if (isWet) 79.0 else 9.0
                )
                if (est in 40.0..650.0) {
                    finalKcal = est
                    isEstimated = true
                }
            }

            return OpenPetFoodProduct(
                code = code,
                brand = brand,
                productName = productName,
                quantity = quantity,
                kcalPer100g = finalKcal,
                kcalEstimated = isEstimated,
                proteinPercent = protein,
                fatPercent = fat,
                guessedFoodType = guessedType
            )
        }

        private fun JSONObject.optPositiveDouble(key: String): Double? {
            if (!has(key) || isNull(key)) return null
            val v = optDouble(key, Double.NaN)
            return if (v.isFinite() && v > 0.0) v else null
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
