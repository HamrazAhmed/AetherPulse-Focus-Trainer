# System Design — Focus & Breathe Trainer

**Focus & Breathe Trainer** is an offline-first mindfulness, deep-work, and breathwork Android platform built with **Kotlin, Jetpack Compose, Canvas 2D/3D visualizers, Android `AudioTrack` procedural synthesis, Room SQLite, and hardware-backed KeyStore encryption**.

---

## 1. System Goals & Core Tenets

1. **Millisecond-Deterministic Timing:** Breathing cycles and Pomodoro focus intervals run on `Dispatchers.Default` coroutine loops anchored against monotonic time (`SystemClock.elapsedRealtime()`), immune to wall-clock drift.
2. **Zero-Asset Procedural Audio:** Instead of bundling multi-megabyte MP3 tracks, `SoundFeedbackManager` synthesizes 16-bit 44.1 kHz PCM waveforms directly in memory onto `android.media.AudioTrack`.
3. **Offline Authority with Gamified Retention:** Sessions, XP, levels, streaks, and `AetherPulseEngine` mini-game runs persist locally in Room (`AppDatabase`).
4. **Hardware-Sealed Cloud Sync:** `BackupRepository` combines Android KeyStore **AES-256-GCM** encryption + SHA-256 checksum verification with `GoogleDriveSyncManager` for authenticated Drive REST v3 sync.

---

## 2. High-Level Component Architecture

```mermaid
flowchart TD
    subgraph UI["Presentation Layer (Jetpack Compose)"]
        HOME["HomeScreen & PracticeScreen"]
        BREATH["BreathingScreens + ExerciseVisualizers2D3D"]
        FOCUS["FocusScreens (Pomodoro & Trataka Gazing)"]
        GAME["AetherPulseGameScreen & TrainingMapScreen"]
        SOUND["SoundscapeStudioScreen"]
        BACKUP["BackupRestoreScreen"]
    end

    subgraph Engines["Real-Time Execution & Feedback Engines"]
        BE["BreathingSessionEngine"]
        FE["FocusSessionEngine"]
        GE["AetherPulseEngine"]
        AUD["SoundFeedbackManager (44.1kHz PCM AudioTrack)"]
        HAP["HapticFeedbackManager"]
        AI["AiGateway (Gemini + Local Fallback)"]
    end

    subgraph Persistence["Repositories, Storage & Cloud Sync"]
        REPOS["Session / Progress / Gamification / Backup Repositories"]
        ROOM[("AppDatabase (Room SQLite)")]
        SEC["SecurityManager (AndroidKeyStore AES-GCM + Salted SHA-256 PIN)"]
        DRIVE["GoogleDriveSyncManager (OkHttp REST v3)"]
    end

    UI --> Engines & REPOS
    BE & FE --> AUD & HAP & REPOS
    GE --> REPOS
    REPOS --> ROOM & SEC & DRIVE & AI
```

---

## 3. Real-Time Engine & Synthesis Design

### 3.1 Breathing & Focus State Engines (`SessionEngines.kt`)
- **Breathing Phase Machine:** Transitions across `PREPARING` -> `INHALE` -> `INHALE_HOLD` -> `EXHALE` -> `EXHALE_HOLD` -> `COMPLETED`.
- **Orb Scale Interpolation:** Uses smooth sine easing (`0.35 + 0.65 * sin((PI / 2) * progress)`) so Compose Canvas frames expand and contract smoothly at 60+ fps.
- **Presets & Custom Intervals:** Supports Box (`4-4-4-4`), `4-7-8` Relaxing, `7-11` Vagus Reset, Equal (`4-4`), and user-defined intervals, plus Pomodoro and Trataka gazing-point focus modes.

### 3.2 Procedural Audio Engine (`FeedbackManagers.kt`)
Generates continuous PCM buffers using harmonic oscillators and LFO envelopes:
- **Ocean Tide (`136.1 Hz`):** Om fundamental modulated with a 52 BPM surf envelope.
- **Midnight Rain (`174.61 Hz`):** Pink-noise rain synthesis layered with a warm harmonic pad.
- **Singing Bowls (`432 Hz` / `216 Hz`)** & **Alpha Focus (`200 Hz` carrier, `10 Hz` binaural pulse)**.

### 3.3 Rhythm Accuracy Engine (`AetherPulseEngine.kt`)
Evaluates tap/hold timing against visual ring cadence (`Perfect` for `|delta| < 150 ms`, `Good` for `150–350 ms`, `Miss` for `>= 350 ms`) and awards XP and stars tracked in `ArcadeRunEntity`.

---

## 4. Database Schema & Persistence

`AppDatabase` manages user profiles, session logs, progress rollups, gamification, and studio runs across normalized Room entities (`UserEntity`, `BreathingSessionEntity`, `FocusSessionEntity`, `DailyProgressEntity`, `ArcadeRunEntity`, `MusicTrackEntity`, plus gamification/achievement entities).

---

## 5. Security, Backup Package & Google Drive Sync

### 5.1 Cryptographic Controls (`SecurityManager.kt`)
- **Encryption Key:** Hardware-backed symmetric AES key (`FocusBreathingAppKey`) inside `AndroidKeyStore` using `AES/GCM/NoPadding` with random 12-byte IVs prepended to ciphertext and 128-bit GCM auth tags.
- **App Lock PIN:** Salted SHA-256 digest (`hashPin`) protecting app launch in `AppLockScreen`.
- **Manifest Hardening:** `android:allowBackup="false"` prevents unauthorized ADB backup extraction.

### 5.2 Backup & Google Drive Sync Flow (`BackupRepository.kt` + `GoogleDriveSyncManager.kt`)

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as BackupRestoreScreen
    participant Repo as BackupRepository
    participant Sec as SecurityManager
    participant Drive as GoogleDriveSyncManager

    User->>UI: Taps "Push to Drive"
    UI->>Repo: pushToGoogleDrive(context, accessToken)
    Repo->>Repo: generateExportData() [JSON of all sessions, progress, arcade, music]
    Repo->>Sec: calculateChecksum(plainBytes) [SHA-256]
    Repo->>Sec: encrypt(plainBytes) [AndroidKeyStore AES-256-GCM]
    Repo->>Repo: Wrap {version, app, timestamp, checksum, Base64(payload)}
    Repo->>Drive: uploadToGoogleDrive(packageJson, accessToken)
    Drive->>Drive: Cache in filesDir/FocusBreathe_Encrypted_Backup.pvault
    alt OAuth Token Provided
        Drive->>Drive: Search existing file via /drive/v3/files
        Drive->>Drive: Multipart POST or media PATCH to Google Drive
    end
    Drive-->>UI: Success / File ID
```

---

## 6. Architectural Trade-Offs & Design Notes

- **Hardware-Bound Backup Scope:** Using `AndroidKeyStore` inside `BackupRepository.createEncryptedBackup()` binds encrypted packages tightly to the originating device's TEE hardware key while guaranteeing zero user passphrase friction; cross-device portability requires adding a PBKDF2 passphrase-export mode alongside KeyStore sealing.
- **Offline Snapshot Resilience:** `GoogleDriveSyncManager` persists `FocusBreathe_Encrypted_Backup.pvault` locally in `context.filesDir` even when no OAuth token is supplied, preventing accidental data loss offline.
