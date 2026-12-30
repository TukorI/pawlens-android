package com.example.data.passport

import android.content.Context
import android.net.Uri
import com.example.data.ai.VisionSettingsStore
import com.example.data.network.OpenVisionService
import com.example.data.privacy.AppLanguageStore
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

    suspend fun scanPassportPhoto(
        imageUri: Uri,
        rotationDegrees: Int = 0,
        cropRect: NormalizedCropRect = NormalizedCropRect.FULL,
        isGerman: Boolean = AppLanguageStore.isGerman(appContext)
    ): Result<ParsedTierpassResult> = withContext(Dispatchers.IO) {
        val rawBitmap = try {
            ImageProcessingUtils.decodeSampledOrientedBitmapOrThrow(
                context = appContext,
                uri = imageUri,
                maxDimensionPx = OCR_MAX_DIMENSION_PX
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: OutOfMemoryError) {
            return@withContext Result.failure(
                IllegalStateException(
                    if (isGerman) "Das Tierpass-Foto ist zu groß für den Arbeitsspeicher. Bitte wähle ein kleineres Foto."
                    else "The passport photo is too large for available memory. Please choose a smaller photo.",
                    e
                )
            )
        } catch (err: Exception) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    err.message ?: if (isGerman) {
                        "Das Tierpass-Foto konnte nicht geladen werden."
                    } else {
                        "Could not load the passport photo."
                    }
                )
            )
        }

        val normalizedDeg = TierpassCropHelper.normalizeRotationDegrees(rotationDegrees)
        val safeCrop = cropRect.sanitized()
        val hasTransform = normalizedDeg != 0 || !safeCrop.isFullImage

        val ocrBitmap = try {
            if (hasTransform) {
                TierpassCropHelper.rotateAndCrop(rawBitmap, normalizedDeg, safeCrop)
            } else {
                rawBitmap
            }
        } catch (e: OutOfMemoryError) {
            if (!rawBitmap.isRecycled) rawBitmap.recycle()
            return@withContext Result.failure(
                IllegalStateException(
                    if (isGerman) "Der Bildausschnitt konnte wegen Speichermangel nicht erstellt werden."
                    else "Could not create the cropped image due to low memory.",
                    e
                )
            )
        } catch (err: Exception) {
            if (!rawBitmap.isRecycled) rawBitmap.recycle()
            return@withContext Result.failure(
                IllegalArgumentException(
                    if (isGerman) "Der Bildausschnitt konnte nicht verarbeitet werden."
                    else "Could not process the cropped image area.",
                    err
                )
            )
        }
        if (ocrBitmap !== rawBitmap && !rawBitmap.isRecycled) {
            rawBitmap.recycle()
        }

        val ocrResult = try {
            ocrEngine.recognizeText(ocrBitmap)
        } catch (ce: CancellationException) {
            if (!ocrBitmap.isRecycled) ocrBitmap.recycle()
            throw ce
        }

        val ocrText = ocrResult.getOrDefault("")
        val localParsed = TierpassParser.parseOcrText(ocrText, isGerman = isGerman)
        val remoteConfig = visionSettingsStore.loadConfig()

        if (!remoteConfig.isReadyForRemoteAnalysis) {
            ocrBitmap.recycle()
            return@withContext if (ocrText.isBlank()) {
                val hint = ocrResult.exceptionOrNull()?.message?.let { "$it " }.orEmpty()
                Result.success(
                    localParsed.copy(
                        warningMessage = if (isGerman) {
                            "${hint}Es konnte kaum gedruckter Text erkannt werden. Drehe oder beschneide den Bereich möglichst eng auf Text bzw. Impfaufkleber – oder ergänze die Felder direkt unten."
                        } else {
                            "${hint}Hardly any printed text could be recognized (Tesseract offline OCR). Rotate or crop tightly around printed text or vaccine stickers — or fill in the fields below."
                        }
                    )
                )
            } else {
                Result.success(localParsed)
            }
        }

        var tempTransformedFile: java.io.File? = null
        val visionUri = try {
            if (hasTransform) {
                val cacheDir = appContext.cacheDir
                val target = java.io.File.createTempFile("tierpass_crop_", ".jpg", cacheDir)
                tempTransformedFile = target
                val temp = java.io.File(cacheDir, "${target.name}.tmp")
                ImageProcessingUtils.saveBitmapAsJpegAtomically(
                    bitmap = ocrBitmap,
                    targetFile = target,
                    tempFile = temp,
                    quality = 90,
                    errorMessage = if (isGerman) {
                        "Der zugeschnittene Bereich konnte nicht für Vision gespeichert werden."
                    } else {
                        "Could not save the cropped area for vision analysis."
                    }
                )
                Uri.fromFile(target)
            } else {
                imageUri
            }
        } catch (ce: CancellationException) {
            tempTransformedFile?.delete()
            tempTransformedFile = null
            throw ce
        } catch (_: Exception) {
            tempTransformedFile?.delete()
            tempTransformedFile = null
            imageUri
        } finally {
            ocrBitmap.recycle()
        }

        val apiKey = visionSettingsStore.loadApiKeyFor(remoteConfig.provider)
        val visionJsonOutcome = try {
            openVisionService.analyzePetPassportRaw(
                context = appContext,
                config = remoteConfig,
                apiKey = apiKey,
                imageUri = visionUri,
                ocrTextHint = ocrText,
                isGerman = isGerman
            )
        } finally {
            tempTransformedFile?.delete()
        }

        val providerLabel = remoteConfig.provider.label(isGerman)
        visionJsonOutcome.fold(
            onSuccess = { rawJsonText ->
                Result.success(
                    TierpassParser.parseVisionPassportJson(
                        modelText = rawJsonText,
                        ocrFallback = localParsed,
                        providerLabel = providerLabel,
                        isGerman = isGerman
                    )
                )
            },
            onFailure = { err ->
                Result.success(
                    localParsed.copy(
                        source = TierpassScanSource.LOCAL_OCR_FALLBACK,
                        providerLabel = providerLabel,
                        warningMessage = if (isGerman) {
                            "${err.message ?: "Bilddienst nicht erreichbar."} Es wurde stattdessen die Offline-Texterkennung verwendet."
                        } else {
                            "${err.message ?: "Vision service unreachable."} Offline OCR was used instead."
                        }
                    )
                )
            }
        )
    }

    companion object {
        private const val OCR_MAX_DIMENSION_PX = 1800
    }
}
