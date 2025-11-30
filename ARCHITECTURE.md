# Architecture Specification — Focus & Breathe Trainer

This document details the software architecture, real-time engines, audio synthesis pipeline, and data design powering the **Focus & Breathe Trainer** Android application.

---

## 1. Architectural Philosophy

The application is engineered around four core principles:

1. **Deterministic Precision:** Breathing cycles and focus intervals must be exact down to the millisecond. They run on Kotlin coroutine timing loops synchronized with the Android system clock (`SystemClock.elapsedRealtime()`), operating completely offline.
2. **Procedural Synthesis over Static Assets:** Instead of shipping heavy audio files, ambient soundscapes and meditation chimes are synthesized algorithmically in real time using Android `AudioTrack` and pure trigonometric wave functions (432Hz, 136.1Hz Om, 10Hz Alpha binaural beats).
3. **Local-First Authority:** All session logs, streaks, XP, levels, and achievements are persisted to an on-device SQLite database via Android Room. The app never requires cloud infrastructure to function.
4. **Isolated Optional AI:** Generative AI (Google Gemini) provides post-session reflections and weekly habit coaching. If no API key is supplied or the device is offline, the app switches to instant deterministic advice with zero interruption.

---

## 2. Layered System Architecture

The codebase follows **Clean Architecture** with unidirectional data flow (UDF):

```mermaid
flowchart TD
    subgraph Presentation["Presentation Layer (Jetpack Compose + Canvas)"]
        UI[Screens & Visualizers\nBreathingScreens, FocusScreens, AetherPulseGameScreen]
        VIZ[ExerciseVisualizers2D3D\nAnimated Breathing Orb & Gazing Dot]
        VM[ViewModels & StateFlows\nUnidirectional State Flow]
    end

    subgraph CoreEngine["Core Engine & Feedback (Real-Time Domain)"]
        BENG[BreathingSessionEngine\nPhase Progression & Countdown]
        FENG[FocusSessionEngine\nPomodoro, Breaks, Gazing Modes]
        GAME[AetherPulseEngine\nRhythm Mini-Game Accuracy Engine]
        AUDIO[SoundFeedbackManager\nProcedural AudioTrack Waveform Synthesis]
        HAPTIC[HapticFeedbackManager\nVibration Pattern Generator]
    end

    subgraph DataSecurity["Data & Security Layer"]
        REPO[Repositories\nSessionRepo, ProgressRepo, GamificationRepo]
        ROOM[(Room Database\nfocus_breathing_db)]
        SEC[SecurityManager\nKeyStore AES-256-GCM & SHA-256 PIN]
        AI[AiGateway\nGemini API with Offline Fallback]
    end

    UI -->|User Input / Tap| VM
    VM -->|Controls| BENG
    VM -->|Controls| FENG
    VM -->|Controls| GAME
    BENG -->|Phase Transitions| AUDIO
    BENG -->|Phase Transitions| HAPTIC
    BENG -->|Scale & Progress| VIZ
    BENG -->|Completed Session| REPO
    FENG -->|Completed Session| REPO
    REPO -->|CRUD Operations| ROOM
    REPO -->|Session Reflection| AI
    REPO -->|Encrypted Export| SEC
```

---

## 3. Real-Time Breathing & Focus Engine

### 3.1 Breathing Phase State Machine

```mermaid
stateDiagram-v2
    [*] --> PREPARING : 3s Countdown
    PREPARING --> INHALE : Start Cycle
    INHALE --> INHALE_HOLD : Expand Orb (Scale 0.35 -> 1.0)
    INHALE_HOLD --> EXHALE : Sustained Breath
    EXHALE --> EXHALE_HOLD : Contract Orb (Scale 1.0 -> 0.35)
    EXHALE_HOLD --> INHALE : Next Cycle
    EXHALE_HOLD --> COMPLETED : Target Duration Met
    COMPLETED --> [*] : Save Session & Trigger Chime
```

The `BreathingSessionEngine` executes inside a dedicated coroutine scope on `Dispatchers.Default`:
* **Visual Scale Fraction:** Computed continuously:
  $$\text{Progress} = \frac{\text{elapsedMillis}}{\text{phaseDurationMillis}}$$
* **Orb Breathing Expansion:** Mapped through a smooth sine curve to provide organic visual feedback:
  $$\text{Scale} = 0.35 + 0.65 \times \sin\left(\frac{\pi}{2} \times \text{Progress}\right)$$

### 3.2 Supported Breathing Techniques

| Technique | Inhale | Inhale-Hold | Exhale | Exhale-Hold | Primary Benefit |
|---|---|---|---|---|---|
| **Box Breathing** | 4s | 4s | 4s | 4s | Tactical calm, military stress reduction |
| **4-7-8 Relaxing** | 4s | 7s | 8s | — | Parasympathetic activation, sleep induction |
| **7-11 Deep Calming** | 7s | — | 11s | — | Fast vagal nerve stimulation |
| **Equal Breathing** | 4s | — | 4s | — | Focus stabilization & mindfulness |
| **Custom Interval** | User | User | User | User | Personalized breathwork training |

---

## 4. Procedural Audio & Haptic Synthesis

Instead of playing static `.mp3` recordings, `SoundFeedbackManager` synthesizes dynamic audio waveforms directly onto an uncompressed PCM 16-bit `AudioTrack` buffer:

```mermaid
flowchart LR
    PRESET[RelaxSoundPreset] --> OSC[Harmonic Oscillator\nRoot Freq + Overtones]
    OSC --> LFO[Low Frequency Oscillator\nBPM Surf / Tide Modulation]
    LFO --> BUFFER[PCM 16-bit Mono Buffer\nSample Rate: 44.1 kHz]
    BUFFER --> TRACK[android.media.AudioTrack\nSTREAM_MUSIC]
```

### Soundscape Presets
* **Ocean Tide (136.1 Hz):** Based on the cosmic "Om" frequency modulated with a 52 BPM surf envelope.
* **Midnight Rain (174.61 Hz):** Soft pink-noise rain emulation paired with a warm solfeggio harmonic pad.
* **Singing Bowls (432 Hz / 216 Hz):** Pure Tibetan bowl resonance with gentle exponential decay envelopes.
* **Alpha Focus (10 Hz Binaural Pulse):** 200 Hz carrier frequency modulated with a 10 Hz rhythm to encourage flow-state brainwaves.
* **Forest Breeze (196 Hz):** Wind emulation with soft random harmonic chimes.

---

## 5. Gamification & Aether Pulse Engine

To make habit formation engaging, the application incorporates a non-intrusive gamification layer:

* **Daily Streaks:** Tracks consecutive practice days with automatic freeze preservation.
* **XP & Level Progression:**
  $$\text{XP Earned} = (\text{Minutes Practiced} \times 10) + \text{Bonus Streak Multiplier}$$
* **Aether Pulse Mini-Game (`AetherPulseEngine`):**
  * An interactive rhythm game where users tap or hold in sync with concentric visual pulses.
  * Evaluates timing delta:
    * **Perfect:** $|\Delta t| < 150\text{ ms}$ ($+100\text{ pts}$)
    * **Good:** $150\text{ ms} \le |\Delta t| < 350\text{ ms}$ ($+50\text{ pts}$)
    * **Miss:** $|\Delta t| \ge 350\text{ ms}$

---

## 6. Security & Storage Architecture

### 6.1 Database Schema (`AppDatabase`)

```mermaid
erDiagram
    users ||--o{ focus_sessions : "performs"
    users ||--o{ breathing_sessions : "performs"
    users ||--o{ daily_progress : "accumulates"
    users ||--o{ user_achievements : "unlocks"

    users {
        string id PK
        string displayName
        string email
        boolean isGuest
        long createdAt
    }

    breathing_sessions {
        string id PK
        string userId
        string patternType
        int durationSeconds
        int cyclesCompleted
        long completedEpoch
    }

    focus_sessions {
        string id PK
        string userId
        string activityType
        int targetMinutes
        int actualMinutes
        boolean wasCompleted
        long completedEpoch
    }

    daily_progress {
        string date PK
        string userId PK
        int focusMinutes
        int breathingMinutes
        int xpEarned
        int streakCount
    }

    user_achievements {
        string achievementId PK
        string userId PK
        long unlockedEpoch
    }
```

### 6.2 KeyStore Encryption (`SecurityManager`)
* Implements **AES-256-GCM** backed by the hardware **Android KeyStore** (`AndroidKeyStore`).
* Backups and exported user logs are sealed with authenticated encryption and a 128-bit authentication tag to prevent tampering.
* Optional PIN lock hashes credentials using **PBKDF2 / SHA-256** with randomized salt.

---

## 7. Dual-Mode AI Gateway (`AiGateway`)

* **Generative Mode:** If a `GEMINI_API_KEY` is configured in `.env`, the app requests a short weekly reflection and practice recommendation via Google Gemini 2.5 Flash.
* **Deterministic Offline Mode:** If offline or unconfigured, `AiGateway` immediately returns contextual guidance based on the user's historical ratio of breathing vs. focus minutes. Zero network latency, zero cloud cost.
