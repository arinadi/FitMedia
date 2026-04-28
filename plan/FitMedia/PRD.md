# FitMedia — On-Device Media Shrinker

**Project Type:** Greenfield
**Project Mode:** `mobile` (Android Native)
**Tech Stack:** Kotlin, Jetpack Compose, Coroutines, FFmpegKit (Audio-only)
**Existing Assets:** None
**Constraints:** No internet permission; APK < 12MB; min Android 8.0 (API 26)
**Target Users:** Mobile-first users (18–45) who regularly share media via Telegram, WhatsApp, Discord, or Email and hit file size limits without knowing how to fix it.

---

## The Story (The Pain)

You recorded a voice note or downloaded an audio clip, go to send it on Telegram — and it bounces. "File too large." Now what? You have no idea what bitrate means. You don't have a desktop. You just want it to fit.

FitMedia is the one-tap bridge between your media app and your messaging app. You share the file *to* FitMedia, punch in your target size in MB, and it handles everything — including the technical voodoo of bitrate math, mono downmixing, format fallback, and batch queuing. You get back a file that fits.

---

## Competitive Edge

| Competitor | Their Approach | FitMedia's Differentiator |
|---|---|---|
| MP3Converter / Audio Cutter | Manual bitrate/format selection | **Target-size first** — no tech knowledge required |
| Video Compressor apps | Video-focused, bulky, ad-heavy | Audio-extraction for video inputs; offline-only; zero ads |
| FFmpeg-based CLI tools | Desktop/power-user only | Android Share Sheet native integration |
| Telegram "compress" toggle | No control over output size | Exact MB target with recursive fallback |

**The real edge:** FitMedia is not a converter — it's a **size compliance engine**. You tell it the finish line; it runs the race.

---

## Core Features

### F1 — Target-Size First Interface
The primary input is not format or bitrate — it's **megabytes**. Default: 20MB (Telegram limit). User can adjust via slider or direct text input. The app reverse-engineers the required bitrate automatically.

**Formula:**
```
targetBitrateKbps = (targetSizeMb × 8192) / durationSeconds
```

### F2 — Share Intent Integration
FitMedia registers as a Share target for audio and video files. Supports:
- `ACTION_SEND` — single file
- `ACTION_SEND_MULTIPLE` — batch (up to 20 files)

User never has to open FitMedia manually.

### F3 — Intelligent Input Handling
- **Audio input:** Compress directly to target MB.
- **Video input:** Automatically extract audio track only (no video output). This allows long videos to fit even into very small file limits.

### F4 — Auto Step-Down Engine (Recursive Retry)
If output still exceeds the target after initial encode:

| Round | Action |
|---|---|
| Round 1 | Reduce bitrate × 0.85 |
| Round 2 | Force mono (`-ac 1`) + bitrate × 0.75 |
| Round 3 | Force OGG Opus + mono + bitrate × 0.50 |

If Round 3 fails, surface an error with a suggested target size that would work.

### F5 — Sequential Batch Queue
Files are processed one-at-a-time via a FIFO queue. This prevents thermal throttling, RAM exhaustion, and OS kill. Each file has its own status: `Pending → Processing → Done / Failed`.

### F6 — Background Processing (Foreground Service)
Conversion runs inside a Foreground Service so the process survives app minimize, screen lock, or incoming calls. A persistent notification shows real-time progress.

### F7 — In-App Result Player
Before sharing, users can preview each converted file with a minimal media player (play/pause, scrub bar, file size badge). One-tap re-share opens the Android Share Sheet.

---

## Base Features (CRUD)

### Conversion Job
- **Create:** Spawned from Share Intent; each file becomes a Job in the queue
- **Read:** Status listed in the Result Screen (filename, original size, output size, compression ratio, status)
- **Update:** Status transitions through the queue processor
- **Delete:** Completed/failed jobs cleared manually or via auto-cleanup after 24h

### Settings (Persistent Preferences)
- **Read/Update:** Default target size (MB), preferred output format (MP3 / AAC / OGG), auto-cleanup toggle, queue retry behavior

### Output Files
- **Create:** Written to app-private cache dir (`/cache/fitmedia/`)
- **Read:** Opened by in-app player and Android Share Sheet
- **Delete:** Purged on auto-cleanup or manual "Clear Results"

---

## User Flow

```mermaid
flowchart TD
    A([Gallery / Chat App]) -->|Share 1 or many files| B(FitMedia — Share Intent)
    B --> C[Queue Screen: files listed as Pending]
    C --> D{User adjusts target MB?}
    D -->|Yes| E[Slider / Manual Input]
    D -->|No| F[Use Default 20MB]
    E --> F
    F --> G[Tap 'Start']
    G --> H[Queue Processor picks first file]
    H --> I[Auto-detect: Audio or Video?]
    I -->|Video| J[Extract Audio Track Only]
    I -->|Audio| K[Proceed directly]
    J --> K
    K --> L[Calculate Bitrate from Target MB]
    L --> M[Run FFmpeg Conversion]
    M --> N{Output ≤ Target?}
    N -->|Yes| O[Mark Job: Done ✅]
    N -->|No| P[Step-Down Round +1]
    P -->|Round ≤ 3| M
    P -->|Round > 3| Q[Mark Job: Failed ❌ with suggestion]
    O --> R{Queue Empty?}
    Q --> R
    R -->|No| H
    R -->|Yes| S[Results Screen]
    S --> T[Preview in-app player]
    T --> U([Share Back via Android Share Sheet])
```

---

## Non-Functional Requirements

| Category | Requirement |
|---|---|
| **APK Size** | < 12MB (FFmpegKit audio-kit variant only) |
| **Privacy** | Zero `INTERNET` permission; all processing on-device |
| **Minimum OS** | Android 8.0 (API 26) |
| **Target OS** | Android 14 (API 34) |
| **Performance** | Single file conversion < 2× realtime on mid-range device (e.g., Snapdragon 680) |
| **Resilience** | Queue auto-pauses on incoming call; resumes when call ends via `PhoneStateListener` |
| **Thermal Safety** | Sequential processing only — never parallel FFmpeg instances |
| **Storage** | Output to app-private cache; no `WRITE_EXTERNAL_STORAGE` required on API 29+ |
| **Accessibility** | Content descriptions on all interactive elements; support system font scale |
| **Battery** | Foreground Service + WakeLock only during active processing; released immediately after |

---

## Success Criteria

| KPI | Target |
|---|---|
| Single 5-min audio file (MP3 128kbps → 20MB) conversion time | < 8 seconds on Snapdragon 680 |
| Batch of 5 files processed end-to-end without crash | 100% success rate |
| APK install size | ≤ 12MB |
| Step-Down Engine produces a file within ±5% of target size | ≥ 90% of conversions |
| Zero data leaves the device | Verified by no network permission |
| App survives incoming call during queue processing | Queue resumes after call ends |

---

## Changelog
_v1.0 — Initial English rewrite and expansion from Indonesian draft PRD._
