# Module 2: Queue Screen

**Estimated Complexity:** M
**Estimated Files:** ~8
**Key Risks:** Live status updates must flow from the Foreground Service (Module 4) back to this UI. Use `StateFlow` exposed from a shared `QueueRepository` — not direct ViewModel-to-Service coupling.

---

## Requirements

- Display all jobs in the current session as a scrollable list
- Show per-job status with visual indicator (Pending / Processing / Done / Failed)
- Allow user to adjust the global target MB before starting (slider + text field)
- "Start" button launches the queue processor (triggers Module 4's Foreground Service)
- Live updates: job status transitions update in real-time without screen refresh
- Disable "Start" if queue is already running
- Show a global progress indicator (e.g., "Processing 2 of 5")

---

## UI Structure

### `QueueScreen.kt`

**Top Bar:**
- Title: "FitMedia" (left)
- Settings icon → navigates to `SettingsScreen`

**Target Size Card:**
- Label: "Target size"
- `Slider` from 1MB to 100MB (step 1MB)
- `TextField` (numeric) synced with slider
- Platform shortcut chips: `8MB` `20MB` `50MB` `100MB`

**Job List:**
- `LazyColumn` of `JobListItem` composables
- Each item (72dp fixed height):
  - Leading icon: file type icon (audio wave or video camera)
  - Primary text: file name (truncated to 1 line)
  - Secondary text: original size (e.g., "34.2 MB")
  - Trailing: `StatusBadge` composable

**StatusBadge states:**

| Status | Visual |
|---|---|
| PENDING | Outlined chip, text "Waiting" |
| PROCESSING | `CircularProgressIndicator` (small) + text "Processing" |
| SUCCESS | Filled chip (primary color) + "✓ {outputSizeMb} MB" |
| FAILED | Filled chip (error color) + "✗ Failed" |

**Bottom Bar:**
- Global progress text: "Processing 2 of 5..." (hidden when idle)
- Primary CTA: `Button("Start")` — disabled when processing or queue empty

---

## Data & API

Consumes `QueueViewModel.jobs: StateFlow<List<ConversionJob>>`.

```kotlin
// In QueueScreen composable
val jobs by viewModel.jobs.collectAsStateWithLifecycle()
val targetMb by viewModel.targetMb.collectAsStateWithLifecycle()
val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
```

`QueueViewModel` additions for this module:
```kotlin
val targetMb: StateFlow<Float>
val isProcessing: StateFlow<Boolean>
val globalProgress: StateFlow<Pair<Int, Int>> // (current, total)

fun setTargetMb(mb: Float)
fun startProcessing(context: Context) // binds/starts Foreground Service
```

---

## Technical Implementation

### Target MB Sync
Slider and TextField are kept in sync via a single `targetMb` state in ViewModel. On change, `updateTargetMbForAll(mb)` updates all `PENDING` jobs.

### Service Launch
```kotlin
fun startProcessing(context: Context) {
    val intent = Intent(context, ConversionService::class.java)
    ContextCompat.startForegroundService(context, intent)
}
```

### Live Updates from Service
`ConversionService` (Module 4) updates `QueueRepository._jobs` StateFlow directly (injected singleton). `QueueViewModel` collects from `QueueRepository.jobs`. This avoids IPC — same process, shared singleton.

### Platform Shortcut Chips
```kotlin
@Composable
fun TargetSizeChips(onSelect: (Float) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(8f, 20f, 50f, 100f).forEach { mb ->
            FilterChip(selected = false, onClick = { onSelect(mb) },
                label = { Text("${mb.toInt()}MB") })
        }
    }
}
```

---

## Testing

✅ Queue Screen shows correct count and filenames from Module 1's intent parse
✅ Slider and text field stay in sync (drag slider → text updates; type value → slider moves)
✅ Platform chips set slider + text field correctly (e.g., tap "20MB" → both show 20)
✅ "Start" button is disabled when `jobs` is empty
✅ "Start" button is disabled when `isProcessing = true`
✅ Job status badges update in real-time (PENDING → PROCESSING → SUCCESS/FAILED) without navigation
✅ Global progress text shows "Processing N of M" during batch
✅ Settings icon navigates to Settings Screen and back-stack returns to Queue Screen
