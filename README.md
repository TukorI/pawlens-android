# 🐾 PawLens – Open-Source Alltags-Begleiter & Verhaltens-Dolmetscher

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://android.com)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue.svg)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-orange.svg)](https://m3.material.io)
[![Privacy](https://img.shields.io/badge/Privacy-Offline%20First-success.svg)](#datenschutz--philosophie)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Buy Me A Coffee](https://img.shields.io/badge/Support-Buy%20Me%20A%20Coffee-yellow.svg)](https://buymeacoffee.com/tukori)

**PawLens** ist eine werbefreie, datenschutzfreundliche und offline-first Android-App für Hunde- und Katzenhalter. Sie vereint einen wissenschaftlich fundierten Verhaltens- und Mimik-Dolmetscher, eine detaillierte interne Rassen-Datenbank, einen lebensrettenden Giftstoff-Prüfer sowie einen privaten Offline-Gesundheitspass in einer modernen Material Design 3 Oberfläche.

---

## 🌟 Hauptfunktionen (Features)

### 1. 🔍 Verhaltens- & Mimik-Dolmetscher
- **Körpersprache-Analyse**: Präzise Auswertung von Ohrenstellung, Rute, Augen/Blick, Maul/Zähnen und Körperhaltung.
- **Wissenschaftliche Ethologie**: Basiert auf Beschwichtigungssignalen (Calming Signals nach Dr. Turid Rugaas) und der Feline Body Language Matrix.
- **Rassespezifische Besonderheiten**: Erkennt z.B. das 'Submissive Carrying' des Golden Retrievers, die brachyzephalen Besonderheiten der Französischen Bulldogge oder das typische 'Trillern' der Maine Coon.
- **Stress-Barometer & Handlungsanweisungen**: Sofortige klare Tipps ("Was du tun solltest" vs. "Was du unbedingt vermeiden solltest").

### 2. 🐕 Interne Rassen-Datenbank (Dogs & Cats)
- Tiefe Profile populärer Hunde- und Katzenrassen mit Charakterzügen, Energielevel, Fellpflege, rassetypischer Körpersprache und gesundheitlichen Prädispositionen.
- Schnellauswahl des eigenen Tieres direkt auf der Startseite zur automatischen Personalisierung.

### 3. 🍫 Giftstoff- & Snack-Prüfer (Sofort-Check)
- Durchsuchbare Toxizitäts-Datenbank (Xylit/Birkenzucker, Schokolade/Theobromin, Weintrauben/Rosinen, Lilien für Katzen, Macadamia-Nüsse, etc.).
- Ampelsystem: Rot (Hochgiftig / Notfall), Gelb (Gefahr / Unverträglich), Grün (Gesunder Snack & Schonkost-Tipps).
- Notfall-Leitfaden bei Vergiftungsverdacht.

### 4. ⚖️ FEDIAF Futter- & Kalorienrechner
- Berechnung des Ruheenergiebedarfs (RER = 70 × kg^0,75) nach tierärztlichen Standards.
- Ermittelt die exakte Tagesration für Nass- und Trockenfutter je nach Aktivität, Alter und Kastrationsstatus.

### 5. 💉 Tier-Pass & Gesundheits-Journal (Offline Room DB)
- Mehrere Haustier-Profile mit Alter, Rasse und Chipnummer.
- Dokumentation von Impfungen, Wurmkuren, Tierarztbesuchen und Gewichtsverlauf.
- Alle Daten bleiben zu 100% lokal auf dem Gerät gespeichert.

### 6. 🌐 Freie Wissens-Anbindung (Ohne Google-Tracking)
- Integrierte Online-Recherche über freie, offene APIs von **DuckDuckGo** und **Wikipedia**.
- Ermöglicht das Nachschlagen von Krankheiten, Rassen und Symptomen ohne Werbe-IDs und ohne Datenabfluss.

---

## 🔒 Datenschutz & Open Source

- **Null Werbemüll**: Keine Anzeigen, keine In-App-Käufe, kein Abonnement.
- **Offline First**: Funktioniert uneingeschränkt ohne Internetverbindung im Wald, Urlaub oder Funkloch.
- **Keine Tracking-Cookies**: Völlig privater Betrieb.
- **Lokale Bildklassifizierung**: Das mitgelieferte EfficientNet Lite0-Modell läuft vollständig auf dem Gerät.
- **Optionale Wissenssuche**: Die Live-Suche nutzt bei Internetzugang Wikipedia oder DuckDuckGo. Eine Auswahl von Rasse, Live-Frage oder Wissenssuche kann deshalb externe Netzwerkverkehr erzeugen.

---

## 🛠 Tech Stack

- **Programmiersprache**: 100% Kotlin
- **UI Framework**: Jetpack Compose (Material You / M3)
- **Architektur**: Clean MVVM (Model-View-ViewModel) mit Kotlin Coroutines & Flow
- **Lokale Datenbank**: Room SQLite Persistence Library
- **Netzwerk**: OkHttp für datenschutzfreundliche Wikipedia & DuckDuckGo Open APIs
- **Lokale Bildanalyse**: TensorFlow Lite / Lite Task Vision
- **Kompilierung**: Android SDK 37 (Java 11 / Kotlin DSL)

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

---

## ☕ Projekt unterstützen

PawLens wird als freies Open-Source-Projekt gepflegt. Wenn dir die App gefällt und du die Weiterentwicklung unterstützen möchtest:

👉 [**Buy Me a Coffee (tukori)**](https://buymeacoffee.com/tukori)

---

## 📄 Lizenz

Dieses Projekt ist unter der **Apache 2.0 Lizenz** lizenziert – siehe [LICENSE](LICENSE) für Details.
