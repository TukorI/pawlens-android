package com.example.data.passport

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Android image preprocessing tailored for photographed German/EU pet passports
 * and glossy vaccination stickers before passing bitmaps into Tesseract OCR.
 *
 * Keeps memory footprint bounded and requires no native OpenCV dependency.
 */
object OcrImagePreprocessor {

    private const val MAX_OCR_EDGE_PX = 1800

    /**
     * Converts to grayscale and applies robust percentile contrast stretching (2%–98%)
     * so faint ink, yellow passport paper, and soft shadows become crisp dark-on-light text.
     */
    fun enhanceContrastGrayscale(source: Bitmap): Bitmap {
        val argbCopy = ensureArgbCopy(source)
        val working = downscaleIfNeeded(argbCopy, MAX_OCR_EDGE_PX)
        if (working !== argbCopy && argbCopy !== source && !argbCopy.isRecycled) {
            argbCopy.recycle()
        }
        val width = working.width
        val height = working.height
        val total = width * height
        if (total <= 0) return working

        val pixels = IntArray(total)
        working.getPixels(pixels, 0, width, 0, 0, width, height)

        val luma = IntArray(total)
        val histogram = IntArray(256)
        for (i in 0 until total) {
            val c = pixels[i]
            val y = (77 * Color.red(c) + 150 * Color.green(c) + 29 * Color.blue(c)) shr 8
            luma[i] = y
            histogram[y]++
        }

        val lowCountTarget = (total * 0.02).toInt()
        val highCountTarget = (total * 0.98).toInt()
        var cumulative = 0
        var low = 0
        var high = 255
        var foundLow = false
        for (v in 0..255) {
            cumulative += histogram[v]
            if (!foundLow && cumulative >= lowCountTarget) {
                low = v
                foundLow = true
            }
            if (cumulative >= highCountTarget) {
                high = v
                break
            }
        }

        val range = max(1, high - low)
        val lut = IntArray(256) { v ->
            val stretched = if (range < 20) {
                // Uniform or near-uniform image: leave unchanged to avoid amplifying noise.
                v
            } else {
                (((v - low) * 255) / range).coerceIn(0, 255)
            }
            Color.argb(255, stretched, stretched, stretched)
        }

        for (i in 0 until total) {
            pixels[i] = lut[luma[i]]
        }

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, width, 0, 0, width, height)
        if (working !== source) working.recycle()
        return out
    }

    /**
     * Applies fast integral-image adaptive thresholding (Bradley-Roth variant) on a grayscale
     * bitmap. Works reliably even with strong shadows across glossy vaccination stickers.
     */
    fun adaptiveBinarize(grayscaleSource: Bitmap, sensitivity: Double = 0.14): Bitmap {
        val width = grayscaleSource.width
        val height = grayscaleSource.height
        val total = width * height
        if (total <= 0) return ensureArgbCopy(grayscaleSource)

        val pixels = IntArray(total)
        grayscaleSource.getPixels(pixels, 0, width, 0, 0, width, height)

        val gray = IntArray(total)
        for (i in 0 until total) {
            val c = pixels[i]
            gray[i] = (77 * Color.red(c) + 150 * Color.green(c) + 29 * Color.blue(c)) shr 8
        }

        // Handle tiny or completely flat images cleanly.
        var minG = 255
        var maxG = 0
        for (v in gray) {
            if (v < minG) minG = v
            if (v > maxG) maxG = v
        }
        if (width < 4 || height < 4 || maxG - minG < 18) {
            val flat = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val threshold = (minG + maxG) / 2
            for (i in 0 until total) {
                val bw = if (gray[i] < threshold) 0 else 255
                pixels[i] = Color.argb(255, bw, bw, bw)
            }
            flat.setPixels(pixels, 0, width, 0, 0, width, height)
            return flat
        }

        // Integral image with Long sums to prevent overflow on large photos.
        val stride = width + 1
        val integral = LongArray((height + 1) * stride)
        for (y in 0 until height) {
            var rowSum = 0L
            val rowOffset = y * width
            val curIntOffset = (y + 1) * stride
            val prevIntOffset = y * stride
            for (x in 0 until width) {
                rowSum += gray[rowOffset + x]
                integral[curIntOffset + x + 1] = integral[prevIntOffset + x + 1] + rowSum
            }
        }

        val radius = (min(width, height) / 24).coerceIn(8, 36)
        val factor = (1.0 - sensitivity).coerceIn(0.65, 0.95)
        val black = Color.argb(255, 0, 0, 0)
        val white = Color.argb(255, 255, 255, 255)

        for (y in 0 until height) {
            val y1 = max(0, y - radius)
            val y2 = min(height - 1, y + radius)
            val rowOffset = y * width
            val intY1 = y1 * stride
            val intY2 = (y2 + 1) * stride
            for (x in 0 until width) {
                val x1 = max(0, x - radius)
                val x2 = min(width - 1, x + radius)
                val count = (x2 - x1 + 1) * (y2 - y1 + 1)
                val sum = integral[intY2 + x2 + 1] -
                    integral[intY1 + x2 + 1] -
                    integral[intY2 + x1] +
                    integral[intY1 + x1]
                val value = gray[rowOffset + x]
                pixels[rowOffset + x] = if (value * count <= sum * factor) black else white
            }
        }

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, width, 0, 0, width, height)
        return out
    }

    private fun ensureArgbCopy(source: Bitmap): Bitmap {
        return if (source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: source
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxEdge) return bitmap
        val scale = maxEdge.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
