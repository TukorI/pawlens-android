package com.example.data.privacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Stores optional pet avatar photos privately inside app-internal storage,
 * keyed by Room profile ID so no schema migration or broad gallery permission is needed.
 */
class PetPhotoStore(private val context: Context) {

    private val photoDir: File
        get() = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    private fun fileFor(petId: Long): File = File(photoDir, "pet_$petId.jpg")

    fun hasPhoto(petId: Long): Boolean = petId > 0L && fileFor(petId).exists()

    fun getPhotoFile(petId: Long): File? {
        if (petId <= 0L) return null
        val file = fileFor(petId)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun savePhoto(petId: Long, sourceUri: Uri): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(petId > 0L) { "Ungültige Tierprofil-ID." }
            val bitmap = ImageProcessingUtils.decodeSampledOrientedBitmapOrThrow(
                context = context,
                uri = sourceUri,
                maxDimensionPx = MAX_DIMENSION_PX
            )
            try {
                ImageProcessingUtils.saveBitmapAsJpegAtomically(
                    bitmap = bitmap,
                    targetFile = fileFor(petId),
                    tempFile = File(photoDir, "pet_${petId}.tmp"),
                    quality = JPEG_QUALITY,
                    errorMessage = "Das Foto konnte nicht gespeichert werden."
                )
            } finally {
                bitmap.recycle()
            }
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
