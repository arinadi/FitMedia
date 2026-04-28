# Module 0: Setup

**Estimated Complexity:** S
**Estimated Files:** ~12
**Key Risks:** None — but FFmpegKit variant choice here determines APK size for the entire project. Verify `ffmpeg-kit-android-audio` is used, not `ffmpeg-kit-android-full`.

---

## Requirements

- Initialize Android project with Kotlin 2.0, Jetpack Compose BOM 2024.09+
- Configure Hilt DI across the app
- Set up Navigation Compose shell with placeholder screens
- Apply Material Design 3 theme with dynamic color
- Configure `AndroidManifest.xml` with all required permissions and `<queries>` block
- Set `minSdk 26`, `targetSdk 34`
- Enforce no `INTERNET` permission (lint rule)

---

## UI Structure

### Theme (`ui/theme/`)
- `Theme.kt` — `MaterialTheme` wrapper with dynamic color via `DynamicColorScheme` (API 31+) with fallback palette for API 26–30
- `Type.kt` — Typography tokens (no custom fonts)
- No custom color file — use `colorScheme` from Material You

### Navigation Shell
- `MainActivity.kt` — single-activity, hosts `NavHost`
- Routes: `queue`, `result`, `settings`
- Entry point is always `queue` (or triggered from Share Intent)

---

## Data & API

No data layer in this module. Sets up DI modules:

```kotlin
@Module @InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun provideDataStore(@ApplicationContext ctx: Context): DataStore<Preferences>
    // other singletons added by downstream modules
}
```

---

## Technical Implementation

### `build.gradle.kts` (app)
```kotlin
dependencies {
    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.x")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.51.x")
    kapt("com.google.dagger:hilt-android-compiler:2.51.x")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.x")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.x")

    // FFmpegKit — AUDIO ONLY VARIANT
    implementation("com.arthenica:ffmpeg-kit-android-audio:6.0.x")
}
```

### `AndroidManifest.xml` permissions
```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />  <!-- API 33+ -->
<uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />  <!-- API 33+ -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
<!-- NO INTERNET permission — intentionally omitted -->
```

### Lint rule to block internet
Add to `lint.xml`:
```xml
<issue id="SetWorldReadable" severity="error" />
<!-- Custom check: fail build if INTERNET permission added -->
```
Also add a Gradle task that greps the merged manifest for `INTERNET` and fails the build if found.

---

## Testing

✅ App compiles and launches without crash on API 26 emulator
✅ App compiles and launches without crash on API 34 emulator
✅ `./gradlew assembleDebug` APK size ≤ 12MB
✅ Merged manifest contains no `android.permission.INTERNET`
✅ Navigation from `queue` → `result` → `settings` works with back-stack
✅ Dynamic color applied on API 31+ device; fallback palette on API 26 emulator
