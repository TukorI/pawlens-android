package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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

    private fun findProjectRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null) {
            if (File(dir, "fastlane").isDirectory) return dir
            dir = dir.parentFile
        }
        return File(".")
    }
}
