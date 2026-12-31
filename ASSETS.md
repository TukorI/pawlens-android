# Assets & Herkunftsnachweise (PawLens)

Dieses Dokument listet alle mitgelieferten Grafik- und Icon-Dateien von **PawLens** (`com.aistudio.pawlens.kxmpzq`) auf. Für eine Aufnahme in das **offizielle F-Droid-Hauptrepository** sollte für jedes Asset eine eindeutige Herkunft bzw. freie Lizenz bestätigt sein.

## Mitgelieferte Grafik-Assets

| Datei | Zweck | Lizenz / Herkunft (vor Einreichung prüfen) |
| --- | --- | --- |
| `app/src/main/res/drawable/img_hero_dog_cat.webp` | Dynamisches Titelbild (Hund & Katze) | Echtes Foto: *Cat and dog companions, Mosteiros, São Miguel Island, Azores, Portugal* von **Jules Verne Times Two** (Wikimedia Commons) – **CC BY-SA 4.0** |
| `app/src/main/res/drawable/img_hero_dog.webp` | Dynamisches Titelbild (Hund) | Echtes Foto: *Beagle in Viroinval (DSC04556)* von **Trougnouf (Benoit Brummer)** (Wikimedia Commons) – **CC BY 4.0** |
| `app/src/main/res/drawable/img_hero_cat.webp` | Dynamisches Titelbild (Katze) | Echtes Foto: *Calico cat, Assisi, Italy* von **Terragio67** (Wikimedia Commons) – **CC BY-SA 4.0** |
| `app/src/main/res/drawable/ic_pawlens_icon.webp` | App-Symbol / Grafik | **Bitte bestätigen:** Ersteller / Quelle / Lizenz (z. B. eigene Erstellung, CC0 oder Apache-2.0) eintragen |
| `app/src/main/res/drawable/ic_launcher_background.xml` | Adaptive Launcher-Hintergrund (XML-Vektor) | Teil dieses Projekts (`Apache-2.0`) |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | Adaptive Launcher-Vordergrund (XML-Vektor) | Teil dieses Projekts (`Apache-2.0`) |
| `app/src/main/res/drawable/ic_notification_paw.xml` | Benachrichtigungssymbol für lokale Erinnerungen (XML-Vektor) | Teil dieses Projekts (`Apache-2.0`) |
| `app/src/main/res/mipmap-anydpi-v26/` | Adaptive App-Icon-Definitionen | Teil dieses Projekts (`Apache-2.0`) |
| `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/` | Rasterisierte Launcher-Icons | Aus dem Projekt-Icon erzeugt – Lizenz folgt dem Ursprungs-Icon (`ic_pawlens_icon.webp` / Launcher-Vektor) |
| `app/src/main/res/font/fraunces.ttf` | Lokal gebündelte Überschriftenschrift (*Fraunces*) | Google Fonts / Undercase Type – **SIL Open Font License 1.1** (frei, F-Droid-kompatibel) |
| `app/src/main/res/font/plus_jakarta_sans.ttf` | Lokal gebündelte Fließtextschrift (*Plus Jakarta Sans*) | Google Fonts / Tokotype – **SIL Open Font License 1.1** (frei, F-Droid-kompatibel) |
| `app/src/main/assets/tessdata/deu.traineddata` | Deutsches Sprachmodell für Offline-Tierpass-OCR (*Tesseract tessdata_fast*) | Tesseract-OCR (`tesseract-ocr/tessdata_fast`) – **Apache-2.0** (frei, F-Droid-kompatibel) |

## Hinweise für F-Droid-Reviewer

- Es sind **keine** `.tflite`-Modelldateien im Repository gebündelt; Modelle werden ausschließlich durch Nutzerinnen und Nutzer lokal importiert.
- Tierfotos im Tierpass (`filesDir/pet_photos/pet_<id>.jpg`, max. 1024 px JPEG) und optionale eigene Titelbilder (`filesDir/hero_banner/hero_custom.jpg`, max. 1440 px JPEG) werden ausschließlich lokal im privaten App-Speicher abgelegt und sind nicht Teil des Repositories.
- Alle UI-Symbole stammen aus **Material Icons** (`androidx.compose.material:material-icons-core` / `material-icons-extended`, Apache-2.0).

## Nächster Schritt vor einem F-Droid-Merge-Request

Ersetze die Vermerke **„Bitte bestätigen“** in der Tabelle oben durch die tatsächliche Herkunft (z. B. *„Eigene Erstellung durch tukori, freigegeben unter Apache-2.0“* oder den konkreten Quellen-Link samt CC0-/MIT-/Apache-Lizenz). Falls eine Grafik nicht eindeutig frei lizenziert ist, tausche sie vor der Einreichung gegen eine frei lizenzierte Alternative oder eine eigene Vektorgrafik aus.
