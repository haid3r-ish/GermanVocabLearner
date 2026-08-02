package com.example.germantts

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class PlaybackService : Service(), TextToSpeech.OnInitListener {

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false
    
    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var currentWordJob: Job? = null
    private var currentIndex = 0
    private var isSlowMo = false

    private lateinit var repository: DatasetRepository
    private lateinit var prefsManager: PrefsManager
    private lateinit var settingsRepo: SettingsRepository
    private var appSettings = AppSettings()
    private var currentDatasetItems: List<VocabItem> = emptyList()
    private var currentDatasetFilename: String = ""
    
    private var loopCount = 0
    private var randomizedIndices = mutableListOf<Int>()
    
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    companion object {
        const val CHANNEL_ID = "PlaybackServiceChannel"
        const val NOTIFICATION_ID = 1
        const val ACTION_PLAY = "com.example.germantts.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.germantts.ACTION_PAUSE"
        const val ACTION_REPLAY = "com.example.germantts.ACTION_REPLAY"
        const val ACTION_REPLAY_SLOW = "com.example.germantts.ACTION_REPLAY_SLOW"
    }

    inner class LocalBinder : Binder() {
        fun getService(): PlaybackService = this@PlaybackService
    }

    override fun onCreate() {
        super.onCreate()
        repository = DatasetRepository(this)
        prefsManager = PrefsManager(this)
        settingsRepo = SettingsRepository(this)
        
        repository.initializeDefaultDatasetIfNeeded(prefsManager)
        appSettings = settingsRepo.getSettings()
        loadSelectedDataset()

        createNotificationChannel()
        tts = TextToSpeech(this, this)
        
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GermanTTS::PlaybackWakeLock")

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                        focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT ||
                        focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK
                    ) {
                        pausePlayback()
                    }
                }
                .build()
        }
    }

    fun checkAndReloadDatasetIfNeeded() {
        val selected = prefsManager.selectedDataset ?: "default.json"
        
        // Reload settings (order, pause, etc) just in case they changed
        val oldOrder = appSettings.playbackOrder
        appSettings = settingsRepo.getSettings()
        if (appSettings.playbackOrder != oldOrder) {
            prepareIndices(forceFirst = false)
        }
        
        // Check if dataset changed
        if (selected != currentDatasetFilename) {
            reloadDataset()
        }
    }

    fun reloadDataset() {
        appSettings = settingsRepo.getSettings()
        loadSelectedDataset()
        pausePlayback()
        currentIndex = 0
        loopCount = 0
        
        // Force state update so UI catches the new dataset's first item immediately
        val actualIndex = randomizedIndices.getOrNull(0) ?: 0
        val item = currentDatasetItems.getOrNull(actualIndex)
        _playbackState.update { it.copy(currentItem = item) }
    }

    private fun loadSelectedDataset() {
        val selected = prefsManager.selectedDataset ?: "default.json"
        currentDatasetFilename = selected
        currentDatasetItems = repository.readDataset(selected)
        if (currentDatasetItems.isEmpty()) {
            currentDatasetItems = listOf(VocabItem("Keine Daten", "No data"))
        }
        prepareIndices()
    }

    private fun prepareIndices(forceFirst: Boolean = false) {
        randomizedIndices.clear()
        if (currentDatasetItems.isNotEmpty()) {
            if (appSettings.playbackOrder == PlaybackOrder.RANDOM) {
                if (forceFirst && currentDatasetItems.size > 1) {
                    val rest = (1 until currentDatasetItems.size).toMutableList()
                    rest.shuffle()
                    randomizedIndices.add(0)
                    randomizedIndices.addAll(rest)
                } else {
                    val all = currentDatasetItems.indices.toMutableList()
                    all.shuffle()
                    randomizedIndices.addAll(all)
                }
            } else {
                randomizedIndices.addAll(currentDatasetItems.indices)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> startPlayback()
            ACTION_PAUSE -> pausePlayback()
            ACTION_REPLAY -> replay(slow = false)
            ACTION_REPLAY_SLOW -> replay(slow = true)
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsInitialized = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {}
                override fun onError(utteranceId: String?) {}
            })
        } else {
            Log.e("PlaybackService", "TTS Initialization failed")
        }
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Playback Service Channel",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun getNotification(content: String): Notification {
        val isPlaying = _playbackState.value.isPlaying
        
        val playPauseIntent = if (isPlaying) {
            PendingIntent.getService(this, 0, Intent(this, PlaybackService::class.java).setAction(ACTION_PAUSE), PendingIntent.FLAG_IMMUTABLE)
        } else {
            PendingIntent.getService(this, 0, Intent(this, PlaybackService::class.java).setAction(ACTION_PLAY), PendingIntent.FLAG_IMMUTABLE)
        }
        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseTitle = if (isPlaying) "Pause" else "Play"
        val replayPendingIntent = PendingIntent.getService(
            this, 1, Intent(this, PlaybackService::class.java).setAction(ACTION_REPLAY), PendingIntent.FLAG_IMMUTABLE
        )
        val slowPendingIntent = PendingIntent.getService(
            this, 2, Intent(this, PlaybackService::class.java).setAction(ACTION_REPLAY_SLOW), PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("German TTS Playback")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(android.R.drawable.ic_media_previous, "Replay", replayPendingIntent)
            .addAction(android.R.drawable.ic_media_play, "Slow", slowPendingIntent) // Using play icon as placeholder for slow
            .addAction(playPauseIcon, playPauseTitle, playPauseIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .build()
    }

    val currentDataset: List<VocabItem>
        get() = currentDatasetItems

    fun startPlayback() {
        if (!isTtsInitialized || _playbackState.value.isPlaying) return
        
        // Request Audio Focus
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { request ->
                val res = audioManager.requestAudioFocus(request)
                if (res != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
            }
        } else {
            @Suppress("DEPRECATION")
            val res = audioManager.requestAudioFocus(
                { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS || 
                        focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                        pausePlayback()
                    }
                },
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
            if (res != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        }

        // Acquire WakeLock
        if (wakeLock?.isHeld == false) {
            wakeLock?.acquire()
        }

        appSettings = settingsRepo.getSettings() // Refresh settings on start
        
        startForeground(NOTIFICATION_ID, getNotification("Starting playback..."))
        _playbackState.update { it.copy(isPlaying = true) }

        if (currentIndex >= currentDatasetItems.size) {
            currentIndex = 0
            loopCount = 0
        }
        playCurrentWord()
    }

    fun startOver() {
        currentIndex = 0
        loopCount = 0
        prepareIndices(forceFirst = true)
        if (_playbackState.value.isPlaying) {
            playCurrentWord()
        } else {
            startPlayback()
        }
    }

    fun nextWord() {
        if (currentIndex < currentDatasetItems.size - 1) {
            currentIndex++
            if (_playbackState.value.isPlaying) {
                playCurrentWord()
            } else {
                val idx = randomizedIndices.getOrNull(currentIndex) ?: 0
                _playbackState.update { it.copy(currentItem = currentDatasetItems[idx]) }
            }
        }
    }

    fun previousWord() {
        if (currentIndex > 0) {
            currentIndex--
            if (_playbackState.value.isPlaying) {
                playCurrentWord()
            } else {
                val idx = randomizedIndices.getOrNull(currentIndex) ?: 0
                _playbackState.update { it.copy(currentItem = currentDatasetItems[idx]) }
            }
        }
    }

    fun skipTo(index: Int) {
        if (index in currentDatasetItems.indices) {
            // Un-map the selected absolute index to its position in the random sequence if needed, 
            // but for UI jumping it usually means "I tapped word X in the list".
            // Since the sidebar shows the sequential list, we need to find where index is in randomizedIndices.
            val pos = randomizedIndices.indexOf(index)
            if (pos != -1) {
                currentIndex = pos
                if (_playbackState.value.isPlaying) {
                    playCurrentWord()
                } else {
                    _playbackState.update { it.copy(currentItem = currentDatasetItems[index]) }
                }
            }
        }
    }

    fun replay(slow: Boolean) {
        isSlowMo = slow
        if (!_playbackState.value.isPlaying) {
            startPlayback()
        } else {
            playCurrentWord()
        }
    }

    private fun playCurrentWord() {
        currentWordJob?.cancel() // Cancel any ongoing delays or TTS waits
        tts?.stop() // Stop any currently speaking TTS
        
        currentWordJob = serviceScope.launch {
            if (currentIndex >= currentDatasetItems.size) {
                loopCount++
                val isDone = when (appSettings.repeatMode) {
                    RepeatMode.ONCE -> true
                    RepeatMode.COUNT -> loopCount >= appSettings.repeatCount
                    RepeatMode.INFINITE -> false
                }
                
                if (isDone) {
                    stopServiceComplete()
                    return@launch
                } else {
                    currentIndex = 0
                    if (appSettings.playbackOrder == PlaybackOrder.RANDOM) {
                        randomizedIndices.shuffle()
                    }
                }
            }

            val actualIndex = randomizedIndices.getOrNull(currentIndex) ?: 0
            val item = currentDatasetItems[actualIndex]
            
            _playbackState.update { it.copy(currentItem = item) }
            
            val statusText = if (isSlowMo) "Speaking (Slow): ${item.german}" else "Speaking: ${item.german}"
            updateNotification(statusText)

            val isDeEn = appSettings.playbackDirection == PlaybackDirection.DE_EN

            if (isDeEn) {
                // Speak German if enabled
                if (appSettings.showGerman) {
                    tts?.setSpeechRate(if (isSlowMo) 0.3f else 1.0f)
                    speakAndWait(item.german, Locale.GERMAN)
                    delay(appSettings.pauseAfterFirstMs)
                }

                // Speak English if enabled
                if (appSettings.showEnglish) {
                    tts?.setSpeechRate(1.0f)
                    speakAndWait(item.meaning, Locale.ENGLISH)
                    delay(appSettings.pauseAfterSecondMs)
                }
            } else {
                // Speak English if enabled
                if (appSettings.showEnglish) {
                    tts?.setSpeechRate(1.0f)
                    speakAndWait(item.meaning, Locale.ENGLISH)
                    delay(appSettings.pauseAfterFirstMs)
                }

                // Speak German if enabled
                if (appSettings.showGerman) {
                    tts?.setSpeechRate(if (isSlowMo) 0.3f else 1.0f)
                    speakAndWait(item.german, Locale.GERMAN)
                    delay(appSettings.pauseAfterSecondMs)
                }
            }
            
            // Reset slow mo flag for the next word
            isSlowMo = false

            // Move to next word
            currentIndex++
            playCurrentWord()
        }
    }

    private suspend fun speakAndWait(text: String, locale: Locale) = suspendCoroutine<Unit> { continuation ->
        tts?.language = locale
        val utteranceId = text.hashCode().toString()
        
        val listener = object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) {
                if (id == utteranceId) {
                    tts?.setOnUtteranceProgressListener(null)
                    continuation.resume(Unit)
                }
            }
            override fun onError(id: String?) {
                if (id == utteranceId) {
                    tts?.setOnUtteranceProgressListener(null)
                    continuation.resume(Unit)
                }
            }
        }
        tts?.setOnUtteranceProgressListener(listener)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun updateNotification(content: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, getNotification(content))
    }

    private fun releaseResources() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    fun pausePlayback() {
        currentWordJob?.cancel()
        tts?.stop()
        releaseResources()
        _playbackState.update { it.copy(isPlaying = false) }
        updateNotification("Paused")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_DETACH)
        } else {
            stopForeground(false)
        }
    }

    private fun stopServiceComplete() {
        currentWordJob?.cancel()
        tts?.stop()
        releaseResources()
        _playbackState.update { it.copy(isPlaying = false, currentItem = null) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        currentWordJob?.cancel()
        serviceScope.cancel()
        tts?.stop()
        tts?.shutdown()
        releaseResources()
    }
}
