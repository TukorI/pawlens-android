# F-Droid & IzzyOnDroid Kompatibilität & Einreichung (PawLens)

Dieses Dokument fasst den aktuellen Stand von **PawLens** (`com.aistudio.pawlens.kxmpzq`) im Hinblick auf **IzzyOnDroid** sowie die [F-Droid Inclusion Policy](https://f-droid.org/de/docs/Inclusion_Policy/) zusammen. Ergänzende Dokumente: [README.md](README.md), [CHANGELOG.md](CHANGELOG.md) und [ASSETS.md](ASSETS.md).

## Bereits erfüllt

- **Lizenz:** Apache License 2.0 ([LICENSE](LICENSE)).
- **Keine proprietären SDKs im aktiven Build:** Kein Google Play Services, kein Firebase, kein AdMob, kein Billing-SDK, keine Analytics/Crashlytics.
- **Reproduzierbare Paket-Metadaten:** `dependenciesInfo.includeInApk = false` und `dependenciesInfo.includeInBundle = false` in `app/build.gradle.kts`.
- **Kompakte Release-APK (< 30 MB für IzzyOnDroid optimiert):** `isMinifyEnabled = true`, `isShrinkResources = true`, `isCrunchPngs = true`, `localeFilters += listOf("de", "en")`, WebP-Titelgrafiken, komprimiertes OCR-Modell (`deu.traineddata`), `packaging.jniLibs.useLegacyPackaging = true`, `arm64-v8a` + `armeabi-v7a` im Standard-Release sowie optionale Einzel-ABI-Splits per `-PenableAbiSplits=true`.
- **Minimale Berechtigungen:** Nur `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` (Wiederherstellen lokaler Erinnerungen nach Neustart) sowie optional `CAMERA` (`android.hardware.camera`, `required="false"`) ausschließlich für den lokalen Offline-Barcode-Scanner (CameraX + ZXing, Abfrage erst beim Öffnen) – keine breiten Speicher-/Galerie-Berechtigungen (Android Photo Picker, SAF & temporärer Cache-`FileProvider` für `.ics`/PNG-Export) und kein GPS.
- **Kein Tracking & kein automatisches Cloud-Backup:** `android:allowBackup="false"` sowie explizite Ausschlüsse für `root`, `database`, `file` und `sharedpref` in `backup_rules.xml` und `data_extraction_rules.xml`.
- **Transport-Sicherheit:** `network_security_config.xml` blockiert unverschlüsseltes HTTP global; Ausnahmen gelten ausschließlich für `localhost`, `127.0.0.1` und `10.0.2.2` (für lokales/selbst gehostetes Ollama o. ä.).
- **Sichere Ablage optionaler Schlüssel:** API-Schlüssel für optionale Bilddienste werden verschlüsselt im Android Keystore (`AES/GCM/NoPadding`, 256-Bit) gespeichert und strikt an den jeweiligen Anbieter gebunden.
- **Offline-First & echtes Opt-in:** Alle Kernfunktionen (Verhaltensdeutung, Gift-Prüfer, gewichtsabhängiger Gift-Dosis-Rechner, Rationsrechner, Tierpass inkl. Impfstatus-Ampel & StIKo-Vet-Vorlagen, Notfallmodus inkl. Offline-QR mit Helligkeits-Boost, Sperrbildschirm-Karte & Praxis-Kartenlink, mehrseitige OCR mit Zuschneiden/Drehen, Barcode-Scanner, wiederkehrende Erinnerungen, `.ics`-Kalenderexport, ZIP-/JSON-Backup inkl. 30-Tage-Erinnerung & Import-Vorschau sowie PDF-Export) arbeiten ohne Internet. Wikipedia, DuckDuckGo, Open Pet Food Facts, OpenStreetMap (Nominatim & Overpass ohne GPS), Open-Meteo (Gassi-Wetter ohne GPS) sowie optionale externe Bilddienste sind standardmäßig **aus** und lassen sich in den *Einstellungen* (Tab *Optionen*) aktivieren.
- **Vollständig kostenlos & ohne Feature-Limits:** Alle Funktionen (unbegrenzte Tierprofile, Gesundheitseinträge, Verlauf, Foto-Scans, PDF-Export, JSON-/ZIP-Backup inkl. Fotos, Gewichtskurve & Countdowns) sind dauerhaft freigeschaltet. *Buy Me a Coffee* dient ausschließlich als freiwillige Spendenmöglichkeit.
- **Offline-Tierpass-OCR & Barcode-Scanner gebündelt:** `app/src/main/assets/tessdata/deu.traineddata` (`tesseract-ocr/tessdata_fast`, Apache-2.0) sowie ZXing Core (`3.5.3`, Apache-2.0) sind direkt enthalten.
- **Fastlane-Metadaten komplett:** `fastlane/metadata/android/{de-DE,en-US}/` enthält `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/1.txt`, `4.txt`, `5.txt`, `images/icon.png` (512×512 PNG) und 7 echte App-Screenshots (`images/phoneScreenshots/1.png` … `7.png`).
- **Automatisches Release-Workflow-Setup:** `.github/workflows/release.yml` baut bei Git-Tags (`v*`) die signierte Release-APK sowie optionale Einzel-ABI-APKs (`arm64-v8a`, `armeabi-v7a`), prüft die 30-MB-IzzyOnDroid-Grenze im Log und veröffentlicht alle Artefakte inkl. SHA-256-Prüfsummen direkt als GitHub Release.
- **Spenden-Metadaten:** `.github/FUNDING.yml` verweist auf `https://buymeacoffee.com/tukori`.

## Schnellster Weg: Aufnahme bei IzzyOnDroid

IzzyOnDroid lädt deine signierten Release-APKs automatisch von **GitHub Releases** und liest Beschreibungen, Icon & Screenshots direkt aus `fastlane/metadata/android/`.

### Checkliste (einmalig ausführen)
1. **Screenshots bei Bedarf neu erzeugen (bereits enthalten):**
   7 echte App-Screenshots liegen bereits unter `fastlane/metadata/android/{de-DE,en-US}/images/phoneScreenshots/1.png` … `7.png` (Startseite, Gift-Prüfer, Tierpass, Termine/Wetter/Gewicht, Rassenlexikon, Einstellungen, Notfallmodus). Bei Design-Änderungen lassen sie sich jederzeit reproduzierbar neu rendern:
   ```bash
   GENERATE_SCREENSHOTS=1 ./gradlew :app:testDebugUnitTest --tests "com.example.StoreScreenshotGeneratorTest"
   ```
2. **Release-Keystore einmalig erstellen & in GitHub Secrets hinterlegen:**
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias pawlens-key
   base64 -w 0 my-upload-key.jks
   ```
   Hinterlege in GitHub unter **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64` (Ausgabe von `base64`)
   - `STORE_PASSWORD`
   - `KEY_ALIAS` (Standard im Workflow: `pawlens-key`)
   - `KEY_PASSWORD`
   *(Wichtig: `my-upload-key.jks` sicher lokal aufbewahren und **niemals** ins Git-Repo committen!)*
3. **Release taggen (z. B. `v1.3.0`):**
   ```bash
   git tag v1.3.0
   git push origin v1.3.0
   ```
   `.github/workflows/release.yml` baut automatisch `pawlens-v1.3.0.apk` sowie kleinere Einzel-ABI-APKs (`pawlens-v1.3.0-arm64-v8a.apk`, `pawlens-v1.3.0-armeabi-v7a.apk`), erzeugt SHA-256-Prüfsummen und erstellt (oder aktualisiert) das GitHub Release.
4. **Inclusion Request bei IzzyOnDroid stellen:**
   Öffne ein neues Issue im [IzzyOnDroid-Repository auf Codeberg](https://codeberg.org/IzzyOnDroid/repo/issues) mit folgenden Angaben:
   - **App Name:** PawLens
   - **Package ID:** `com.aistudio.pawlens.kxmpzq` *(Hinweis: nach dem ersten öffentlichen Release nicht mehr ändern.)*
   - **License:** Apache-2.0
   - **Source / Releases:** `https://github.com/TukorI/pawlens-android`
   - **Fastlane metadata:** vorhanden unter `fastlane/metadata/android/` (inkl. Icon & 7 Screenshots)
   - **Hinweis:** 100 % offline-first, alle Funktionen ohne Paywall/Limits freigeschaltet, keine Tracker/Werbung/Play Services; `CAMERA` nur auf Abruf für den lokalen ZXing-Barcode-Scanner; optionale Online-Dienste (Wikipedia, DuckDuckGo, Open Pet Food Facts, OpenStreetMap, Open-Meteo, Ollama/Vision) sind standardmäßig deaktiviert.

## IzzyOnDroid vs. offizielles F-Droid-Hauptrepository

| Kriterium | IzzyOnDroid | F-Droid Main |
| --- | --- | --- |
| Lizenz (`Apache-2.0`) | Erfüllt | Erfüllt |
| Keine Tracker / keine Play Services | Erfüllt | Erfüllt |
| `dependenciesInfo` (APK & AAB aus) | Erfüllt | Erfüllt |
| Kompakte Release-APK (Ziel < 30 MB) | Optimiert (ARM-ABIs + komprimierte `.so` + R8; Größe wird im CI-Log ausgegeben) | Kein 30-MB-Limit |
| Fastlane-Metadaten (`de-DE` / `en-US` + Icon + 7 Screenshots) | Erfüllt | Erfüllt |
| `tensorflow-lite-task-vision:0.4.4` & `tesseract4android:4.9.0` (vorkompilierte `.so`) | **In der Regel direkt akzeptiert** | **Rückfrage wahrscheinlich** (F-Droid baut native Bibliotheken bevorzugt aus Quellcode) |
| Optionale Drittanbieter-Bilddienste (Opt-in) | Erfüllt | Transparent im MR angeben (`NonFreeNet`-Hinweis prüfen) |
| Vollständig ungesperrte FOSS-Funktionen | Erfüllt (kein Pro-Gating; Spende rein freiwillig) | Erfüllt |

## Berechtigungen & Datenspeicherung

| Bereich | Wert / Ort | Zweck |
| --- | --- | --- |
| `VIBRATE` | `AndroidManifest.xml` | Haptisches Feedback |
| `INTERNET`, `ACCESS_NETWORK_STATE` | `AndroidManifest.xml` | Nur für Opt-in-Online-Dienste (Wikipedia, DuckDuckGo, Open Pet Food Facts, OpenStreetMap, Open-Meteo & optionale Bilddienste) |
| `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` | `AndroidManifest.xml` | Lokale Erinnerungen für Impfungen, Wurmkuren & Tierarzttermine (inkl. Wiederherstellung nach Neustart) |
| `CAMERA` (`required="false"`) | `AndroidManifest.xml` | Optional, nur beim Öffnen des lokalen Offline-Barcode-Scanners (CameraX + ZXing). Es werden keine Kamerabilder gespeichert oder gesendet. |
| Tierdaten, Futter & Verlauf | Lokale Room-SQLite-Datenbank | Profile, Einträge, Gewicht, eigene Futtermittel, Deutungen |
| Tierfotos & Titelbild | `filesDir/pet_photos/` & `filesDir/hero_banner/` | Lokal gespeichert, optional im ZIP-Backup enthalten, beim Löschen entfernt |
| Importierte `.tflite`-Modelle | Interner App-Speicher | Ausschließlich durch Nutzer importiert, nicht im Repository |
| `allowBackup` | `false` (+ `backup_rules.xml` / `data_extraction_rules.xml`) | Kein automatisches Cloud-Backup oder Geräte-Transfer |

## Optionale Netzwerk-Endpunkte (alle standardmäßig aus)

| Dienst | Endpunkt | Typ |
| --- | --- | --- |
| Wikipedia (DE / EN) | `https://de.wikipedia.org/api/rest_v1/page/summary/...` & `https://en.wikipedia.org/api/rest_v1/page/summary/...` | Frei, Opt-in (Text) |
| DuckDuckGo | `https://api.duckduckgo.com/?q=...&format=json&no_html=1&skip_disambig=1` | Opt-in (Text) |
| Open Pet Food Facts | `https://world.openpetfoodfacts.org/cgi/search.pl` & `/api/v2/product/...` | Frei (ODbL), Opt-in (Futter-Nährwerte & Barcode-Abruf) |
| OpenStreetMap Nominatim | `https://nominatim.openstreetmap.org/search` | Frei (ODbL), Opt-in (PLZ/Ort-Suche ohne GPS) |
| OpenStreetMap Overpass API | `https://overpass-api.de/api/interpreter` | Frei (ODbL), Opt-in (Tierärzte, Kliniken & Hundewiesen) |
| Open-Meteo | `https://api.open-meteo.com/v1/forecast` | Frei, ohne API-Key, Opt-in (Gassi-Wetter & Pfotenschutz per PLZ/Ort ohne GPS) |
| Ollama | `http://127.0.0.1:11434/api/chat` (Standard) | Selbst gehostet, frei, Opt-in |
| OpenRouter | `https://openrouter.ai/api/v1/chat/completions` | Drittanbieter, eigener Schlüssel, Opt-in |
| Mistral Pixtral | `https://api.mistral.ai/v1/chat/completions` | Drittanbieter, eigener Schlüssel, Opt-in |
| Hugging Face | `https://router.huggingface.co/v1/chat/completions` | Drittanbieter, eigener Schlüssel, Opt-in |
| Eigener Endpunkt | Frei konfigurierbare `https://`-URL (lokal optional `http://`) | Nutzerdefiniert, Opt-in |
| Unterstützung (Link) | `https://buymeacoffee.com/tukori` | Öffnet nur externen Browser auf Tipp |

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
  - versionName: '1.3.0'
    versionCode: 5
    commit: v1.3.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: '1.3.0'
CurrentVersionCode: 5
```
