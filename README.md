# 🌿 Trove

<p align="center">
  <img src="app/src/main/res/drawable/ic_app_icon.png" width="128" height="128" alt="Trove App Icon" style="border-radius: 28px;" />
</p>

<p align="center">
  <strong>Everything necessary. Nothing distracting.</strong><br>
  <em>A serene, mindful, and local-first personal journal for Android.</em>
</p>

<p align="center">
  <a href="#license"><img src="https://img.shields.io/badge/License-GPLv3-green.svg" alt="License: GPLv3" /></a>
  <a href="#build"><img src="https://img.shields.io/badge/Kotlin-2.0+-purple.svg" alt="Kotlin" /></a>
  <a href="#build"><img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-blue.svg" alt="Android 8.0+" /></a>
  <a href="#privacy"><img src="https://img.shields.io/badge/Privacy-100%25%20Local--First-brightgreen.svg" alt="Privacy First" /></a>
</p>

---

## ✨ Overview

**Trove** is built for individuals who desire a tranquil, distraction-free space to record their daily lives, track emotional wellness, and cultivate intentional habits. 

Rooted in a **Local-First** philosophy, Trove never sells your data, displays ads, or locks your memories behind proprietary cloud siloes. All journal entries and mood records live on your device in standard, open formats.

---

## 🎨 Key Features

* 📝 **Local-First Markdown Canvas**: Write freely with rich typography, headings, lists, quotes, and media image attachments.
* 🌊 **Mindful Mood Tracking**: Record how you feel across 5 hand-painted mood archetypes (*Great, Good, Okay, Low, Struggling*) and visualize your emotional flow with 14-day wave horizons and monthly summaries.
* 🔒 **Biometric App Lock**: Protect your journal with hardware-backed fingerprint, face unlock, device PIN, or pattern authentication.
* 📖 **Curated Word of the Day**: Expand your vocabulary with daily curated words and tap-to-copy functionality.
* 💡 **Reflective Discovery Prompts**: Explore thoughtful writing prompts across gratitude, reflection, and growth themes.
* 📦 **Complete Data Sovereignty**: One-tap export to standalone `.zip` archives, raw Markdown files (`.md`), and JSON.
* ☁️ **Optional Google Drive Sync**: Encrypted backup and restore to your personal Google Drive AppData folder.
* 🌓 **Dynamic Theme Engine**: Tailored Light and Dark modes with tactile spring micro-animations.

---

## 🔒 Privacy & Architecture

Trove is architected with strict privacy guarantees:
* **Zero Analytics / Telemetry**: No third-party trackers or ad SDKs.
* **Open Formats**: Entries are saved as standard Markdown files with structured JSON metadata.
* **On-Device Storage**: Your files are stored in the app's sandboxed private storage directory.

---

## 🛠️ Building From Source

### Prerequisites
* **Android Studio Ladybug (or newer)** / JDK 17+
* **Android SDK**: API 35 (Compile), API 26 (Min SDK)
* **Gradle**: 9.2+

### Build Commands
```bash
# Clone the repository
git clone https://github.com/nibirbiswas/Trove.git
cd Trove

# Build Debug APK
./gradlew assembleDebug

# Run Unit Tests
./gradlew testDebugUnitTest

# Build Release APK
./gradlew assembleRelease
```

The compiled APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📄 License

Trove is free and open-source software licensed under the [GNU General Public License v3.0 (GPLv3)](LICENSE).
