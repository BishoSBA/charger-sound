# ChargerSound

Play a custom sound whenever your Android device connects or disconnects from a charger.

## Features

- Pick any audio file from your device for the connect and disconnect events
- Independent sounds for connect and disconnect
- Adjustable volume
- Works in the background via a persistent Foreground Service
- Survives device reboots

## Requirements

- Android 9+ (API 28)
- The app must be opened at least once to start the background service

## How to use

1. Open the app
2. Tap **Pick** next to "Charger Connected Sound" and choose an audio file
3. Tap **Pick** next to "Charger Disconnected Sound" and choose an audio file
4. Toggle **Enable ChargerSound** on
5. Tap **Fix** to disable battery optimization for this app (recommended — prevents Android from killing the background service)
6. Plug or unplug your charger

Use the **Test** buttons to preview your selected sounds at any time.

## Architecture

```
ChargingMonitorService   — Foreground Service; holds a dynamic BroadcastReceiver
  └─ ChargingReceiver    — Handles ACTION_POWER_CONNECTED / DISCONNECTED, plays sound
       └─ SoundPlayer    — MediaPlayer wrapper with 3-second cap and debounce
BootReceiver             — Restarts ChargingMonitorService after device reboot
MainActivity             — UI: sound pickers, volume slider, enable toggle
MainViewModel            — State management via StateFlow
PreferencesManager       — SharedPreferences persistence
```

> **Why a Foreground Service?** Android 8+ blocks `ACTION_POWER_CONNECTED` broadcasts from reaching statically-registered manifest receivers when the app is in the background. A Foreground Service that registers the receiver dynamically bypasses this restriction.

## Building

See [`scripts/build_apk.sh`](scripts/build_apk.sh) or run:

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

## Running tests

```bash
# Unit tests
./gradlew test

# Instrumented tests (device/emulator required)
./gradlew connectedDebugAndroidTest
```
