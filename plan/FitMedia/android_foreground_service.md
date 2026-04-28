# Reference: Android Foreground Service (API 26–34)

---

## Manifest Declaration (API 34+ requires type)
```xml
<service
    android:name=".ConversionService"
    android:foregroundServiceType="dataSync"
    android:exported="false" />
```

## Starting
```kotlin
val intent = Intent(context, ConversionService::class.java)
ContextCompat.startForegroundService(context, intent)  // works API 26+
```

## Required: Call startForeground() within 5 seconds
```kotlin
override fun onStartCommand(...): Int {
    startForeground(NOTIFICATION_ID, buildNotification())
    // ... then do work
    return START_NOT_STICKY
}
```

## Stopping
```kotlin
stopSelf()  // from within service
// or
context.stopService(Intent(context, ConversionService::class.java))
```

---

## Notification Channel (API 26+)
```kotlin
val channel = NotificationChannel(
    CHANNEL_ID, "Conversion Progress",
    NotificationManager.IMPORTANCE_LOW  // no sound — IMPORTANT for ongoing work
)
val manager = getSystemService(NotificationManager::class.java)
manager.createNotificationChannel(channel)
```

Create channel in `Application.onCreate()` — safe to call repeatedly.

## Updating Notification During Work
```kotlin
val manager = getSystemService(NotificationManager::class.java)
manager.notify(NOTIFICATION_ID, buildUpdatedNotification())
// No need to call startForeground() again
```

---

## WakeLock
```kotlin
val pm = getSystemService(PowerManager::class.java)
val wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FitMedia::ConversionLock")
wakeLock.acquire(30 * 60 * 1000L)  // 30 min timeout safety
// Release ASAP after work completes
wakeLock.release()
```

Declare permission:
```xml
<uses-permission android:name="android.permission.WAKE_LOCK" />
```

---

## OEM Battery Optimization Gotchas

- **Xiaomi MIUI / HyperOS:** User must manually grant "No restrictions" battery mode for the app. Consider showing a one-time prompt linking to `Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- **Samsung One UI:** Similar restriction; Foreground Services may be paused after 3 minutes of screen-off without the battery exemption.
- **Android 12+ (API 31):** `FOREGROUND_SERVICE_TYPE` must match manifest declaration exactly — `dataSync` for file processing.

## Declaring Battery Optimization Request
```kotlin
// Check if already exempt
val pm = getSystemService(PowerManager::class.java)
if (!pm.isIgnoringBatteryOptimizations(packageName)) {
    // Show rationale dialog, then:
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        .setData(Uri.parse("package:$packageName"))
    startActivity(intent)
}
```

This requires `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission in manifest.
