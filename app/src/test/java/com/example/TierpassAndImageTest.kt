package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.example.data.network.OpenStreetMapService
import com.example.data.passport.OcrImagePreprocessor
import com.example.data.passport.TesseractOcrEngine
import com.example.data.passport.TierpassParser
import com.example.data.privacy.ImageProcessingUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TierpassAndImageTest {

    @Test
    fun `detectSpecies does not misclassify dog passport containing vaccination certificate as CAT`() {
        val text = """
            EU-Heimtierausweis / Pet Passport
            Vaccination Certificate
            Name / Nom: Bello
            Tierart: Hund
            Rasse / Breed: Golden Retriever
        """.trimIndent()

        val result = TierpassParser.parseOcrText(text, currentYear = 2026)
        assertEquals("DOG", result.species)
        assertEquals("Bello", result.petName)
        assertTrue(result.breed.contains("Golden Retriever", ignoreCase = true))
    }

    @Test
    fun `extractChipNumber repairs OCR digits near chip or transponder keyword only`() {
        val text = """
            Transponder-Nr.: 276O98lO2B4S6Z8
            Name: Luna
        """.trimIndent()

        val result = TierpassParser.parseOcrText(text, currentYear = 2026)
        assertEquals("276098102845628", result.chipNumber)
        assertEquals("Luna", result.petName)
    }

    @Test
    fun `extractChipNumber ignores lookalike letters on non-chip lines`() {
        val text = """
            Nummer: 276O98lO2B4S6Z8
            Name: Milo
        """.trimIndent()

        val result = TierpassParser.parseOcrText(text, currentYear = 2026)
        assertEquals("", result.chipNumber)
    }

    @Test
    fun `parseFlexibleDate handles two-digit years and OCR comma separators`() {
        val millisComma = TierpassParser.parseFlexibleDate("12,04.2024", currentYear = 2026)
        assertNotNull(millisComma)
        val calComma = Calendar.getInstance().apply { timeInMillis = millisComma!! }
        assertEquals(2024, calComma.get(Calendar.YEAR))
        assertEquals(Calendar.APRIL, calComma.get(Calendar.MONTH))
        assertEquals(12, calComma.get(Calendar.DAY_OF_MONTH))

        val millisTwoDigit = TierpassParser.parseFlexibleDate("05.11.23", currentYear = 2026)
        assertNotNull(millisTwoDigit)
        val calTwo = Calendar.getInstance().apply { timeInMillis = millisTwoDigit!! }
        assertEquals(2023, calTwo.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, calTwo.get(Calendar.MONTH))
        assertEquals(5, calTwo.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `vaccine patterns match expanded EU brands and respect short code word boundaries`() {
        val text = """
            Name: Rocky
            Tierart: Hund
            Eurican L4 14.03.2024
            Nobivac RL 20.05.2024
            Felocell CVR 01.02.2024
            Leucogen 03.02.2024
            Kommentar: helpful description with no short code
        """.trimIndent()

        val result = TierpassParser.parseOcrText(text, currentYear = 2026)
        val titles = result.entries.map { it.title }
        assertTrue("Expected SHPPi entry for Eurican, got $titles", titles.any { it.contains("SHPPi") })
        assertTrue("Expected Tollwut entry for Nobivac RL, got $titles", titles.any { it.contains("Tollwut") })
        assertTrue("Expected RCP entry for Felocell, got $titles", titles.any { it.contains("RCP") })
        assertTrue("Expected FeLV entry for Leucogen, got $titles", titles.any { it.contains("FeLV") })
    }

    @Test
    fun `petName excludes Vorname owner lines`() {
        val text = """
            Vorname: Max
            Name des Tieres: Bella
        """.trimIndent()

        val result = TierpassParser.parseOcrText(text, currentYear = 2026)
        assertEquals("Bella", result.petName)
    }

    @Test
    fun `OcrImagePreprocessor preserves dimensions and handles 1x1 and uniform bitmaps safely`() {
        val tiny = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        tiny.setPixel(0, 0, Color.rgb(120, 120, 120))
        val tinyGray = OcrImagePreprocessor.enhanceContrastGrayscale(tiny)
        val tinyBin = OcrImagePreprocessor.adaptiveBinarize(tinyGray)
        assertEquals(1, tinyGray.width)
        assertEquals(1, tinyGray.height)
        assertEquals(1, tinyBin.width)
        assertEquals(1, tinyBin.height)

        val uniform = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        uniform.eraseColor(Color.rgb(180, 180, 180))
        val uniformGray = OcrImagePreprocessor.enhanceContrastGrayscale(uniform)
        val uniformBin = OcrImagePreprocessor.adaptiveBinarize(uniformGray)
        assertEquals(24, uniformGray.width)
        assertEquals(24, uniformGray.height)
        assertEquals(24, uniformBin.width)
        assertEquals(24, uniformBin.height)

        val contrast = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
        contrast.eraseColor(Color.rgb(220, 210, 180))
        for (y in 12..28) {
            for (x in 8..32) {
                contrast.setPixel(x, y, Color.rgb(40, 40, 45))
            }
        }
        val contrastGray = OcrImagePreprocessor.enhanceContrastGrayscale(contrast)
        val contrastBin = OcrImagePreprocessor.adaptiveBinarize(contrastGray)
        assertEquals(40, contrastGray.width)
        assertEquals(40, contrastBin.width)
        val fgColor = contrastBin.getPixel(20, 20)
        val bgColor = contrastBin.getPixel(2, 2)
        assertTrue("Expected binary foreground pixel darker than background", Color.red(fgColor) < Color.red(bgColor))
    }

    @Test
    fun `scoreOcrCandidate prefers German passport text over gibberish`() {
        val passportScore = TesseractOcrEngine.scoreOcrCandidate(
            text = "EU-Heimtierausweis Name: Bello Rasse: Pudel Tollwut Impfung gültig bis 12.05.2027 Chip 276098102345678",
            meanConfidence = 82
        )
        val gibberishScore = TesseractOcrEngine.scoreOcrCandidate(
            text = "### ... /// ~~ !!",
            meanConfidence = 25
        )
        assertTrue("Expected passport score ($passportScore) > gibberish ($gibberishScore)", passportScore > gibberishScore)
        assertEquals(0, TesseractOcrEngine.scoreOcrCandidate("   ", 90))
    }

    @Test
    fun `saveBitmapAsJpegAtomically writes and replaces existing file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val target = File(context.cacheDir, "atomic_test_image.jpg")
        val temp = File(context.cacheDir, "atomic_test_image.jpg.tmp")
        try {
            val first = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
            ImageProcessingUtils.saveBitmapAsJpegAtomically(first, target, temp, quality = 85, errorMessage = "Fehler")
            assertTrue(target.exists() && target.length() > 0L)
            assertTrue(!temp.exists())

            val second = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
            ImageProcessingUtils.saveBitmapAsJpegAtomically(second, target, temp, quality = 90, errorMessage = "Fehler")
            assertTrue(target.exists() && target.length() > 0L)
            assertTrue(!temp.exists())
        } finally {
            target.delete()
            temp.delete()
        }
    }

    @Test
    fun `scaleAndOrientBitmap rotates and scales accurately`() {
        val src = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        val transformed = ImageProcessingUtils.scaleAndOrientBitmap(
            bitmap = src,
            maxEdge = 100,
            exifOrientation = ExifInterface.ORIENTATION_ROTATE_90
        )
        assertEquals(50, transformed.width)
        assertEquals(100, transformed.height)
    }

    @Test
    fun `parseNominatimJson blank display_name uses US decimal point even in German locale`() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val json = """[{"lat":"52.5200","lon":"13.4050","display_name":""}]"""
            val loc = OpenStreetMapService.parseNominatimJson(json)
            assertNotNull(loc)
            assertEquals("52.5200, 13.4050", loc!!.displayName)
        } finally {
            Locale.setDefault(previousLocale)
        }
    }
}
