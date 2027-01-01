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
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import kotlinx.coroutines.runBlocking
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
@Config(sdk = [36], qualifiers = "de-rDE-w400dp-h840dp-xxhdpi")
class StoreScreenshotGeneratorTest {

    private val seedDataRule = object : ExternalResource() {
        override fun before() {
            if (System.getenv("GENERATE_SCREENSHOTS") != "1") return
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = AppDatabase.getInstance(context)
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            runBlocking {
                val petId = db.petDao().insertProfile(
                    PetProfileEntity(
                        name = "Bello",
                        species = "DOG",
                        breed = "Golden Retriever",
                        birthYear = 2021,
                        weightKg = 28.4,
                        notes = "Verträgt kein Geflügel, sehr freundlich bei Tierarztbesuchen.",
                        chipNumber = "276098106543210"
                    )
                )
                db.petDao().insertProfile(
                    PetProfileEntity(
                        name = "Mimi",
                        species = "CAT",
                        breed = "Britisch Kurzhaar",
                        birthYear = 2022,
                        weightKg = 4.3,
                        notes = "Wohnungskatze",
                        chipNumber = "276098109876543"
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 60 * dayMs,
                        category = "IMPFUNG",
                        title = "Tollwut-Auffrischung",
                        notes = "3-Jahres-Impfstoff, gut vertragen",
                        nextDueDate = now + 180 * dayMs
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 45 * dayMs,
                        category = "IMPFUNG",
                        title = "SHPPi + Leptospirose",
                        notes = "Jahresimpfung",
                        nextDueDate = now + 14 * dayMs
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 30 * dayMs,
                        category = "WURMKUR",
                        title = "Wurmkur & Zeckenschutz",
                        notes = "Quartalsweise",
                        nextDueDate = now + 60 * dayMs
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 120 * dayMs,
                        category = "GEWICHT",
                        title = "Gewichtskontrolle",
                        notes = "Wintercheck",
                        weightValue = 27.4
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 60 * dayMs,
                        category = "GEWICHT",
                        title = "Gewichtskontrolle",
                        notes = "Frühjahrscheck",
                        weightValue = 27.9
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 20 * dayMs,
                        category = "GEWICHT",
                        title = "Gewichtskontrolle",
                        notes = "Stabil",
                        weightValue = 28.2
                    )
                )
                db.healthEntryDao().insertEntry(
                    HealthEntryEntity(
                        petId = petId,
                        timestamp = now - 3 * dayMs,
                        category = "GEWICHT",
                        title = "Gewichtskontrolle",
                        notes = "Idealgewicht",
                        weightValue = 28.4
                    )
                )
            }

            VetContactStore(context).save(
                VetContact(
                    clinicName = "Tierarztpraxis am Stadtpark",
                    phoneNumber = "+49 30 5550199",
                    emergencyNote = "24h-Notdienst nach telefonischer Voranmeldung"
                )
            )
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(seedDataRule).around(composeRule)

    @Test
    fun generateFastlaneScreenshots() {
        Assume.assumeTrue(
            "Screenshot generation only runs when GENERATE_SCREENSHOTS=1 is set.",
            System.getenv("GENERATE_SCREENSHOTS") == "1"
        )

        val projectRoot = findProjectRoot()
        val deDir = File(projectRoot, "fastlane/metadata/android/de-DE/images/phoneScreenshots").apply { mkdirs() }
        val enDir = File(projectRoot, "fastlane/metadata/android/en-US/images/phoneScreenshots").apply { mkdirs() }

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
                // First draw starts Coil's 350ms CrossfadePainter timer; advance wall + system clock so it reaches 100% opacity
                renderAllWindowsToBitmap().recycle()
                Thread.sleep(500)
                ShadowSystemClock.advanceBy(Duration.ofMillis(600))
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                composeRule.waitForIdle()
            }
            val bitmap = renderAllWindowsToBitmap()
            assertTrue("Captured bitmap should have valid size", bitmap.width > 200 && bitmap.height > 200)
            val deFile = File(deDir, "$index.png")
            val enFile = File(enDir, "$index.png")
            FileOutputStream(deFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            deFile.copyTo(enFile, overwrite = true)
            bitmap.recycle()
        }

        // 1. Verhaltensdeutung (Startseite mit gestochen scharfem CC-Titelbild)
        saveShot(1, warmupDrawForCrossfade = true)

        // 2. Futter & Gift-Prüfer (Suchfeld + rote Schokolade-Warnkarten sauber im Bild)
        composeRule.onNodeWithTag("nav_food").performClick()
        settle()
        runCatching {
            composeRule.onAllNodesWithText("Schokolade").onFirst().performClick()
        }
        settle()
        runCatching {
            composeRule.onNodeWithTag("food_nutrition_screen").performTouchInput {
                swipeUp(startY = bottom * 0.72f, endY = top + height * 0.40f)
            }
        }
        settle()
        saveShot(2)

        // 3. Tierpass & Digitales Profil (oben: OCR-Karte + Bellos Tierpass)
        composeRule.onNodeWithTag("nav_profile").performClick()
        settle()
        saveShot(3)

        // 4. Impfstatus-Ampel, Anstehende Termine & Gewichtsverlauf
        runCatching {
            composeRule.onNodeWithTag("profile_health_screen").performTouchInput {
                swipeUp(startY = bottom * 0.82f, endY = top + height * 0.20f)
            }
        }
        settle()
        saveShot(4)

        // 5. Wissen & Rassenlexikon (Rassen-Tab)
        composeRule.onNodeWithTag("nav_encyclopedia").performClick()
        settle()
        runCatching {
            composeRule.onAllNodesWithText("Rassen").onFirst().performClick()
        }
        settle()
        saveShot(5)

        // 6. Einstellungen & Datenschutz (Offline-First, Opt-in Aus, Design, ZIP-Backup)
        composeRule.onNodeWithTag("nav_settings").performClick()
        settle()
        saveShot(6)

        // 7. 1-Tipp-Notfallmodus (zuletzt, damit das ModalBottomSheet keine Folgescreens überdeckt)
        composeRule.onNodeWithTag("nav_profile").performClick()
        settle()
        composeRule.onNodeWithTag("global_emergency_button").performClick()
        settle(advanceMs = 800L)
        saveShot(7)
    }

    private fun renderAllWindowsToBitmap(): Bitmap {
        val mainRoot = composeRule.activity.window.decorView.rootView
        val width = mainRoot.width.coerceAtLeast(1200)
        val height = mainRoot.height.coerceAtLeast(2520)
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
