<p align="center">
  <img src="assets/trove-logo/light.png" alt="Trove Logo" width="220" />
</p>

<h1 align="center">🌿 Trove — Mindful Personal Journal</h1>

<p align="center">
  <strong>Everything necessary. Nothing distracting.</strong><br>
  <em>A serene, aesthetic, and local-first personal journal with Apple-native motion for Android.</em>
</p>

<p align="center">
  <a href="https://github.com/nibir-ai/trove/releases/latest"><img src="https://img.shields.io/badge/Release-v1.1.2-6B7E66?style=for-the-badge&logo=android&logoColor=white" alt="Latest Release" /></a>
  <a href="#license"><img src="https://img.shields.io/badge/License-GPLv3-8C7355?style=for-the-badge" alt="License: GPLv3" /></a>
  <a href="#privacy"><img src="https://img.shields.io/badge/Privacy-100%25%20Local--First-4A6B53?style=for-the-badge" alt="Privacy First" /></a>
  <a href="#tech-stack"><img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0" /></a>
  <a href="#tech-stack"><img src="https://img.shields.io/badge/Jetpack%20Compose-2024-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Compose" /></a>
</p>

<p align="center">
  <a href="https://github.com/nibir-ai/trove/releases/download/v1.1.2/Trove-v1.1.2.apk">
    <img src="https://img.shields.io/badge/⬇️%20DOWNLOAD%20APK-v1.1.2%20Latest%20Release-5A7056?style=for-the-badge&logo=android&logoColor=white" height="44" alt="Download Latest APK" />
  </a>
  &nbsp;&nbsp;
  <a href="https://github.com/nibir-ai/trove/releases">
    <img src="https://img.shields.io/badge/📦%20All%20Releases-GitHub-2C2523?style=for-the-badge&logo=github&logoColor=white" height="44" alt="All Releases" />
  </a>
</p>

> [!TIP]
> 📥 **Quick Download**: Grab the signed production release **[`Trove-v1.1.2.apk`](https://github.com/nibir-ai/trove/releases/download/v1.1.2/Trove-v1.1.2.apk)** directly or check out the [**GitHub Releases Page**](https://github.com/nibir-ai/trove/releases).

---

## 📱 App Experience & Visual Design

<p align="center">
  <img src="assets/Mockups/dark-mode-mockup.png" alt="Trove Dark Mode Showcase" width="100%" />
</p>

<p align="center">
  <img src="assets/Mockups/light-mode-mockup.png" alt="Trove Light Mode Showcase" width="100%" />
</p>

---

## ✨ Why Trove?

Most modern journal apps lock your thoughts behind mandatory account registrations, monthly subscriptions, and invasive cloud servers. 

**Trove is designed differently.** Rooted in a strict **Local-First philosophy**, Trove provides a cozy sanctuary where your daily thoughts, voice notes, photos, and emotional flows remain **100% yours, on-device, and distraction-free.**

---

## 🎨 Key Features & Innovations

### 🎙️ In-Place Mini Voice Note Player
* **Live Interactive Player**: Recording audio embeds an actual mini audio player directly where it was spoken in between sentences.
* **Apple-Style 28-Bar Waveform**: Real-time pulsating modulation and tactile seeking—tap any waveform bar to scrub.
* **Tactile Spring Physics**: Tactile button compression with haptic feedback on Play/Pause.

### 📷 In-Line Resizable Photos (Locked Aspect Ratio)
* **Microsoft Word / Apple Journal Style**: Photos live naturally between paragraphs of text.
* **Locked Aspect Ratio**: True high-resolution rendering with `ContentScale.FillWidth`.
* **Quick-Size Toggle Pills**: Effortlessly switch between **S** (50%), **M** (75%), and **L** (100%) width presets while keeping aspect ratio locked.

### ✍️ Distraction-Free Rich Text Canvas
* **WYSIWYG Toolbar**: Bold, Italic, Underline, Bullet Lists, Numbered Lists, Blockquotes, Checkboxes, and Timestamps.
* **Caskaydia Cove Nerd Font**: Cozy typography engineered for maximum legibility and comfort.
* **Smart Tap Gestures**:
  - *Single Tap*: Check/uncheck interactive todo boxes.
  - *Double Tap*: Instantly select the tapped word.
  - *Triple Tap*: Select all text in the current block.
* **Continuous Numbering**: Pressing Enter automatically continues numbered lists and bullet points.

### 🌅 Time-Aware Header Greeting & Daily Inspiration
* **Adaptive Artworks**: Full-bleed illustrations that transform based on the time of day:
  - 🌅 *Good Morning* (5 AM – 11 AM)
  - ☀️ *Good Noon* (11 AM – 2 PM)
  - ☕ *Good Afternoon* (2 PM – 5 PM)
  - 🌆 *Good Evening* (5 PM – 9 PM)
  - 🌙 *Good Night* (9 PM – 5 AM)
* **Curated Word of the Day**: Expand your vocabulary daily with rich definitions and one-tap clipboard copying with animated feedback.

### 🌊 Mindful 5-Archetype Mood Tracking
* **Hand-Crafted Mood Archetypes**: *Great, Good, Okay, Low, Struggling*.
* **14-Day Wave Horizon**: Smooth Bezier emotional curve visualizing your emotional balance over time.
* **Monthly Mood Calendar**: At-a-glance reflection on monthly check-ins and streaks.

<p align="center">
  <img src="assets/mood-icons/great.png" width="64" alt="Great" />&nbsp;&nbsp;&nbsp;&nbsp;
  <img src="assets/mood-icons/good.png" width="64" alt="Good" />&nbsp;&nbsp;&nbsp;&nbsp;
  <img src="assets/mood-icons/okay.png" width="64" alt="Okay" />&nbsp;&nbsp;&nbsp;&nbsp;
  <img src="assets/mood-icons/sad.png" width="64" alt="Sad" />&nbsp;&nbsp;&nbsp;&nbsp;
  <img src="assets/mood-icons/struggling.png" width="64" alt="Struggling" />
</p>

### 🔒 Biometric Security & Complete Sovereignty
* **Hardware-Backed Biometric Lock**: Protect your journal with Fingerprint, Face Unlock, Device PIN, or Pattern.
* **Uninstall & Reinstall Safety**: Export your memories to a single `.zip` archive or raw Markdown + JSON.
* **Optional Google Drive Sync**: Seamlessly back up and restore your journal to your private Google Drive AppData folder with clear status notifications.

---

## 🛠️ Architecture & Tech Stack

```
com.trove.journal
├── audio/          # MediaRecorder engine & AudioPlayer waveform controller
├── backup/         # Google Drive OAuth sync, ZIP packager, & Restore worker
├── data/
│   ├── local/      # Local-first Markdown file storage & JSON repositories
│   └── models/     # JournalEntry, MoodRecord, WordOfTheDay, & Manifest models
└── ui/
    ├── auth/       # BiometricPrompt hardware authentication lock
    ├── backup/     # Google Drive & Local ZIP backup & restore screen
    ├── composer/   # Block document engine (RichTextHelper, NewEntryScreen)
    ├── components/ # InlineAudioPlayerCard, InlineImageCard, & TroveCard
    ├── home/       # Time-aware greeting card, Word of the Day, & Moods
    ├── navigation/ # Compose Navigation with animated transitions
    ├── onboarding/ # 3-step mindful onboarding quiz & restore prompt
    └── theme/      # Sage & Linen design tokens, Caskaydia Cove font family
```

* **UI Layer**: 100% Jetpack Compose with Material 3 & custom Apple-style spring animations.
* **Typography**: Caskaydia Cove Nerd Font (Regular, SemiBold, Bold, Italic).
* **Image Loading**: Coil 2.7 (Hardware bitmap caching & SVG decoding).
* **Audio Engine**: Android `MediaRecorder` + `MediaPlayer` with Coroutine state flow.
* **Data Storage**: Local-first sandboxed file system with human-readable Markdown files (`.md`).
* **Security**: AndroidX Biometric (`BiometricPrompt` with `BIOMETRIC_STRONG` + `DEVICE_CREDENTIAL`).

---

## 🗺️ Roadmap (Target v1.5)

Trove follows an intentionally minimalist, **no-nonsense philosophy**: every feature must serve quiet clarity without adding digital noise.

- [ ] 🔍 **Smart Offline Fuzzy Search**: Typo-tolerant, instant search across titles, paragraphs, tags, and dates with real-time keyword highlighting.
- [ ] 📅 **"On This Day" Time Machine**: A gentle, cozy card on the home screen rediscovering memories written 1 month, 6 months, or 1 year ago.
- [ ] 📄 **Clean PDF Export & Print**: Export individual entries or date ranges into beautifully formatted, printable PDF documents.
- [ ] 🎨 **AMOLED Pitch-Black & Muted Accents**: Pure black mode for OLED displays alongside curated earthy palettes (*Sage, Terracotta, Lavender, Oatmeal*).
- [ ] 🏷️ **Multi-Tag Filter Chips**: Effortlessly slice and search your journal archive by combining multiple tags and mood filters.
- [ ] 📊 **Subtle Writing Insights**: Lightweight word count milestones, estimated reading time, and gentle non-intrusive reminder notifications.

---

## 📦 Building From Source

### Prerequisites
* Android Studio Ladybug (2024.2.1+) or IntelliJ IDEA
* JDK 17+
* Android SDK (Compile API 35, Min API 26)

### Build Commands
```powershell
# Clone the repository
git clone https://github.com/nibir-ai/trove.git
cd trove

# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Signed Production Release APK (v1.1.2)
./gradlew assembleRelease
```

The compiled release APK will be located at:
`app/build/outputs/apk/release/app-release.apk` (and `releases/Trove-v1.1.2.apk`).

---

## 📜 License

Trove is free and open-source software licensed under the [GNU General Public License v3.0 (GPLv3)](LICENSE).

---

<p align="center">
  Crafted with care 🌿 <strong>Trove</strong>
</p>
