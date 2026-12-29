# 🐾 PawLens – Offene Alltags-App & Verhaltensdeutung für Hund und Katze

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://android.com)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue.svg)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-orange.svg)](https://m3.material.io)
[![Privacy](https://img.shields.io/badge/Privacy-Offline%20First-success.svg)](#datenschutz--open-source)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-Ready%20(see%20FDROID.md)-1976D2.svg)](FDROID.md)
[![Buy Me A Coffee](https://img.shields.io/badge/Support-Buy%20Me%20A%20Coffee-yellow.svg)](https://buymeacoffee.com/tukori)

**PawLens** ist eine werbefreie, datenschutzfreundliche Android-App für Hunde- und Katzenhalter. Sie vereint eine verständliche Verhaltensdeutung, ein lokales Rassenlexikon, einen Giftstoff-Prüfer und einen privaten Gesundheitspass in einer modernen Material-Design-3-Oberfläche.

---

## 🌟 Hauptfunktionen

### 1. 🔍 Verhaltensdeutung
- **Dynamisches & anpassbares Titelbild**: Zeigt automatisch das Foto deines gewählten Tierprofils oder wechselt passend zwischen Hund und Katze – alternativ kannst du jederzeit ein festes Tiermotiv (Hund & Katze, Hund, Katze) oder ein eigenes Foto per Android Photo Picker auswählen.
- **Körpersprache einordnen**: Strukturierte Einschätzung von Ohren, Rute, Augen, Maul und Körperhaltung sowie Alltagssituationen (*Merkmale* und *Foto & Text*).
- **Fundierte Grundlagen**: Orientiert an den Beschwichtigungssignalen nach Turid Rugaas und gängiger Katzensprache.
- **Rassespezifische Hinweise**: Berücksichtigt Besonderheiten aus dem manuell gewählten Profil oder der Rassenliste – etwa beim Golden Retriever, Cockapoo, Pudel, Cocker Spaniel, bei der Französischen Bulldogge oder der Maine Coon.
- **Klare Empfehlungen & Verlauf**: Zeigt Stresspegel, „Empfohlene Reaktionen“, „Unbedingt vermeiden“ und speichert Deutungen auf Wunsch im lokalen Verlauf.

### 2. 🐕 Wissen & Lokales Rassenlexikon (Hund & Katze)
- **Signale & Ratgeber**: Lokale Artikel zu Beschwichtigungssignalen, Katzensprache und Alltagssituationen.
- **Rassenprofile**: Beliebte Hunde- und Katzenrassen mit Wesen, Bewegungsbedarf, Fellpflege, Körpersprache und typischen Gesundheitsthemen – auch direkt als Schnellauswahl auf der Startseite nutzbar.

### 3. 🍫 Futter- & Giftstoff-Prüfer
- Durchsuchbare Übersicht (Xylit/Birkenzucker, Schokolade/Theobromin, Weintrauben/Rosinen, Lilien für Katzen, Macadamia-Nüsse und mehr).
- Ampelsystem: Rot (Hochgiftig / Notfall), Gelb (Gefahr / Unverträglich), Grün (Sicherer Snack).
- Kurzleitfaden bei Vergiftungsverdacht.

### 4. ⚖️ Futter- & Rationsrechner
- Berechnung des Ruheenergiebedarfs (RER = 70 × kg^0,75) nach FEDIAF-Orientierungswerten.
- Schätzt die tägliche Menge für Nass- und Trockenfutter nach Aktivität und Lebensphase.

### 5. 💉 Tierpass & Gesundheitsverlauf (lokal mit Room)
- Mehrere Tierprofile mit lokalem Tierfoto (Android Photo Picker), Alter, Rasse und Chipnummer.
- Dokumentation von Impfungen, Wurmkuren, Tierarztbesuchen und Gewichtsverlauf (inkl. nativem Gewichtsdiagramm und **Erinnerungs-Countdown** für anstehende oder überfällige Termine).
- Lokale Erinnerungen per Kalender-Auswahl (**DatePicker**), Tierarzt-Notfallkarte, druckbarer **PDF-Tierpass mit eingebettetem Tierfoto**, **JSON-Backup/Import** (Text- & Termindaten) sowie Schnellwechsel direkt zwischen Scanner und Tierpass.
- Alle Einträge bleiben ausschließlich auf dem Gerät.

### 6. 🌐 Optionale Online-Dienste (ohne Google & ohne GPS)
- Standardmäßig in den *Einstellungen* (Tab *Optionen*) deaktiviert – erst nach Opt-in aktiv:
  - **Wikipedia (DE) & DuckDuckGo**: Freie Text- und Wissenssuche.
  - **Open Pet Food Facts**: Nährwerte & Kalorien bekannter Futtermarken abrufen.
  - **OpenStreetMap (Nominatim & Overpass API)**: Tierärzte, Tierkliniken & Hundewiesen in der Nähe **rein per PLZ/Ort ohne GPS-Berechtigung** finden – inklusive Direkt-Anruf, Kartenlink und Übernahme als Notfallkontakt.
- **Wichtig zum Foto-Status**: Wikipedia und DuckDuckGo sind reine Textdienste und können keine Fotos auswerten.

---

## 🔒 Datenschutz & Fotoerkennung

- **Keine Werbung & keine Limits**: Keine Anzeigen, keine In-App-Käufe, kein Abo – alle Funktionen sind dauerhaft frei nutzbar (*Buy Me a Coffee* ist rein freiwillig).
- **Lokal zuerst**: Alle Kernfunktionen laufen ohne Internetverbindung.
- **Keine Tracking-Cookies**: Keine Nutzerprofile, kein automatisches Android-Cloud-Backup, keine Standort-/GPS-Berechtigung.
- **Opt-in-Online-Dienste**: Anfragen an Wikipedia, DuckDuckGo, Open Pet Food Facts oder OpenStreetMap werden erst nach Aktivierung unter *Optionen → Einstellungen* gesendet; erst dann entsteht externer Netzwerkverkehr.
- **Fotoerkennung ohne Google (zwei Wege eingebaut)**:
  1. **Lokales `.tflite`-Rassenmodell (100 % offline)**: Standardmäßig ist noch keine `.tflite`-Datei im Repository gebündelt (um Lizenz und APK-Größe sauber zu halten). Unter *Optionen → Lokales .tflite-Rassenmodell* kannst du ein eigenes Bildklassifikations-Modell mit TFLite-Metadaten (z. B. trainiert auf *Stanford Dogs* oder *Oxford-IIIT Pet*) direkt importieren. Die App prüft Header und Kompatibilität lokal und übersetzt bekannte englische Rasse-Labels ins Deutsche.
  2. **Optionale offene Bilderkennung (Opt-in, standardmäßig aus)**: Unter *Optionen → Optionale offene Bilderkennung* kannst du auf Wunsch **Ollama** (selbst gehostet, z. B. Qwen2.5-VL oder LLaVA), **OpenRouter**, **Mistral Pixtral**, **Hugging Face** oder einen eigenen OpenAI-kompatiblen Endpunkt verbinden. Eigene API-Schlüssel werden verschlüsselt im **Android Keystore (AES-GCM)** gespeichert und niemals im Quellcode hinterlegt. Fotos werden vor dem Versand lokal auf maximal 1024 px verkleinert.
- **F-Droid & Nachweise**: Siehe [FDROID.md](FDROID.md) (Compliance-Checkliste, Berechtigungen, Netzwerk-Endpunkte, `fdroiddata`-Vorlage), [ASSETS.md](ASSETS.md) (Grafik-/Lizenzherkunft) und [CHANGELOG.md](CHANGELOG.md) (Versionshistorie). Store-Metadaten liegen unter `fastlane/metadata/android/`.
- **Navigation & Design**: Die App nutzt 5 Bereiche (*Deutung*, *Futter*, *Tierpass*, *Lexikon*, *Optionen*) und unterstützt frei wählbare Designs (**System / Hell / Dunkel**) sowie lokal gebündelte Schriftarten (*Fraunces* & *Plus Jakarta Sans*, SIL OFL 1.1) ohne Werbung oder Tracking.
- **Lokale Speicherung & Sicherheit**: Tierfotos (`filesDir/pet_photos/pet_<id>.jpg`, max. 1024 px JPEG) und optionale eigene Titelbilder (`filesDir/hero_banner/hero_custom.jpg`, max. 1440 px JPEG) landen ausschließlich im privaten App-Speicher und werden bei *Alle Daten löschen* samt Live-Suche- und Design-Einstellung zurückgesetzt; `allowBackup` ist deaktiviert (`backup_rules.xml`, `data_extraction_rules.xml`); unverschlüsseltes HTTP ist über `network_security_config.xml` global gesperrt (Ausnahmen nur für `localhost`, `127.0.0.1` und `10.0.2.2`).

---

## 🛠 Technik

- **Sprache**: 100 % Kotlin
- **Oberfläche**: Jetpack Compose (Material 3, `dynamicColor = false`, lokal gebündelte Schriften *Fraunces* & *Plus Jakarta Sans*)
- **Bildladung**: Coil Compose für asynchrones Laden lokaler Tier- und Titelbilder
- **Architektur**: MVVM mit Kotlin Coroutines, Flow und `ViewModelProvider.Factory`
- **Lokale Datenbank**: Room SQLite
- **Netzwerk**: OkHttp für optionale Wikipedia-, DuckDuckGo-, Open-Pet-Food-Facts- & OpenStreetMap-APIs (Nominatim/Overpass) sowie optionale Bilddienste
- **Vorbereitete Bildanalyse**: TensorFlow Lite Task Vision (`0.4.4`, aktuell ohne mitgeliefertes Modell)
- **Plattform**: Android `minSdk 24` / `compileSdk 37` / `targetSdk 37` (Java 11 / Kotlin DSL)
- **CI**: GitHub Actions (`.github/workflows/android-ci.yml`) führt bei Pushes auf `main` und PRs `testDebugUnitTest` sowie `assembleDebug` aus und lädt `pawlens-debug-apk` als Artefakt hoch (kein automatisches Release-Signing).

---

## 🚀 Bauen & Starten (Build & Run)

```bash
# Repository klonen
git clone https://github.com/TukorI/pawlens-android.git
cd pawlens-android

# Debug APK kompilieren
./gradlew assembleDebug

# Lokale Tests ausführen
./gradlew testDebugUnitTest
```

Weitere Dokumentation: [CHANGELOG.md](CHANGELOG.md) · [FDROID.md](FDROID.md) · [ASSETS.md](ASSETS.md)

---

## ☕ Projekt unterstützen

PawLens wird als freies Open-Source-Projekt gepflegt. Wenn dir die App gefällt und du die Weiterentwicklung unterstützen möchtest:

👉 [**Buy Me a Coffee (tukori)**](https://buymeacoffee.com/tukori)

---

## 📄 Lizenz

Dieses Projekt ist unter der **Apache 2.0 Lizenz** lizenziert – siehe [LICENSE](LICENSE) für Details.
