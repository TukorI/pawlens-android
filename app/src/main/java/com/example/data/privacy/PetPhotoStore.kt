package com.example.data.privacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Stores optional pet avatar photos privately inside app-internal storage,
 * keyed by Room profile ID so no schema migration or broad gallery permission is needed.
 */
class PetPhotoStore(private val context: Context) {

    private fun ensurePhotoDir(): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("Der Speicherordner für Tierfotos konnte nicht erstellt werden.")
        }
        return dir
    }

    private fun fileFor(petId: Long): File = File(File(context.filesDir, DIR_NAME), "pet_$petId.jpg")

    fun hasPhoto(petId: Long): Boolean = petId > 0L && fileFor(petId).exists()

    fun getPhotoFile(petId: Long): File? {
        if (petId <= 0L) return null
        val file = fileFor(petId)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun savePhoto(petId: Long, sourceUri: Uri): Result<File> = withContext(Dispatchers.IO) {
        try {
            require(petId > 0L) { "Ungültige Tierprofil-ID." }
            val dir = ensurePhotoDir()
            val targetFile = File(dir, "pet_$petId.jpg")
            val saved = ImageProcessingUtils.normalizeImageToJpegFile(
                context = context,
                sourceUri = sourceUri,
                targetFile = targetFile,
                maxDimensionPx = MAX_DIMENSION_PX,
                quality = JPEG_QUALITY,
                errorMessage = "Das Tierfoto konnte nicht gespeichert werden."
            )
            Result.success(saved)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: OutOfMemoryError) {
            Result.failure(IllegalStateException("Das ausgewählte Foto ist zu groß für den Arbeitsspeicher.", e))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.message?.takeIf { it.isNotBlank() } ?: "Das Tierfoto konnte nicht geladen oder gespeichert werden.",
                    e
                )
            )
        }
    }

    fun savePhotoBytes(petId: Long, imageBytes: ByteArray): Result<File> {
        return try {
            require(petId > 0L) { "Ungültige Tierprofil-ID." }
            val dir = ensurePhotoDir()
            val targetFile = File(dir, "pet_$petId.jpg")
            val tempFile = File(dir, "pet_$petId.jpg.tmp")
            val bitmap = ImageProcessingUtils.decodeBytesOrientedBitmapOrThrow(imageBytes, MAX_DIMENSION_PX)
            val saved = try {
                ImageProcessingUtils.saveBitmapAsJpegAtomically(
                    bitmap = bitmap,
                    targetFile = targetFile,
                    tempFile = tempFile,
                    quality = JPEG_QUALITY,
                    errorMessage = "Das Tierfoto konnte nicht wiederhergestellt werden."
                )
            } finally {
                bitmap.recycle()
            }
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadBitmap(petId: Long): Bitmap? = withContext(Dispatchers.IO) {
        val file = getPhotoFile(petId) ?: return@withContext null
        runCatching {
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }

    fun deletePhoto(petId: Long) {
        if (petId <= 0L) return
        val file = fileFor(petId)
        if (file.exists()) {
            file.delete()
        }
    }

    fun clearAll() {
        val dir = File(context.filesDir, DIR_NAME)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }

    companion object {
        private const val DIR_NAME = "pet_photos"
        private const val MAX_DIMENSION_PX = 1024
        private const val JPEG_QUALITY = 86
    }
}
