package com.example.data.food

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer

/**
 * 100% offline barcode decoder powered by ZXing (Apache-2.0, zero Play Services).
 * Accepts retail pet food package barcodes (EAN-13, EAN-8, UPC-A, UPC-E).
 */
object BarcodeDecoder {

    private val SUPPORTED_FORMATS = listOf(
        BarcodeFormat.EAN_13,
        BarcodeFormat.EAN_8,
        BarcodeFormat.UPC_A,
        BarcodeFormat.UPC_E
    )

    private val BARCODE_REGEX = Regex("^\\d{8,14}$")

    fun isValidBarcodeDigits(raw: String): Boolean {
        val cleaned = raw.trim()
        return BARCODE_REGEX.matches(cleaned)
    }

    private fun createReader(): MultiFormatReader {
        return MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to SUPPORTED_FORMATS,
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
    }

    fun decodeYPlane(
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int = 1,
        rotationDegrees: Int = 0
    ): String? {
        if (width <= 0 || height <= 0 || rowStride <= 0 || pixelStride <= 0 || yBytes.isEmpty()) return null
        val tightY = if (rowStride == width && pixelStride == 1 && yBytes.size >= width * height) {
            yBytes
        } else {
            val out = ByteArray(width * height)
            var outIdx = 0
            for (y in 0 until height) {
                val rowStart = y * rowStride
                for (x in 0 until width) {
                    val srcIdx = rowStart + x * pixelStride
                    out[outIdx++] = if (srcIdx in yBytes.indices) yBytes[srcIdx] else 0
                }
            }
            out
        }

        val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
        val (orientedY, orientedW, orientedH) = rotateTightYPlane(tightY, width, height, normalizedRotation)

        val reader = createReader()
        val cropLeft = (orientedW * 0.1f).toInt().coerceAtLeast(0)
        val cropTop = (orientedH * 0.2f).toInt().coerceAtLeast(0)
        val cropW = (orientedW * 0.8f).toInt().coerceAtLeast(1).coerceAtMost(orientedW - cropLeft)
        val cropH = (orientedH * 0.6f).toInt().coerceAtLeast(1).coerceAtMost(orientedH - cropTop)

        tryDecode(reader, PlanarYUVLuminanceSource(orientedY, orientedW, orientedH, cropLeft, cropTop, cropW, cropH, false))
            ?.let { return it }
        tryDecode(reader, PlanarYUVLuminanceSource(orientedY, orientedW, orientedH, 0, 0, orientedW, orientedH, false))
            ?.let { return it }

        // Fallback for vertically-held barcodes: rotate 90° and scan full frame once more.
        val (rotated90Y, rotW, rotH) = rotateTightYPlane(orientedY, orientedW, orientedH, 90)
        return tryDecode(reader, PlanarYUVLuminanceSource(rotated90Y, rotW, rotH, 0, 0, rotW, rotH, false))
    }

    internal fun rotateTightYPlane(
        src: ByteArray,
        width: Int,
        height: Int,
        rotationDegrees: Int
    ): Triple<ByteArray, Int, Int> {
        return when (((rotationDegrees % 360) + 360) % 360) {
            90 -> {
                val out = ByteArray(width * height)
                for (y in 0 until height) {
                    val rowOffset = y * width
                    val dstX = height - 1 - y
                    for (x in 0 until width) {
                        out[x * height + dstX] = src[rowOffset + x]
                    }
                }
                Triple(out, height, width)
            }
            180 -> {
                val out = ByteArray(width * height)
                val last = width * height - 1
                for (i in 0 until width * height) {
                    out[last - i] = src[i]
                }
                Triple(out, width, height)
            }
            270 -> {
                val out = ByteArray(width * height)
                for (y in 0 until height) {
                    val rowOffset = y * width
                    for (x in 0 until width) {
                        val dstY = width - 1 - x
                        out[dstY * height + y] = src[rowOffset + x]
                    }
                }
                Triple(out, height, width)
            }
            else -> Triple(src, width, height)
        }
    }

    fun decodeBitmap(bitmap: Bitmap): String? {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return null
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val reader = createReader()
        return tryDecode(reader, RGBLuminanceSource(w, h, pixels))
    }

    private fun tryDecode(reader: MultiFormatReader, source: com.google.zxing.LuminanceSource): String? {
        val binary = BinaryBitmap(HybridBinarizer(source))
        return try {
            val text = reader.decodeWithState(binary).text?.trim().orEmpty()
            text.takeIf { isValidBarcodeDigits(it) }
        } catch (_: NotFoundException) {
            null
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }
}
