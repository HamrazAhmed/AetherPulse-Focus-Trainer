# Focus & Breathe — Mindful Habit Trainer

> **A minimal, local-first mindfulness and deep-work companion for Android.**  
> Train your focus with structured Pomodoro intervals, regulate your nervous system with guided breathwork, and relax with procedural audio synthesis—completely offline with zero cloud tracking.

[![Platform](https://img.shields.io/badge/Platform-Android_7.0+_(API_24+)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Audio](https://img.shields.io/badge/Audio-Procedural_Waveform_Synthesis-FF6F00?logo=audacity&logoColor=white)](https://developer.android.com/reference/android/media/AudioTrack)
[![Database](https://img.shields.io/badge/Database-Room_SQLite_(Local)-003B57?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## Why Focus & Breathe?

Most meditation and timer apps today are bloated with subscription paywalls, heavy multi-gigabyte audio downloads, and invasive analytics trackers.

**Focus & Breathe** was designed with a minimalist, engineer-first philosophy:
* **Zero Bloat:** Procedurally synthesizes soundscapes in real-time instead of downloading heavy MP3 files.
* **Deterministic Timing:** Timers run with millisecond precision on your local CPU.
* **100% Offline & Private:** Your practice history, streaks, and notes never leave your device.
* **Zero Cost:** No subscriptions, no ads, and no required accounts.

---

## Features at a Glance

### Guided Breathwork Studio
* **Box Breathing (4-4-4-4):** Tactical breathing used by Navy SEALs to lower heart rate and sharpen mental clarity under pressure.
* **4-7-8 Relaxing Breath:** Dr. Andrew Weil's classic parasympathetic reset for stress relief and deep sleep.
* **7-11 Vagus Nerve Reset:** Extended exhale pattern designed for quick anxiety de-escalation.
* **Equal Breathing (Sama Vritti):** Balanced rhythm for centering attention.
* **Custom Breath Interval:** Configure your own Inhale, Hold, Exhale, and Empty durations.
* **Animated 2D/3D Orb:** Smooth sine-wave visual expansion that contracts and expands in sync with your lungs.

### Deep Work & Focus Timer
* **Classic Pomodoro Mode:** 25-minute deep focus sprints paired with automatic 5-minute short breaks and 15-minute restorative breaks.
* **Custom Focus Interval:** Set dedicated focus sessions from 10 to 120 minutes.
* **Trataka Gazing Point Mode:** A visual meditation tool with floating focal dots to train ocular stillness and concentration.

### Procedural Harmonic Soundscapes (No Heavy Audio Files)
Generates real-time ambient frequencies directly onto the Android `AudioTrack` buffer using pure mathematical waveforms:
* **Ocean Tide (136.1 Hz):** Harmonic Om frequency modulated by a gentle 52 BPM surf envelope.
* **Midnight Rain (174.61 Hz):** Pink-noise rain emulation paired with a warm solfeggio harmonic pad.
* **Singing Bowls (432 Hz):** Tibetan singing bowl acoustics with organic exponential decay.
* **Alpha Focus (10 Hz Binaural Pulse):** 200 Hz carrier frequency pulsing at 10 Hz to encourage flow-state alpha brainwaves.

### Eyes-Closed Haptic Guidance
* Distinct vibration signatures signal **Inhale**, **Hold**, and **Exhale** transitions.
* Practice breathwork with your eyes closed without looking at your screen.

### Aether Pulse Rhythm Mini-Game
* An interactive breathing coordination game.
* Tap or hold in sync with pulsing concentric rings to train rhythmic awareness, tracking your precision in milliseconds.

### Local Habit Gamification
* Daily streak counter with automatic freeze preservation.
* XP and Level progression based on total minutes practiced.
* Interactive Compose charts showing weekly focus and breathing trends.

### Dual-Pipeline AI Reflections
* **Generative Mode:** Connect your free Gemini API key to receive personalized weekly reflections and habit adjustments.
* **Instant Offline Mode:** If offline or keyless, the app immediately provides local heuristic guidance based on your focus-to-breathing balance.

---

## Directly Runnable Out of the Box?

> **YES! The app is 100% directly runnable out of the box.**

* **No server or backend setup needed:** Operates completely client-side using Android Room.
* **No audio downloads required:** Ambient soundscapes are computed dynamically via code.
* **No mandatory API key:** Runs seamlessly offline using its built-in local reflection engine.

---

## What Do You Need to Supply? (BYOK)

| Component | Status | Notes |
|---|---|---|
| **Core Timers & Breath Engine** | **Included (Zero Setup)** | Runs entirely on-device with zero dependencies. |
| **Harmonic Audio Synthesizer** | **Included (Zero Setup)** | Generated in real-time via `AudioTrack`. |
| **Local Room Database & XP** | **Included (Zero Setup)** | Stored in on-device SQLite database. |
| **Google Gemini API Key** | **Optional** | For live generative AI habit reflections. Grab a free key from [Google AI Studio](https://aistudio.google.com/). |
| **Release Signing Keystore** | **Optional** | Only required if publishing a signed production release to the Google Play Store. |

---

## Quickstart: Running the App Locally

### Prerequisites
* [Android Studio](https://developer.android.com/studio) (Koala, Ladybug, or newer recommended).
* Android SDK (API 24 or newer).
* JDK 17 or JDK 21 (bundled with Android Studio).

### Step 1: Clone the Repository
```bash
git clone https://github.com/HamrazAhmed/AetherPulse-Focus-Trainer.git
cd AetherPulse-Focus-Trainer
```

### Step 2: Configure Environment Variables (Optional)
If you want to enable Google Gemini AI reflections:
1. Create a `.env` file in the project root:
   ```bash
   cp .env.example .env
   ```
2. Open `.env` and set your key:
   ```env
   GEMINI_API_KEY=AIzaSyYourActualKeyHere
   ```
*(If left blank, the app runs cleanly using its built-in offline reflection engine!)*

### Step 3: Open in Android Studio & Run
1. Open Android Studio, click **Open**, and select the project folder.
2. Allow Gradle sync to finish.
3. Select an emulator or connect a physical Android device.
4. Press the green **Run** button (`Shift + F10`).

### Step 4 (Alternative): Build APK from Terminal
```bash
# On Linux / macOS:
./gradlew assembleDebug

# On Windows (PowerShell):
.\gradlew.bat assembleDebug
```
The compiled debug APK will be located at:  
`app/build/outputs/apk/debug/app-debug.apk`

---

## Architecture & Codebase

The project is structured according to **Clean Architecture**:

```
app/src/main/java/com/example/
├── MainActivity.kt               # Single Activity host with Edge-to-Edge display
├── core/
│   ├── ai/                       # AiGateway (Gemini AI + offline reflection fallback)
│   ├── database/                 # Room Database, DAOs, and Entity schemas
│   ├── engine/                   # Real-time BreathingSessionEngine & FocusSessionEngine
│   ├── feedback/                 # Procedural SoundFeedbackManager & HapticFeedbackManager
│   ├── gamification/             # AetherPulseEngine, XP calculations, and challenges
│   ├── model/                    # Domain models & immutable data structures
│   ├── repository/               # Session, Progress, and Gamification repositories
│   └── security/                 # KeyStore AES-256-GCM encryption & SHA-256 PIN guard
└── ui/
    ├── components/               # Animated breathing orbs, custom charts, visualizers
    ├── navigation/               # Type-safe bottom bar & NavHost graph
    ├── screens/
    │   ├── practice/             # BreathingScreens & FocusScreens
    │   ├── gamification/         # AetherPulseGameScreen & TrainingMapScreen
    │   ├── progress/             # Progress charts & streak stats
    │   ├── history/              # Chronological practice logs
    │   ├── music/                # SoundscapeStudioScreen (ambient preset selector)
    │   └── settings/             # Goals, timer intervals, PIN lock, data backup
    └── theme/                    # Material 3 typography (Space Grotesk & JetBrains Mono)
```

 For full system design, engine flows, and security architecture, see **[SYSTEM_DESIGN.md](SYSTEM_DESIGN.md)**, **[ARCHITECTURE.md](ARCHITECTURE.md)**, and **[USER_MANUAL.md](USER_MANUAL.md)**.

---

## Security & Privacy Practices

* **Hardware-Backed KeyStore:** Backups are sealed using hardware-backed **AES-256-GCM** encryption.
* **Google Drive Cloud Sync:** Zero-dependency REST v3 Google Drive cloud backup (`FocusBreathe_Encrypted_Backup.pvault`). Direct authenticated push and restore with offline snapshot caching.
* **No Telemetry or Analytics:** No third-party ad networks, no tracking SDKs, no behavioral logging.
* **Total Data Export:** One-click encrypted or plain JSON backup export and restore.

---

## Contributing

Contributions, bug reports, and suggestions are welcome!
1. Fork the Project.
2. Create your Feature Branch (`git checkout -b feature/NewFeature`).
3. Commit your Changes (`git commit -m 'Add NewFeature'`).
4. Push to the Branch (`git push origin feature/NewFeature`).
5. Open a Pull Request.

---

## License

Distributed under the **MIT License**. See `LICENSE` for more information.
