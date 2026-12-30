package com.example

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.backup.DataBackupManager
import com.example.data.food.BarcodeDecoder
import com.example.data.local.AppDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.passport.NormalizedCropRect
import com.example.data.passport.TierpassCropHelper
import com.example.data.privacy.HeroBannerStore
import com.example.data.privacy.PetPhotoStore
import com.example.data.privacy.VetContact
import com.example.data.reminders.RecurringReminderHelper
import com.example.data.repository.PetRepository
import com.example.ui.screens.TrafficLightLevel
import com.example.ui.screens.computeVaccinationTrafficLight
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeaturesEnhancementTest {

    @Test
    fun normalizedCropRect_sanitizesAndComputesBounds() {
        val messy = NormalizedCropRect(left = -0.2f, top = 0.25f, right = 0.9f, bottom = 1.4f)
        val bounds = messy.toPixelBounds(imageWidth = 1000, imageHeight = 800)
        assertEquals(0, bounds[0])
        assertEquals(200, bounds[1])
        assertEquals(900, bounds[2])
        assertEquals(600, bounds[3])

        val tiny = NormalizedCropRect(left = 0.5f, top = 0.5f, right = 0.51f, bottom = 0.51f).sanitized()
        assertTrue(tiny.widthFraction >= NormalizedCropRect.MIN_SIDE_FRACTION)
        assertTrue(tiny.heightFraction >= NormalizedCropRect.MIN_SIDE_FRACTION)
    }

    @Test
    fun tierpassCropHelper_rotatesAndCropsBitmap() {
        val src = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
        val rotated = TierpassCropHelper.rotateAndCrop(src, 90, NormalizedCropRect.FULL)
        assertEquals(100, rotated.width)
        assertEquals(200, rotated.height)

        val cropped = TierpassCropHelper.rotateAndCrop(
            src,
            0,
            NormalizedCropRect(left = 0.25f, top = 0.5f, right = 0.75f, bottom = 1f)
        )
        assertEquals(100, cropped.width)
        assertEquals(50, cropped.height)

        src.recycle()
        rotated.recycle()
        cropped.recycle()
    }

    @Test
    fun vaccinationTrafficLight_classifiesGreenAmberRed() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 1, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dayMs = 86_400_000L

        val entries = listOf(
            HealthEntryEntity(
                id = 1,
                petId = 1,
                timestamp = now - 300 * dayMs,
                category = "IMPFUNG",
                title = "Tollwut Nobivac",
                nextDueDate = now + 90 * dayMs
            ),
            HealthEntryEntity(
                id = 2,
                petId = 1,
                timestamp = now - 80 * dayMs,
                category = "WURMKUR",
                title = "Milbemax Wurmkur",
                nextDueDate = now + 10 * dayMs
            ),
            HealthEntryEntity(
                id = 3,
                petId = 1,
                timestamp = now - 400 * dayMs,
                category = "IMPFUNG",
                title = "Leptospirose L4",
                nextDueDate = now - 5 * dayMs
            )
        )

        val summaryDe = computeVaccinationTrafficLight(entries, nowMillis = now, isGerman = true)
        assertEquals(TrafficLightLevel.RED, summaryDe.overallLevel)
        assertEquals(TrafficLightLevel.GREEN, summaryDe.rows.first { it.label == "Tollwut" }.level)
        assertEquals(TrafficLightLevel.RED, summaryDe.rows.first { it.label == "Leptospirose" }.level)
        assertEquals(TrafficLightLevel.AMBER, summaryDe.rows.first { it.label == "Wurmkur & Parasiten" }.level)

        val summaryEn = computeVaccinationTrafficLight(entries, nowMillis = now, isGerman = false)
        assertEquals(TrafficLightLevel.RED, summaryEn.overallLevel)
        assertEquals(TrafficLightLevel.GREEN, summaryEn.rows.first { it.label == "Rabies" }.level)
        assertEquals(TrafficLightLevel.RED, summaryEn.rows.first { it.label == "Leptospirosis" }.level)
        assertEquals(TrafficLightLevel.AMBER, summaryEn.rows.first { it.label == "Deworming & Parasites" }.level)
    }

    @Test
    fun recurringReminderHelper_handlesMonthEndsAndLeapYears() {
        val utc = TimeZone.getTimeZone("UTC")
        val jan31Leap = Calendar.getInstance(utc).apply {
            clear()
            set(2024, Calendar.JANUARY, 31, 14, 30, 0)
        }.timeInMillis
        val febLeap = RecurringReminderHelper.computeNextRecurringDueDate(jan31Leap, 1, utc)
        val febLeapCal = Calendar.getInstance(utc).apply { timeInMillis = febLeap }
        assertEquals(2024, febLeapCal.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, febLeapCal.get(Calendar.MONTH))
        assertEquals(29, febLeapCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, febLeapCal.get(Calendar.HOUR_OF_DAY))

        val jan31NonLeap = Calendar.getInstance(utc).apply {
            clear()
            set(2025, Calendar.JANUARY, 31, 14, 30, 0)
        }.timeInMillis
        val febNonLeap = RecurringReminderHelper.computeNextRecurringDueDate(jan31NonLeap, 1, utc)
        val febNonLeapCal = Calendar.getInstance(utc).apply { timeInMillis = febNonLeap }
        assertEquals(28, febNonLeapCal.get(Calendar.DAY_OF_MONTH))

        val nextYear = RecurringReminderHelper.computeNextRecurringDueDate(jan31NonLeap, 12, utc)
        val nextYearCal = Calendar.getInstance(utc).apply { timeInMillis = nextYear }
        assertEquals(2026, nextYearCal.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, nextYearCal.get(Calendar.MONTH))
        assertEquals(31, nextYearCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun barcodeDecoder_decodesValidEan13AndRejectsGarbage() {
        val ean13 = "4008429012345"
        // Ensure valid check digit via EAN-13 formula: 400842901234 + check digit.
        val base = "400842901234"
        var sum = 0
        for (i in base.indices) {
            val d = base[i] - '0'
            sum += if (i % 2 == 0) d else d * 3
        }
        val check = (10 - (sum % 10)) % 10
        val validEan = "$base$check"
        assertTrue(BarcodeDecoder.isValidBarcodeDigits(validEan))
        assertFalse(BarcodeDecoder.isValidBarcodeDigits("abc"))

        val matrix = MultiFormatWriter().encode(validEan, BarcodeFormat.EAN_13, 360, 140)
        val bmp = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        val decoded = BarcodeDecoder.decodeBitmap(bmp)
        assertEquals(validEan, decoded)
        bmp.recycle()
        assertFalse(ean13.isEmpty())
    }

    @Test
    fun barcodeDecoder_decodesRotatedPortraitYPlaneAndHandlesBadStrides() {
        val validEan = "4008429012341"
        val matrix = MultiFormatWriter().encode(validEan, BarcodeFormat.EAN_13, 320, 120)
        // Build an upright portrait luma frame (400w x 500h) with the barcode centered horizontally.
        val uprightW = 400
        val uprightH = 500
        val uprightY = ByteArray(uprightW * uprightH) { 0xFF.toByte() }
        val offsetX = (uprightW - matrix.width) / 2
        val offsetY = (uprightH - matrix.height) / 2
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) {
                    uprightY[(offsetY + y) * uprightW + (offsetX + x)] = 0x00
                }
            }
        }
        // Simulate raw landscape camera sensor buffer that needs +90° CW rotation to become upright.
        // Rotating sensor (srcW = uprightH, srcH = uprightW) by +90° CW maps (sx, sy) -> (dx = srcH - 1 - sy, dy = sx).
        val sensorW = uprightH
        val sensorH = uprightW
        val sensorY = ByteArray(sensorW * sensorH)
        for (sy in 0 until sensorH) {
            for (sx in 0 until sensorW) {
                val dx = sensorH - 1 - sy
                val dy = sx
                sensorY[sy * sensorW + sx] = uprightY[dy * uprightW + dx]
            }
        }

        val decodedPortrait = BarcodeDecoder.decodeYPlane(
            yBytes = sensorY,
            width = sensorW,
            height = sensorH,
            rowStride = sensorW,
            pixelStride = 1,
            rotationDegrees = 90
        )
        assertEquals(validEan, decodedPortrait)

        // Verify bad strides / truncated buffers return null safely instead of throwing.
        val badStride = BarcodeDecoder.decodeYPlane(
            yBytes = ByteArray(10),
            width = 100,
            height = 100,
            rowStride = 0,
            pixelStride = 1,
            rotationDegrees = 90
        )
        assertEquals(null, badStride)
    }

    @Test
    fun zipBackup_roundTripsPhotosAndRejectsZipSlip() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao(), db.foodDao())
            val petPhotoStore = PetPhotoStore(context)
            val heroStore = HeroBannerStore(context)
            petPhotoStore.clearAll()
            heroStore.clearAll()

            val oldPetId = repo.saveProfile(
                PetProfileEntity(name = "Bello", species = "DOG", breed = "Pudel", birthYear = 2021, weightKg = 12.5)
            )
            val profiles = repo.getAllProfilesOnce()

            // Create a small real JPEG photo
            val jpegBytes = ByteArrayOutputStream().use { out ->
                val b = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
                b.eraseColor(Color.rgb(40, 120, 80))
                b.compress(Bitmap.CompressFormat.JPEG, 90, out)
                b.recycle()
                out.toByteArray()
            }
            assertTrue(petPhotoStore.savePhotoBytes(oldPetId, jpegBytes).isSuccess)
            assertTrue(heroStore.saveCustomPhotoBytes(jpegBytes).isSuccess)

            val jsonBytes = DataBackupManager.buildBackupJson(
                profiles = profiles,
                entries = emptyList(),
                scans = emptyList(),
                vetContact = VetContact("Praxis Test", "0123456", "")
            ).toString(2).toByteArray(Charsets.UTF_8)

            val zipOut = ByteArrayOutputStream()
            val exportedPhotoCount = DataBackupManager.writeZipArchive(
                outputStream = zipOut,
                jsonBytes = jsonBytes,
                profiles = profiles,
                petPhotoStore = petPhotoStore,
                heroBannerStore = heroStore
            )
            assertEquals(2, exportedPhotoCount)
            assertTrue(DataBackupManager.isZipMagic(zipOut.toByteArray()))

            // Wipe state and restore via DataBackupManager.importZipBytes
            repo.clearAllPersonalData()
            petPhotoStore.clearAll()
            heroStore.clearAll()

            val manager = DataBackupManager(context, repo)
            val importRes = manager.importZipBytes(zipOut.toByteArray())
            assertTrue("Expected import success: ${importRes.exceptionOrNull()}", importRes.isSuccess)
            val summary = importRes.getOrThrow()
            assertEquals(1, summary.profileCount)
            assertEquals(2, summary.photoCount)

            val restoredPet = repo.getAllProfilesOnce().single()
            assertEquals("Bello", restoredPet.name)
            assertTrue(petPhotoStore.hasPhoto(restoredPet.id))
            assertNotNull(heroStore.getCustomPhotoFile())

            // Verify Zip-Slip rejection
            val maliciousZip = ByteArrayOutputStream().use { baos ->
                ZipOutputStream(baos).use { zos ->
                    zos.putNextEntry(ZipEntry("../evil.txt"))
                    zos.write("nope".toByteArray())
                    zos.closeEntry()
                }
                baos.toByteArray()
            }
            val badResult = runCatching { DataBackupManager.readZipArchive(ByteArrayInputStream(maliciousZip)) }
            assertTrue(badResult.isFailure)
        } finally {
            db.close()
        }
    }
}
