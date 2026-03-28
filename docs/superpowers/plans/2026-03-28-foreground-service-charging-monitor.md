# Foreground Service Charging Monitor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the broken static manifest BroadcastReceiver with a Foreground Service that dynamically registers it, so charging sounds work on Android 8+ (and Android 16 where `ACTION_POWER_CONNECTED` is no longer exempt from background execution restrictions).

**Architecture:** A `ChargingMonitorService` (Foreground Service) holds the `ChargingReceiver` registration alive via `Context.registerReceiver()`. `MainActivity` starts the service on every launch. A `BootReceiver` restarted it after device reboot. `ChargingReceiver`'s static manifest intent-filter is removed — the class itself is unchanged.

**Tech Stack:** Android Foreground Service, `NotificationCompat`, `BroadcastReceiver.registerReceiver()`, Kotlin, JUnit4 instrumented tests.

---

## File Map

| File | Action | Responsibility |
|---|---|---|
| `app/src/main/java/com/bisho/chargersound/service/ChargingMonitorService.kt` | **Create** | Foreground service: notification, dynamic receiver register/unregister |
| `app/src/main/java/com/bisho/chargersound/receiver/BootReceiver.kt` | **Create** | Restarts the service after device reboot |
| `app/src/main/AndroidManifest.xml` | **Modify** | Add service + boot receiver declarations, add permissions, remove static intent-filter from ChargingReceiver |
| `app/src/main/res/values/strings.xml` | **Modify** | Add 3 notification string resources |
| `app/src/main/java/com/bisho/chargersound/ui/MainActivity.kt` | **Modify** | Call `startForegroundService()` in `onCreate()` |
| `app/src/androidTest/java/com/bisho/chargersound/ChargingMonitorServiceTest.kt` | **Create** | Instrumented smoke test: service starts without crashing |

---

## Task 1: Add notification string resources

**Files:**
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Add 3 strings to strings.xml**

Open `app/src/main/res/values/strings.xml` and add inside `<resources>`:

```xml
<string name="notification_channel_name">Charger monitor</string>
<string name="notification_title">Charger Sound</string>
<string name="notification_text">Listening for charger events</string>
```

Final file:

```xml
<resources>
    <string name="app_name">Charger Sound</string>
    <string name="enable_charger_sound">Enable ChargerSound</string>
    <string name="connected_sound_label">Charger Connected Sound</string>
    <string name="disconnected_sound_label">Charger Disconnected Sound</string>
    <string name="no_sound_selected">None selected</string>
    <string name="pick_sound">Pick</string>
    <string name="test_sound">Test ▶</string>
    <string name="volume_label">Volume</string>
    <string name="battery_optimization_warning">Background sounds may be blocked on some devices. Tap to disable battery optimization for this app.</string>
    <string name="fix_battery">Fix</string>
    <string name="notification_channel_name">Charger monitor</string>
    <string name="notification_title">Charger Sound</string>
    <string name="notification_text">Listening for charger events</string>
</resources>
```

- [ ] **Step 2: Verify the project builds**

```bash
./gradlew assembleDebug 2>&1 | tail -5
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/res/values/strings.xml
git commit -m "feat: add notification string resources for foreground service"
```

---

## Task 2: Create ChargingMonitorService

**Files:**
- Create: `app/src/main/java/com/bisho/chargersound/service/ChargingMonitorService.kt`

- [ ] **Step 1: Write the failing instrumented test first**

Create `app/src/androidTest/java/com/bisho/chargersound/ChargingMonitorServiceTest.kt`:

```kotlin
package com.bisho.chargersound

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bisho.chargersound.service.ChargingMonitorService
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChargingMonitorServiceTest {

    @Test
    fun serviceStartsWithoutCrashing() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Should not throw — if service class doesn't exist this test won't compile
        val intent = Intent(context, ChargingMonitorService::class.java)
        context.startForegroundService(intent)
        Thread.sleep(500)
    }
}
```

- [ ] **Step 2: Run test to confirm it fails to compile (class doesn't exist yet)**

```bash
./gradlew connectedDebugAndroidTest --tests "com.bisho.chargersound.ChargingMonitorServiceTest" 2>&1 | tail -20
```

Expected: build failure — `error: unresolved reference: ChargingMonitorService`

- [ ] **Step 3: Create the service**

Create `app/src/main/java/com/bisho/chargersound/service/ChargingMonitorService.kt`:

```kotlin
package com.bisho.chargersound.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.IntentFilter
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.bisho.chargersound.R
import com.bisho.chargersound.receiver.ChargingReceiver
import com.bisho.chargersound.ui.MainActivity

class ChargingMonitorService : Service() {

    private val chargingReceiver = ChargingReceiver()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        registerReceiver(chargingReceiver, filter)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(chargingReceiver)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(getString(R.string.notification_title))
        .setContentText(getString(R.string.notification_text))
        .setOngoing(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    companion object {
        private const val CHANNEL_ID = "charger_sound_monitor"
        private const val NOTIFICATION_ID = 1
    }
}
```

- [ ] **Step 4: Run the instrumented test (service exists but not in manifest yet — expect failure)**

```bash
./gradlew connectedDebugAndroidTest --tests "com.bisho.chargersound.ChargingMonitorServiceTest" 2>&1 | tail -20
```

Expected: test runs but may crash with `IllegalArgumentException: Service not registered` or manifest error — that's expected; we add the manifest declaration in Task 4.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/service/ChargingMonitorService.kt \
        app/src/androidTest/java/com/bisho/chargersound/ChargingMonitorServiceTest.kt
git commit -m "feat: add ChargingMonitorService foreground service skeleton"
```

---

## Task 3: Create BootReceiver

**Files:**
- Create: `app/src/main/java/com/bisho/chargersound/receiver/BootReceiver.kt`

- [ ] **Step 1: Create BootReceiver**

Create `app/src/main/java/com/bisho/chargersound/receiver/BootReceiver.kt`:

```kotlin
package com.bisho.chargersound.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bisho.chargersound.service.ChargingMonitorService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            context.startForegroundService(Intent(context, ChargingMonitorService::class.java))
        }
    }
}
```

- [ ] **Step 2: Build to confirm it compiles**

```bash
./gradlew assembleDebug 2>&1 | tail -5
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/receiver/BootReceiver.kt
git commit -m "feat: add BootReceiver to restart ChargingMonitorService after reboot"
```

---

## Task 4: Update AndroidManifest.xml

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`

This task:
1. Adds `FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED`, and `POST_NOTIFICATIONS` permissions
2. Removes the static intent-filter from `ChargingReceiver` (keep `<receiver>` declaration without filter)
3. Adds `<service>` for `ChargingMonitorService`
4. Adds `<receiver>` for `BootReceiver`

- [ ] **Step 1: Replace the manifest with the updated version**

Replace the full content of `app/src/main/AndroidManifest.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.ChargerSound"
        tools:targetApi="31">

        <activity
            android:name=".ui.MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:theme="@style/Theme.ChargerSound">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- Receiver is declared for explict use by ChargingMonitorService;
             the static intent-filter is removed — registration is dynamic. -->
        <receiver
            android:name=".receiver.ChargingReceiver"
            android:exported="false" />

        <receiver
            android:name=".receiver.BootReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
            </intent-filter>
        </receiver>

        <service
            android:name=".service.ChargingMonitorService"
            android:exported="false"
            android:stopWithTask="false" />

    </application>

</manifest>
```

- [ ] **Step 2: Build to confirm the manifest is valid**

```bash
./gradlew assembleDebug 2>&1 | tail -5
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Run existing unit tests to confirm nothing is broken**

```bash
./gradlew test 2>&1 | tail -10
```

Expected: `BUILD SUCCESSFUL` with all existing tests passing.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/AndroidManifest.xml
git commit -m "feat: update manifest — foreground service, boot receiver, drop static filter"
```

---

## Task 5: Start the service from MainActivity

**Files:**
- Modify: `app/src/main/java/com/bisho/chargersound/ui/MainActivity.kt`

- [ ] **Step 1: Add startForegroundService call in onCreate**

In `MainActivity.kt`, add the service start at the end of `onCreate()`, after `observeState()`:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityMainBinding.inflate(layoutInflater)
    setContentView(binding.root)
    setupListeners()
    observeState()
    startForegroundService(Intent(this, ChargingMonitorService::class.java))
}
```

Add the import at the top of the file:

```kotlin
import com.bisho.chargersound.service.ChargingMonitorService
```

- [ ] **Step 2: Build**

```bash
./gradlew assembleDebug 2>&1 | tail -5
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Run all unit tests**

```bash
./gradlew test 2>&1 | tail -10
```

Expected: `BUILD SUCCESSFUL`, all tests passing.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/ui/MainActivity.kt
git commit -m "feat: start ChargingMonitorService from MainActivity.onCreate"
```

---

## Task 6: Run instrumented tests and verify end-to-end

**Files:** none (test and verify)

- [ ] **Step 1: Install the updated APK on the connected emulator**

```bash
./gradlew installDebug 2>&1 | tail -5
```

Expected: `BUILD SUCCESSFUL` and `Installed on 1 device`.

- [ ] **Step 2: Run the instrumented smoke test**

```bash
./gradlew connectedDebugAndroidTest --tests "com.bisho.chargersound.ChargingMonitorServiceTest" 2>&1 | tail -20
```

Expected: `Tests ran to completion` with 1 test passing.

- [ ] **Step 3: Launch the app to start the service**

```bash
adb shell am start -n com.bisho.chargersound/.ui.MainActivity
sleep 2
adb shell ps -A | grep chargersound
```

Expected: `com.bisho.chargersound` process is running.

- [ ] **Step 4: Write test prefs with a real audio URI**

Push a test MP3 and write prefs (the file from earlier should still be present):

```bash
# Verify the MP3 is still on the emulator
adb shell ls /sdcard/ping.mp3

# Write prefs via run-as
adb shell "run-as com.bisho.chargersound sh" << 'EOF'
printf '<?xml version='"'"'1.0'"'"' encoding='"'"'utf-8'"'"' standalone='"'"'yes'"'"' ?>\n<map>\n    <boolean name='"'"'enabled'"'"' value='"'"'true'"'"' />\n    <string name='"'"'connected_uri'"'"'>file:///sdcard/ping.mp3</string>\n    <string name='"'"'disconnected_uri'"'"'>file:///sdcard/ping.mp3</string>\n    <float name='"'"'volume'"'"' value='"'"'1.0'"'"' />\n    <long name='"'"'last_trigger'"'"' value='"'"'0'"'"' />\n</map>' > /data/data/com.bisho.chargersound/shared_prefs/charger_sound_prefs.xml
exit
EOF
```

- [ ] **Step 5: Simulate charging connect and check ChargingReceiver fires**

```bash
adb logcat -c && sleep 1
adb shell dumpsys battery reset
adb shell dumpsys battery set ac 0
sleep 1
adb shell dumpsys battery set ac 1
sleep 3
adb logcat -d 2>&1 | grep "ChargingReceiver"
```

Expected output (two log lines from ChargingReceiver):
```
D ChargingReceiver: onReceive: android.intent.action.ACTION_POWER_CONNECTED
D ChargingReceiver: playing URI: file:///sdcard/ping.mp3
```

- [ ] **Step 6: Simulate charging disconnect and check ChargingReceiver fires**

```bash
adb logcat -c && sleep 1
adb shell dumpsys battery set ac 0
sleep 3
adb logcat -d 2>&1 | grep "ChargingReceiver"
```

Expected:
```
D ChargingReceiver: onReceive: android.intent.action.ACTION_POWER_DISCONNECTED
D ChargingReceiver: playing URI: file:///sdcard/ping.mp3
```

- [ ] **Step 7: Reset battery state**

```bash
adb shell dumpsys battery reset
```

- [ ] **Step 8: Commit final state**

```bash
git add .
git commit -m "test: verify ChargingMonitorService triggers sound on charge events"
```

---

## Self-Review Checklist

- **Spec coverage:** Foreground service ✓ | Dynamic receiver registration ✓ | Boot restart ✓ | MainActivity start ✓ | Manifest permissions ✓ | Static intent-filter removed ✓ | Tests ✓
- **Placeholders:** None — all steps contain actual code or commands.
- **Type consistency:**
  - `ChargingMonitorService` class name used consistently across BootReceiver, MainActivity, test, and manifest.
  - `ChargingReceiver` referenced in service as `com.bisho.chargersound.receiver.ChargingReceiver` — consistent with existing package.
  - `Intent.ACTION_POWER_CONNECTED` / `Intent.ACTION_POWER_DISCONNECTED` used in service filter — matches what `ChargingReceiver.onReceive()` checks in its `when` statement.
  - Notification string resource names (`notification_channel_name`, `notification_title`, `notification_text`) defined in Task 1 and used in Task 2 — consistent.
