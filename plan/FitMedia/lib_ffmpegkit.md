# Reference: FFmpegKit Android (Audio Variant)

**Library:** `com.arthenica:ffmpeg-kit-android-audio`
**Version:** 6.0.x
**Docs:** https://github.com/arthenica/ffmpeg-kit

---

## Critical: Use Audio Variant Only

```kotlin
// build.gradle.kts
implementation("com.arthenica:ffmpeg-kit-android-audio:6.0.LTS")
```

Do NOT use `ffmpeg-kit-android-full` — it adds ~40MB to APK. The audio variant includes: libmp3lame, libopus, libvorbis, aac encoder. Sufficient for all FitMedia formats.

---

## Key APIs

### Execute (Async — preferred)
```kotlin
FFmpegKit.executeAsync(
    command,                           // String — FFmpeg args
    completeCallback,                  // FFmpegSessionCompleteCallback
    logCallback,                       // LogCallback (nullable)
    statisticsCallback                 // StatisticsCallback (nullable)
)
```

Returns `FFmpegSession`. Use `session.cancel()` to stop.

### Wrap in Coroutine
```kotlin
suspend fun runFfmpeg(command: String): Boolean =
    suspendCancellableCoroutine { cont ->
        val session = FFmpegKit.executeAsync(command) { session ->
            cont.resume(ReturnCode.isSuccess(session.returnCode))
        }
        cont.invokeOnCancellation { session.cancel() }
    }
```

### Check Success
```kotlin
ReturnCode.isSuccess(session.returnCode)   // true = exit code 0
ReturnCode.isCancel(session.returnCode)    // true = user cancelled
```

### Statistics (for progress estimation)
```kotlin
val stats = session.lastReceivedStatistics
val processedMs = stats?.time ?: 0L        // ms of media processed
// Estimate: (processedMs / totalDurationMs * 100).toInt()
```

---

## Common FFmpeg Flags

| Flag | Purpose |
|---|---|
| `-i {path}` | Input file |
| `-vn` | Disable video (audio extraction) |
| `-c:a libmp3lame` | MP3 encoder |
| `-c:a aac` | AAC encoder |
| `-c:a libopus` | Opus encoder |
| `-b:a {n}k` | Audio bitrate in kbps |
| `-ac 1` | Downmix to mono |
| `-y` | Overwrite output without prompt |

---

## Gotchas

- FFmpegKit uses `content://` URIs directly on Android — no need to copy to a temp file for input. However, output path MUST be an absolute filesystem path (not a content URI).
- Log output is verbose — use `FFmpegKitConfig.setLogLevel(Level.AV_LOG_WARNING)` in `Application.onCreate()` to reduce noise.
- `session.cancel()` is async — the callback fires with `ReturnCode.CANCEL` after cancellation completes (not immediately).
- Session objects accumulate in memory. Call `FFmpegKit.clearSessions()` after the queue finishes.
