<p align="center">
  <img src="assets/trove-logo/light.png" alt="Trove Logo" width="220" />
</p>

<h1 align="center">🌿 Trove — Mindful Personal Journal</h1>

<p align="center">
  <strong>Everything necessary. Nothing distracting.</strong><br>
  <em>A serene, aesthetic, and local-first personal journal for Android.</em>
</p>

<p align="center">
  <a href="https://github.com/nibir-ai/trove/releases/latest"><img src="https://img.shields.io/badge/Release-v1.5-6B7E66?style=for-the-badge&logo=android&logoColor=white" alt="Latest Release" /></a>
  <a href="#license"><img src="https://img.shields.io/badge/License-GPLv3-8C7355?style=for-the-badge" alt="License: GPLv3" /></a>
  <a href="#privacy"><img src="https://img.shields.io/badge/Privacy-100%25%20Local--First-4A6B53?style=for-the-badge" alt="Privacy First" /></a>
  <a href="#tech-stack"><img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0" /></a>
  <a href="#tech-stack"><img src="https://img.shields.io/badge/Jetpack%20Compose-2024-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Compose" /></a>
</p>

<p align="center">
  <a href="https://github.com/nibir-ai/trove/releases/download/v1.5/Trove-v1.5.apk">
    <img src="https://img.shields.io/badge/⬇️%20DOWNLOAD%20APK-v1.5%20Latest%20Release-5A7056?style=for-the-badge&logo=android&logoColor=white" height="44" alt="Download Latest APK" />
  </a>
  &nbsp;&nbsp;
  <a href="https://github.com/nibir-ai/trove/releases">
    <img src="https://img.shields.io/badge/📦%20All%20Releases-GitHub-2C2523?style=for-the-badge&logo=github&logoColor=white" height="44" alt="All Releases" />
  </a>
</p>

> [!TIP]
> 📥 **Quick Download**: Grab the signed production release **[`Trove-v1.5.apk`](https://github.com/nibir-ai/trove/releases/download/v1.5/Trove-v1.5.apk)** directly or check out the [**GitHub Releases Page**](https://github.com/nibir-ai/trove/releases).

---

## 📱 App Experience & Visual Design

<p align="center">
  <img src="assets/Mockups/dark-mode-mockup.png" alt="Trove Dark Mode Showcase" width="100%" />
</p>

<p align="center">
  <img src="assets/Mockups/light-mode-mockup.png" alt="Trove Light Mode Showcase" width="100%" />
</p>

---

## 📜 Changelog

### v1.5 — The Complete Redesign
> **Release tag:** [`v1.5`](https://github.com/nibir-ai/trove/releases/tag/v1.5) · **APK:** [`Trove-v1.5.apk`](https://github.com/nibir-ai/trove/releases/download/v1.5/Trove-v1.5.apk)

**🎨 Unified Design System**
- Reworked the entire UI around a **Sage & Linen** design language with corrected contrast on light and dark surfaces.
- **Real font families**: [Lora](https://fonts.google.com/specimen/Lora) (serif, for headings) + [Plus Jakarta Sans](https://fonts.google.com/specimen/Plus+Jakarta+Sans) (sans, for UI) in Regular → Bold weights, replacing the single-weight placeholder font.
- Single, consistent screen transition (fade + gentle slide) with a fast pop-out on back.

**🏠 New Home**
- **Typographic time-aware greeting** — an elegant Lora headline ("Good morning, …") replacing the old illustration banners.
- **Mood check-in hero card** — one tap to record your mood, with a clear "Write about it →" prompt.
- **"On This Day"** — a gentle memory card surfacing entries from past weeks, months, and years.
- Three recent entries preview via a shared `JournalEntryCard`.
- Word of the Day card with one-tap copy.

**✍️ Composer & Reading**
- Refined editor toolbar with promoted formatting controls and a new **live waveform recording bar** (real-time amplitude visualization + pulsing record indicator).
- Entry detail now renders checklists, quotes, photos, and audio players in one consistent flow — **tap any checkbox row to toggle it**.
- Fixed a subtle crash bug where toggling the toolbar could skip a text block's remembered state.

**📊 Calendar & Insights**
- Restructured as a performance-friendly `LazyColumn` with clear section headers (*Your month · History · Streaks · Reflection*).
- Mood calendar now looks up daily entries in constant time — smoother scrolling on dense months.

**⚡ App Size**
- **APK shrunk from ~93 MB to ~25 MB.** Removed 70+ MB of unused source artwork (greeting illustrations, onboarding art, mood duplicates) and compressed every remaining asset.

**🔧 Fixes**
- `RecordingBar` amplitude now normalized correctly (raw `MediaRecorder` values were previously scaled wrong).
- System navigation-bar light flag now gated for API 27+ (lint-clean).
- Cleaned unused theme aliases and colors.

---

## ✨ Why Trove?

Most modern journal apps lock your thoughts behind mandatory account registrations, monthly subscriptions, and invasive cloud servers. 

**Trove is designed differently.** Rooted in a strict **Local-First philosophy**, Trove provides a cozy sanctuary where your daily thoughts, voice notes, photos, and emotional flows remain **100% yours, on-device, and distraction-free.**

---

## 🎨 Key Features & Innovations

### 🎙️ In-Place Mini Voice Note Player
* **Live Interactive Player**: Recording audio embeds an actual mini audio player directly where it was spoken in between sentences.
* **28-Bar Waveform**: Real-time pulsating modulation and tactile seeking — tap any waveform bar to scrub.
* **Tactile Spring Physics**: Tactile button compression with haptic feedback on Play/Pause.

### 📷 In-Line Resizable Photos (Locked Aspect Ratio)
* **Word / Apple Journal Style**: Photos live naturally between paragraphs of text.
* **Locked Aspect Ratio**: True high-resolution rendering with `ContentScale.FillWidth`.
* **Quick-Size Toggle Pills**: Effortlessly switch between **S** (50%), **M** (75%), and **L** (100%) width presets while keeping aspect ratio locked.

### ✍️ Distraction-Free Rich Text Canvas
* **WYSIWYG Toolbar**: Bold, Italic, Underline, Bullet Lists, Numbered Lists, Blockquotes, Checkboxes, and Timestamps.
* **Lora + Plus Jakarta Sans**: Cozy serif prose with a clean sans interface.
* **Smart Tap Gestures**:
  - *Double Tap*: Instantly select the tapped word.
  - *Triple Tap*: Select all text in the current block.
  - *Tap a rendered checkbox row*: Check/uncheck interactive todo items while reading.
* **Continuous Numbering**: Pressing Enter automatically continues numbered lists and bullet points.

### 🌅 Time-Aware Greeting & Daily Inspiration
* **Typographic Greeting**: A calm, Lora-set headline that shifts with the time of day.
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
    ├── components/ # InlineAudioPlayerCard, InlineImageCard, TroveCard, TroveTopBar
    ├── detail/     # Entry detail & Prompt detail readers
    ├── home/       # Typographic greeting, Word of the Day, Moods, On This Day
    ├── journal/    # Journal list with sort & filter chips
    ├── navigation/ # Compose Navigation with a single animated transition spec
    ├── onboarding/ # 3-step mindful onboarding quiz & restore prompt
    ├── search/     # Offline keyword search with tag & mood filters
    └── theme/      # Sage & Linen design tokens, Lora + Plus Jakarta Sans
```

* **UI Layer**: 100% Jetpack Compose with Material 3 & custom spring animations.
* **Typography**: [Lora](https://fonts.google.com/specimen/Lora) + [Plus Jakarta Sans](https://fonts.google.com/specimen/Plus+Jakarta+Sans), Regular–Bold.
* **Image Loading**: Coil 2.7 (Hardware bitmap caching & SVG decoding).
* **Audio Engine**: Android `MediaRecorder` + `MediaPlayer` with Coroutine state flow.
* **Data Storage**: Local-first sandboxed file system with human-readable Markdown files (`.md`).
* **Security**: AndroidX Biometric (`BiometricPrompt` with `BIOMETRIC_STRONG` + `DEVICE_CREDENTIAL`).

---

## 🗺️ Up Next

Trove follows an intentionally minimalist, **no-nonsense philosophy**: every feature must serve quiet clarity without adding digital noise.

- [x] 🔍 **Smart Offline Search** — typo-tolerant, instant search across titles, paragraphs, tags, and dates. *(shipped in v1.5)*
- [x] 📅 **"On This Day" Time Machine** — a gentle card rediscovering memories from 1 month, 6 months, or 1 year ago. *(shipped in v1.5)*
- [x] 🏷️ **Tag & Mood Filter Chips** — slice your journal archive by combining tags and moods. *(shipped in v1.5)*
- [ ] 📄 **Clean PDF Export & Print** — export individual entries or date ranges into beautifully formatted, printable PDF documents.
- [ ] 🎨 **AMOLED Pitch-Black & Muted Accents** — pure black mode for OLED displays alongside curated earthy palettes (*Sage, Terracotta, Lavender, Oatmeal*).
- [ ] 📊 **Subtle Writing Insights** — lightweight word count milestones, estimated reading time, and gentle non-intrusive reminder notifications.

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

# Build Release APK (v1.5)
./gradlew assembleRelease
```

The compiled release APK will be located at:
`app/build/outputs/apk/release/app-release.apk` (and `releases/Trove-v1.5.apk`).

---

## 📜 License

Trove is free and open-source software licensed under the [GNU General Public License v3.0 (GPLv3)](LICENSE).

---

<p align="center">
  Crafted with care 🌿 <strong>Trove</strong>
</p>