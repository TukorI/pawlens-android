package com.example.data.privacy

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class HeroBannerMode(val storageKey: String) {
    /**
     * Automatically adapts to the active pet profile's photo, or switches smoothly
     * between Dog & Cat, Dog, and Cat photos based on current selection.
     */
    DYNAMIC("DYNAMIC"),
    DOG_AND_CAT("DOG_AND_CAT"),
    DOG("DOG"),
    CAT("CAT"),
    CUSTOM_PHOTO("CUSTOM_PHOTO");

    companion object {
        fun fromKey(key: String?): HeroBannerMode =
            entries.firstOrNull { it.storageKey == key } ?: DYNAMIC
    }
}

/**
 * Persists the user's preferred hero banner mode and optional custom gallery photo
 * privately inside app-internal storage (no broad storage permission required).
 */
class HeroBannerStore(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun ensureHeroDir(): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists() && !dir.mkdirs()) {
            val german = AppLanguageStore.isGerman(context)
            throw IOException(
                if (german) "Der Speicherordner für das Titelbild konnte nicht erstellt werden."
                else "Could not create storage folder for the hero banner."
            )
        }
        return dir
    }

    private fun customPhotoFile(): File = File(File(context.filesDir, DIR_NAME), CUSTOM_FILE_NAME)

    var mode: HeroBannerMode
        get() = HeroBannerMode.fromKey(prefs.getString(KEY_MODE, HeroBannerMode.DYNAMIC.storageKey))
        set(value) {
            prefs.edit().putString(KEY_MODE, value.storageKey).apply()
        }

    fun hasCustomPhoto(): Boolean = getCustomPhotoFile() != null

    fun getCustomPhotoFile(): File? {
        val file = customPhotoFile()
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun saveCustomPhoto(sourceUri: Uri): Result<File> = withContext(Dispatchers.IO) {
        val german = AppLanguageStore.isGerman(context)
        try {
            val dir = ensureHeroDir()
            val targetFile = File(dir, CUSTOM_FILE_NAME)
            val saved = ImageProcessingUtils.normalizeImageToJpegFile(
                context = context,
                sourceUri = sourceUri,
                targetFile = targetFile,
                maxDimensionPx = MAX_DIMENSION_PX,
                quality = JPEG_QUALITY,
                errorMessage = if (german) "Das Titelbild konnte nicht gespeichert werden."
                else "The hero banner image could not be saved."
            )
            mode = HeroBannerMode.CUSTOM_PHOTO
            Result.success(saved)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: OutOfMemoryError) {
            Result.failure(
                IllegalStateException(
                    if (german) "Das ausgewählte Foto ist zu groß für den Arbeitsspeicher."
                    else "The selected photo is too large for memory.",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.message?.takeIf { it.isNotBlank() } ?: if (german) {
                        "Das Titelbild konnte nicht geladen oder gespeichert werden."
                    } else {
                        "The hero banner image could not be loaded or saved."
                    },
                    e
                )
            )
        }
    }

    fun saveCustomPhotoBytes(imageBytes: ByteArray): Result<File> {
        return try {
            val dir = ensureHeroDir()
            val targetFile = File(dir, CUSTOM_FILE_NAME)
            val tempFile = File(dir, "$CUSTOM_FILE_NAME.tmp")
            val bitmap = ImageProcessingUtils.decodeBytesOrientedBitmapOrThrow(imageBytes, MAX_DIMENSION_PX)
            val saved = try {
                ImageProcessingUtils.saveBitmapAsJpegAtomically(
                    bitmap = bitmap,
                    targetFile = targetFile,
                    tempFile = tempFile,
                    quality = JPEG_QUALITY,
                    errorMessage = if (AppLanguageStore.isGerman(context)) {
                        "Das Titelbild konnte nicht wiederhergestellt werden."
                    } else {
                        "The hero banner image could not be restored."
                    }
                )
            } finally {
                bitmap.recycle()
            }
            mode = HeroBannerMode.CUSTOM_PHOTO
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteCustomPhoto() {
        val file = customPhotoFile()
        if (file.exists()) {
            file.delete()
        }
        if (mode == HeroBannerMode.CUSTOM_PHOTO) {
            mode = HeroBannerMode.DYNAMIC
        }
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        val dir = File(context.filesDir, DIR_NAME)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }

    companion object {
        private const val PREFS_NAME = "pawlens_hero_banner"
        private const val KEY_MODE = "hero_banner_mode"
        private const val DIR_NAME = "hero_banner"
        private const val CUSTOM_FILE_NAME = "hero_custom.jpg"
        private const val MAX_DIMENSION_PX = 1440
        private const val JPEG_QUALITY = 86
    }
}
