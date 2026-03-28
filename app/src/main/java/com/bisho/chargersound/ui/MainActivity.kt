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
import com.bisho.chargersound.service.ChargingMonitorService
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
        startForegroundService(Intent(this, ChargingMonitorService::class.java))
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
                    binding.sliderVolume.value = (state.volume * 100f).coerceIn(0f, 100f)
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
