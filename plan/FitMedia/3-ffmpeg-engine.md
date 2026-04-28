# Module 3: FFmpeg Engine

**Estimated Complexity:** L
**Estimated Files:** ~7
**Key Risks:** Step-down logic must be recursive but bounded (max 3 rounds). OGG Opus output on Round 3 changes the file extension — output path must be recomputed each round. FFmpegKit sessions are async; use `executeAsync` with a callback rather than blocking the coroutine thread.

---

## Requirements

- Compute target bitrate from (target MB, duration seconds)
- Detect if input is video → extract audio track only
- Execute FFmpeg conversion with computed parameters
- Implement Auto Step-Down Engine (3 rounds max)
- Return output file path on success, or structured error on failure
- Support output formats: MP3 (`libmp3lame`), AAC (`aac`), OGG Opus (`libopus`)
- Expose progress callback (0–100%) during conversion

---

## Data & API

### Input
```kotlin
data class ConversionRequest(
    val inputPath: String,       // resolved local path or cached copy
    val targetSizeMb: Float,
    val durationSeconds: Float,
    val isVideoInput: Boolean,
    val preferredFormat: OutputFormat,
    val outputDir: String
)
```

### Output
```kotlin
sealed class ConversionResult {
    data class Success(
        val outputPath: String,
        val outputSizeMb: Float,
        val finalFormat: OutputFormat,
        val roundsUsed: Int
    ) : ConversionResult()

    data class Failure(
        val reason: String,
        val suggestedTargetMb: Float?   // what size would actually work
    ) : ConversionResult()
}
```

---

## Technical Implementation

### Bitrate Calculation
```kotlin
object BitrateCalculator {
    /**
     * Reverse-engineer required bitrate from target size.
     * Returns value in kbps. Minimum floor: 8 kbps (intelligible speech).
     */
    fun compute(targetSizeMb: Float, durationSeconds: Float): Int {
        val raw = (targetSizeMb * 8192f) / durationSeconds
        return raw.toInt().coerceAtLeast(8)
    }
}
```

### FFmpeg Command Builder
```kotlin
object FfmpegCommandBuilder {
    fun build(
        inputPath: String,
        outputPath: String,
        bitrateKbps: Int,
        format: OutputFormat,
        forceMono: Boolean,
        isVideoInput: Boolean
    ): Array<String>
}
```

Example commands:
```bash
# Round 0: Audio input, MP3, stereo
ffmpeg -i input.mp3 -vn -c:a libmp3lame -b:a 64k output.mp3

# Round 2: Video input, AAC, mono
ffmpeg -i input.mp4 -vn -c:a aac -b:a 48k -ac 1 output.aac

# Round 3: Any input, OGG Opus, mono
ffmpeg -i input.* -vn -c:a libopus -b:a 32k -ac 1 output.ogg
```

`-vn` flag always present — FitMedia never outputs video.

### Step-Down Engine
```kotlin
class StepDownEngine @Inject constructor() {

    data class RoundParams(
        val bitrateKbps: Int,
        val forceMono: Boolean,
        val format: OutputFormat
    )

    fun paramsForRound(round: Int, baseBitrate: Int, preferred: OutputFormat): RoundParams =
        when (round) {
            0 -> RoundParams(baseBitrate, false, preferred)
            1 -> RoundParams((baseBitrate * 0.85f).toInt(), false, preferred)
            2 -> RoundParams((baseBitrate * 0.75f).toInt(), true, preferred)
            3 -> RoundParams((baseBitrate * 0.50f).toInt(), true, OutputFormat.OGG_OPUS)
            else -> throw IllegalArgumentException("Max 3 rounds")
        }
}
```

### `FfmpegEngine.kt` (main class)
```kotlin
class FfmpegEngine @Inject constructor(
    private val stepDownEngine: StepDownEngine,
    @ApplicationContext private val context: Context
) {
    /**
     * Suspending conversion function. Calls FFmpegKit on a background dispatcher.
     * Reports progress via onProgress callback (0–100).
     */
    suspend fun convert(
        request: ConversionRequest,
        onProgress: (Int) -> Unit
    ): ConversionResult
}
```

Internally loops round 0–3. On each round:
1. Build output path (`{name}_{timestamp}_r{round}.{ext}`)
2. Build FFmpeg command
3. Execute via `FFmpegKit.executeAsync()`
4. Wrap callback in `suspendCancellableCoroutine`
5. Check output file size vs target
6. If ≤ target → return `Success`
7. If > target and round < 3 → increment round, loop
8. If round == 3 and still over → compute `suggestedTargetMb` and return `Failure`

**Suggested target computation:**
```kotlin
val suggestedMb = (actualOutputSizeMb * 1.05f) // 5% buffer
```

### Duration Detection
Use `MediaMetadataRetriever` to get duration before building the conversion request:
```kotlin
fun extractDurationSeconds(context: Context, uri: Uri): Float
fun isVideoUri(context: Context, uri: Uri): Boolean
```

### Progress Reporting
FFmpegKit provides `FFmpegSessionCompleteCallback` but not granular progress via the audio-kit variant's standard API. Use time-based estimation:
- Poll `FFmpegKit.getLastReceivedStatistics()` every 500ms
- Estimate progress: `(stats.time / durationMs * 100).toInt()`

---

## Testing

✅ `BitrateCalculator.compute(20f, 300f)` returns `546` kbps
✅ `BitrateCalculator.compute(1f, 3600f)` returns `8` kbps (floor applied)
✅ Round 0 command for video input includes `-vn` flag
✅ Round 2 command includes `-ac 1` (mono)
✅ Round 3 command uses `libopus` codec and `.ogg` extension
✅ A 5-minute 128kbps MP3 converted to 20MB target produces output ≤ 20MB
✅ A 60-minute audio file converted to 1MB target produces Round 3 (OGG) output
✅ `ConversionResult.Failure` includes non-null `suggestedTargetMb` when all rounds exhausted
✅ `convert()` is cancellable (coroutine cancel stops FFmpeg session)
✅ No temp files left in cache after a cancelled conversion
