package com.example.data.passport

import android.content.Context
import android.graphics.Bitmap
import com.example.BuildConfig
import com.example.data.privacy.AppLanguageStore
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.coroutineContext

interface PassportOcrEngine {
    suspend fun recognizeText(bitmap: Bitmap): Result<String>
}

/**
 * 100% offline, open-source Tesseract 5 OCR engine using bundled German traineddata.
 * Uses contrast preprocessing, adaptive binarization, DPI hints, and multi-pass PSM selection
 * to handle photographed EU pet passports and glossy vaccination stickers reliably.
 */
class TesseractOcrEngine(
    context: Context
) : PassportOcrEngine {

    private val appContext: Context = context.applicationContext

    companion object {
        private const val TESSDATA_DIR = "tessdata"
        private const val LANGUAGE_CODE = "deu"
        private const val TRAINEDDATA_ASSET = "$TESSDATA_DIR/$LANGUAGE_CODE.traineddata"
        private const val MIN_VALID_TRAINEDDATA_BYTES = 100_000L
        private const val GOOD_TEXT_MIN_CHARS = 45
        private const val GOOD_CONFIDENCE_THRESHOLD = 62
        private val initLock = Any()

        internal fun scoreOcrCandidate(text: String, meanConfidence: Int): Int {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return 0
            val alphaNumCount = trimmed.count { it.isLetterOrDigit() }
            val lower = trimmed.lowercase()
            val domainBonus = listOf(
                "impf", "tollwut", "chip", "transponder", "rasse", "name",
                "geburt", "hund", "katze", "gültig", "datum", "shppi", "nobivac",
                "eurican", "versican", "rcp", "felv", "wurm"
            ).count { lower.contains(it) } * 18
            return (meanConfidence.coerceIn(0, 100) * 2) + alphaNumCount.coerceAtMost(240) + domainBonus
        }
    }

    override suspend fun recognizeText(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        var contrastBitmap: Bitmap? = null
        var binaryBitmap: Bitmap? = null
        var tessApi: TessBaseAPI? = null
        try {
            val dataRoot = ensureTrainedDataAvailable()
            contrastBitmap = OcrImagePreprocessor.enhanceContrastGrayscale(bitmap)
            coroutineContext.ensureActive()

            tessApi = TessBaseAPI()
            val initialized = tessApi.init(dataRoot.absolutePath, LANGUAGE_CODE)
            if (!initialized) {
                val german = AppLanguageStore.isGerman(appContext)
                return@withContext Result.failure(
                    IllegalStateException(
                        if (german) "Offline-Texterkennung konnte nicht initialisiert werden."
                        else "Offline text recognition could not be initialized."
                    )
                )
            }
            tessApi.setVariable("user_defined_dpi", "300")
            tessApi.setVariable("preserve_interword_spaces", "1")

            var bestText = ""
            var bestScore = 0
            var bestConfidence = 0

            fun runPass(target: Bitmap, psm: Int) {
                tessApi.clear()
                tessApi.pageSegMode = psm
                tessApi.setImage(target)
                val text = tessApi.utF8Text.orEmpty().trim()
                val confidence = runCatching { tessApi.meanConfidence() }.getOrDefault(0)
                val score = scoreOcrCandidate(text, confidence)
                if (score > bestScore) {
                    bestScore = score
                    bestText = text
                    bestConfidence = confidence
                }
            }

            // Pass 1: Contrast-enhanced grayscale with automatic segmentation.
            runPass(contrastBitmap, TessBaseAPI.PageSegMode.PSM_AUTO)
            coroutineContext.ensureActive()

            val needsMorePasses = bestText.length < GOOD_TEXT_MIN_CHARS || bestConfidence < GOOD_CONFIDENCE_THRESHOLD
            if (needsMorePasses) {
                // Pass 2: Adaptive binarization + sparse text mode (ideal for passport stickers & tables).
                binaryBitmap = OcrImagePreprocessor.adaptiveBinarize(contrastBitmap)
                runPass(binaryBitmap, TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
                coroutineContext.ensureActive()
            }

            if (bestText.length < GOOD_TEXT_MIN_CHARS || bestConfidence < 50) {
                // Pass 3: Single uniform block fallback on contrast-enhanced grayscale.
                runPass(contrastBitmap, TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK)
            }

            Result.success(bestText)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: OutOfMemoryError) {
            val german = AppLanguageStore.isGerman(appContext)
            Result.failure(
                IllegalStateException(
                    if (german) "Das Foto war für die Texterkennung zu groß. Bitte wähle ein kleineres Bild oder eine nähere Aufnahme."
                    else "The photo was too large for text recognition. Please choose a smaller image or closer shot.",
                    e
                )
            )
        } catch (t: Throwable) {
            val german = AppLanguageStore.isGerman(appContext)
            Result.failure(
                IllegalStateException(
                    if (german) "Die Offline-Texterkennung konnte auf diesem Gerät nicht abgeschlossen werden."
                    else "Offline text recognition could not be completed on this device.",
                    t
                )
            )
        } finally {
            runCatching { tessApi?.recycle() }
            if (binaryBitmap != null && binaryBitmap !== bitmap) {
                binaryBitmap.recycle()
            }
            if (contrastBitmap != null && contrastBitmap !== bitmap) {
                contrastBitmap.recycle()
            }
        }
    }

    private fun ensureTrainedDataAvailable(): File {
        synchronized(initLock) {
            val rootDir = appContext.filesDir
            val tessDir = File(rootDir, TESSDATA_DIR)
            if (!tessDir.exists()) {
                val german = AppLanguageStore.isGerman(appContext)
                check(tessDir.mkdirs()) {
                    if (german) "Sprachordner für Offline-Texterkennung konnte nicht erstellt werden."
                    else "Could not create language folder for offline text recognition."
                }
            }
            val targetFile = File(tessDir, "$LANGUAGE_CODE.traineddata")
            val versionFile = File(tessDir, "$LANGUAGE_CODE.traineddata.version")
            val currentVersion = BuildConfig.VERSION_CODE.toString()
            val expectedAssetSize = readAssetLengthOrNull()

            val upToDate = when {
                expectedAssetSize != null && expectedAssetSize > 0L ->
                    targetFile.exists() && targetFile.length() == expectedAssetSize
                else ->
                    targetFile.exists() &&
                        targetFile.length() > MIN_VALID_TRAINEDDATA_BYTES &&
                        runCatching { versionFile.readText().trim() == currentVersion }.getOrDefault(false)
            }
            if (upToDate) {
                return rootDir
            }

            val tmpFile = File(tessDir, "$LANGUAGE_CODE.traineddata.tmp")
            try {
                appContext.assets.open(TRAINEDDATA_ASSET).use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
                val german = AppLanguageStore.isGerman(appContext)
                check(tmpFile.exists() && tmpFile.length() > MIN_VALID_TRAINEDDATA_BYTES) {
                    if (german) "Sprachmodell für Offline-Texterkennung ist unvollständig."
                    else "Offline text recognition language model is incomplete."
                }
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.copyTo(targetFile, overwrite = true)
                    tmpFile.delete()
                }
                runCatching { versionFile.writeText(currentVersion) }
                return rootDir
            } finally {
                if (tmpFile.exists()) tmpFile.delete()
            }
        }
    }

    private fun readAssetLengthOrNull(): Long? {
        return runCatching {
            appContext.assets.openFd(TRAINEDDATA_ASSET).use { fd ->
                fd.length.takeIf { it > 0L }
            }
        }.getOrNull()
    }
}
