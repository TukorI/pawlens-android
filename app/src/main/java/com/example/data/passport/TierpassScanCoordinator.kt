package com.example.data.passport

import android.content.Context
import android.net.Uri
import com.example.data.ai.VisionSettingsStore
import com.example.data.network.OpenVisionService
import com.example.data.privacy.ImageProcessingUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Coordinates the hybrid Tierpass digitization pipeline:
 * 1. Always runs 100% offline Tesseract OCR locally.
 * 2. If the user explicitly enabled a Vision provider under "Einstellungen", sends the photo + OCR pre-text
 *    to that provider for higher accuracy on handwriting, stamps, and two-column vaccination tables,
 *    merging verified local OCR results (e.g., 15-digit chip number) with Vision output.
 * 3. Falls back seamlessly to local OCR if Vision is disabled or unreachable.
 */
class TierpassScanCoordinator(
    context: Context,
    private val ocrEngine: PassportOcrEngine = TesseractOcrEngine(context.applicationContext),
    private val visionSettingsStore: VisionSettingsStore = VisionSettingsStore(context.applicationContext),
    private val openVisionService: OpenVisionService = OpenVisionService()
) {

    private val appContext: Context = context.applicationContext

    suspend fun scanPassportPhoto(imageUri: Uri): Result<ParsedTierpassResult> = withContext(Dispatchers.IO) {
        val ocrBitmap = try {
            ImageProcessingUtils.decodeSampledOrientedBitmapOrThrow(
                context = appContext,
                uri = imageUri,
                maxDimensionPx = OCR_MAX_DIMENSION_PX
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: OutOfMemoryError) {
            return@withContext Result.failure(
                IllegalStateException("Das Tierpass-Foto ist zu groß für den Arbeitsspeicher. Bitte wähle ein kleineres Foto.", e)
            )
        } catch (err: Exception) {
            return@withContext Result.failure(
                IllegalArgumentException(err.message ?: "Das Tierpass-Foto konnte nicht geladen werden.")
            )
        }

        val ocrResult = try {
            ocrEngine.recognizeText(ocrBitmap)
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            ocrBitmap.recycle()
        }
        val ocrText = ocrResult.getOrDefault("")

        val localParsed = TierpassParser.parseOcrText(ocrText)
        val remoteConfig = visionSettingsStore.loadConfig()

        if (!remoteConfig.isReadyForRemoteAnalysis) {
            return@withContext if (ocrText.isBlank()) {
                val hint = ocrResult.exceptionOrNull()?.message?.let { "$it " }.orEmpty()
                Result.success(
                    localParsed.copy(
                        warningMessage = "${hint}Es konnte kaum gedruckter Text erkannt werden. Fotografiere möglichst gerade bei gutem Licht ohne Spiegelung – oder ergänze die Felder direkt unten."
                    )
                )
            } else {
                Result.success(localParsed)
            }
        }

        val apiKey = visionSettingsStore.loadApiKeyFor(remoteConfig.provider)
        val visionJsonOutcome = openVisionService.analyzePetPassportRaw(
            context = appContext,
            config = remoteConfig,
            apiKey = apiKey,
            imageUri = imageUri,
            ocrTextHint = ocrText
        )

        visionJsonOutcome.fold(
            onSuccess = { rawJsonText ->
                Result.success(
                    TierpassParser.parseVisionPassportJson(
                        modelText = rawJsonText,
                        ocrFallback = localParsed,
                        providerLabel = remoteConfig.provider.labelDe
                    )
                )
            },
            onFailure = { err ->
                Result.success(
                    localParsed.copy(
                        source = TierpassScanSource.LOCAL_OCR_FALLBACK,
                        providerLabel = remoteConfig.provider.labelDe,
                        warningMessage = "${err.message ?: "Bilddienst nicht erreichbar."} Es wurde stattdessen die Offline-Texterkennung verwendet."
                    )
                )
            }
        )
    }

    companion object {
        private const val OCR_MAX_DIMENSION_PX = 1800
    }
}
