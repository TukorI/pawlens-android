# F-Droid & IzzyOnDroid Kompatibilität & Einreichung (PawLens)

Dieses Dokument fasst den aktuellen Stand von **PawLens** (`com.aistudio.pawlens.kxmpzq`) im Hinblick auf **IzzyOnDroid** sowie die [F-Droid Inclusion Policy](https://f-droid.org/de/docs/Inclusion_Policy/) zusammen. Ergänzende Dokumente: [README.md](README.md), [CHANGELOG.md](CHANGELOG.md) und [ASSETS.md](ASSETS.md).

## Bereits erfüllt

- **Lizenz:** Apache License 2.0 ([LICENSE](LICENSE)).
- **Keine proprietären SDKs im aktiven Build:** Kein Google Play Services, kein Firebase, kein AdMob, kein Billing-SDK, keine Analytics/Crashlytics.
- **Reproduzierbare Paket-Metadaten:** `dependenciesInfo.includeInApk = false` und `dependenciesInfo.includeInBundle = false` in `app/build.gradle.kts`.
- **Kompakte Release-APK (< 30 MB für IzzyOnDroid):** `isMinifyEnabled = true`, `isShrinkResources = true`, `packaging.jniLibs.useLegacyPackaging = true` und `arm64-v8a` + `armeabi-v7a` im Release-Build.
- **Minimale Berechtigungen:** Nur `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` und `RECEIVE_BOOT_COMPLETED` (Wiederherstellen lokaler Erinnerungen nach Neustart) – keine breiten Speicher-/Galerie-Berechtigungen (Android Photo Picker & SAF).
- **Kein Tracking & kein automatisches Cloud-Backup:** `android:allowBackup="false"` sowie explizite Ausschlüsse für `root`, `database`, `file` und `sharedpref` in `backup_rules.xml` und `data_extraction_rules.xml`.
- **Transport-Sicherheit:** `network_security_config.xml` blockiert unverschlüsseltes HTTP global; Ausnahmen gelten ausschließlich für `localhost`, `127.0.0.1` und `10.0.2.2` (für lokales/selbst gehostetes Ollama o. ä.).
- **Sichere Ablage optionaler Schlüssel:** API-Schlüssel für optionale Bilddienste werden verschlüsselt im Android Keystore (`AES/GCM/NoPadding`, 256-Bit) gespeichert und strikt an den jeweiligen Anbieter gebunden.
- **Offline-First & echtes Opt-in:** Alle Kernfunktionen arbeiten ohne Internet. Wikipedia, DuckDuckGo, Open Pet Food Facts, OpenStreetMap (Nominatim & Overpass ohne GPS) sowie optionale externe Bilddienste sind standardmäßig **aus** und lassen sich in den *Einstellungen* (Tab *Optionen*) aktivieren.
- **Vollständig kostenlos & ohne Feature-Limits:** Alle Funktionen (unbegrenzte Tierprofile, Gesundheitseinträge, Verlauf, Foto-Scans, PDF-Export, JSON-Backup, Gewichtskurve & Countdowns) sind dauerhaft freigeschaltet. *Buy Me a Coffee* dient ausschließlich als freiwillige Spendenmöglichkeit.
- **Offline-Tierpass-OCR gebündelt:** `app/src/main/assets/tessdata/deu.traineddata` (`tesseract-ocr/tessdata_fast`, Apache-2.0) ist enthalten.
- **Fastlane-Metadaten komplett:** `fastlane/metadata/android/{de-DE,en-US}/` enthält `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/1.txt` sowie `images/icon.png` (512×512 PNG).
- **Automatisches Release-Workflow-Setup:** `.github/workflows/release.yml` baut bei Git-Tags (`v*`) die signierte Release-APK und veröffentlicht sie inkl. SHA-256-Prüfsumme direkt als GitHub Release (für IzzyOnDroid).
- **Spenden-Metadaten:** `.github/FUNDING.yml` verweist auf `https://buymeacoffee.com/tukori`.

## Schnellster Weg: Aufnahme bei IzzyOnDroid

IzzyOnDroid lädt deine signierten Release-APKs automatisch von **GitHub Releases** und liest Beschreibungen, Icon & Screenshots direkt aus `fastlane/metadata/android/`.

### Checkliste (einmalig ausführen)
1. **Echte Screenshots hinzufügen (empfohlen):**
   Lege 3–6 echte Smartphone-Screenshots (PNG/JPG, z. B. Startseite, Gift-Prüfer, Futterrechner, Tierpass, Einstellungen) ab unter:
   - `fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png` … `5.png`
   - `fastlane/metadata/android/en-US/images/phoneScreenshots/1.png` … `5.png`
2. **Release-Keystore einmalig erstellen & in GitHub Secrets hinterlegen:**
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   base64 -w 0 my-upload-key.jks
   ```
   Hinterlege in GitHub unter **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64` (Ausgabe von `base64`)
   - `STORE_PASSWORD`
   - `KEY_ALIAS` (z. B. `upload`)
   - `KEY_PASSWORD`
   *(Wichtig: `my-upload-key.jks` sicher lokal aufbewahren und **niemals** ins Git-Repo committen!)*
3. **Erstes Release taggen (`v1.0`):**
   ```bash
   git tag v1.0
   git push origin v1.0
   ```
   `.github/workflows/release.yml` baut automatisch `pawlens-v1.0.apk` und erstellt das GitHub Release.
4. **Inclusion Request bei IzzyOnDroid stellen:**
   Öffne ein neues Issue im [IzzyOnDroid-Repository](https://gitlab.com/IzzyOnDroid/repo/-/issues) mit folgenden Angaben:
   - **App Name:** PawLens
   - **Package ID:** `com.aistudio.pawlens.kxmpzq`
   - **License:** Apache-2.0
   - **Source / Releases:** `https://github.com/TukorI/pawlens-android`
   - **Fastlane metadata:** vorhanden unter `fastlane/metadata/android/`
   - **Hinweis:** 100 % offline-first, alle Funktionen ohne Paywall/Limits freigeschaltet, keine Tracker/Werbung/Play Services; optionale Online-Dienste (Wikipedia, DuckDuckGo, Open Pet Food Facts, OpenStreetMap, Ollama/Vision) sind standardmäßig deaktiviert.

## IzzyOnDroid vs. offizielles F-Droid-Hauptrepository

| Kriterium | IzzyOnDroid | F-Droid Main |
| --- | --- | --- |
| Lizenz (`Apache-2.0`) | Erfüllt | Erfüllt |
| Keine Tracker / keine Play Services | Erfüllt | Erfüllt |
| `dependenciesInfo` (APK & AAB aus) | Erfüllt | Erfüllt |
| Release-APK < 30 MB | Erfüllt (ARM-ABIs + komprimierte `.so` + R8) | Kein 30-MB-Limit |
| Fastlane-Metadaten (`de-DE` / `en-US` + `icon.png`) | Erfüllt | Erfüllt |
| `tensorflow-lite-task-vision:0.4.4` & `tesseract4android` (vorkompilierte `.so` von Maven Central) | **In der Regel direkt akzeptiert** | **Rückfrage wahrscheinlich** (F-Droid baut native Bibliotheken bevorzugt aus Quellcode) |
| Optionale Drittanbieter-Bilddienste (Opt-in) | Erfüllt | Transparent im MR angeben (`NonFreeNet`-Hinweis prüfen) |
| Vollständig ungesperrte FOSS-Funktionen | Erfüllt (kein Pro-Gating; Spende rein freiwillig) | Erfüllt |

## Berechtigungen & Datenspeicherung

| Bereich | Wert / Ort | Zweck |
| --- | --- | --- |
| `VIBRATE` | `AndroidManifest.xml` | Haptisches Feedback |
| `INTERNET`, `ACCESS_NETWORK_STATE` | `AndroidManifest.xml` | Nur für Opt-in-Online-Dienste (Wikipedia, DuckDuckGo, Open Pet Food Facts, OpenStreetMap & optionale Bilddienste) |
| `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` | `AndroidManifest.xml` | Lokale Erinnerungen für Impfungen, Wurmkuren & Tierarzttermine (inkl. Wiederherstellung nach Neustart) |
| Tierdaten, Futter & Verlauf | Lokale Room-SQLite-Datenbank | Profile, Einträge, Gewicht, eigene Futtermittel, Deutungen |
| Tierfotos | `filesDir/pet_photos/pet_<id>.jpg` | Maximal 1024 px JPEG, Qualität 86 %, wird beim Löschen entfernt |
| Importierte `.tflite`-Modelle | Interner App-Speicher | Ausschließlich durch Nutzer importiert, nicht im Repository |
| `allowBackup` | `false` (+ `backup_rules.xml` / `data_extraction_rules.xml`) | Kein automatisches Cloud-Backup oder Geräte-Transfer |

## Optionale Netzwerk-Endpunkte (alle standardmäßig aus)

| Dienst | Endpunkt | Typ |
| --- | --- | --- |
| Wikipedia (DE) | `https://de.wikipedia.org/api/rest_v1/page/summary/...` | Frei, Opt-in (Text) |
| DuckDuckGo | `https://api.duckduckgo.com/?q=...&format=json&no_html=1&skip_disambig=1` | Opt-in (Text) |
| Open Pet Food Facts | `https://world.openpetfoodfacts.org/cgi/search.pl` & `/api/v2/product/...` | Frei (ODbL), Opt-in (Futter-Nährwerte) |
| OpenStreetMap Nominatim | `https://nominatim.openstreetmap.org/search` | Frei (ODbL), Opt-in (PLZ/Ort-Suche ohne GPS) |
| OpenStreetMap Overpass API | `https://overpass-api.de/api/interpreter` | Frei (ODbL), Opt-in (Tierärzte, Kliniken & Hundewiesen) |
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
