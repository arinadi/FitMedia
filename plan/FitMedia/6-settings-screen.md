# Module 6: Settings Screen

**Estimated Complexity:** S
**Estimated Files:** ~5
**Key Risks:** None — isolated DataStore reads/writes.

---

## Requirements

- Display and edit persisted user preferences via DataStore
- Settings: default target MB, preferred output format, auto-cleanup toggle, cleanup interval
- Changes are saved immediately (no "Save" button)
- Accessible from Queue Screen top bar icon

---

## UI Structure

### `SettingsScreen.kt`

**Top Bar:** "Settings" title + back arrow

**Sections:**

**Compression Defaults**
- "Default Target Size" — `Slider` (1–100 MB) + value label
- "Preferred Format" — `SingleChoiceSegmentedButtonRow`: `MP3 | AAC | OGG Opus`

**Storage**
- "Auto-Cleanup" — `Switch` toggle
- "Delete files after" — `DropdownMenu`: `6h | 12h | 24h | 48h` (enabled only when auto-cleanup is on)

**About**
- App version (from `BuildConfig.VERSION_NAME`)
- "No internet • All processing on-device" — static info row

---

## Data & API

### `AppSettings` DataStore Keys
```kotlin
object PreferencesKeys {
    val DEFAULT_TARGET_MB = floatPreferencesKey("default_target_mb")
    val PREFERRED_FORMAT = stringPreferencesKey("preferred_format")
    val AUTO_CLEANUP_ENABLED = booleanPreferencesKey("auto_cleanup_enabled")
    val AUTO_CLEANUP_HOURS = intPreferencesKey("auto_cleanup_hours")
}
```

### `SettingsRepository.kt`
```kotlin
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val settings: Flow<AppSettings>

    suspend fun setDefaultTargetMb(mb: Float)
    suspend fun setPreferredFormat(format: OutputFormat)
    suspend fun setAutoCleanup(enabled: Boolean)
    suspend fun setAutoCleanupHours(hours: Int)
    suspend fun preferredFormat(): OutputFormat   // sync convenience for Service
}
```

Defaults: `targetMb = 20f`, `format = MP3`, `autoCleanup = true`, `hours = 24`.

---

## Technical Implementation

All preference writes use `dataStore.edit { preferences -> ... }`. No debounce needed — DataStore handles concurrent writes safely.

```kotlin
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: SettingsRepository
) : ViewModel() {
    val settings = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun onTargetMbChange(mb: Float) = viewModelScope.launch { repo.setDefaultTargetMb(mb) }
    fun onFormatChange(format: OutputFormat) = viewModelScope.launch { repo.setPreferredFormat(format) }
    fun onAutoCleanupToggle(enabled: Boolean) = viewModelScope.launch { repo.setAutoCleanup(enabled) }
    fun onCleanupHoursChange(hours: Int) = viewModelScope.launch { repo.setAutoCleanupHours(hours) }
}
```

---

## Testing

✅ Default target MB persists across app restarts (kill app → reopen → value retained)
✅ Format preference persists across app restarts
✅ Auto-cleanup interval dropdown is disabled when auto-cleanup switch is OFF
✅ Changing default target MB in Settings is reflected as the initial value on Queue Screen's slider (new session)
✅ About section displays correct version from `BuildConfig.VERSION_NAME`
