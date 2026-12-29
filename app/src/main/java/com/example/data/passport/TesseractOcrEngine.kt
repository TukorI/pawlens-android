package com.example.data.passport

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

interface PassportOcrEngine {
    suspend fun recognizeText(bitmap: Bitmap): Result<String>
}

/**
 * 100% offline, open-source Tesseract 5 OCR engine using bundled German traineddata.
 * All files stay strictly inside app-private filesDir/tessdata.
 */
class TesseractOcrEngine(
    context: Context
) : PassportOcrEngine {

    private val appContext: Context = context.applicationContext

    companion object {
        private const val TESSDATA_DIR = "tessdata"
        private const val LANGUAGE_CODE = "deu"
        private const val TRAINEDDATA_ASSET = "$TESSDATA_DIR/$LANGUAGE_CODE.traineddata"
        private val initLock = Any()
    }

    override suspend fun recognizeText(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        try {
            val dataRoot = ensureTrainedDataAvailable()
            val argbBitmap = if (bitmap.config == Bitmap.Config.ARGB_8888) {
                bitmap
            } else {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            }
            var tessApi: TessBaseAPI? = null
            try {
                tessApi = TessBaseAPI()
                val initialized = tessApi.init(dataRoot.absolutePath, LANGUAGE_CODE)
                if (!initialized) {
                    return@withContext Result.failure(
                        IllegalStateException("Offline-Texterkennung konnte nicht initialisiert werden.")
                    )
                }
                tessApi.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                tessApi.setImage(argbBitmap)
                val text = tessApi.utF8Text.orEmpty().trim()
                Result.success(text)
            } finally {
                runCatching { tessApi?.recycle() }
                if (argbBitmap !== bitmap) {
                    argbBitmap.recycle()
                }
            }
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(
                    t.message ?: "Offline-OCR konnte auf diesem Gerät nicht ausgeführt werden.",
                    t
                )
            )
        }
    }

    private fun ensureTrainedDataAvailable(): File {
        synchronized(initLock) {
            val rootDir = appContext.filesDir
            val tessDir = File(rootDir, TESSDATA_DIR)
            if (!tessDir.exists()) {
                tessDir.mkdirs()
            }
            val targetFile = File(tessDir, "$LANGUAGE_CODE.traineddata")
            if (targetFile.exists() && targetFile.length() > 100_000L) {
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
                if (targetFile.exists()) targetFile.delete()
                check(tmpFile.renameTo(targetFile)) {
                    "Sprachmodell für Offline-OCR konnte nicht gespeichert werden."
                }
                return rootDir
            } finally {
                if (tmpFile.exists()) tmpFile.delete()
            }
        }
    }
}
