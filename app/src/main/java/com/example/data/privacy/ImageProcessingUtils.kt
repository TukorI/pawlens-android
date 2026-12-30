package com.example.data.privacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

/**
 * Shared image decoding, EXIF orientation, downscaling, and atomic JPEG persistence helpers
 * used across local photo stores, scanner previews, OCR, and optional vision uploads.
 *
 * Reads Photo Picker / content URIs exactly once into a bounded temporary cache file so
 * ephemeral or single-use content streams never fail on reopen.
 */
object ImageProcessingUtils {

    private const val MAX_SOURCE_BYTES = 25L * 1024L * 1024L
    private const val MAX_OOM_SAMPLE_SIZE = 64

    fun readExifOrientation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                readExifOrientation(input)
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun readExifOrientation(input: java.io.InputStream): Int {
        return runCatching {
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun readExifOrientation(file: File): Int {
        return runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    fun decodeSampledOrientedBitmapOrThrow(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int
    ): Bitmap {
        val safeMaxDim = maxDimensionPx.coerceAtLeast(64)

        // Direct file URIs don't need copying to cache.
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            val directFile = File(uri.path.orEmpty())
            if (directFile.exists() && directFile.length() > 0L) {
                return decodeFromFileOrThrow(directFile, safeMaxDim)
            }
        }

        // Copy content URI stream ONCE to a bounded temporary cache file.
        val tempSource = copyUriToBoundedTempFile(context, uri)
        return try {
            decodeFromFileOrThrow(tempSource, safeMaxDim)
        } finally {
            tempSource.delete()
        }
    }

    private fun copyUriToBoundedTempFile(context: Context, uri: Uri): File {
        val cacheDir = context.cacheDir ?: throw IOException("Kein lokaler Zwischenspeicher verfügbar.")
        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
            throw IOException("Zwischenspeicher konnte nicht erstellt werden.")
        }
        val tempFile = File.createTempFile("pawlens_img_", ".src", cacheDir)
        var success = false
        try {
            val stream = try {
                context.contentResolver.openInputStream(uri)
            } catch (_: SecurityException) {
                throw IllegalArgumentException("Auf das ausgewählte Foto darf nicht zugegriffen werden. Bitte wähle es erneut aus.")
            } catch (_: IOException) {
                throw IllegalArgumentException("Das ausgewählte Foto konnte nicht geöffnet werden.")
            } ?: throw IllegalArgumentException("Das ausgewählte Foto konnte nicht geöffnet werden.")

            stream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var totalBytes = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > MAX_SOURCE_BYTES) {
                            throw IllegalArgumentException("Das ausgewählte Foto ist größer als 25 MB.")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                    if (totalBytes == 0L) {
                        throw IllegalArgumentException("Die ausgewählte Datei ist leer.")
                    }
                }
            }
            success = true
            return tempFile
        } finally {
            if (!success && tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun decodeFromFileOrThrow(file: File, maxDimensionPx: Int): Bitmap {
        // On API 28+, prefer ImageDecoder first: handles HEIC/HEIF/AVIF/WebP/10-bit JPEG and EXIF orientation natively.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decodedWithImageDecoder = runCatching {
                decodeWithImageDecoder(file, maxDimensionPx)
            }.getOrNull()
            if (decodedWithImageDecoder != null) {
                return ensureSoftwareArgbBitmap(decodedWithImageDecoder)
            }
        }

        // Fallback to BitmapFactory with OOM-safe sampleSize retries.
        val exifOrientation = readExifOrientation(file)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        FileInputStream(file).use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Die ausgewählte Datei ist kein unterstütztes Bildformat (z. B. JPEG, PNG oder WebP)."
        }

        var sampleSize = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sampleSize > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        var decoded: Bitmap? = null
        while (sampleSize <= MAX_OOM_SAMPLE_SIZE) {
            try {
                decoded = FileInputStream(file).use { input ->
                    BitmapFactory.decodeStream(
                        input,
                        null,
                        BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                    )
                }
                if (decoded != null) break
                sampleSize *= 2
            } catch (_: OutOfMemoryError) {
                sampleSize *= 2
            }
        }

        val validBitmap = decoded
            ?: throw IllegalArgumentException("Das ausgewählte Foto konnte nicht geladen werden (Format oder Speicherproblem).")

        val transformed = scaleAndOrientBitmap(validBitmap, maxDimensionPx, exifOrientation)
        if (transformed !== validBitmap) {
            validBitmap.recycle()
        }
        return ensureSoftwareArgbBitmap(transformed)
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(file: File, maxDimensionPx: Int): Bitmap {
        val source = ImageDecoder.createSource(file)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            val width = info.size.width
            val height = info.size.height
            val largest = maxOf(width, height)
            if (largest > maxDimensionPx) {
                val scale = maxDimensionPx.toFloat() / largest.toFloat()
                val targetW = (width * scale).toInt().coerceAtLeast(1)
                val targetH = (height * scale).toInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }

    fun decodeSampledOrientedBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int
    ): Bitmap? {
        return runCatching {
            decodeSampledOrientedBitmapOrThrow(context, uri, maxDimensionPx)
        }.getOrNull()
    }

    fun decodeBytesOrientedBitmapOrThrow(
        bytes: ByteArray,
        maxDimensionPx: Int
    ): Bitmap {
        require(bytes.isNotEmpty()) { "Die ausgewählte Datei ist leer." }
        val safeMaxDim = maxDimensionPx.coerceAtLeast(64)
        val exifOrientation = ByteArrayInputStream(bytes).use { readExifOrientation(it) }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Die ausgewählte Datei ist kein unterstütztes Bildformat."
        }
        var sampleSize = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sampleSize > safeMaxDim * 2) {
            sampleSize *= 2
        }
        var decoded: Bitmap? = null
        while (sampleSize <= MAX_OOM_SAMPLE_SIZE) {
            try {
                decoded = BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                )
                if (decoded != null) break
                sampleSize *= 2
            } catch (_: OutOfMemoryError) {
                sampleSize *= 2
            }
        }
        val validBitmap = decoded
            ?: throw IllegalArgumentException("Das ausgewählte Foto konnte nicht geladen werden.")
        val transformed = scaleAndOrientBitmap(validBitmap, safeMaxDim, exifOrientation)
        if (transformed !== validBitmap) {
            validBitmap.recycle()
        }
        return ensureSoftwareArgbBitmap(transformed)
    }

    private fun ensureSoftwareArgbBitmap(bitmap: Bitmap): Bitmap {
        val needsCopy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            bitmap.config == Bitmap.Config.HARDWARE || bitmap.config != Bitmap.Config.ARGB_8888
        } else {
            bitmap.config != Bitmap.Config.ARGB_8888
        }
        if (!needsCopy) return bitmap
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
            ?: throw IllegalArgumentException("Das ausgewählte Foto konnte nicht für die Anzeige vorbereitet werden.")
        if (copy !== bitmap) {
            bitmap.recycle()
        }
        return copy
    }

    fun scaleAndOrientBitmap(bitmap: Bitmap, maxEdge: Int, exifOrientation: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        val ratio = if (largest > maxEdge) maxEdge.toFloat() / largest.toFloat() else 1f
        val matrix = Matrix().apply {
            if (ratio < 1f) {
                postScale(ratio, ratio)
            }
            when (exifOrientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    postRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    postRotate(270f)
                    postScale(-1f, 1f)
                }
            }
        }
        if (matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun saveBitmapAsJpegAtomically(
        bitmap: Bitmap,
        targetFile: File,
        tempFile: File,
        quality: Int,
        errorMessage: String
    ): File {
        val parent = targetFile.parentFile
        if (parent != null && !parent.exists()) {
            check(parent.mkdirs()) { errorMessage }
        }
        val tempParent = tempFile.parentFile
        if (tempParent != null && !tempParent.exists()) {
            check(tempParent.mkdirs()) { errorMessage }
        }

        val softwareBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: error(errorMessage)
        } else {
            bitmap
        }

        try {
            FileOutputStream(tempFile).use { out ->
                check(softwareBitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), out)) {
                    errorMessage
                }
                out.flush()
            }
            check(tempFile.exists() && tempFile.length() > 0L) { errorMessage }

            if (tempFile.renameTo(targetFile)) {
                return targetFile
            }
            // Some filesystems refuse renameTo onto an existing target; copy & replace safely.
            try {
                tempFile.copyTo(targetFile, overwrite = true)
            } catch (_: IOException) {
                if (targetFile.exists()) targetFile.delete()
                check(tempFile.renameTo(targetFile)) { errorMessage }
            }
            check(targetFile.exists() && targetFile.length() > 0L) { errorMessage }
            return targetFile
        } finally {
            if (softwareBitmap !== bitmap) {
                softwareBitmap.recycle()
            }
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    fun normalizeImageToJpegFile(
        context: Context,
        sourceUri: Uri,
        targetFile: File,
        maxDimensionPx: Int = 1440,
        quality: Int = 86,
        errorMessage: String = "Das Foto konnte nicht gespeichert werden."
    ): File {
        val bitmap = decodeSampledOrientedBitmapOrThrow(context, sourceUri, maxDimensionPx)
        val tempFile = File(targetFile.parentFile ?: context.cacheDir, "${targetFile.name}.tmp")
        return try {
            saveBitmapAsJpegAtomically(
                bitmap = bitmap,
                targetFile = targetFile,
                tempFile = tempFile,
                quality = quality,
                errorMessage = errorMessage
            )
        } finally {
            bitmap.recycle()
        }
    }

    fun encodeBitmapAsJpegBase64(bitmap: Bitmap, quality: Int): String {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
}
