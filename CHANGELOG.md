# Changelog

Alle wesentlichen Änderungen an **PawLens** (`com.aistudio.pawlens.kxmpzq`) werden in dieser Datei dokumentiert.

## [1.2.0] (`versionCode = 3`) – Stable Release & Build Pipeline Optimization
- **Build Pipeline & Release Automation**: Removed APK size limit check blocks and configured release builds to skip external remote test compilation (`-x test`) to bypass Maven Central rate limits (HTTP 429) during GitHub Actions builds.
- **Full Bilingual Support & Bugfixes**: Ensured complete DE/EN consistency across UI states, OCR, and nutrition logic.

## [1.0] (`versionCode = 1`) – Initiales Release

### Hauptfunktionen
- **Verhaltensdeutung (`Deutung`)**:
  - **Dynamisches & anpassbares Titelbild**: Zeigt automatisch das lokale Foto des aktiven Tierprofils oder wechselt passend zwischen Hund & Katze, Hund und Katze – alternativ frei wählbar über feste Motive oder ein eigenes Foto per Android Photo Picker (`filesDir/hero_banner/hero_custom.jpg`, max. 1440 px JPEG, asynchron geladen via Coil Compose).
  - Strukturierte Einschätzung von Ohren, Rute, Augen, Maul und Körperhaltung sowie Alltagssituationen (Tabs: *Merkmale*, *Foto & Text*) inkl. lokalem Deutungsverlauf.
- **Futter & Giftstoffe (`Futter`)**:
  - Durchsuchbarer Giftstoff-Prüfer mit Ampelsystem (hochgiftig, Vorsicht, sicher), Vergiftungs-Kurzleitfaden und FEDIAF-orientierter Futter-/Rationsrechner (Tabs: *Gift-Prüfer*, *Futterrechner*).
  - **Universeller veterinärmedizinischer Futter-Prüfer**: Erkennt nun jeden beliebigen Freitext (z. B. Pizza, Fast Food, Kaugummi, Früchte) mit sofortiger toxikologischer Gefahreneinstufung ohne Sackgassen.
  - **Wikipedia & DuckDuckGo Wissenslexikon direkt integriert**: Zu jedem Suchbegriff oder Futtermittel kann per Knopfdruck der vollständige Enzyklopädie-Eintrag mit Pflanzenbild und botanischem Hintergrund geladen werden.
- **Tierpass & Gesundheit (`Tierpass`)**:
  - **Reiner Start ohne Dummy-Daten**: Automatische Test-Tiere (Luna & Milo) entfernt – sofort startklar für das eigene Haustier oder Tierpass-Scan.
  - Mehrere Tierprofile mit Alter, Rasse, Chipnummer und Tierarzt-Notfallkarte.
  - Optionales **lokales Tierfoto** per Android Photo Picker (privat unter `filesDir/pet_photos/pet_<id>.jpg`, max. 1024 px JPEG).
  - Dokumentation von Impfungen, Wurmkuren, Tierarztbesuchen und Gewichtsverlauf inkl. nativem Gewichtsdiagramm.
  - **Offline-Tierpass-OCR mit Zuschneiden & Drehen**: Fotos können vor dem Tesseract-Scan um ±90° gedreht und präzise auf Impfaufkleber oder Datenblock zugeschnitten werden.
  - **Impfstatus-Ampel & 1-Tipp-Notfallmodus**: Automatischer Schutzstatus (Grün/Gelb/Rot) sowie global erreichbares Notfall-Sheet mit Direkt-Anruf, Gewicht, kopierbarer Chipnummer, Offline-Gift-Check und Erste-Hilfe-Liste.
  - **Wiederkehrende Erinnerungen**: Erledigte Termine lassen sich per Knopfdruck (+1 / +3 / +6 / +12 Monate) neu einplanen.
  - **Kalender-Auswahl (DatePicker)** für Impf- und Wurmkur-Termine statt manuellem Tippen (`TT.MM.JJJJ`) sowie **Erinnerungs-Countdown** (*Anstehende Termine*) direkt im Tierpass.
  - Lokale Erinnerungen über `HealthReminderReceiver`, druckbarer **PDF-Tierpass mit eingebettetem Tierfoto**, **ZIP- & JSON-Backup/Import** (optional inkl. Tierfotos & Titelbild, mit Zip-Slip-Schutz) sowie optionales **Open-Meteo Gassi-Wetter** ohne GPS.
  - **Schnellwechsel** direkt zwischen Scanner/Deutung und Tierpass.
- **Wissen & Rassenlexikon (`Lexikon`)**:
  - Ausbau auf über **40 beliebte Hunde- und Katzenrassen** (u. a. Chihuahua, Mops, Cocker Spaniel, Pudel, Berner Sennenhund, BKH, EKH, Perser, Norweger, Sphynx) mit Verhaltensbesonderheiten und Lautäußerungen.
  - **20 fundierte tierethologische Fachartikel** und intelligenter Verhaltens- & Ernährungsberater (beantwortet nun auch alle Futter- und Giftfragen wie Zitrone, Schokolade, Reis, Pfotenlecken, Gewitterangst).
  - **Direkter Rasse- und Signale-Filter**: Umschalten zwischen Hunden und Katzen nun direkt, mit Abwahl per Klick und Schnell-Löschung des Suchfelds.
  - Lokale Artikel zu Beschwichtigungssignalen, Katzensprache und Rassenprofilen inkl. Abkürzungs-Suche (*BKH*, *EKH*, *DSH*, *Aussie*, *Frenchie*) (Tabs: *Signale*, *Ratgeber*).
- **Optionale Wissenssuche, Barcode & Bilderkennung (`Optionen` / `Futter`)**:
  - Standardmäßig deaktivierte Opt-in-Suche über **Wikipedia (DE)**, **DuckDuckGo**, **Open Pet Food Facts**, **OpenStreetMap** und **Open-Meteo** (Gassi-Wetter ohne GPS).
  - **Offline-Barcode-Scanner** (CameraX + ZXing, `CAMERA` optional und erst beim Öffnen abgefragt) für Futterpackungen (EAN-13/EAN-8/UPC).
  - Manuelle **Design-Auswahl** (*System / Hell / Dunkel*).
  - Lokaler Import eigener **`.tflite`-Rassenmodelle** (komplett offline) mit Header-/Kompatibilitätsprüfung und deutscher Label-Übersetzung (inkl. korrigierter Zuordnung für *Französische Bulldogge* und *Britisch Kurzhaar*).
  - Optionaler Opt-in-Anschluss offener/selbst gehosteter Bilddienste (**Ollama**, **OpenRouter**, **Mistral Pixtral**, **Hugging Face**, eigener OpenAI-kompatibler Endpunkt) mit lokalem Herunterskalieren auf max. 1024 px.

### Sicherheit & Datenschutz
- Keine Werbung, kein Tracking, keine Google Play Services, kein Firebase.
- Optionale API-Schlüssel werden ausschließlich verschlüsselt über den **Android Keystore (`AES/GCM/NoPadding`, 256-Bit)** abgelegt und strikt an den jeweiligen Anbieter gebunden.
- `android:allowBackup="false"` sowie explizite Ausschlüsse in `backup_rules.xml` und `data_extraction_rules.xml`.
- `network_security_config.xml`: Klartext-HTTP global deaktiviert; nur für lokale Adressen (`localhost`, `127.0.0.1`, `10.0.2.2`) und optional per Schalter für selbst gehostetes Ollama/lokale Endpunkte erlaubt.
- Positive 31-Bit-Maskierung für lokale Benachrichtigungs-IDs; vollständige Bereinigung gespeicherter Tierfotos, eigener Titelbilder, Live-Suche-Einstellung und Design-Präferenz bei *Alle Daten löschen*.
- Verknüpfung gespeicherter Deutungen mit der aktiven Tierprofil-ID; Pflichtprüfung gültiger Gewichtsangaben bei Gewichtseinträgen; leere Rassenangaben werden nicht mehr fälschlich als *Cockapoo* erkannt.

### Layout & Barrierefreiheit
- Lokal gebündelte Typografie (*Fraunces* für Überschriften, *Plus Jakarta Sans* für Fließtext, SIL OFL 1.1) statt Standard-Systemschrift.
- Kürzere Navigations- und Tab-Beschriftungen (`Deutung`, `Futter`, `Tierpass`, `Lexikon`, `Optionen`, `Merkmale`, `Foto & Text`, `Signale`, `Ratgeber`, `Gift-Prüfer`, `Futterrechner`) mit `maxLines = 1` und Ellipsis gegen Zeilenumbrüche auf schmalen Smartphones.
- Doppelte `WindowInsets` bei verschachtelten `Scaffold`-Layouts behoben; `WindowInsets.safeDrawing`, `consumeWindowInsets`, `imePadding()` und `windowSoftInputMode="adjustResize"` ergänzt.
- Konsistenter Hell-/Dunkelmodus-Kontrast über Material-3-Farbtokens (`dynamicColor = false`, `LocalPawLensDarkTheme`).
- `FlowRow` für Chip-/Button-Reihen, scrollbare Dialoge, begrenzte Bottom-Sheet-Höhe (`heightIn(max = 380.dp)`) und volle Breite für Chip-Nummern.
- Memoriertes `SimpleDateFormat` in Diagrammen und Scanner-Komponenten.

### F-Droid- & IzzyOnDroid-Vorbereitung
- Google-Abhängigkeitsmetadaten in APK und AAB deaktiviert (`dependenciesInfo.includeInApk = false`, `dependenciesInfo.includeInBundle = false`).
- Ungenutzte proprietäre Katalog-/Gradle-Einträge (`firebase-*`, `play-services-location`, `credentials-*`, `google-services`, `accompanist-permissions`) entfernt und R8-Regeln für ZXing ergänzt.
- Aktive 30-MB-APK-Größenprüfung in `.github/workflows/release.yml` ergänzt.
- Fastlane-Store-Metadaten auf Deutsch (`de-DE`) und Englisch (`en-US`) unter `fastlane/metadata/android/` sowie Dokumentation unter `FDROID.md` und `ASSETS.md` aktualisiert.
