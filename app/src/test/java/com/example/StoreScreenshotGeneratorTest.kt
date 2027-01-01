package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Looper
import android.view.View
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageMode
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import com.example.data.reminders.MedicationPlannerHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock
import java.io.File
import java.io.FileOutputStream
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w360dp-h640dp-xxhdpi")
class StoreScreenshotGeneratorTest {

    private val seedDataRule = object : ExternalResource() {
        override fun before() {
            if (System.getenv("GENERATE_SCREENSHOTS") != "1") return
            val context = ApplicationProvider.getApplicationContext<Context>()
            val isGerman = context.resources.configuration.locales[0].language.equals("de", ignoreCase = true)
            AppLanguageStore(context).languageMode = if (isGerman) AppLanguageMode.GERMAN else AppLanguageMode.ENGLISH

            val db = AppDatabase.getInstance(context)
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val todayIso = MedicationPlannerHelper.todayIsoDate(now)

            runBlocking {
                db.medicationDao().clearMedications()
                db.healthEntryDao().clearEntries()
                db.behaviorScanDao().clearScans()
                db.petDao().clearProfiles()

                val petId = db.petDao().insertProfile(
                    PetProfileEntity(
                        name = "Bello",
                        species = "DOG",
                        breed = "Golden Retriever",
                        birthYear = 2021,
                        weightKg = 28.4,
                        notes = if (isGerman) {
                            "Verträgt kein Geflügel, sehr freundlich bei Tierarztbesuchen."
                        } else {
                            "Sensitive to poultry, very friendly at vet visits."
                        },
                        chipNumber = "276098106543210"
                    )
                )
                db.petDao().insertProfile(
                    PetProfileEntity(
                        name = "Mimi",
                        species = "CAT",
                        breed = if (isGerman) "Britisch Kurzhaar" else "British Shorthair",
                        birthYear = 2022,
                        weightKg = 4.3,
                        notes = if (isGerman) "Wohnungskatze" else "Indoor cat",
                        chipNumber = "276098109876543"
                    )
                )

                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 60 * dayMs,
                        category = "IMPFUNG",
                        title = if (isGerman) "Tollwut-Auffrischung" else "Rabies Booster",
                        notes = if (isGerman) "3-Jahres-Impfstoff, gut vertragen" else "3-year vaccine, well tolerated",
                        nextDueDate = now + 180 * dayMs,
                        costEuro = 68.50
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 45 * dayMs,
                        category = "IMPFUNG",
                        title = if (isGerman) "SHPPi + Leptospirose" else "DHPPi + Leptospirosis",
                        notes = if (isGerman) "Jahresimpfung" else "Annual vaccination",
                        nextDueDate = now + 14 * dayMs,
                        costEuro = 74.00
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 30 * dayMs,
                        category = "WURMKUR",
                        title = if (isGerman) "Wurmkur & Zeckenschutz" else "Deworming & Tick Protection",
                        notes = if (isGerman) "Quartalsweise" else "Quarterly",
                        nextDueDate = now + 60 * dayMs,
                        costEuro = 29.90
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 120 * dayMs,
                        category = "GEWICHT",
                        title = if (isGerman) "Gewichtskontrolle" else "Weight Check",
                        notes = if (isGerman) "Wintercheck" else "Winter check",
                        weightValue = 27.4
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 60 * dayMs,
                        category = "GEWICHT",
                        title = if (isGerman) "Gewichtskontrolle" else "Weight Check",
                        notes = if (isGerman) "Frühjahrscheck" else "Spring check",
                        weightValue = 27.9
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 20 * dayMs,
                        category = "GEWICHT",
                        title = if (isGerman) "Gewichtskontrolle" else "Weight Check",
                        notes = if (isGerman) "Stabil" else "Stable",
                        weightValue = 28.2
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 3 * dayMs,
                        category = "GEWICHT",
                        title = if (isGerman) "Gewichtskontrolle" else "Weight Check",
                        notes = if (isGerman) "Idealgewicht" else "Ideal weight",
                        weightValue = 28.4
                    )
                )

                db.medicationDao().insertMedication(
                    MedicationEntity(
                        petId = petId,
                        name = "Apoquel",
                        dosage = if (isGerman) "1 Tablette (16 mg)" else "1 tablet (16 mg)",
                        schedule = MedicationPlannerHelper.SCHEDULE_MORNING,
                        notes = if (isGerman) "Mit dem Frühstück geben" else "Give with breakfast",
                        lastGivenDate = todayIso,
                        lastGivenSlots = MedicationPlannerHelper.SLOT_DONE
                    )
                )
                db.medicationDao().insertMedication(
                    MedicationEntity(
                        petId = petId,
                        name = "Omega-3 Lachsöl",
                        dosage = "10 ml",
                        schedule = MedicationPlannerHelper.SCHEDULE_TWICE_DAILY,
                        notes = if (isGerman) "Über das Futter" else "Over food",
                        lastGivenDate = todayIso,
                        lastGivenSlots = MedicationPlannerHelper.SLOT_MORNING
                    )
                )
            }

            VetContactStore(context).save(
                VetContact(
                    clinicName = if (isGerman) "Tierarztpraxis am Stadtpark" else "City Park Veterinary Clinic",
                    phoneNumber = if (isGerman) "+49 30 5550199" else "+1 555 019 9200",
                    emergencyNote = if (isGerman) {
                        "24h-Notdienst nach telefonischer Voranmeldung"
                    } else {
                        "24/7 emergency clinic – please call ahead"
                    }
                )
            )
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(seedDataRule).around(composeRule)

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE-w360dp-h640dp-xxhdpi")
    fun generateDePhoneScreenshots() {
        captureStoreSet(
            localeDir = "de-DE",
            subdir = "phoneScreenshots",
            expectedWidth = 1080,
            expectedHeight = 1920,
            isGerman = true,
            includeEmergencyShot = true
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "en-rUS-w360dp-h640dp-xxhdpi")
    fun generateEnPhoneScreenshots() {
        captureStoreSet(
            localeDir = "en-US",
            subdir = "phoneScreenshots",
            expectedWidth = 1080,
            expectedHeight = 1920,
            isGerman = false,
            includeEmergencyShot = true
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE-w960dp-h540dp-xhdpi")
    fun generateDeSevenInchTabletScreenshots() {
        captureStoreSet(
            localeDir = "de-DE",
            subdir = "sevenInchScreenshots",
            expectedWidth = 1920,
            expectedHeight = 1080,
            isGerman = true,
            includeEmergencyShot = false
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "en-rUS-w960dp-h540dp-xhdpi")
    fun generateEnSevenInchTabletScreenshots() {
        captureStoreSet(
            localeDir = "en-US",
            subdir = "sevenInchScreenshots",
            expectedWidth = 1920,
            expectedHeight = 1080,
            isGerman = false,
            includeEmergencyShot = false
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE-w1280dp-h720dp-xhdpi")
    fun generateDeTenInchTabletScreenshots() {
        captureStoreSet(
            localeDir = "de-DE",
            subdir = "tenInchScreenshots",
            expectedWidth = 2560,
            expectedHeight = 1440,
            isGerman = true,
            includeEmergencyShot = false
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "en-rUS-w1280dp-h720dp-xhdpi")
    fun generateEnTenInchTabletScreenshots() {
        captureStoreSet(
            localeDir = "en-US",
            subdir = "tenInchScreenshots",
            expectedWidth = 2560,
            expectedHeight = 1440,
            isGerman = false,
            includeEmergencyShot = false
        )
    }

    private fun captureStoreSet(
        localeDir: String,
        subdir: String,
        expectedWidth: Int,
        expectedHeight: Int,
        isGerman: Boolean,
        includeEmergencyShot: Boolean
    ) {
        Assume.assumeTrue(
            "Screenshot generation only runs when GENERATE_SCREENSHOTS=1 is set.",
            System.getenv("GENERATE_SCREENSHOTS") == "1"
        )

        val projectRoot = findProjectRoot()
        val outDir = File(projectRoot, "fastlane/metadata/android/$localeDir/images/$subdir").apply { mkdirs() }

        fun settle(advanceMs: Long = 500L) {
            composeRule.waitForIdle()
            Thread.sleep(150)
            ShadowSystemClock.advanceBy(Duration.ofMillis(advanceMs))
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
        }

        fun saveShot(index: Int, warmupDrawForCrossfade: Boolean = false) {
            settle()
            if (warmupDrawForCrossfade) {
                renderAllWindowsToBitmap(expectedWidth, expectedHeight).recycle()
                Thread.sleep(500)
                ShadowSystemClock.advanceBy(Duration.ofMillis(600))
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                composeRule.waitForIdle()
            }
            val bitmap = renderAllWindowsToBitmap(expectedWidth, expectedHeight)
            assertEquals("Expected exact screenshot width", expectedWidth, bitmap.width)
            assertEquals("Expected exact screenshot height", expectedHeight, bitmap.height)
            val targetFile = File(outDir, "$index.png")
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
        }

        // 1. Verhaltensdeutung / Behavior Guide
        saveShot(1, warmupDrawForCrossfade = true)

        // 2. Futter & Gift-Prüfer / Food & Toxic Checker
        composeRule.onNodeWithTag("nav_food").performClick()
        settle()
        runCatching {
            composeRule.onAllNodesWithText(if (isGerman) "Schokolade" else "Chocolate").onFirst().performClick()
        }
        settle()
        runCatching {
            composeRule.onNodeWithTag("food_nutrition_screen").performTouchInput {
                swipeUp(startY = bottom * 0.72f, endY = top + height * 0.40f)
            }
        }
        settle()
        saveShot(2)

        // 3. Tierpass & Digitales Profil / Pet Passport & Profile
        composeRule.onNodeWithTag("nav_profile").performClick()
        settle()
        saveShot(3)

        // 4. Impfstatus-Ampel & Medikamenten-Planer / Vaccination Traffic Light & Medications
        runCatching {
            composeRule.onNodeWithTag("profile_health_screen").performTouchInput {
                swipeUp(startY = bottom * 0.85f, endY = top + height * 0.15f)
            }
        }
        settle()
        saveShot(4)

        // 5. Wissen & Rassenlexikon / Knowledge & Breeds
        composeRule.onNodeWithTag("nav_encyclopedia").performClick()
        settle()
        runCatching {
            composeRule.onAllNodesWithText(if (isGerman) "Rassen" else "Breeds").onFirst().performClick()
        }
        settle()
        saveShot(5)

        // 6. Einstellungen & Datenschutz / Settings & Privacy
        composeRule.onNodeWithTag("nav_settings").performClick()
        settle()
        saveShot(6)

        // 7. 1-Tipp-Notfallmodus / 1-Tap Emergency Mode (phone)
        if (includeEmergencyShot) {
            composeRule.onNodeWithTag("nav_profile").performClick()
            settle()
            composeRule.onNodeWithTag("global_emergency_button").performClick()
            settle(advanceMs = 800L)
            saveShot(7)
        }
    }

    private fun renderAllWindowsToBitmap(fallbackWidth: Int, fallbackHeight: Int): Bitmap {
        val mainRoot = composeRule.activity.window.decorView.rootView
        val width = if (mainRoot.width > 0) mainRoot.width else fallbackWidth
        val height = if (mainRoot.height > 0) mainRoot.height else fallbackHeight
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val allRoots = getWindowManagerRootViews().ifEmpty { listOf(mainRoot) }
        allRoots.forEachIndexed { idx, view ->
            if (idx > 0) {
                canvas.drawRect(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    Paint().apply { color = Color.argb(115, 0, 0, 0) }
                )
            }
            val loc = IntArray(2)
            view.getLocationOnScreen(loc)
            canvas.save()
            canvas.translate(loc[0].toFloat(), loc[1].toFloat())
            view.draw(canvas)
            canvas.restore()
        }
        return bitmap
    }

    @Suppress("UNCHECKED_CAST")
    private fun getWindowManagerRootViews(): List<View> {
        return runCatching {
            val wmgClass = Class.forName("android.view.WindowManagerGlobal")
            val instance = wmgClass.getMethod("getInstance").invoke(null)
            val mViewsField = wmgClass.getDeclaredField("mViews").apply { isAccessible = true }
            val views = mViewsField.get(instance) as? List<View>
            views?.filter { it.isShown && it.width > 0 && it.height > 0 }.orEmpty()
        }.getOrDefault(emptyList())
    }

    @Test
    fun generateFeatureGraphics() {
        Assume.assumeTrue("Set GENERATE_SCREENSHOTS=1 to render Play Store feature graphics", System.getenv("GENERATE_SCREENSHOTS") == "1")
        val rootDir = findProjectRoot()
        val fontDir = File(rootDir, "app/src/main/res/font")
        val serifTypeface = runCatching { Typeface.createFromFile(File(fontDir, "fraunces.ttf")) }
            .getOrDefault(Typeface.SERIF)
        val sansTypeface = runCatching { Typeface.createFromFile(File(fontDir, "plus_jakarta_sans.ttf")) }
            .getOrDefault(Typeface.SANS_SERIF)

        renderFeatureGraphic(
            rootDir = rootDir,
            localeDir = "de-DE",
            eyebrow = "HUND & KATZE  •  OFFLINE-FIRST",
            title = "PawLens",
            subtitle = "Tierpass, Gift-Prüfer &\nVerhaltensdeutung",
            pills = listOf("Impfpass-OCR", "Gift-Dosis", "Ohne Tracking"),
            serifTypeface = serifTypeface,
            sansTypeface = sansTypeface
        )
        renderFeatureGraphic(
            rootDir = rootDir,
            localeDir = "en-US",
            eyebrow = "DOG & CAT  •  OFFLINE-FIRST",
            title = "PawLens",
            subtitle = "Pet Passport, Toxic Food\nChecker & Behavior Guide",
            pills = listOf("Passport OCR", "Toxic Dose", "Zero Tracking"),
            serifTypeface = serifTypeface,
            sansTypeface = sansTypeface
        )
    }

    private fun renderFeatureGraphic(
        rootDir: File,
        localeDir: String,
        eyebrow: String,
        title: String,
        subtitle: String,
        pills: List<String>,
        serifTypeface: Typeface,
        sansTypeface: Typeface
    ) {
        val width = 1024
        val height = 500
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm Editorial Paper background
        canvas.drawColor(Color.parseColor("#F7F3EB"))

        // Subtle organic accent shapes on the right
        val circlePaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAE3D4")
        }
        canvas.drawCircle(860f, 250f, 290f, circlePaint1)

        val circlePaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE6DF")
        }
        canvas.drawCircle(900f, 410f, 165f, circlePaint2)

        // Editorial hairline frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#DFD7C8")
        }
        canvas.drawRoundRect(RectF(24f, 24f, width - 24f, height - 24f), 24f, 24f, framePaint)

        // Eyebrow text
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2D5A47")
            textSize = 20f
            letterSpacing = 0.14f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        }
        canvas.drawText(eyebrow, 72f, 118f, eyebrowPaint)

        // Main title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D221F")
            textSize = 86f
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        }
        canvas.drawText(title, 68f, 214f, titlePaint)

        // Subtitle (two lines)
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A514C")
            textSize = 31f
            typeface = sansTypeface
        }
        subtitle.split("\n").forEachIndexed { idx, line ->
            canvas.drawText(line, 72f, 272f + idx * 42f, subtitlePaint)
        }

        // Feature pills at bottom-left
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
        }
        val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#D4CBB9")
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2D5A47")
            textSize = 21f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        }
        var pillX = 72f
        val pillY = 382f
        val pillH = 48f
        pills.forEach { label ->
            val textW = pillTextPaint.measureText(label)
            val pillW = textW + 40f
            val rect = RectF(pillX, pillY, pillX + pillW, pillY + pillH)
            canvas.drawRoundRect(rect, 24f, 24f, pillBgPaint)
            canvas.drawRoundRect(rect, 24f, 24f, pillBorderPaint)
            canvas.drawText(label, pillX + 20f, pillY + 31f, pillTextPaint)
            pillX += pillW + 14f
        }

        // App icon card on the right
        val iconFile = File(rootDir, "fastlane/metadata/android/$localeDir/images/icon.png")
        val iconBmp = BitmapFactory.decodeFile(iconFile.absolutePath)
        if (iconBmp != null) {
            val cardRect = RectF(692f, 114f, 944f, 366f)
            val cardShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(24, 29, 34, 31)
            }
            canvas.drawRoundRect(
                RectF(cardRect.left, cardRect.top + 10f, cardRect.right, cardRect.bottom + 10f),
                56f, 56f, cardShadow
            )
            val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(cardRect, 56f, 56f, cardBg)
            val iconDst = RectF(cardRect.left + 16f, cardRect.top + 16f, cardRect.right - 16f, cardRect.bottom - 16f)
            val saveCount = canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(iconDst, 44f, 44f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(iconBmp, null, iconDst, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restoreToCount(saveCount)
            canvas.drawRoundRect(cardRect, 56f, 56f, framePaint)
            iconBmp.recycle()
        }

        val outFile = File(rootDir, "fastlane/metadata/android/$localeDir/images/featureGraphic.png")
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        assertTrue("Feature graphic missing: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 0L)
    }

    private fun findProjectRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null) {
            if (File(dir, "fastlane").isDirectory) return dir
            dir = dir.parentFile
        }
        return File(".")
    }
}
