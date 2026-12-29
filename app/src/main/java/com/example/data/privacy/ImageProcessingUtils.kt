package com.example.data.privacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Shared image decoding, EXIF orientation, downscaling, and atomic JPEG persistence helpers
 * used across local photo stores, scanner previews, and optional vision uploads.
 */
object ImageProcessingUtils {

    fun readExifOrientation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    fun decodeSampledOrientedBitmapOrThrow(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int
    ): Bitmap {
        val exifOrientation = readExifOrientation(context, uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: throw IllegalArgumentException("Das ausgewählte Foto konnte nicht geöffnet werden.")

        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Die ausgewählte Datei ist kein gültiges Bild."
        }

        var sampleSize = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sampleSize > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(
                input,
                null,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        } ?: throw IllegalArgumentException("Das ausgewählte Foto konnte nicht geladen werden.")

        val transformed = scaleAndOrientBitmap(decoded, maxDimensionPx, exifOrientation)
        if (transformed !== decoded) {
            decoded.recycle()
        }
        return transformed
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
        try {
            FileOutputStream(tempFile).use { out ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) { errorMessage }
                out.flush()
            }
            if (targetFile.exists()) targetFile.delete()
            check(tempFile.renameTo(targetFile)) { errorMessage }
            return targetFile
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    fun encodeBitmapAsJpegBase64(bitmap: Bitmap, quality: Int): String {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
}
