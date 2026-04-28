# Module 7: Auto Cleanup

**Estimated Complexity:** S
**Estimated Files:** ~4
**Key Risks:** WorkManager on API 26+ requires the `FOREGROUND_SERVICE` permission only if the worker is expedited. Standard periodic work does not. Verify constraint: only run on charging or any — choose "any" for UX (user expects cleanup without waiting for charger).

---

## Requirements

- Periodically delete output files from `cache/fitmedia/output/` older than the configured interval
- Only runs if auto-cleanup is enabled in Settings
- Does not delete files currently being played or shared (best-effort check via file modification time + active playback state)
- Runs via WorkManager periodic task (not a Service)
- Minimum interval: WorkManager floor is 15 minutes; use daily trigger aligned to device idle

---

## Data & API

No new entities. Reads `AppSettings` from DataStore. Operates on filesystem only.

```kotlin
class AutoCleanupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val settingsRepository: SettingsRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = settingsRepository.settings.first()
        if (!settings.autoCleanupEnabled) return Result.success()

        val cutoffMs = System.currentTimeMillis() - (settings.autoCleanupHours * 3_600_000L)
        val outputDir = File(applicationContext.cacheDir, "fitmedia/output")

        outputDir.listFiles()
            ?.filter { it.lastModified() < cutoffMs }
            ?.forEach { it.delete() }

        return Result.success()
    }
}
```

---

## Technical Implementation

### Schedule Worker (in `Application.onCreate`)
```kotlin
val request = PeriodicWorkRequestBuilder<AutoCleanupWorker>(1, TimeUnit.DAYS)
    .setConstraints(Constraints.Builder()
        .setRequiresDeviceIdle(false)
        .build())
    .build()

WorkManager.getInstance(context).enqueueUniquePeriodicWork(
    "fitmedia_cleanup",
    ExistingPeriodicWorkPolicy.KEEP,
    request
)
```

Using `KEEP` policy — don't reschedule if already enqueued (survives app restarts).

### Manual Clear (from Result Screen)
The "Clear" button in Module 5 calls `clearResults()` which does an immediate synchronous delete of all output files — independent of this worker. This module handles the background/periodic case.

---

## Testing

✅ Worker runs without crash when output dir is empty
✅ Files older than configured cutoff are deleted after worker runs
✅ Files newer than cutoff are NOT deleted
✅ Worker does nothing when `autoCleanupEnabled = false`
✅ WorkManager shows `fitmedia_cleanup` as enqueued in device WorkManager Inspector
✅ `enqueueUniquePeriodicWork` with `KEEP` does not create duplicate tasks on repeated app launches
