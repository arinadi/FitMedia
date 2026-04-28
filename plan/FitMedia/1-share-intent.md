# Module 1: Share Intent

**Estimated Complexity:** M
**Estimated Files:** ~6
**Key Risks:** URI permission expiry on content:// URIs from third-party apps. Must call `takePersistableUriPermission()` immediately, or copy bytes to app cache within the same Intent lifecycle.

---

## Requirements

- Register `MainActivity` as a Share target for audio and video MIME types
- Handle `ACTION_SEND` (single file) and `ACTION_SEND_MULTIPLE` (up to 20 files)
- Parse incoming URI(s) into a list of `ConversionJob` objects
- Detect MIME type per URI (audio/* vs video/*)
- Extract file name and original file size per URI
- Pass the job list to the Queue Screen via ViewModel / shared state
- Gracefully reject unsupported file types with a user-visible Snackbar

---

## UI Structure

No dedicated screen — this module hooks into `MainActivity.kt` and the `QueueViewModel`. On receiving a valid intent, it navigates directly to the Queue Screen with pre-populated jobs.

**Error state:** If all files are unsupported MIME types → show a `SnackbarHost` message: *"No supported audio or video files found."* and close.

---

## Data & API

Produces list of `ConversionJob` (see Global Data Model):

```kotlin
data class ConversionJob(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val fileName: String,
    val originalSizeMb: Float,
    val mimeType: String,          // "audio/*" or "video/*"
    val targetSizeMb: Float,       // set from AppSettings default
    val status: JobStatus = JobStatus.PENDING,
    val stepDownRound: Int = 0,
    val outputPath: String? = null,
    val outputSizeMb: Float? = null,
    val errorMessage: String? = null
)
```

URI resolution logic:
```kotlin
fun resolveFileName(context: Context, uri: Uri): String
fun resolveFileSizeMb(context: Context, uri: Uri): Float
fun resolveMimeType(context: Context, uri: Uri): String?
```

---

## Technical Implementation

### `AndroidManifest.xml` — Intent Filter
```xml
<activity android:name=".MainActivity" ...>
    <!-- Single file -->
    <intent-filter>
        <action android:name="android.intent.action.SEND" />
        <category android:name="android.intent.category.DEFAULT" />
        <data android:mimeType="audio/*" />
        <data android:mimeType="video/*" />
    </intent-filter>
    <!-- Multiple files -->
    <intent-filter>
        <action android:name="android.intent.action.SEND_MULTIPLE" />
        <category android:name="android.intent.category.DEFAULT" />
        <data android:mimeType="audio/*" />
        <data android:mimeType="video/*" />
    </intent-filter>
</activity>
```

### `ShareIntentParser.kt`
```kotlin
object ShareIntentParser {
    fun parse(intent: Intent, context: Context): List<ConversionJob>
    // Returns empty list for unsupported types
}
```

### URI Permission
```kotlin
// Called immediately on intent receipt — before any async work
context.contentResolver.takePersistableUriPermission(
    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
)
```

If `takePersistableUriPermission` throws (some providers don't support it), fall back to copying file bytes to `context.cacheDir/fitmedia/input/` synchronously before navigating.

### `QueueViewModel.kt`
```kotlin
@HiltViewModel
class QueueViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository
) : ViewModel() {
    private val _jobs = MutableStateFlow<List<ConversionJob>>(emptyList())
    val jobs: StateFlow<List<ConversionJob>> = _jobs

    fun loadFromIntent(intent: Intent, context: Context)
    fun updateTargetMbForAll(targetMb: Float)
}
```

---

## Testing

✅ Share single MP3 from Files app → Queue Screen shows 1 job with correct filename and size
✅ Share 5 videos from Gallery → Queue Screen shows 5 jobs, all with `mimeType = "video/*"`
✅ Share a PDF file → Snackbar: *"No supported audio or video files found."*
✅ `ACTION_SEND_MULTIPLE` with 20 files → all 20 jobs created (no truncation)
✅ App does not crash if `takePersistableUriPermission` throws SecurityException
✅ Filename and size resolve correctly for `content://` URIs from Google Files, Telegram, and WhatsApp
