package com.example.data.network

import android.util.Log
import com.example.data.privacy.AppLanguageStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class WalkSafetyLevel {
    SAFE,
    CAUTION,
    DANGER
}

data class WalkWeatherReport(
    val locationLabel: String,
    val temperatureC: Double,
    val apparentTempC: Double,
    val tempMaxC: Double?,
    val tempMinC: Double?,
    val windSpeedKmh: Double,
    val precipitationMm: Double,
    val weatherCode: Int,
    val conditionLabelDe: String,
    val safetyLevel: WalkSafetyLevel,
    val headlineDe: String,
    val warningsDe: List<String>,
    val adviceDe: String
)

/**
 * Open walk-weather & paw-safety service powered by Open-Meteo (no API key, no GPS).
 * Coordinates come solely from manual postal code / city search via Nominatim.
 */
class WalkWeatherService(
    private val openStreetMapService: OpenStreetMapService = OpenStreetMapService()
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWalkWeather(
        locationQuery: String,
        isGerman: Boolean = AppLanguageStore.isGerman()
    ): Result<WalkWeatherReport> = withContext(Dispatchers.IO) {
        val locationResult = openStreetMapService.geocode(locationQuery, isGerman)
        val location = locationResult.getOrElse { return@withContext Result.failure(it) }

        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1",
            location.lat,
            location.lon
        )

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException(
                            if (isGerman) "Wetterdienst antwortete mit Status ${response.code}."
                            else "Weather service responded with status ${response.code}."
                        )
                    )
                }
                val body = readResponseBounded(response, MAX_RESPONSE_BYTES)
                    ?: return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Die Wetterantwort war leer oder zu groß."
                            else "The weather response was empty or too large."
                        )
                    )
                val report = parseOpenMeteoJson(body, location.displayName, isGerman)
                    ?: return@withContext Result.failure(
                        IllegalStateException(
                            if (isGerman) "Die Wetterdaten konnten nicht ausgewertet werden."
                            else "Could not parse weather data."
                        )
                    )
                Result.success(report)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            Log.w("WalkWeatherService", "No host resolution")
            Result.failure(
                IOException(
                    if (isGerman) "Keine Internetverbindung – Wetterdaten konnten nicht geladen werden."
                    else "No internet connection – could not load weather data."
                )
            )
        } catch (e: SocketTimeoutException) {
            Log.w("WalkWeatherService", "Timeout")
            Result.failure(
                IOException(
                    if (isGerman) "Zeitüberschreitung beim Wetterdienst. Bitte gleich erneut versuchen."
                    else "Weather service timed out. Please try again shortly."
                )
            )
        } catch (e: JSONException) {
            Log.w("WalkWeatherService", "Invalid JSON from Open-Meteo")
            Result.failure(
                IllegalStateException(
                    if (isGerman) "Open-Meteo hat eine unerwartete Antwort gesendet."
                    else "Open-Meteo sent an unexpected response."
                )
            )
        } catch (e: Exception) {
            Log.w("WalkWeatherService", "Weather fetch failed: ${e.javaClass.simpleName}")
            Result.failure(
                IllegalStateException(
                    if (isGerman) "Wetterdaten sind gerade nicht erreichbar. Bitte später erneut versuchen."
                    else "Weather data is currently unavailable. Please try again later."
                )
            )
        }
    }

    companion object {
        private const val USER_AGENT = "PawLensAndroid/1.0 (https://github.com/TukorI/pawlens-android; Apache-2.0)"
        private const val MAX_RESPONSE_BYTES = 256 * 1024

        internal fun parseOpenMeteoJson(
            rawJson: String,
            locationLabel: String,
            isGerman: Boolean = AppLanguageStore.isGerman()
        ): WalkWeatherReport? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val current = root.optJSONObject("current") ?: return null
            val temp = current.optDouble("temperature_2m").takeIf { it.isFinite() } ?: return null
            val apparent = current.optDouble("apparent_temperature").takeIf { it.isFinite() } ?: temp
            val precipitation = current.optDouble("precipitation").takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
            val wind = current.optDouble("wind_speed_10m").takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
            val weatherCode = current.optInt("weather_code", -1)

            val daily = root.optJSONObject("daily")
            val maxArr = daily?.optJSONArray("temperature_2m_max")
            val minArr = daily?.optJSONArray("temperature_2m_min")
            val tempMax = maxArr?.optDouble(0)?.takeIf { it.isFinite() }
            val tempMin = minArr?.optDouble(0)?.takeIf { it.isFinite() }

            val evaluation = evaluateWalkSafety(
                temperatureC = temp,
                apparentTempC = apparent,
                tempMaxC = tempMax,
                windSpeedKmh = wind,
                precipitationMm = precipitation,
                weatherCode = weatherCode,
                isGerman = isGerman
            )

            return WalkWeatherReport(
                locationLabel = locationLabel,
                temperatureC = temp,
                apparentTempC = apparent,
                tempMaxC = tempMax,
                tempMinC = tempMin,
                windSpeedKmh = wind,
                precipitationMm = precipitation,
                weatherCode = weatherCode,
                conditionLabelDe = weatherCodeToLabel(weatherCode, isGerman),
                safetyLevel = evaluation.level,
                headlineDe = evaluation.headlineDe,
                warningsDe = evaluation.warningsDe,
                adviceDe = evaluation.adviceDe
            )
        }

        internal data class WalkSafetyEvaluation(
            val level: WalkSafetyLevel,
            val headlineDe: String,
            val warningsDe: List<String>,
            val adviceDe: String
        )

        internal fun evaluateWalkSafety(
            temperatureC: Double,
            apparentTempC: Double = temperatureC,
            tempMaxC: Double? = null,
            windSpeedKmh: Double = 0.0,
            precipitationMm: Double = 0.0,
            weatherCode: Int = 0,
            isGerman: Boolean = AppLanguageStore.isGerman()
        ): WalkSafetyEvaluation {
            var level = WalkSafetyLevel.SAFE
            val warnings = mutableListOf<String>()

            fun escalate(target: WalkSafetyLevel) {
                if (target.ordinal > level.ordinal) {
                    level = target
                }
            }

            val isThunderstorm = weatherCode in setOf(95, 96, 99)
            val isFreezingRain = weatherCode in setOf(66, 67)
            val isFreezingDrizzle = weatherCode in setOf(56, 57)
            val isHeavyRain = weatherCode in setOf(65, 82) || precipitationMm >= 4.0
            val isRain = weatherCode in setOf(51, 53, 55, 61, 63, 80, 81) || precipitationMm >= 0.4
            val isSnowOrIce = weatherCode in setOf(71, 73, 75, 77, 85, 86)

            val effectiveHeat = maxOf(temperatureC, apparentTempC)
            when {
                temperatureC >= 30.0 || effectiveHeat >= 32.0 -> {
                    escalate(WalkSafetyLevel.DANGER)
                    if (isGerman) {
                        warnings.add("Verbrennungsgefahr für Pfoten: Asphalt kann über 55 °C heiß werden.")
                        warnings.add("Hitzschlag-Risiko – besonders für kurzschnäuzige, alte oder junge Hunde.")
                    } else {
                        warnings.add("Paw burn risk: asphalt can exceed 55 °C (130 °F).")
                        warnings.add("Heatstroke risk – especially for short-nosed, senior, or young dogs.")
                    }
                }
                temperatureC >= 25.0 || effectiveHeat >= 27.0 -> {
                    escalate(WalkSafetyLevel.CAUTION)
                    warnings.add(
                        if (isGerman) "Warmer Asphalt möglich: Vor dem Losgehen den 5-Sekunden-Handrücken-Test machen."
                        else "Warm pavement possible: do the 5-second back-of-hand test before heading out."
                    )
                }
            }

            if (tempMaxC != null && tempMaxC >= 28.0 && temperatureC < 25.0) {
                warnings.add(
                    if (isGerman) "Tageshöchstwert heute ca. ${tempMaxC.roundToInt()} °C – längere Runden früh morgens planen."
                    else "Expected high today around ${tempMaxC.roundToInt()} °C – plan longer walks early in the morning."
                )
            }

            when {
                temperatureC <= -5.0 || apparentTempC <= -8.0 -> {
                    escalate(WalkSafetyLevel.DANGER)
                    warnings.add(
                        if (isGerman) "Starker Frost: Risiko für Unterkühlung und rissige Pfoten."
                        else "Severe frost: risk of hypothermia and cracked paw pads."
                    )
                }
                temperatureC <= 2.0 || apparentTempC <= 0.0 -> {
                    escalate(WalkSafetyLevel.CAUTION)
                    warnings.add(
                        if (isGerman) "Glätte- & Streusalz-Warnung: Pfoten nach dem Gassi lauwarm abspülen."
                        else "Ice & road salt alert: rinse paws with lukewarm water after walks."
                    )
                }
            }

            if (isThunderstorm) {
                escalate(WalkSafetyLevel.DANGER)
                warnings.add(
                    if (isGerman) "Gewitterwarnung: Offene Felder, Bäume und Wasser meiden."
                    else "Thunderstorm warning: avoid open fields, trees, and water."
                )
            }
            if (windSpeedKmh >= 50.0) {
                escalate(WalkSafetyLevel.DANGER)
                warnings.add(
                    if (isGerman) "Starke Sturmböen (${windSpeedKmh.roundToInt()} km/h): Gefahr durch herabfallende Äste."
                    else "Strong gale gusts (${windSpeedKmh.roundToInt()} km/h): risk of falling branches."
                )
            } else if (windSpeedKmh >= 35.0) {
                escalate(WalkSafetyLevel.CAUTION)
                warnings.add(
                    if (isGerman) "Kräftiger Wind (${windSpeedKmh.roundToInt()} km/h): Auf Parks mit alten Bäumen achten."
                    else "Strong wind (${windSpeedKmh.roundToInt()} km/h): watch out around old trees."
                )
            }
            if (isFreezingRain) {
                escalate(WalkSafetyLevel.DANGER)
                warnings.add(
                    if (isGerman) "Gefrierender Regen / Glatteis: Hohe Verletzungs- und Rutschgefahr für Mensch und Tier."
                    else "Freezing rain / black ice: high slipping and injury risk for pets and humans."
                )
            } else if (isFreezingDrizzle) {
                escalate(WalkSafetyLevel.CAUTION)
                warnings.add(
                    if (isGerman) "Gefrierender Nieselregen: Glatte Wege und Streusalz möglich – Pfoten danach abspülen."
                    else "Freezing drizzle: slippery paths and road salt likely – rinse paws afterwards."
                )
            } else if (isSnowOrIce) {
                escalate(WalkSafetyLevel.CAUTION)
                warnings.add(
                    if (isGerman) "Schnee oder Schneeglätte: Schnee zwischen den Ballen regelmäßig entfernen."
                    else "Snow or slush: regularly clear ice clumps between paw pads."
                )
            } else if (isHeavyRain) {
                escalate(WalkSafetyLevel.CAUTION)
                warnings.add(
                    if (isGerman) "Starkregen: Sichtbarkeit eingeschränkt und schnelles Auskühlen möglich."
                    else "Heavy rain: reduced visibility and faster chilling possible."
                )
            } else if (isRain) {
                warnings.add(
                    if (isGerman) "Regen: Handtuch bereitlegen; kurzhaarige oder ältere Hunde ggf. abtrocknen."
                    else "Rain: keep a towel ready and dry off short-haired or senior dogs afterwards."
                )
            }

            val headline = if (isGerman) {
                when (level) {
                    WalkSafetyLevel.DANGER -> when {
                        isThunderstorm || windSpeedKmh >= 50.0 -> "Aktuell besser drin bleiben"
                        isFreezingRain -> "Glatteiswarnung – nur kurze Runden"
                        temperatureC >= 30.0 || effectiveHeat >= 32.0 -> "Hitzewarnung – Gassi verschieben"
                        else -> "Frostwarnung – nur kurze Runden"
                    }
                    WalkSafetyLevel.CAUTION -> when {
                        temperatureC >= 25.0 || effectiveHeat >= 27.0 -> "Achtung: Asphalt & Wärme prüfen"
                        isFreezingDrizzle || temperatureC <= 2.0 || apparentTempC <= 0.0 -> "Achtung: Glätte & Streusalz"
                        else -> "Mit Vorsicht nach draußen"
                    }
                    WalkSafetyLevel.SAFE -> "Gute Bedingungen fürs Gassi"
                }
            } else {
                when (level) {
                    WalkSafetyLevel.DANGER -> when {
                        isThunderstorm || windSpeedKmh >= 50.0 -> "Better stay indoors right now"
                        isFreezingRain -> "Freezing rain alert – short walks only"
                        temperatureC >= 30.0 || effectiveHeat >= 32.0 -> "Heat alert – postpone walk"
                        else -> "Frost alert – short walks only"
                    }
                    WalkSafetyLevel.CAUTION -> when {
                        temperatureC >= 25.0 || effectiveHeat >= 27.0 -> "Caution: check pavement heat"
                        isFreezingDrizzle || temperatureC <= 2.0 || apparentTempC <= 0.0 -> "Caution: ice & road salt"
                        else -> "Head outside with caution"
                    }
                    WalkSafetyLevel.SAFE -> "Good conditions for a walk"
                }
            }

            val advice = if (isGerman) {
                when (level) {
                    WalkSafetyLevel.DANGER -> when {
                        isThunderstorm || windSpeedKmh >= 50.0 ->
                            "Nur eine ganz kurze Löserunde im geschützten Bereich drehen und Kopfarbeit in der Wohnung anbieten."
                        isFreezingRain ->
                            "Nur eine kurze, vorsichtige Runde auf griffigem Untergrund drehen, glatte Flächen meiden und Pfoten danach abspülen."
                        temperatureC >= 30.0 || effectiveHeat >= 32.0 ->
                            "Runden in den frühen Morgen oder späten Abend verlegen, Schattenwege wählen und immer Wasser mitnehmen."
                        else ->
                            "Nur kurze Runden gehen, Pfotenbalsam auftragen und bei kleinen oder kurzhaarigen Hunden einen Mantel nutzen."
                    }
                    WalkSafetyLevel.CAUTION -> when {
                        temperatureC >= 25.0 || effectiveHeat >= 27.0 ->
                            "Lieber auf Gras oder Waldwegen laufen, Trinkpausen einlegen und anstrengendes Spielen meiden."
                        isFreezingDrizzle || temperatureC <= 2.0 || apparentTempC <= 0.0 ->
                            "Nach der Rückkehr Ballen kurz mit lauwarmem Wasser reinigen und gut abtrocknen (Salz & Split)."
                        else ->
                            "Route an das Wetter anpassen und das Tier gut beobachten."
                    }
                    WalkSafetyLevel.SAFE ->
                        "Angenehme Temperaturen für entspannte Spaziergänge. Trinkwasser bei längeren Touren nicht vergessen."
                }
            } else {
                when (level) {
                    WalkSafetyLevel.DANGER -> when {
                        isThunderstorm || windSpeedKmh >= 50.0 ->
                            "Keep it to a very brief potty break in a sheltered area and offer indoor mental enrichment."
                        isFreezingRain ->
                            "Stick to a brief, cautious walk on grippy ground, avoid icy surfaces, and rinse paws afterwards."
                        temperatureC >= 30.0 || effectiveHeat >= 32.0 ->
                            "Move walks to early morning or late evening, stick to shady paths, and always bring water."
                        else ->
                            "Keep walks short, apply paw balm, and consider a coat for small or short-haired dogs."
                    }
                    WalkSafetyLevel.CAUTION -> when {
                        temperatureC >= 25.0 || effectiveHeat >= 27.0 ->
                            "Prefer grass or shaded trails, take water breaks, and avoid intense play."
                        isFreezingDrizzle || temperatureC <= 2.0 || apparentTempC <= 0.0 ->
                            "Rinse paws with lukewarm water and dry thoroughly after returning (salt & grit)."
                        else ->
                            "Adjust your route to the weather and keep an eye on your pet."
                    }
                    WalkSafetyLevel.SAFE ->
                        "Comfortable temperatures for relaxed walks. Remember drinking water on longer outings."
                }
            }

            return WalkSafetyEvaluation(
                level = level,
                headlineDe = headline,
                warningsDe = warnings,
                adviceDe = advice
            )
        }

        internal fun weatherCodeToGermanLabel(code: Int): String = weatherCodeToLabel(code, isGerman = true)

        internal fun weatherCodeToLabel(code: Int, isGerman: Boolean): String = if (isGerman) {
            when (code) {
                0 -> "Klar"
                1 -> "Überwiegend klar"
                2 -> "Teilweise bewölkt"
                3 -> "Bedeckt"
                45, 48 -> "Nebel"
                51, 53, 55 -> "Nieselregen"
                56, 57 -> "Gefrierender Nieselregen"
                61 -> "Leichter Regen"
                63 -> "Mäßiger Regen"
                65 -> "Starker Regen"
                66, 67 -> "Gefrierender Regen"
                71, 73, 75 -> "Schneefall"
                77 -> "Schneegriesel"
                80, 81, 82 -> "Regenschauer"
                85, 86 -> "Schneeschauer"
                95 -> "Gewitter"
                96, 99 -> "Gewitter mit Hagel"
                else -> "Wetterlage"
            }
        } else {
            when (code) {
                0 -> "Clear"
                1 -> "Mostly clear"
                2 -> "Partly cloudy"
                3 -> "Overcast"
                45, 48 -> "Fog"
                51, 53, 55 -> "Drizzle"
                56, 57 -> "Freezing drizzle"
                61 -> "Light rain"
                63 -> "Moderate rain"
                65 -> "Heavy rain"
                66, 67 -> "Freezing rain"
                71, 73, 75 -> "Snowfall"
                77 -> "Snow grains"
                80, 81, 82 -> "Rain showers"
                85, 86 -> "Snow showers"
                95 -> "Thunderstorm"
                96, 99 -> "Thunderstorm with hail"
                else -> "Weather"
            }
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
