package com.example.data.passport

import android.graphics.Bitmap
import android.graphics.Matrix
import kotlin.math.roundToInt

/**
 * Pure normalized crop rectangle in [0f..1f] coordinates relative to the (already rotated) image.
 */
data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val isFullImage: Boolean
        get() = left <= 0.005f && top <= 0.005f && right >= 0.995f && bottom >= 0.995f

    val widthFraction: Float get() = (right - left).coerceAtLeast(MIN_SIDE_FRACTION)
    val heightFraction: Float get() = (bottom - top).coerceAtLeast(MIN_SIDE_FRACTION)

    fun sanitized(): NormalizedCropRect {
        val safeLeft = left.coerceIn(0f, 1f - MIN_SIDE_FRACTION)
        val safeTop = top.coerceIn(0f, 1f - MIN_SIDE_FRACTION)
        val safeRight = right.coerceIn(safeLeft + MIN_SIDE_FRACTION, 1f)
        val safeBottom = bottom.coerceIn(safeTop + MIN_SIDE_FRACTION, 1f)
        return NormalizedCropRect(safeLeft, safeTop, safeRight, safeBottom)
    }

    /**
     * Converts this normalized crop rectangle into clamped pixel bounds for an image of size (width x height).
     */
    fun toPixelBounds(imageWidth: Int, imageHeight: Int): IntArray {
        val safeW = imageWidth.coerceAtLeast(1)
        val safeH = imageHeight.coerceAtLeast(1)
        val rect = sanitized()
        val x = (rect.left * safeW).roundToInt().coerceIn(0, safeW - 1)
        val y = (rect.top * safeH).roundToInt().coerceIn(0, safeH - 1)
        val r = (rect.right * safeW).roundToInt().coerceIn(x + 1, safeW)
        val b = (rect.bottom * safeH).roundToInt().coerceIn(y + 1, safeH)
        return intArrayOf(x, y, r - x, b - y)
    }

    companion object {
        const val MIN_SIDE_FRACTION = 0.12f
        val FULL = NormalizedCropRect(0f, 0f, 1f, 1f)
    }
}

object TierpassCropHelper {

    fun normalizeRotationDegrees(rawDegrees: Int): Int {
        val mod = rawDegrees % 360
        return if (mod < 0) mod + 360 else mod
    }

    fun rotateAndCrop(
        source: Bitmap,
        rotationDegrees: Int,
        cropRect: NormalizedCropRect
    ): Bitmap {
        val normalizedDeg = normalizeRotationDegrees(rotationDegrees)
        val rotated = if (normalizedDeg == 0) {
            source
        } else {
            val matrix = Matrix().apply { postRotate(normalizedDeg.toFloat()) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        }

        val safeCrop = cropRect.sanitized()
        if (safeCrop.isFullImage) {
            return rotated
        }

        val bounds = safeCrop.toPixelBounds(rotated.width, rotated.height)
        val cropped = Bitmap.createBitmap(rotated, bounds[0], bounds[1], bounds[2], bounds[3])
        if (rotated !== source && rotated !== cropped) {
            rotated.recycle()
        }
        return cropped
    }
}
