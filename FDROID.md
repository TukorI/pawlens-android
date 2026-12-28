# F-Droid Kompatibilität & Einreichung (PawLens)

Dieses Dokument fasst den aktuellen Stand von **PawLens** (`com.aistudio.pawlens.kxmpzq`) im Hinblick auf die [F-Droid Inclusion Policy](https://f-droid.org/de/docs/Inclusion_Policy/) zusammen. Ergänzende Dokumente: [README.md](README.md), [CHANGELOG.md](CHANGELOG.md) und [ASSETS.md](ASSETS.md).

## Bereits erfüllt

- **Lizenz:** Apache License 2.0 ([LICENSE](LICENSE)).
- **Keine proprietären SDKs im aktiven Build:** Kein Google Play Services, kein Firebase, kein AdMob, kein Billing-SDK, keine Analytics/Crashlytics.
- **Reproduzierbare Paket-Metadaten:** `dependenciesInfo.includeInApk = false` und `dependenciesInfo.includeInBundle = false` in `app/build.gradle.kts`.
- **Minimale Berechtigungen:** Nur `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` und `RECEIVE_BOOT_COMPLETED` (Wiederherstellen lokaler Erinnerungen nach Neustart) – keine breiten Speicher-/Galerie-Berechtigungen (Android Photo Picker & SAF).
- **Kein Tracking & kein automatisches Cloud-Backup:** `android:allowBackup="false"` sowie explizite Ausschlüsse für `root`, `database`, `file` und `sharedpref` in `backup_rules.xml` und `data_extraction_rules.xml`.
- **Transport-Sicherheit:** `network_security_config.xml` blockiert unverschlüsseltes HTTP global; Ausnahmen gelten ausschließlich für `localhost`, `127.0.0.1` und `10.0.2.2` (für lokales/selbst gehostetes Ollama o. ä.).
- **Sichere Ablage optionaler Schlüssel:** API-Schlüssel für optionale Bilddienste werden verschlüsselt im Android Keystore (`AES/GCM/NoPadding`, 256-Bit) gespeichert und strikt an den jeweiligen Anbieter gebunden.
- **Offline-First & Opt-in:** Alle Kernfunktionen arbeiten ohne Internet. Wikipedia, DuckDuckGo sowie optionale externe Bilddienste sind standardmäßig **aus**.
- **Store-Metadaten (Fastlane):** Vollständig unter `fastlane/metadata/android/de-DE/` und `en-US/` gepflegt (`title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/1.txt`).
- **Freiwillige Unterstützung & Pro-Funktionen:** `https://buymeacoffee.com/tukori` sowie eine freiwillige, vertrauensbasierte „Bereits unterstützt“-Freischaltung für Pro-Extras (kein Billing-SDK, kein Schlüsselzwang, kein Server, kein Account).

## IzzyOnDroid vs. offizielles F-Droid-Hauptrepository

| Kriterium | IzzyOnDroid | F-Droid Main |
| --- | --- | --- |
| Lizenz (`Apache-2.0`) | Erfüllt | Erfüllt |
| Keine Tracker / keine Play Services | Erfüllt | Erfüllt |
| `dependenciesInfo` (APK & AAB aus) | Erfüllt | Erfüllt |
| Fastlane-Metadaten (`de-DE` / `en-US`) | Erfüllt | Erfüllt |
| `tensorflow-lite-task-vision:0.4.4` (enthält vorkompilierte `.so`-Bibliotheken) | **In der Regel direkt akzeptiert** (Open-Source-AAR auf Maven Central) | **Rückfrage möglich** (F-Droid baut native Bibliotheken bevorzugt aus Quellcode) |
| Optionale Drittanbieter-Bilddienste (Opt-in) | Erfüllt | Transparent im MR angeben (`NonFreeNet`-Hinweis prüfen) |
| Asset-Herkunft (`ASSETS.md`) | Empfohlen | Vor Einreichung vollständig bestätigen |

## Berechtigungen & Datenspeicherung

| Bereich | Wert / Ort | Zweck |
| --- | --- | --- |
| `VIBRATE` | `AndroidManifest.xml` | Haptisches Feedback |
| `INTERNET`, `ACCESS_NETWORK_STATE` | `AndroidManifest.xml` | Nur für Opt-in-Suche (Wikipedia/DuckDuckGo) & optionale Bilddienste |
| `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` | `AndroidManifest.xml` | Lokale Erinnerungen für Impfungen, Wurmkuren & Tierarzttermine (inkl. Wiederherstellung nach Neustart) |
| Tierdaten & Verlauf | Lokale Room-SQLite-Datenbank | Profile, Einträge, Gewicht, Deutungen |
| Tierfotos | `filesDir/pet_photos/pet_<id>.jpg` | Maximal 1024 px JPEG, Qualität 86 %, wird beim Löschen entfernt |
| Importierte `.tflite`-Modelle | Interner App-Speicher | Ausschließlich durch Nutzer importiert, nicht im Repository |
| `allowBackup` | `false` (+ `backup_rules.xml` / `data_extraction_rules.xml`) | Kein automatisches Cloud-Backup oder Geräte-Transfer |

## Optionale Netzwerk-Endpunkte (alle standardmäßig aus)

| Dienst | Endpunkt | Typ |
| --- | --- | --- |
| Wikipedia (DE) | `https://de.wikipedia.org/api/rest_v1/page/summary/...` | Frei, Opt-in (reiner Text) |
| DuckDuckGo | `https://api.duckduckgo.com/?q=...&format=json&no_html=1&skip_disambig=1` | Opt-in (reiner Text) |
| Ollama | `http://127.0.0.1:11434/api/chat` (Standard) | Selbst gehostet, frei, Opt-in |
| OpenRouter | `https://openrouter.ai/api/v1/chat/completions` | Drittanbieter, eigener Schlüssel, Opt-in |
| Mistral Pixtral | `https://api.mistral.ai/v1/chat/completions` | Drittanbieter, eigener Schlüssel, Opt-in |
| Hugging Face | `https://router.huggingface.co/v1/chat/completions` | Drittanbieter, eigener Schlüssel, Opt-in |
| Eigener Endpunkt | Frei konfigurierbare `https://`-URL (lokal optional `http://`) | Nutzerdefiniert, Opt-in |
| Unterstützung (Link) | `https://buymeacoffee.com/tukori` | Öffnet nur externen Browser auf Tipp |

## Aktive Abhängigkeiten im Build (`app/build.gradle.kts`)

Auskommentierte Template-Abhängigkeiten (z. B. `play-services-location`, CameraX, Retrofit, Moshi, DataStore) werden **nicht** eingebunden und nicht kompiliert. Aktiv verwendet werden ausschließlich Open-Source-Bibliotheken:

- **AndroidX / Jetpack Compose / Material 3 / Lifecycle / Activity** (`androidx.*`) – Apache-2.0
- **Coil Compose** (`io.coil-kt:coil-compose:2.7.0`) – Apache-2.0
- **Room** (`androidx.room:room-runtime`, `room-ktx`, `room-compiler` via KSP) – Apache-2.0
- **Kotlin Coroutines** (`kotlinx-coroutines-android`, `kotlinx-coroutines-core`) – Apache-2.0
- **OkHttp** (`com.squareup.okhttp3:okhttp:4.10.0`) – Apache-2.0
- **Tesseract4Android** (`cz.adaptech.tesseract4android:tesseract4android:4.9.0`) + `assets/tessdata/deu.traineddata` – Apache-2.0 (100 % Offline-OCR für den Tierpass-Scanner)
- **TensorFlow Lite Task Vision** (`org.tensorflow:tensorflow-lite-task-vision:0.4.4`) – Apache-2.0 *(siehe Hinweis unten)*
- **Nur Tests:** JUnit 4, AndroidX Test, Compose UI Test, Coroutines Test, Robolectric, Room Testing, Espresso (nicht in der Release-APK).

## Offene Hinweise vor der Einreichung bei F-Droid

1. **`org.tensorflow:tensorflow-lite-task-vision:0.4.4` (Apache 2.0):**
   Das AAR enthält vorkompilierte native `.so`-Bibliotheken von Maven Central (für den lokalen `.tflite`-Import). Das offizielle Haupt-Repository von F-Droid verlangt häufig einen vollständigen Build aus Quellcode – dort kann diese Abhängigkeit Rückfragen auslösen. **Empfehlung:**
   - Für eine schnelle Veröffentlichung bietet sich **IzzyOnDroid** an (akzeptiert Open-Source-Abhängigkeiten von Maven Central direkt).
   - Für das **F-Droid Main-Repo** kannst du optional eine Variante ohne TFLite bereitstellen oder TFLite aus dem Quellcode bauen lassen, falls Reviewer das im Merge-Request anfordern.
2. **Optionale Drittanbieter-Bilddienste (`NonFreeNet`-Hinweis):**
   Ollama (selbst gehostet) ist frei; OpenRouter, Mistral Pixtral und Hugging Face sind optional und nur per Opt-in mit eigenem Schlüssel nutzbar. Im `fdroiddata`-MR offen angeben, dass die App vollständig ohne sie funktioniert.
3. **`gradle/wrapper/gradle-wrapper.jar`:**
   F-Droid entfernt `gradle-wrapper.jar` beim Build automatisch und nutzt `gradlew-fdroid` auf Basis von `gradle/wrapper/gradle-wrapper.properties`. Stelle sicher, dass dort stets eine offizielle Gradle-Version steht (aktuell: `gradle-9.3.1-bin.zip`).
4. **Herkunft der Bild-Assets dokumentieren:**
   Siehe [ASSETS.md](ASSETS.md) – vor einem Merge-Request ins F-Droid Main-Repo für `img_hero_dog_cat.jpg`, `img_hero_dog.jpg`, `img_hero_cat.jpg` und `ic_pawlens_icon.jpg` die genaue Quelle/Lizenz ergänzen.
5. **Versionierung, Git-Tags & GitHub-CI:**
   - Für automatische F-Droid-Updates bei jedem Release `versionCode` (aufsteigende Ganzzahl) und `versionName` in `app/build.gradle.kts` erhöhen und ein passendes Git-Tag (`v1.0`, `v1.1`, ...) erstellen.
   - Der aktuelle Workflow `.github/workflows/android-ci.yml` führt bei Pushes auf `main` und Pull Requests `testDebugUnitTest` sowie `assembleDebug` aus und lädt `pawlens-debug-apk` als CI-Artefakt hoch. Er erstellt aktuell **kein** signiertes GitHub-Release automatisch.
   - Vergiss nicht, bei neuen Versionen jeweils eine neue Datei `fastlane/metadata/android/{de-DE,en-US}/changelogs/<versionCode>.txt` sowie einen Eintrag in [CHANGELOG.md](CHANGELOG.md) anzulegen.
6. **Ungenutztes `secrets`-Gradle-Plugin:**
   In `app/build.gradle.kts` ist `alias(libs.plugins.secrets)` (Zeile 5 sowie der `secrets { ... }`-Block in Zeilen 72–76) noch aus dem Projekt-Template eingebunden. Es werden jedoch **keine** geheimen API-Schlüssel im Build verwendet (einzige `BuildConfig`-Nutzung ist `BuildConfig.VERSION_NAME`). Für einen strikt minimalistischen F-Droid-Fork können diese Zeilen optional entfernt werden.

## Vorlage für `fdroiddata` (`metadata/com.aistudio.pawlens.kxmpzq.yml`)

```yaml
Categories:
  - Science & Education
  - Time
License: Apache-2.0
AuthorName: tukori
SourceCode: https://github.com/TukorI/pawlens-android
IssueTracker: https://github.com/TukorI/pawlens-android/issues
Donate: https://buymeacoffee.com/tukori
AutoName: PawLens

RepoType: git
Repo: https://github.com/TukorI/pawlens-android.git

Builds:
  - versionName: '1.0'
    versionCode: 1
    commit: v1.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: '1.0'
CurrentVersionCode: 1
```
