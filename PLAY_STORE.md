# Google Play Store Checkliste & Store-Texte (PawLens)

Diese Datei enthält alle vorbereiteten Texte, Antworten für die Play-Console-Formulare sowie die konkrete Schritt-für-Schritt-Anleitung für **PawLens** (`app.pawlens.android`).

---

## 1. Einmalige Vorbereitung auf GitHub

1. **Datenschutzerklärung kostenlos per GitHub Pages aktivieren:**
   - Auf GitHub: **Settings → Pages**
   - Source: **Deploy from a branch** → Branch **`main`**, Ordner **`/docs`** → **Save**
   - Nach ca. 1–2 Minuten ist deine zweisprachige Datenschutzerklärung live unter:
     `https://tukori.github.io/pawlens-android/privacy-policy.html`
   - Diese URL trägst du in der Google Play Console unter **App-Inhalte → Datenschutzerklärung** ein.

2. **Signierte `.aab`-Datei für Google Play holen:**
   - Nach dem Push auf GitHub: entweder einen neuen Release-Tag erstellen (z. B. `v1.3.1` nach `versionCode = 6`) **oder** unter **Actions → Release APK & Play Store AAB → Run workflow** manuell starten.
   - Unten im fertigen Workflow-Lauf findest du unter **Artifacts** die Datei **`pawlens-play-store-aab`** (`.aab`).
   - Diese `.aab`-Datei lädst du in der Play Console im Track **Geschlossener Test** hoch.
   - **Wichtig:** Hebe deine lokale `my-upload-key.jks` dauerhaft sicher auf – Play App Signing nutzt sie als Upload-Schlüssel für alle künftigen Updates.

---

## 2. Store-Grafiken (bereits im Projekt vorhanden)

| Asset | Vorgabe Play Store | Datei im Repo |
| --- | --- | --- |
| App-Icon | 512 × 512 PNG | `fastlane/metadata/android/de-DE/images/icon.png` |
| Feature-Grafik | 1024 × 500 PNG | `fastlane/metadata/android/de-DE/images/featureGraphic.png` (und `en-US`) |
| Smartphone-Screenshots (DE) | 9:16 (`1080 × 1920`) | `fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png` … `7.png` |
| Smartphone-Screenshots (EN) | 9:16 (`1080 × 1920`) | `fastlane/metadata/android/en-US/images/phoneScreenshots/1.png` … `7.png` |
| 7"-Tablet-Screenshots (DE & EN) | 16:9 (`1920 × 1080`) | `fastlane/metadata/android/{de-DE,en-US}/images/sevenInchScreenshots/1.png` … `6.png` |
| 10"-Tablet-Screenshots (DE & EN) | 16:9 (`2560 × 1440`) | `fastlane/metadata/android/{de-DE,en-US}/images/tenInchScreenshots/1.png` … `6.png` |

---

## 3. Store-Texte (zum 1:1-Kopieren)

### Deutsch (`de-DE`)

- **App-Name** *(max. 30 Zeichen)*:
  `PawLens`
- **Kurzbeschreibung** *(max. 80 Zeichen)*:
  `Offline-Begleiter für Hund & Katze: Tierpass, Gift-Prüfer & Verhaltensdeutung`
- **Vollständige Beschreibung** *(max. 4.000 Zeichen)*:
  ```text
  PawLens ist ein werbefreier Offline-Begleiter für Hunde- und Katzenhalter – lokal gespeichert, ohne Tracking und ohne Account-Pflicht.

  Funktionen im Überblick:
  • Verhaltensdeutung: Strukturierte Einordnung von Ohren, Rute, Augen, Maul, Körperhaltung und Alltagssituationen für Hunde und Katzen.
  • Digitaler Tierpass & Gesundheit: Unbegrenzte Tierprofile mit Foto, Impfstatus-Ampel, Offline-Impfvorlagen (StIKo Vet), Medikamenten- & Dosierungsplaner mit täglichem Abhaken, Tierarztkosten-Übersicht pro Jahr und Kategorie, 1-Tipp-Notfallmodus (Tierarzt-Anruf, Praxis-Kartenlink, Dosiergewicht, kopierbare Chipnummer, Offline-QR-Code mit Helligkeits-Boost, Sperrbildschirm-Karte & Erste Hilfe), mehrseitiger Offline-Impfpass-Scan (OCR mit Zuschneiden & Drehen), Gewichtskurve, wiederkehrende Erinnerungen (+1/+3/+6/+12 Monate), .ics-Kalenderexport, ZIP-/JSON-Backup mit Vorschau sowie PDF-Export.
  • Gift-Prüfer & Dosis-Rechner: Durchsuchbare Übersicht mit Ampel-Bewertung (giftig, Vorsicht, unbedenklich), gewichtsabhängigem Gift-Dosis-Rechner (z. B. Schokolade, Xylit, Trauben, Schmerzmittel) und Freitext-Prüfung.
  • Rationsrechner, Futterkatalog & Offline-Barcode-Scanner: Kalorien- und Portionsrechner nach FEDIAF-Richtwerten mit über 40 kuratierten Futtermarken, eigenen Futtermitteln, lokalem EAN/UPC-Barcode-Scanner und optionalem Open-Pet-Food-Facts-Abruf.
  • Tierärzte, Hundewiesen & Gassi-Wetter (optional): Suche nach Tierärzten, Kliniken und Hundewiesen per Postleitzahl oder Ort über OpenStreetMap sowie Pfotenschutz-Wetter (heißer Asphalt, Frost, Streusalz, Gewitter) über Open-Meteo – komplett ohne GPS-Berechtigung.
  • Wissen & Rassenlexikon: Über 40 Hunde- und Katzenrassen, Artikel zur Körpersprache und lokaler Fragen-Ratgeber.

  Datenschutz & Kontrolle:
  • Vollständig offline nutzbar – alle persönlichen Daten bleiben ausschließlich auf deinem Gerät.
  • Keine Werbung, kein Tracking, keine Standortberechtigung und keine breiten Speicherberechtigungen (nutzt Android Photo Picker).
  • Die Kamera-Berechtigung wird optional ausschließlich beim Öffnen des lokalen Barcode-Scanners angefragt.
  • Optionale Online-Dienste sind standardmäßig deaktiviert und lassen sich jederzeit in den Einstellungen an- oder abschalten.

  Hinweis: Alle Inhalte dienen ausschließlich der allgemeinen Information und ersetzen keine tierärztliche Beratung, Diagnose oder Behandlung.
  ```

### English (`en-US`)

- **App Name** *(max. 30 chars)*:
  `PawLens`
- **Short description** *(max. 80 chars)*:
  `Offline pet companion with passport, toxic food checker, and behavior guide`
- **Full description** *(max. 4,000 chars)*:
  ```text
  PawLens is an ad-free, offline-first companion for dog and cat owners – private, local-first, and without accounts or tracking.

  Key Features:
  • Behavior Guide: Structured interpretation of ears, tail, eyes, mouth, posture, and everyday situations for dogs and cats.
  • Pet Passport & Health: Unlimited pet profiles with photos, vaccination traffic-light status, offline StIKo Vet vaccination templates, medication & dosage planner with daily check-off, yearly vet expense overview by category, 1-tap emergency mode (direct vet call, clinic maps shortcut, dosing weight, copyable microchip, offline QR code with brightness boost, lockscreen PNG card & first aid), multi-page offline passport OCR (with crop & rotate), weight chart, recurring reminders (+1/+3/+6/+12 months), .ics calendar export, ZIP/JSON backup with preview, and PDF passport export.
  • Toxic Food Checker & Dose Estimator: Searchable reference with traffic-light ratings (toxic, caution, safe), weight-based toxic dose estimator (chocolate, xylitol, grapes, painkillers, etc.), and free-text check.
  • Ration Calculator, Food Catalog & Offline Barcode Scanner: FEDIAF-based calorie and daily portion calculator with 40+ curated brands, custom foods, on-device EAN/UPC barcode scanner, and opt-in Open Pet Food Facts lookup.
  • Nearby Vets, Dog Parks & Walk Weather (Optional): Search vets, clinics, and dog parks via OpenStreetMap plus paw-safety walk weather (hot asphalt, frost, road salt, storms) via Open-Meteo by postal code or city – zero GPS permissions required.
  • Knowledge & Breeds: 40+ dog and cat breed profiles, body-language guides, and local Q&A reference.

  Privacy & Control:
  • Works fully offline – your profiles and records stay exclusively on your device.
  • No ads, no tracking, no GPS permission, and no broad gallery/storage permissions (uses Android Photo Picker).
  • Camera permission is optional and requested strictly when opening the offline barcode scanner.
  • Optional online services are disabled by default and can be toggled anytime in Settings.

  Disclaimer: Informational purposes only; does not replace professional veterinary advice, diagnosis, or treatment.
  ```

---

## 4. Antworten für Google Play Console (App-Inhalte & Datensicherheit)

- **Datenschutzerklärung:** `https://tukori.github.io/pawlens-android/privacy-policy.html`
- **Datensicherheit (Data Safety):**
  - *Erhebt oder teilt deine App erforderliche Nutzerdaten?* → **Nein** *(Alle Daten bleiben lokal auf dem Gerät; es werden weder vom Entwickler Daten erhoben noch Tracking-/Werbe-SDKs genutzt. Optionale Drittanbieter-Abfragen erfolgen ausschließlich nach ausdrücklichem Opt-in direkt vom Nutzer.)*
- **Werbung:** **Nein, meine App enthält keine Werbung.**
- **App-Zugriff:** **Alle Funktionen sind ohne besonderen Zugriff (ohne Login) verfügbar.**
- **Kategorie:** **Lebensstil (Lifestyle)** oder **Nachschlagewerke / Bücher** (alternativ **Tools**).
- **Zielgruppe:** **13+ / 16+ / 18+** (nicht speziell für Kinder unter 13 konzipiert – vermeidet strengere Familienrichtlinien).
- **Gesundheits-Apps (Health Apps Declaration):** **Meine App enthält keine Gesundheitsfunktionen für Menschen** *(PawLens richtet sich ausschließlich an Haustiere/Tierhaltung, nicht an menschliche Medizin/Gesundheit).*
- **Finanzfunktionen / Regierungs-Apps / News:** jeweils **Nein**.

---

## 5. Ablauf für die 14-tägige geschlossene Testphase

1. In der Play Console unter **Testen → Geschlossener Test** eine neue Release-Version anlegen und `pawlens-....aab` hochladen.
2. Eine Google Group oder E-Mail-Liste für die Tester anlegen (mind. 12 Personen, besser 15–18 als Puffer).
3. Sobald der geschlossene Test von Google freigegeben wurde, den **Opt-in-Link** an Bekannte oder in einer kostenlosen gegenseitigen Test-Community (z. B. `r/AndroidClosedTesting`) teilen.
4. Nach 14 Tagen mit mind. 12 angemeldeten Testern und echtem Feedback (ggf. ein kleines Bugfix-/Polishing-Update hochladen) den **Produktionszugriff** beantragen.
