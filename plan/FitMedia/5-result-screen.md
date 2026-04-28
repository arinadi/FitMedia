# Module 5: Result Screen

**Estimated Complexity:** M
**Estimated Files:** ~8
**Key Risks:** `MediaPlayer` must be released properly on composable disposal to avoid audio resource leaks. Use `DisposableEffect` to tie lifecycle to the composable.

---

## Requirements

- Display all jobs from the completed session with final status and size
- Allow user to play back each successfully converted file (in-app audio player)
- Allow re-share of individual file or all successful files via Android Share Sheet
- Show compression ratio badge per file (e.g., "34MB → 18MB, −47%")
- Allow user to clear all results (deletes output files + resets queue)
- Handle "View Results" deep-link from the completion notification (PendingIntent)

---

## UI Structure

### `ResultScreen.kt`

**Top Bar:**
- Title: "Results"
- "Share All" icon button (enabled only if ≥ 1 SUCCESS job)
- "Clear" icon button → confirmation dialog → clears results and output files

**Results List (`LazyColumn`):**
Each `ResultItem` (min 80dp height):
- Leading: play/pause `IconButton` (only for SUCCESS items)
- Primary: filename
- Secondary: compression line — `"34.2 MB → 18.1 MB  •  −47%"` (SUCCESS) or `"Failed — try {suggestedMb}MB"` (FAILED)
- Trailing: individual `Share` IconButton (SUCCESS only)

**Mini Audio Player bar (slides in when a file is playing):**
- File name (marquee scroll)
- Playback position / total duration
- Scrub `Slider`
- Play/Pause button, Stop button

**Empty state:** shown when no jobs present — "Nothing here yet. Share a file to get started."

---

## Data & API

Consumes from `QueueRepository`:
```kotlin
val jobs: StateFlow<List<ConversionJob>>
```

### `ResultViewModel.kt`
```kotlin
@HiltViewModel
class ResultViewModel @Inject constructor(
    private val queueRepository: QueueRepository
) : ViewModel() {
    val jobs: StateFlow<List<ConversionJob>>
    val playingJobId: StateFlow<String?>
    val playbackPosition: StateFlow<Float>  // 0f–1f

    fun playPause(job: ConversionJob)
    fun stop()
    fun seekTo(fraction: Float)
    fun shareJob(context: Context, job: ConversionJob)
    fun shareAll(context: Context)
    fun clearResults(context: Context)  // deletes output files + calls queueRepository.clearAll()
}
```

### Share Sheet trigger
```kotlin
fun shareJob(context: Context, job: ConversionJob) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider",
        File(job.outputPath!!))
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = job.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, null))
}
```

### `FileProvider` in `AndroidManifest.xml`
```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

`res/xml/file_paths.xml`:
```xml
<paths>
    <cache-path name="fitmedia_output" path="fitmedia/output/" />
</paths>
```

### `MediaPlayer` Management
```kotlin
// In ResultViewModel
private var mediaPlayer: MediaPlayer? = null

fun playPause(job: ConversionJob) {
    if (mediaPlayer?.isPlaying == true && playingJobId.value == job.id) {
        mediaPlayer?.pause()
    } else {
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(job.outputPath)
            prepare()
            start()
        }
        _playingJobId.value = job.id
    }
}

override fun onCleared() {
    mediaPlayer?.release()
    mediaPlayer = null
}
```

---

## Technical Implementation

### Compression Ratio Calculation
```kotlin
fun compressionRatio(originalMb: Float, outputMb: Float): String {
    val pct = ((originalMb - outputMb) / originalMb * 100).roundToInt()
    return "%.1f MB → %.1f MB  •  −%d%%".format(originalMb, outputMb, pct)
}
```

### Navigating from Notification
`ConversionService` (Module 4) creates a `PendingIntent` pointing to `MainActivity` with a flag that triggers navigation to `result` route:
```kotlin
val intent = Intent(this, MainActivity::class.java).apply {
    putExtra("navigate_to", "result")
    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
}
```
`MainActivity.onNewIntent()` reads this extra and calls `navController.navigate("result")`.

---

## Testing

✅ Result Screen shows all jobs (SUCCESS and FAILED) from the previous session
✅ Tapping Play on a SUCCESS job starts audio playback; tapping again pauses
✅ Only one file plays at a time (switching to another file stops the previous one)
✅ Scrub slider updates playback position correctly
✅ "Share" on a single job opens Android Share Sheet with the correct file
✅ "Share All" creates a multi-file share intent with all SUCCESS jobs
✅ "Clear" → confirmation dialog → all output files deleted from disk → list shows empty state
✅ Deep-link from completion notification opens Result Screen (not Queue Screen)
✅ No `MediaPlayer` resource leak after navigating away (verify no audio continues after screen exit)
✅ FAILED job shows suggested target MB in secondary text
