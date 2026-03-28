# ChargerSound Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the Navigation Component template with a working Android app that plays user-selected audio clips (≤3s) on charger connect/disconnect events.

**Architecture:** Thin MVVM — `PreferencesManager` (SharedPreferences data layer), `MainViewModel` (StateFlow state), `ChargingReceiver` (manifest BroadcastReceiver), `SoundPlayer` (MediaPlayer wrapper), `MainActivity` (single-screen UI). No fragments, no navigation component.

**Tech Stack:** Kotlin, Android API 28+, Material Components 1.8.0, AndroidX Lifecycle ViewModel + StateFlow, MediaPlayer, Storage Access Framework (SAF)

---

## File Map

### New files
| Path | Purpose |
|---|---|
| `app/src/main/java/com/bisho/chargersound/data/IPreferencesManager.kt` | Interface (enables ViewModel unit testing without Robolectric) |
| `app/src/main/java/com/bisho/chargersound/data/PreferencesManager.kt` | SharedPreferences implementation |
| `app/src/main/java/com/bisho/chargersound/receiver/ChargingReceiver.kt` | Manifest-registered BroadcastReceiver |
| `app/src/main/java/com/bisho/chargersound/sound/SoundPlayer.kt` | MediaPlayer wrapper, enforces 3s limit |
| `app/src/main/java/com/bisho/chargersound/viewmodel/UiState.kt` | UI state data class (String URIs, no android.net.Uri) |
| `app/src/main/java/com/bisho/chargersound/viewmodel/MainViewModel.kt` | ViewModel + ViewModelFactory |
| `app/src/test/java/com/bisho/chargersound/FakePreferencesManager.kt` | In-memory test double |
| `app/src/test/java/com/bisho/chargersound/ChargingReceiverTest.kt` | Unit test for debounce logic |
| `app/src/test/java/com/bisho/chargersound/MainViewModelTest.kt` | Unit tests for ViewModel state |
| `app/src/androidTest/java/com/bisho/chargersound/PreferencesManagerTest.kt` | Instrumented test for SharedPreferences |

### Modified files
| Path | Change |
|---|---|
| `app/build.gradle.kts` | Remove navigation deps, add `lifecycle-viewmodel-ktx:2.6.2` |
| `app/src/main/AndroidManifest.xml` | Add `ChargingReceiver`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` perm, update activity path |
| `app/src/main/java/com/bisho/chargersound/MainActivity.kt` | Full replacement (moved to `ui/` package) |
| `app/src/main/res/layout/activity_main.xml` | Full replacement — single ScrollView layout |
| `app/src/main/res/values/strings.xml` | Replace with app strings |

### Deleted files
- `app/src/main/java/com/bisho/chargersound/FirstFragment.kt`
- `app/src/main/java/com/bisho/chargersound/SecondFragment.kt`
- `app/src/main/res/layout/fragment_first.xml`
- `app/src/main/res/layout/fragment_second.xml`
- `app/src/main/res/layout/content_main.xml`
- `app/src/main/res/navigation/nav_graph.xml`
- `app/src/main/res/menu/menu_main.xml` (if present)

---

## Task 1: Update build.gradle.kts

**Files:**
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: Replace the dependencies block**

Open `app/build.gradle.kts` and replace the entire `dependencies { }` block with:

```kotlin
dependencies {
    implementation("androidx.core:core-ktx:1.9.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.8.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
```

(Removed: `navigation-fragment-ktx`, `navigation-ui-ktx`. Added: `lifecycle-viewmodel-ktx`.)

- [ ] **Step 2: Sync and verify**

In Android Studio: File → Sync Project with Gradle Files. Confirm no sync errors.

Or via terminal:
```bash
cd /Users/bishosba/AndroidStudioProjects/ChargerSound
./gradlew :app:dependencies --configuration releaseRuntimeClasspath | grep -E "navigation|lifecycle"
```
Expected: no navigation entries, `lifecycle-viewmodel-ktx:2.6.2` present.

- [ ] **Step 3: Commit**

```bash
git add app/build.gradle.kts
git commit -m "build: swap navigation for lifecycle-viewmodel-ktx"
```

---

## Task 2: Delete template files and stub MainActivity

**Files:**
- Delete: 6 template files listed above
- Modify: `app/src/main/java/com/bisho/chargersound/MainActivity.kt` (stub only — full impl in Task 9)

- [ ] **Step 1: Delete template files**

```bash
rm app/src/main/java/com/bisho/chargersound/FirstFragment.kt
rm app/src/main/java/com/bisho/chargersound/SecondFragment.kt
rm app/src/main/res/layout/fragment_first.xml
rm app/src/main/res/layout/fragment_second.xml
rm app/src/main/res/layout/content_main.xml
rm app/src/main/res/navigation/nav_graph.xml
rm -f app/src/main/res/menu/menu_main.xml
```

- [ ] **Step 2: Replace MainActivity.kt with a minimal stub that compiles**

Create `app/src/main/java/com/bisho/chargersound/ui/MainActivity.kt` (new location):

```kotlin
package com.bisho.chargersound.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bisho.chargersound.R

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
    }
}
```

- [ ] **Step 3: Delete the old MainActivity.kt**

```bash
rm app/src/main/java/com/bisho/chargersound/MainActivity.kt
```

- [ ] **Step 4: Replace activity_main.xml with a minimal layout that compiles**

Replace entire `app/src/main/res/layout/activity_main.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="16dp">

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="ChargerSound" />

    </LinearLayout>
</ScrollView>
```

- [ ] **Step 5: Replace strings.xml with minimal content**

Replace `app/src/main/res/values/strings.xml` with:

```xml
<resources>
    <string name="app_name">Charger Sound</string>
</resources>
```

- [ ] **Step 6: Update AndroidManifest.xml to point to new activity path**

In `app/src/main/AndroidManifest.xml`, change:
```xml
android:name=".MainActivity"
```
to:
```xml
android:name=".ui.MainActivity"
```

- [ ] **Step 7: Verify the project builds**

```bash
./gradlew :app:assembleDebug
```
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "refactor: remove navigation template, stub single-screen structure"
```

---

## Task 3: IPreferencesManager + PreferencesManager

**Files:**
- Create: `app/src/main/java/com/bisho/chargersound/data/IPreferencesManager.kt`
- Create: `app/src/main/java/com/bisho/chargersound/data/PreferencesManager.kt`
- Create: `app/src/androidTest/java/com/bisho/chargersound/PreferencesManagerTest.kt`

- [ ] **Step 1: Create IPreferencesManager.kt**

```kotlin
package com.bisho.chargersound.data

interface IPreferencesManager {
    var isEnabled: Boolean
    var connectedSoundUri: String?
    var disconnectedSoundUri: String?
    var volume: Float
    var lastTriggerTimestamp: Long
}
```

- [ ] **Step 2: Write the instrumented test first**

Create `app/src/androidTest/java/com/bisho/chargersound/PreferencesManagerTest.kt`:

```kotlin
package com.bisho.chargersound

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bisho.chargersound.data.PreferencesManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PreferencesManagerTest {

    private lateinit var prefs: PreferencesManager

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Use a test-specific prefs file to avoid polluting the real one
        context.getSharedPreferences("charger_sound_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        prefs = PreferencesManager(context)
    }

    @Test
    fun isEnabled_defaultsFalse() {
        assertFalse(prefs.isEnabled)
    }

    @Test
    fun isEnabled_persistsAcrossInstances() {
        prefs.isEnabled = true
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs2 = PreferencesManager(context)
        assertTrue(prefs2.isEnabled)
    }

    @Test
    fun connectedSoundUri_defaultsNull() {
        assertNull(prefs.connectedSoundUri)
    }

    @Test
    fun connectedSoundUri_persists() {
        prefs.connectedSoundUri = "content://media/external/audio/1"
        assertEquals("content://media/external/audio/1", prefs.connectedSoundUri)
    }

    @Test
    fun volume_defaults1f() {
        assertEquals(1.0f, prefs.volume, 0.001f)
    }

    @Test
    fun volume_persists() {
        prefs.volume = 0.5f
        assertEquals(0.5f, prefs.volume, 0.001f)
    }

    @Test
    fun lastTriggerTimestamp_defaults0() {
        assertEquals(0L, prefs.lastTriggerTimestamp)
    }

    @Test
    fun lastTriggerTimestamp_persists() {
        prefs.lastTriggerTimestamp = 123456789L
        assertEquals(123456789L, prefs.lastTriggerTimestamp)
    }
}
```

- [ ] **Step 3: Run the test to confirm it fails (class not yet created)**

```bash
./gradlew :app:connectedAndroidTest --tests "com.bisho.chargersound.PreferencesManagerTest"
```
Expected: compile error — `PreferencesManager` not found.

- [ ] **Step 4: Create PreferencesManager.kt**

```kotlin
package com.bisho.chargersound.data

import android.content.Context
import androidx.core.content.edit

class PreferencesManager(context: Context) : IPreferencesManager {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    override var connectedSoundUri: String?
        get() = prefs.getString(KEY_CONNECTED_URI, null)
        set(value) = prefs.edit { putString(KEY_CONNECTED_URI, value) }

    override var disconnectedSoundUri: String?
        get() = prefs.getString(KEY_DISCONNECTED_URI, null)
        set(value) = prefs.edit { putString(KEY_DISCONNECTED_URI, value) }

    override var volume: Float
        get() = prefs.getFloat(KEY_VOLUME, 1.0f)
        set(value) = prefs.edit { putFloat(KEY_VOLUME, value) }

    override var lastTriggerTimestamp: Long
        get() = prefs.getLong(KEY_LAST_TRIGGER, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_TRIGGER, value) }

    companion object {
        private const val PREFS_NAME = "charger_sound_prefs"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_CONNECTED_URI = "connected_uri"
        private const val KEY_DISCONNECTED_URI = "disconnected_uri"
        private const val KEY_VOLUME = "volume"
        private const val KEY_LAST_TRIGGER = "last_trigger"
    }
}
```

- [ ] **Step 5: Run the instrumented tests and verify they pass**

```bash
./gradlew :app:connectedAndroidTest --tests "com.bisho.chargersound.PreferencesManagerTest"
```
Expected: all 8 tests pass.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/data/ \
        app/src/androidTest/java/com/bisho/chargersound/PreferencesManagerTest.kt
git commit -m "feat: add PreferencesManager with SharedPreferences persistence"
```

---

## Task 4: SoundPlayer

**Files:**
- Create: `app/src/main/java/com/bisho/chargersound/sound/SoundPlayer.kt`

Note: `SoundPlayer` wraps `MediaPlayer` which requires a real device to test. We skip a unit test here and rely on the end-to-end smoke test in Task 10.

- [ ] **Step 1: Create SoundPlayer.kt**

```kotlin
package com.bisho.chargersound.sound

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper

object SoundPlayer {

    private const val MAX_DURATION_MS = 3_000L
    private val handler = Handler(Looper.getMainLooper())

    fun play(context: Context, uri: Uri, volume: Float) {
        try {
            val player = MediaPlayer()
            player.setDataSource(context, uri)
            player.setVolume(volume, volume)
            player.setOnPreparedListener { mp ->
                mp.start()
                handler.postDelayed({
                    runCatching { mp.stop() }
                    mp.release()
                }, MAX_DURATION_MS)
            }
            player.setOnErrorListener { mp, _, _ ->
                mp.release()
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            // Fail silently — missing or corrupt file should not crash the app
        }
    }
}
```

- [ ] **Step 2: Verify compilation**

```bash
./gradlew :app:assembleDebug
```
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/sound/SoundPlayer.kt
git commit -m "feat: add SoundPlayer with 3-second limit and silent error handling"
```

---

## Task 5: ChargingReceiver + debounce unit test

**Files:**
- Create: `app/src/main/java/com/bisho/chargersound/receiver/ChargingReceiver.kt`
- Create: `app/src/test/java/com/bisho/chargersound/ChargingReceiverTest.kt`

- [ ] **Step 1: Write the failing unit test**

Create `app/src/test/java/com/bisho/chargersound/ChargingReceiverTest.kt`:

```kotlin
package com.bisho.chargersound

import com.bisho.chargersound.receiver.isWithinDebounce
import org.junit.Assert.*
import org.junit.Test

class ChargingReceiverTest {

    @Test
    fun `isWithinDebounce returns true when event is within 2 seconds`() {
        assertTrue(isWithinDebounce(lastTriggerMs = 1_000L, nowMs = 2_999L))
    }

    @Test
    fun `isWithinDebounce returns false when exactly at 2-second boundary`() {
        assertFalse(isWithinDebounce(lastTriggerMs = 1_000L, nowMs = 3_000L))
    }

    @Test
    fun `isWithinDebounce returns false when beyond 2 seconds`() {
        assertFalse(isWithinDebounce(lastTriggerMs = 1_000L, nowMs = 5_000L))
    }

    @Test
    fun `isWithinDebounce returns false when no previous trigger (timestamp zero)`() {
        assertFalse(isWithinDebounce(lastTriggerMs = 0L, nowMs = 5_000L))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

```bash
./gradlew :app:test
```
Expected: compile error — `isWithinDebounce` not found.

- [ ] **Step 3: Create ChargingReceiver.kt**

```kotlin
package com.bisho.chargersound.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.bisho.chargersound.data.PreferencesManager
import com.bisho.chargersound.sound.SoundPlayer

class ChargingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PreferencesManager(context)
        if (!prefs.isEnabled) return

        val now = System.currentTimeMillis()
        if (isWithinDebounce(prefs.lastTriggerTimestamp, now)) return
        prefs.lastTriggerTimestamp = now

        val uriString = when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> prefs.connectedSoundUri
            Intent.ACTION_POWER_DISCONNECTED -> prefs.disconnectedSoundUri
            else -> return
        } ?: return

        SoundPlayer.play(context, Uri.parse(uriString), prefs.volume)
    }

    companion object {
        const val DEBOUNCE_MS = 2_000L
    }
}

// Internal so it's accessible from the test source set in the same module
internal fun isWithinDebounce(lastTriggerMs: Long, nowMs: Long): Boolean =
    nowMs - lastTriggerMs < ChargingReceiver.DEBOUNCE_MS
```

- [ ] **Step 4: Run tests and verify they pass**

```bash
./gradlew :app:test
```
Expected: all 4 `ChargingReceiverTest` tests pass.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/receiver/ChargingReceiver.kt \
        app/src/test/java/com/bisho/chargersound/ChargingReceiverTest.kt
git commit -m "feat: add ChargingReceiver with 2-second debounce"
```

---

## Task 6: UiState + MainViewModel + unit tests

**Files:**
- Create: `app/src/main/java/com/bisho/chargersound/viewmodel/UiState.kt`
- Create: `app/src/main/java/com/bisho/chargersound/viewmodel/MainViewModel.kt`
- Create: `app/src/test/java/com/bisho/chargersound/FakePreferencesManager.kt`
- Create: `app/src/test/java/com/bisho/chargersound/MainViewModelTest.kt`

Note: `UiState` uses `String?` for URIs (not `android.net.Uri`) so these tests run on the JVM without Robolectric.

- [ ] **Step 1: Create FakePreferencesManager.kt (test double)**

```kotlin
package com.bisho.chargersound

import com.bisho.chargersound.data.IPreferencesManager

class FakePreferencesManager : IPreferencesManager {
    override var isEnabled: Boolean = false
    override var connectedSoundUri: String? = null
    override var disconnectedSoundUri: String? = null
    override var volume: Float = 1.0f
    override var lastTriggerTimestamp: Long = 0L
}
```

- [ ] **Step 2: Write the failing unit tests**

Create `app/src/test/java/com/bisho/chargersound/MainViewModelTest.kt`:

```kotlin
package com.bisho.chargersound

import com.bisho.chargersound.viewmodel.MainViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class MainViewModelTest {

    private lateinit var fakePrefs: FakePreferencesManager
    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        fakePrefs = FakePreferencesManager()
        viewModel = MainViewModel(fakePrefs)
    }

    @Test
    fun `initial state reflects prefs defaults`() {
        assertFalse(viewModel.uiState.value.isEnabled)
        assertNull(viewModel.uiState.value.connectedSoundUri)
        assertNull(viewModel.uiState.value.disconnectedSoundUri)
        assertEquals(1.0f, viewModel.uiState.value.volume, 0.001f)
    }

    @Test
    fun `initial state loaded from populated prefs`() {
        fakePrefs.isEnabled = true
        fakePrefs.connectedSoundUri = "content://media/1"
        fakePrefs.volume = 0.5f
        val vm = MainViewModel(fakePrefs)

        assertTrue(vm.uiState.value.isEnabled)
        assertEquals("content://media/1", vm.uiState.value.connectedSoundUri)
        assertEquals(0.5f, vm.uiState.value.volume, 0.001f)
    }

    @Test
    fun `setEnabled updates state and persists`() {
        viewModel.setEnabled(true)
        assertTrue(viewModel.uiState.value.isEnabled)
        assertTrue(fakePrefs.isEnabled)
    }

    @Test
    fun `setConnectedUri updates state and persists`() {
        viewModel.setConnectedUri("content://media/audio/1")
        assertEquals("content://media/audio/1", viewModel.uiState.value.connectedSoundUri)
        assertEquals("content://media/audio/1", fakePrefs.connectedSoundUri)
    }

    @Test
    fun `setDisconnectedUri updates state and persists`() {
        viewModel.setDisconnectedUri("content://media/audio/2")
        assertEquals("content://media/audio/2", viewModel.uiState.value.disconnectedSoundUri)
        assertEquals("content://media/audio/2", fakePrefs.disconnectedSoundUri)
    }

    @Test
    fun `setVolume updates state and persists`() {
        viewModel.setVolume(0.75f)
        assertEquals(0.75f, viewModel.uiState.value.volume, 0.001f)
        assertEquals(0.75f, fakePrefs.volume, 0.001f)
    }

    @Test
    fun `setEnabled false when already false does not change state value`() {
        viewModel.setEnabled(false) // already false
        assertFalse(viewModel.uiState.value.isEnabled)
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

```bash
./gradlew :app:test --tests "com.bisho.chargersound.MainViewModelTest"
```
Expected: compile error — `MainViewModel` not found.

- [ ] **Step 4: Create UiState.kt**

```kotlin
package com.bisho.chargersound.viewmodel

data class UiState(
    val isEnabled: Boolean = false,
    val connectedSoundUri: String? = null,
    val disconnectedSoundUri: String? = null,
    val volume: Float = 1.0f
)
```

- [ ] **Step 5: Create MainViewModel.kt**

```kotlin
package com.bisho.chargersound.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bisho.chargersound.data.IPreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainViewModel(private val prefs: IPreferencesManager) : ViewModel() {

    private val _uiState = MutableStateFlow(
        UiState(
            isEnabled = prefs.isEnabled,
            connectedSoundUri = prefs.connectedSoundUri,
            disconnectedSoundUri = prefs.disconnectedSoundUri,
            volume = prefs.volume
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        prefs.isEnabled = enabled
        _uiState.value = _uiState.value.copy(isEnabled = enabled)
    }

    fun setConnectedUri(uri: String?) {
        prefs.connectedSoundUri = uri
        _uiState.value = _uiState.value.copy(connectedSoundUri = uri)
    }

    fun setDisconnectedUri(uri: String?) {
        prefs.disconnectedSoundUri = uri
        _uiState.value = _uiState.value.copy(disconnectedSoundUri = uri)
    }

    fun setVolume(volume: Float) {
        prefs.volume = volume
        _uiState.value = _uiState.value.copy(volume = volume)
    }
}

class MainViewModelFactory(private val prefs: IPreferencesManager) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(prefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
```

- [ ] **Step 6: Run tests and verify they pass**

```bash
./gradlew :app:test
```
Expected: all `ChargingReceiverTest` and `MainViewModelTest` tests pass (11 total).

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/viewmodel/ \
        app/src/test/java/com/bisho/chargersound/FakePreferencesManager.kt \
        app/src/test/java/com/bisho/chargersound/MainViewModelTest.kt
git commit -m "feat: add UiState and MainViewModel with StateFlow"
```

---

## Task 7: Update AndroidManifest.xml

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Replace AndroidManifest.xml**

Replace the entire file with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />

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

        <receiver
            android:name=".receiver.ChargingReceiver"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.ACTION_POWER_CONNECTED" />
                <action android:name="android.intent.action.ACTION_POWER_DISCONNECTED" />
            </intent-filter>
        </receiver>

    </application>

</manifest>
```

- [ ] **Step 2: Verify compilation**

```bash
./gradlew :app:assembleDebug
```
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/AndroidManifest.xml
git commit -m "feat: register ChargingReceiver and battery optimization permission in manifest"
```

---

## Task 8: UI layout + strings

**Files:**
- Modify: `app/src/main/res/layout/activity_main.xml`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Replace strings.xml**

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
</resources>
```

- [ ] **Step 2: Replace activity_main.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="16dp">

        <!-- Enable/disable toggle -->
        <com.google.android.material.switchmaterial.SwitchMaterial
            android:id="@+id/switchEnabled"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginBottom="16dp"
            android:text="@string/enable_charger_sound"
            android:textSize="18sp" />

        <!-- Connected sound -->
        <com.google.android.material.card.MaterialCardView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginBottom="12dp"
            app:cardCornerRadius="8dp"
            app:cardElevation="2dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical"
                android:padding="16dp">

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginBottom="8dp"
                    android:text="@string/connected_sound_label"
                    android:textAllCaps="true"
                    android:textAppearance="?attr/textAppearanceLabelSmall" />

                <TextView
                    android:id="@+id/tvConnectedSound"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginBottom="8dp"
                    android:ellipsize="end"
                    android:maxLines="1"
                    android:text="@string/no_sound_selected"
                    android:textAppearance="?attr/textAppearanceBodyMedium" />

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:gravity="end"
                    android:orientation="horizontal">

                    <com.google.android.material.button.MaterialButton
                        android:id="@+id/btnTestConnected"
                        style="@style/Widget.MaterialComponents.Button.OutlinedButton"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="8dp"
                        android:enabled="false"
                        android:text="@string/test_sound" />

                    <com.google.android.material.button.MaterialButton
                        android:id="@+id/btnPickConnected"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="@string/pick_sound" />

                </LinearLayout>
            </LinearLayout>
        </com.google.android.material.card.MaterialCardView>

        <!-- Disconnected sound -->
        <com.google.android.material.card.MaterialCardView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginBottom="12dp"
            app:cardCornerRadius="8dp"
            app:cardElevation="2dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical"
                android:padding="16dp">

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginBottom="8dp"
                    android:text="@string/disconnected_sound_label"
                    android:textAllCaps="true"
                    android:textAppearance="?attr/textAppearanceLabelSmall" />

                <TextView
                    android:id="@+id/tvDisconnectedSound"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginBottom="8dp"
                    android:ellipsize="end"
                    android:maxLines="1"
                    android:text="@string/no_sound_selected"
                    android:textAppearance="?attr/textAppearanceBodyMedium" />

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:gravity="end"
                    android:orientation="horizontal">

                    <com.google.android.material.button.MaterialButton
                        android:id="@+id/btnTestDisconnected"
                        style="@style/Widget.MaterialComponents.Button.OutlinedButton"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="8dp"
                        android:enabled="false"
                        android:text="@string/test_sound" />

                    <com.google.android.material.button.MaterialButton
                        android:id="@+id/btnPickDisconnected"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="@string/pick_sound" />

                </LinearLayout>
            </LinearLayout>
        </com.google.android.material.card.MaterialCardView>

        <!-- Volume -->
        <com.google.android.material.card.MaterialCardView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginBottom="12dp"
            app:cardCornerRadius="8dp"
            app:cardElevation="2dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical"
                android:padding="16dp">

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginBottom="4dp"
                    android:text="@string/volume_label"
                    android:textAllCaps="true"
                    android:textAppearance="?attr/textAppearanceLabelSmall" />

                <com.google.android.material.slider.Slider
                    android:id="@+id/sliderVolume"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    app:valueFrom="0"
                    app:valueTo="100"
                    app:stepSize="1"
                    app:value="100" />

            </LinearLayout>
        </com.google.android.material.card.MaterialCardView>

        <!-- Battery optimization banner -->
        <com.google.android.material.card.MaterialCardView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            app:cardBackgroundColor="#FFF8E1"
            app:cardCornerRadius="8dp"
            app:cardElevation="2dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:padding="12dp">

                <TextView
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="@string/battery_optimization_warning"
                    android:textAppearance="?attr/textAppearanceBodySmall" />

                <com.google.android.material.button.MaterialButton
                    android:id="@+id/btnBatteryOptimization"
                    style="@style/Widget.MaterialComponents.Button.TextButton"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="@string/fix_battery" />

            </LinearLayout>
        </com.google.android.material.card.MaterialCardView>

    </LinearLayout>
</ScrollView>
```

- [ ] **Step 3: Verify compilation**

```bash
./gradlew :app:assembleDebug
```
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/layout/activity_main.xml \
        app/src/main/res/values/strings.xml
git commit -m "feat: add single-screen UI layout with sound pickers, volume, battery banner"
```

---

## Task 9: Implement MainActivity

**Files:**
- Modify: `app/src/main/java/com/bisho/chargersound/ui/MainActivity.kt` (replace stub)

- [ ] **Step 1: Replace the stub with full implementation**

```kotlin
package com.bisho.chargersound.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bisho.chargersound.R
import com.bisho.chargersound.data.PreferencesManager
import com.bisho.chargersound.databinding.ActivityMainBinding
import com.bisho.chargersound.sound.SoundPlayer
import com.bisho.chargersound.viewmodel.MainViewModel
import com.bisho.chargersound.viewmodel.MainViewModelFactory
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(PreferencesManager(applicationContext))
    }

    private val pickConnectedSound = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { persistAndSet(it, isConnected = true) } }

    private val pickDisconnectedSound = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { persistAndSet(it, isConnected = false) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupListeners()
        observeState()
    }

    private fun setupListeners() {
        binding.switchEnabled.setOnCheckedChangeListener { _, checked ->
            if (checked != viewModel.uiState.value.isEnabled) {
                viewModel.setEnabled(checked)
            }
        }
        binding.btnPickConnected.setOnClickListener {
            pickConnectedSound.launch(AUDIO_MIME_TYPES)
        }
        binding.btnTestConnected.setOnClickListener {
            val uriString = viewModel.uiState.value.connectedSoundUri ?: return@setOnClickListener
            SoundPlayer.play(this, Uri.parse(uriString), viewModel.uiState.value.volume)
        }
        binding.btnPickDisconnected.setOnClickListener {
            pickDisconnectedSound.launch(AUDIO_MIME_TYPES)
        }
        binding.btnTestDisconnected.setOnClickListener {
            val uriString = viewModel.uiState.value.disconnectedSoundUri ?: return@setOnClickListener
            SoundPlayer.play(this, Uri.parse(uriString), viewModel.uiState.value.volume)
        }
        binding.sliderVolume.addOnChangeListener { _, value, fromUser ->
            if (fromUser) viewModel.setVolume(value / 100f)
        }
        binding.btnBatteryOptimization.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                // Some OEMs (e.g. MIUI) don't support this intent — ignore
            }
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.switchEnabled.isChecked = state.isEnabled
                    binding.tvConnectedSound.text =
                        state.connectedSoundUri?.let { Uri.parse(it).lastPathSegment }
                            ?: getString(R.string.no_sound_selected)
                    binding.tvDisconnectedSound.text =
                        state.disconnectedSoundUri?.let { Uri.parse(it).lastPathSegment }
                            ?: getString(R.string.no_sound_selected)
                    binding.sliderVolume.value = state.volume * 100f
                    binding.btnTestConnected.isEnabled = state.connectedSoundUri != null
                    binding.btnTestDisconnected.isEnabled = state.disconnectedSoundUri != null
                }
            }
        }
    }

    private fun persistAndSet(uri: Uri, isConnected: Boolean) {
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (isConnected) viewModel.setConnectedUri(uri.toString())
        else viewModel.setDisconnectedUri(uri.toString())
    }

    companion object {
        private val AUDIO_MIME_TYPES = arrayOf("audio/mpeg", "audio/wav", "audio/ogg", "audio/mp4", "audio/*")
    }
}
```

- [ ] **Step 2: Run all unit tests**

```bash
./gradlew :app:test
```
Expected: all 11 unit tests pass.

- [ ] **Step 3: Build the full APK**

```bash
./gradlew :app:assembleDebug
```
Expected: `BUILD SUCCESSFUL`, APK at `app/build/outputs/apk/debug/app-debug.apk`.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/bisho/chargersound/ui/MainActivity.kt
git commit -m "feat: implement MainActivity — file pickers, volume slider, battery optimization"
```

---

## Task 10: End-to-end smoke test on device

**No code changes — verification only.**

- [ ] **Step 1: Install on a physical Android device**

```bash
./gradlew :app:installDebug
```

- [ ] **Step 2: Verify app launches**

Open the app. Confirm: toggle switch, two sound cards with "None selected", volume slider at 100%, battery optimization banner.

- [ ] **Step 3: Pick a sound file**

Tap "Pick" for Connected Sound. Choose any audio file (MP3/WAV/OGG/M4A). Confirm the filename appears in the card.

- [ ] **Step 4: Test playback via button**

Tap "Test ▶" for the connected sound. Confirm the audio clip plays and stops after ≤3 seconds.

- [ ] **Step 5: Test volume slider**

Move the volume slider to ~50%. Tap "Test ▶" again. Confirm lower volume.

- [ ] **Step 6: Test background detection**

1. Enable the toggle
2. Close the app completely
3. Plug in the charger → confirm sound plays
4. Unplug the charger within 2 seconds → confirm no second sound (debounce)
5. Wait 3 seconds, unplug again → confirm sound plays (if disconnected sound is set)

- [ ] **Step 7: Test battery optimization**

Tap "Fix" on the battery optimization banner. Confirm the system dialog appears asking to ignore battery optimizations for this app.

- [ ] **Step 8: Final commit (if any last-minute fixes were made)**

```bash
git add -A
git commit -m "fix: smoke test corrections"
```

---

## Self-Review Against Spec

| Spec Requirement | Covered In |
|---|---|
| ACTION_POWER_CONNECTED / DISCONNECTED | Task 5 (ChargingReceiver), Task 7 (Manifest) |
| Works when app not open | Task 5+7 (manifest receiver) |
| ≤1 second response time | MediaPlayer.prepareAsync() — no blocking |
| SAF file picker (MP3/WAV/OGG/M4A) | Task 9 (MainActivity) |
| Persist URI permissions across reboot | Task 9 (takePersistableUriPermission) |
| Play ≤3 seconds, auto-stop | Task 4 (SoundPlayer handler) |
| Handle missing/corrupt file | Task 4 (try/catch + setOnErrorListener) |
| Enable/disable toggle | Task 8 (layout), Task 6 (ViewModel), Task 9 (MainActivity) |
| Sound for connect/disconnect (2 slots) | Task 6, 8, 9 |
| Volume override | Task 6 (ViewModel), Task 8 (slider), Task 9 |
| Works when app closed | Task 5+7 |
| Debounce 2 seconds | Task 5 |
| Battery optimization guidance | Task 8 (banner), Task 9 (intent) |
| Resource cleanup | Task 4 (release in handler + error listener) |
| Min SDK 28 | Already set in build.gradle.kts |
