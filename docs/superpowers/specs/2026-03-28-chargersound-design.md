# ChargerSound — Design Spec
**Date:** 2026-03-28
**Status:** Approved

---

## Overview

A lightweight Android utility app (API 28+) that plays a user-selected audio clip (≤3 seconds) when the device charger is connected or disconnected. Operates in the background via a manifest-registered BroadcastReceiver. No cloud sync, no accounts, no internet.

---

## Architecture: Thin MVVM

Single Activity, no fragments. Existing Navigation Component and fragments (`FirstFragment`, `SecondFragment`, nav graph) are deleted.

### Package Structure

```
com.bisho.chargersound/
├── data/
│   └── PreferencesManager.kt     # SharedPreferences wrapper
├── receiver/
│   └── ChargingReceiver.kt        # Manifest-registered BroadcastReceiver
├── sound/
│   └── SoundPlayer.kt             # MediaPlayer wrapper, enforces 3s limit
├── ui/
│   └── MainActivity.kt            # Single screen activity
└── viewmodel/
    └── MainViewModel.kt           # UiState via StateFlow
```

---

## Components

### PreferencesManager
- Wraps SharedPreferences
- Stores: `isEnabled` (Boolean), `connectedSoundUri` (String?), `disconnectedSoundUri` (String?), `volume` (Float, default 1.0f), `lastTriggerTimestamp` (Long)
- Constructor takes `Context`

### ChargingReceiver
- Registered in manifest for `ACTION_POWER_CONNECTED` and `ACTION_POWER_DISCONNECTED`
- Stateless — reads `PreferencesManager` directly
- Checks `isEnabled` flag
- Debounce: ignores event if last trigger was within 2 seconds (timestamp stored in `PreferencesManager`)
- Delegates to `SoundPlayer.play()`

### SoundPlayer
- Singleton object (or top-level function)
- Takes `Context`, `Uri`, `volume: Float`
- Uses `MediaPlayer` with `setDataSource(context, uri)`
- Calls `prepareAsync()` + plays on `onPrepared`
- Handler with 3-second delay calls `stop()` + `release()`
- Entire operation wrapped in try/catch — fails silently on any error
- Releases `MediaPlayer` in both success and error paths

### MainViewModel
- Holds `UiState` as `StateFlow<UiState>`
- Loads saved state from `PreferencesManager` on init
- Exposes methods: `setEnabled()`, `setConnectedUri()`, `setDisconnectedUri()`, `setVolume()`
- Each method persists via `PreferencesManager` and updates StateFlow

### MainActivity
- Collects `UiState` from ViewModel via `lifecycleScope`
- Launches SAF file picker (`ACTION_OPEN_DOCUMENT`) for MP3/WAV/OGG/M4A
- Calls `contentResolver.takePersistableUriPermission()` on pick result
- "Test ▶" buttons call `SoundPlayer.play()` directly
- Battery optimization banner taps to `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`

---

## Data Model

```kotlin
data class UiState(
    val isEnabled: Boolean = false,
    val connectedSoundUri: Uri? = null,
    val disconnectedSoundUri: Uri? = null,
    val volume: Float = 1.0f
)
```

---

## UI Layout

Single `ScrollView` screen:

1. `SwitchMaterial` — Enable/Disable ChargerSound
2. **Connected Sound** card:
   - File name label (or "None selected")
   - "Pick" button + "Test ▶" button
3. **Disconnected Sound** card:
   - File name label (or "None selected")
   - "Pick" button + "Test ▶" button
4. **Volume** `Slider` (0–100%)
5. **Battery optimization banner** — warning + tap to open system settings

---

## Playback Trigger Flow

```
System event (plug/unplug)
  → ChargingReceiver.onReceive()
  → PreferencesManager.isEnabled() == true?
  → (now - lastTriggerTimestamp) > 2000ms?
  → update lastTriggerTimestamp
  → SoundPlayer.play(context, uri, volume)
    → MediaPlayer.prepareAsync()
    → onPrepared: setVolume(), start()
    → Handler(3000ms): stop(), release()
```

---

## Edge Cases

| Scenario | Behavior |
|---|---|
| File deleted after selection | `SoundPlayer` catches exception, fails silently |
| Rapid plug/unplug | 2-second debounce in `ChargingReceiver` |
| Silent/DND mode | Audio plays at requested volume; OS may suppress — acceptable |
| Both URIs null | Silent even if enabled |
| App killed by OEM | Battery optimization banner guides user; manifest receiver still registered |
| MediaPlayer prepare failure | Caught, released, no crash |

---

## Permissions (AndroidManifest.xml)

```xml
<uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
```

No internet permission. No `READ_EXTERNAL_STORAGE` needed (SAF grants per-URI access).

---

## Constraints

- Min SDK: 28 (Android 9)
- Target SDK: 33
- No external dependencies beyond existing (androidx, material)
- No foreground service in v1
- No background service unless BroadcastReceiver proves unreliable

---

## Files to Delete

- `FirstFragment.kt`
- `SecondFragment.kt`
- `res/layout/fragment_first.xml`
- `res/layout/fragment_second.xml`
- `res/navigation/nav_graph.xml`

---

## Future Enhancements (out of scope for v1)

- Wireless vs wired charging distinction
- Volume normalization
- Scheduling (time-based rules)
- Foreground service fallback
- Boot receiver for survive-reboot guarantee
