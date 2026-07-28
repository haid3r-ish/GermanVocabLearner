package com.example.germantts

import android.content.Context
import android.content.SharedPreferences

enum class PlaybackOrder { SEQUENTIAL, RANDOM }
enum class RepeatMode { INFINITE, ONCE, COUNT }

data class AppSettings(
    val playbackOrder: PlaybackOrder = PlaybackOrder.SEQUENTIAL,
    val pauseAfterGermanMs: Long = 1000L,
    val pauseAfterEnglishMs: Long = 2000L,
    val repeatMode: RepeatMode = RepeatMode.INFINITE,
    val repeatCount: Int = 1,
    val showGerman: Boolean = true,
    val showEnglish: Boolean = true,
    val showPronunciation: Boolean = true,
    val testMode: Boolean = true
)

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("GermanTTSSettings", Context.MODE_PRIVATE)

    fun getSettings(): AppSettings {
        return AppSettings(
            playbackOrder = PlaybackOrder.valueOf(prefs.getString("playbackOrder", PlaybackOrder.SEQUENTIAL.name) ?: PlaybackOrder.SEQUENTIAL.name),
            pauseAfterGermanMs = prefs.getLong("pauseAfterGermanMs", 1000L),
            pauseAfterEnglishMs = prefs.getLong("pauseAfterEnglishMs", 2000L),
            repeatMode = RepeatMode.valueOf(prefs.getString("repeatMode", RepeatMode.INFINITE.name) ?: RepeatMode.INFINITE.name),
            repeatCount = prefs.getInt("repeatCount", 1),
            showGerman = prefs.getBoolean("showGerman", true),
            showEnglish = prefs.getBoolean("showEnglish", true),
            showPronunciation = prefs.getBoolean("showPronunciation", true),
            testMode = prefs.getBoolean("testMode", true)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().apply {
            putString("playbackOrder", settings.playbackOrder.name)
            putLong("pauseAfterGermanMs", settings.pauseAfterGermanMs)
            putLong("pauseAfterEnglishMs", settings.pauseAfterEnglishMs)
            putString("repeatMode", settings.repeatMode.name)
            putInt("repeatCount", settings.repeatCount)
            putBoolean("showGerman", settings.showGerman)
            putBoolean("showEnglish", settings.showEnglish)
            putBoolean("showPronunciation", settings.showPronunciation)
            putBoolean("testMode", settings.testMode)
        }.apply()
    }
}
