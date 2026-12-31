# 🐾 PawLens – Open Everyday App & Behavior Guide for Dogs and Cats

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://android.com)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue.svg)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-orange.svg)](https://m3.material.io)
[![Privacy](https://img.shields.io/badge/Privacy-Offline%20First-success.svg)](#privacy--image-recognition)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-Ready%20(see%20FDROID.md)-1976D2.svg)](FDROID.md)
[![Buy Me A Coffee](https://img.shields.io/badge/Support-Buy%20Me%20A%20Coffee-yellow.svg)](https://buymeacoffee.com/tukori)

**PawLens** is an ad-free, privacy-first Android app for dog and cat owners. It combines understandable behavior interpretation, an offline breed encyclopedia, a toxic food checker, and a private health passport in a modern Material Design 3 interface.

---

## 📱 Screenshots

| Behavior Guide | Toxic Food Checker | Pet Passport | Vaccination & Weight |
| :---: | :---: | :---: | :---: |
| ![Behavior Guide](fastlane/metadata/android/en-US/images/phoneScreenshots/1.png) | ![Food & Toxic Checker](fastlane/metadata/android/en-US/images/phoneScreenshots/2.png) | ![Pet Passport](fastlane/metadata/android/en-US/images/phoneScreenshots/3.png) | ![Vaccination & Weight](fastlane/metadata/android/en-US/images/phoneScreenshots/4.png) |

| Breed Encyclopedia | Settings & Privacy | 1-Tap Emergency Mode |
| :---: | :---: | :---: |
| ![Breed Encyclopedia](fastlane/metadata/android/en-US/images/phoneScreenshots/5.png) | ![Settings & Privacy](fastlane/metadata/android/en-US/images/phoneScreenshots/6.png) | ![Emergency Mode](fastlane/metadata/android/en-US/images/phoneScreenshots/7.png) |

---

## 🌟 Key Features

### 1. 🔍 Behavior Interpretation
- **Dynamic & Customizable Header Photo**: Automatically displays your active pet's photo or smoothly transitions between dog and cat photos – alternatively, select a fixed pet motif or custom photo via Android Photo Picker.
- **Body Language Analysis**: Structured evaluation of ears, tail, eyes, mouth, posture, and everyday situations (*Features* and *Photo & Text*).
- **Sound Foundations**: Based on calming signals by Turid Rugaas and common feline communication.
- **Breed-Specific Notes**: Considers characteristics from manual profiles or breed catalogs (e.g., Golden Retriever, Cockapoo, Poodle, Cocker Spaniel, French Bulldog, Maine Coon).
- **Clear Recommendations & History**: Displays stress levels, recommended actions, things to avoid, and saves interpretations locally.

### 2. 🐕 Knowledge & Offline Breed Encyclopedia (Dog & Cat)
- **Signals & Guides**: Offline articles on calming signals, cat communication, and everyday situations.
- **Breed Profiles**: Popular dog and cat breeds covering temperament, exercise needs, grooming, body language, and typical health considerations.

### 3. 🍫 Food & Toxic Item Checker
- Searchable database (xylitol, chocolate/theobromine, grapes/raisins, lilies for cats, macadamia nuts, etc.).
- Traffic light system: Red (Toxic / Emergency), Yellow (Caution), Green (Safe snack).
- Quick emergency guide and **Weight-Based Toxic Dose Estimator** (dark/milk chocolate, baking cocoa, xylitol, grapes/raisins, ibuprofen, paracetamol, onion, caffeine) for rough first-aid orientation.

### 4. ⚖️ Nutrition & Calorie Calculator
- Rest Energy Requirement calculation (RER = 70 × kg^0.75) following FEDIAF guidelines.
- Estimates daily wet and dry food portions based on activity and life stage.

### 5. 💉 Pet Passport & Health Tracker (Local Room Database)
- Multiple pet profiles with local photo (Android Photo Picker), age, breed, and microchip number.
- **Vaccination Traffic Light & Offline StIKo Vet Templates**: Overview protection status for rabies, combination vaccines, leptospirosis, and deworming — plus 1-tap offline StIKo Vet schedule templates for puppies, dogs, kittens, and indoor/outdoor cats with duplicate detection.
- **1-Tap Emergency Mode with Offline QR & Lockscreen Card**: Globally accessible emergency card with direct vet call, **1-tap clinic maps shortcut**, dosage weight, copyable microchip number, offline food check & **toxic dose estimator**, scannable offline QR code (**with auto screen-brightness boost**), and exportable 9:16 lockscreen PNG card.
- **Multi-Page Offline Passport OCR with Crop & Rotate**: Rotate photos (±90°), crop directly onto vaccination stickers or text blocks, and combine **multiple pages** into one deduplicated import review.
- Documentation of vaccinations, deworming, vet visits, and weight history (native chart, reminder countdown, recurring intervals).
- Local date picker reminders, **RFC 5545 `.ics` calendar export** (single or bulk appointments), printable PDF passport with embedded photo, and **ZIP/JSON backup/import** with a **30-day backup reminder** and structured **import preview** (*Merge* vs. *Replace*).

### 6. Optional Online Services (No Google & No GPS)
- Disabled by default in *Settings* (opt-in only):
  - **Wikipedia & DuckDuckGo**: Free knowledge search.
  - **Open Pet Food Facts**: Nutritional values & calories (includes offline barcode scanner via CameraX + ZXing).
  - **OpenStreetMap (Nominatim & Overpass API)**: Vets, clinics & dog parks nearby **strictly by postal code/city without GPS**.
  - **Open-Meteo**: **Dog-Walking Weather & Paw Protection** (hot asphalt, frost, salt, thunderstorms) strictly by postal code without GPS or API keys.

---

## 🔒 Privacy & Image Recognition

- **Ad-Free & No Limits**: No ads, no in-app purchases, no subscriptions – all features are permanently free.
- **Local First**: Core features run entirely offline without internet connection.
- **No Tracking**: No user profiling, no automatic cloud backup, no location/GPS permissions.
- **Opt-In Online Services**: External network requests occur only after explicit enablement in Settings.
- **Image Recognition without Google**:
  1. **Local `.tflite` Breed Model (100% offline)**: Import custom models with TFLite metadata.
  2. **Optional Open Vision APIs (Opt-in)**: Connect **Ollama** (self-hosted), **OpenRouter**, **Mistral Pixtral**, **Hugging Face**, or custom endpoints. API keys are encrypted via **Android Keystore (AES-GCM)**.
- **F-Droid Compliant**: See [FDROID.md](FDROID.md) and [CHANGELOG.md](CHANGELOG.md).

---

## 🛠 Tech Stack

- **Language**: 100% Kotlin
- **UI**: Jetpack Compose (Material 3, bundled fonts *Fraunces* & *Plus Jakarta Sans*)
- **Image Loading**: Coil Compose
- **Architecture**: MVVM with Kotlin Coroutines, Flow
- **Database**: Room SQLite
- **Camera & Scanning**: CameraX + ZXing Core, Tesseract4Android for offline OCR
- **Network**: OkHttp

---

## 🚀 Build & Run

```bash
# Clone repository
git clone https://github.com/TukorI/pawlens-android.git
cd pawlens-android

# Compile debug APK
./gradlew assembleDebug

# Optional: build smaller per-ABI release APKs (arm64-v8a / armeabi-v7a)
./gradlew assembleRelease -PenableAbiSplits=true

# Run unit tests
./gradlew testDebugUnitTest
```

---

## 📄 License & Support

- Licensed under the **Apache License 2.0** — see [LICENSE](LICENSE).
- PawLens is free, ad-free, and open source. If it helps you and your pet, you can optionally support development on [Buy Me a Coffee](https://buymeacoffee.com/tukori).
