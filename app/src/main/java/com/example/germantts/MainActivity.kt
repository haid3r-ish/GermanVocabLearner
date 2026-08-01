package com.example.germantts

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.germantts.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    
    private var playbackService: PlaybackService? = null
    private var isBound = false
    private lateinit var appSettings: AppSettings

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            val binder = service as PlaybackService.LocalBinder
            playbackService = binder.getService()
            isBound = true
            
            appSettings = SettingsRepository(this@MainActivity).getSettings()
            playbackService?.checkAndReloadDatasetIfNeeded()
            
            setupSidebar()
            
            // Collect state
            lifecycleScope.launch {
                playbackService?.playbackState?.collect { state ->
                    updateUI(state)
                }
            }
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            isBound = false
            playbackService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        checkPermissions()

        binding.btnMenu.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.btnPlayPause.setOnClickListener {
            if (isBound) {
                if (playbackService?.playbackState?.value?.isPlaying == true) {
                    playbackService?. pausePlayback()
                } else {
                    val intent = Intent(this, PlaybackService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(intent)
                    } else {
                        startService(intent)
                    }
                    playbackService?.startPlayback()
                }
            }
        }

        binding.btnPrevious.setOnClickListener {
            if (isBound) {
                playbackService?.previousWord()
            }
        }

        binding.btnNext.setOnClickListener {
            if (isBound) {
                playbackService?.nextWord()
            }
        }

        binding.btnRepeat.setOnClickListener {
            if (isBound) {
                playbackService?.replay(false)
            }
        }

        binding.btnSlow.setOnClickListener {
            if (isBound) {
                playbackService?.replay(true)
            }
        }

        binding.btnStartOver.setOnClickListener {
            if (isBound) {
                playbackService?.startOver()
            }
        }
    }

    private fun setupSidebar() {
        val prefs = PrefsManager(this)
        val currentFile = prefs.selectedDataset ?: "default.json"
        val tvDataset = binding.drawerLayout.findViewById<android.widget.TextView>(R.id.tvDatasetName)
        tvDataset?.text = "Dataset: $currentFile\n(Tap to change)"
        
        tvDataset?.setOnClickListener {
            startActivity(Intent(this, DatasetPickerActivity::class.java))
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }

        playbackService?.let { service ->
            binding.rvWordList.layoutManager = LinearLayoutManager(this)
            binding.rvWordList.adapter = WordListAdapter(service.currentDataset) { index ->
                service.skipTo(index)
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        appSettings = SettingsRepository(this).getSettings()
        if (isBound) {
            playbackService?.checkAndReloadDatasetIfNeeded()
            setupSidebar()
            playbackService?.playbackState?.value?.let { updateUI(it) }
        }
    }

    override fun onStart() {
        super.onStart()
        Intent(this, PlaybackService::class.java).also { intent ->
            bindService(intent, connection, Context.BIND_AUTO_CREATE)
        }
    }

    override fun onStop() {
        super.onStop()
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
    }
    
    private fun updateUI(state: PlaybackState) {
        if (!::appSettings.isInitialized) {
            appSettings = SettingsRepository(this).getSettings()
        }
        
        if (state.currentItem != null) {
            val hideGerman = !appSettings.showGerman && appSettings.testMode
            binding.tvGermanWord.text = if (hideGerman) "???" else state.currentItem.german
            
            val hideEnglish = !appSettings.showEnglish && appSettings.testMode
            binding.tvMeaning.text = if (hideEnglish) "???" else state.currentItem.meaning
            
            val pronun = state.currentItem.pronunciation
            if (pronun.isNullOrEmpty()) {
                binding.tvPronunciation.visibility = android.view.View.GONE
                binding.tvPronunciation.text = ""
            } else {
                binding.tvPronunciation.visibility = android.view.View.VISIBLE
                val hidePronun = !appSettings.showPronunciation && appSettings.testMode
                binding.tvPronunciation.text = if (hidePronun) "???" else pronun
            }
        } else {
            binding.tvGermanWord.text = "Ready"
            binding.tvMeaning.text = ""
            binding.tvPronunciation.text = ""
            binding.tvPronunciation.visibility = android.view.View.GONE
        }
        
        if (state.isPlaying) {
            binding.btnPlayPause.setImageResource(android.R.drawable.ic_media_pause)
        } else {
            binding.btnPlayPause.setImageResource(android.R.drawable.ic_media_play)
        }
        
        binding.btnRepeat.isEnabled = state.isPlaying
        binding.btnSlow.isEnabled = state.isPlaying
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
}
