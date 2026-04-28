# Module 4: Queue Processor

**Estimated Complexity:** L
**Estimated Files:** ~8
**Key Risks:** (1) OEM battery optimizations (Xiaomi MIUI, Samsung One UI) may kill the Foreground Service despite WakeLock. Document this limitation in the UI. (2) PhoneStateListener race condition — a call that starts exactly as a job completes must not leave the queue in a broken state. Use a single-writer `Channel` to serialize all queue state changes.

---

## Requirements

- Implement an Android `Service` (`FOREGROUND_SERVICE_TYPE_DATA_SYNC`) to survive app minimize
- Process `ConversionJob` list sequentially (FIFO, one at a time)
- Acquire `PARTIAL_WAKE_LOCK` during processing; release after queue empties
- Pause queue on incoming phone call; resume when call ends
- Update `ConversionJob` status in `QueueRepository` StateFlow after each job
- Show a persistent notification with: current filename, job progress (N of M), and a Cancel action
- On completion (all jobs done), update notification: "Done — tap to view results" → navigates to Result Screen
- On Cancel notification action → stop service, mark in-progress job as FAILED, leave remaining as PENDING

---

## Data & API

### `QueueRepository.kt` (shared singleton — also used by Module 2)
```kotlin
@Singleton
class QueueRepository @Inject constructor() {
    private val _jobs = MutableStateFlow<List<ConversionJob>>(emptyList())
    val jobs: StateFlow<List<ConversionJob>> = _jobs

    fun setJobs(jobs: List<ConversionJob>)
    fun updateJob(id: String, update: ConversionJob.() -> ConversionJob)
    fun clearAll()
}
```

### Service Intent API
```kotlin
// Start processing
Intent(context, ConversionService::class.java).also {
    ContextCompat.startForegroundService(context, it)
}

// Cancel (via PendingIntent from notification)
Intent(context, ConversionService::class.java)
    .setAction(ConversionService.ACTION_CANCEL)
```

---

## Technical Implementation

### `ConversionService.kt`
```kotlin
@AndroidEntryPoint
class ConversionService : Service() {

    companion object {
        const val ACTION_CANCEL = "com.fitmedia.CANCEL"
        const val NOTIFICATION_ID = 1
        const val CHANNEL_ID = "fitmedia_conversion"
    }

    @Inject lateinit var queueRepository: QueueRepository
    @Inject lateinit var ffmpegEngine: FfmpegEngine
    @Inject lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var telephonyManager: TelephonyManager
    private var isPaused = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) { cancelAll(); return START_NOT_STICKY }
        startForeground(NOTIFICATION_ID, buildNotification("Starting..."))
        acquireWakeLock()
        registerPhoneStateListener()
        processQueue()
        return START_NOT_STICKY
    }
}
```

### Queue Processing Loop
```kotlin
private fun processQueue() {
    serviceScope.launch {
        val jobs = queueRepository.jobs.value.filter { it.status == JobStatus.PENDING }
        val total = jobs.size

        jobs.forEachIndexed { index, job ->
            // Pause if phone call active
            while (isPaused) { delay(500) }

            queueRepository.updateJob(job.id) { copy(status = JobStatus.PROCESSING) }
            updateNotification("${job.fileName}", index + 1, total)

            val inputPath = resolveToLocalPath(job.uri)
            val durationSec = extractDurationSeconds(applicationContext, job.uri)
            val isVideo = isVideoUri(applicationContext, job.uri)

            val request = ConversionRequest(
                inputPath = inputPath,
                targetSizeMb = job.targetSizeMb,
                durationSeconds = durationSec,
                isVideoInput = isVideo,
                preferredFormat = settingsRepository.preferredFormat(),
                outputDir = cacheDir.absolutePath + "/fitmedia/output/"
            )

            val result = ffmpegEngine.convert(request) { progress ->
                updateNotificationProgress(job.fileName, progress, index + 1, total)
            }

            when (result) {
                is ConversionResult.Success -> queueRepository.updateJob(job.id) {
                    copy(status = JobStatus.SUCCESS,
                         outputPath = result.outputPath,
                         outputSizeMb = result.outputSizeMb)
                }
                is ConversionResult.Failure -> queueRepository.updateJob(job.id) {
                    copy(status = JobStatus.FAILED, errorMessage = result.reason)
                }
            }
        }

        // All done
        releaseWakeLock()
        showCompletionNotification(total)
        stopSelf()
    }
}
```

### Phone State Listener
```kotlin
private val phoneStateListener = object : PhoneStateListener() {
    @Deprecated("Use TelephonyCallback on API 31+")
    override fun onCallStateChanged(state: Int, phoneNumber: String?) {
        isPaused = state != TelephonyManager.CALL_STATE_IDLE
    }
}
```
For API 31+, use `TelephonyManager.registerTelephonyCallback()` with `CallStateCallback`.

### Notification Channel Setup (in `Application.onCreate`)
```kotlin
NotificationChannel(
    CHANNEL_ID, "Conversion Progress",
    NotificationManager.IMPORTANCE_LOW  // silent — no sound/vibration
)
```

### Notification Content
- **During processing:** "FitMedia · file.mp3 · 2 of 5" + indeterminate or % progress bar + "Cancel" action button
- **On complete:** "All done! · 5 files converted" + "View Results" action (navigates to Result Screen via PendingIntent)
- **On cancel:** Dismiss notification, stop service.

---

## Testing

✅ Service starts and shows foreground notification immediately (< 5 seconds)
✅ 5 audio files process sequentially (verify via timestamps in output filenames)
✅ Output files exist in `cache/fitmedia/output/` after success
✅ Notification shows "2 of 5", "3 of 5" etc. as queue progresses
✅ Simulate incoming call (emulator) → queue pauses; end call → queue resumes
✅ Tap "Cancel" in notification → in-progress job = FAILED, service stops
✅ App can be minimized to home screen during processing → service continues
✅ Lock screen during processing → WakeLock prevents CPU sleep, service continues
✅ All jobs done → notification changes to "View Results"
✅ `stopSelf()` called after queue empties → service not running in background
