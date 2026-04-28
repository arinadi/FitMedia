# FitMedia — Global Architecture & Module Orchestration

---

## 1. Global Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Kotlin | **2.0.x** |
| UI Framework | Jetpack Compose | **1.7.x** (BOM 2024.09+) |
| Async | Kotlin Coroutines + Flow | **1.8.x** |
| Media Processing | FFmpegKit (audio variant) | **6.0.x** |
| Background Work | Android Foreground Service | Platform API |
| DI | Hilt | **2.51.x** |
| Preferences | DataStore (Preferences) | **1.1.x** |
| Navigation | Compose Navigation | **2.8.x** |
| Build | Gradle (Kotlin DSL) | **8.7.x** |
| Min SDK | Android 8.0 | API 26 |
| Target SDK | Android 14 | API 34 |

**No Room DB** — job state is transient (in-memory + DataStore for settings only). No network libraries — no internet permission.

---

## 2. Global Design Rules

### Philosophy
- **Share-first UX:** FitMedia is mostly seen as a bottom sheet or small foreground notification, not a full-screen app. Design for glanceability.
- **Functional Minimalism:** No decorative UI. Every element either shows status or enables an action.
- **Material Design 3 (Material You):** Dynamic color from system wallpaper. No hardcoded brand palette.

### Color
- Use `MaterialTheme.colorScheme` throughout — no hardcoded colors.
- Status colors: `primary` = success/active, `error` = failed, `onSurface.copy(0.38f)` = pending/disabled.

### Typography
- `MaterialTheme.typography` only. No custom fonts (APK size budget).
- File names: `bodyMedium`. Size badges: `labelSmall`. CTAs: `titleMedium`.

### Layout
- Minimum touch target: 48dp × 48dp.
- Content padding: 16dp horizontal, 12dp vertical.
- Queue list items: fixed 72dp height.

### Icons
- Use Material Symbols (outlined) via `androidx.compose.material:material-icons-extended` — only import what's needed.

---

## 3. Global Data Model

| Entity | Key Fields | Relationships | Storage |
|---|---|---|---|
| `ConversionJob` | id, uri, fileName, originalSizeMb, targetSizeMb, status, stepDownRound, outputPath, outputSizeMb, errorMessage | belongs to queue session | In-Memory (StateFlow) |
| `QueueSession` | id, jobs[], createdAt, status | has many ConversionJobs | In-Memory (StateFlow) |
| `AppSettings` | defaultTargetMb, preferredFormat, autoCleanupEnabled, autoCleanupHours | singleton | DataStore (Preferences) |
| `OutputFile` | path, fileName, sizeMb, mimeType, createdAt | linked to ConversionJob | Filesystem (app cache dir) |

**Status enum for ConversionJob:**
```kotlin
enum class JobStatus { PENDING, PROCESSING, SUCCESS, FAILED }
```

**Format enum:**
```kotlin
enum class OutputFormat { MP3, AAC, OGG_OPUS }
```

---

## 4. Module List & Dependencies

| # | Module | Goal | Dependencies | Complexity |
|---|---|---|---|---|
| 0 | `setup` | Project scaffold, DI, theme, navigation shell | None | S |
| 1 | `share-intent` | Receive `ACTION_SEND` / `ACTION_SEND_MULTIPLE`, parse URIs, bootstrap queue | 0 | M |
| 2 | `queue-screen` | Display job list with live status updates, target MB input | 0, 1 | M |
| 3 | `ffmpeg-engine` | Core FFmpeg wrapper: bitrate calc, audio extract, step-down logic | 0 | L |
| 4 | `queue-processor` | Foreground Service + coroutine queue runner, phone state pause/resume | 0, 3 | L |
| 5 | `result-screen` | Results list, in-app audio player, re-share via Share Sheet | 0, 2, 4 | M |
| 6 | `settings-screen` | Default target, format preference, auto-cleanup toggle | 0 | S |
| 7 | `auto-cleanup` | Background job to purge cache files older than N hours | 0, 6 | S |

---

## 5. Dependency Visualization

```mermaid
graph TD
    M0[0-setup] --> M1[1-share-intent]
    M0 --> M3[3-ffmpeg-engine]
    M0 --> M6[6-settings-screen]
    M1 --> M2[2-queue-screen]
    M2 --> M4[4-queue-processor]
    M3 --> M4
    M4 --> M5[5-result-screen]
    M2 --> M5
    M6 --> M7[7-auto-cleanup]
    M4 --> M7
```

---

## 6. Risk Chains

| Risk | Chain | Mitigation |
|---|---|---|
| **FFmpegKit APK bloat** | `3-ffmpeg-engine` → APK size budget | Use `ffmpeg-kit-android-audio` variant only (not full). Verify in Module 3. |
| **Foreground Service killed by OEM** | `4-queue-processor` → all conversions | Acquire `WAKE_LOCK` during processing. Test on Xiaomi/MIUI and Samsung One UI. |
| **URI permission expiry** | `1-share-intent` → `3-ffmpeg-engine` | `takePersistableUriPermission()` immediately on receipt. Copy to cache if needed. |
| **Step-Down infinite loop** | `3-ffmpeg-engine` → `4-queue-processor` | Hard cap at Round 3. Round 4+ → FAILED with suggestion. |
| **Phone call resume race condition** | `4-queue-processor` → `PhoneStateListener` | Use single-threaded `Channel`; `PhoneStateListener` only posts pause/resume signals. |
| **Output file collision on batch** | `3-ffmpeg-engine` → `7-auto-cleanup` | Timestamp-suffix output filenames: `{originalName}_{timestamp}.{ext}` |
