package com.example.germantts

import android.content.Context
import android.content.SharedPreferences

enum class PlaybackOrder { SEQUENTIAL, RANDOM }
enum class RepeatMode { INFINITE, ONCE, COUNT }
enum class PlaybackDirection { DE_EN, EN_DE }

data class AppSettings(
    val playbackOrder: PlaybackOrder = PlaybackOrder.SEQUENTIAL,
    val pauseAfterFirstMs: Long = 1000L,
    val pauseAfterSecondMs: Long = 2000L,
    val repeatMode: RepeatMode = RepeatMode.INFINITE,
    val repeatCount: Int = 1,
    val showGerman: Boolean = true,
    val showEnglish: Boolean = true,
    val showPronunciation: Boolean = true,
    val testMode: Boolean = true,
    val touchMode: Boolean = false,
    val playbackDirection: PlaybackDirection = PlaybackDirection.DE_EN
)

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("GermanTTSSettings", Context.MODE_PRIVATE)

    fun getSettings(): AppSettings {
        return AppSettings(
            playbackOrder = PlaybackOrder.valueOf(prefs.getString("playbackOrder", PlaybackOrder.SEQUENTIAL.name) ?: PlaybackOrder.SEQUENTIAL.name),
            pauseAfterFirstMs = prefs.getLong("pauseAfterGermanMs", 1000L),
            pauseAfterSecondMs = prefs.getLong("pauseAfterEnglishMs", 2000L),
            repeatMode = RepeatMode.valueOf(prefs.getString("repeatMode", RepeatMode.INFINITE.name) ?: RepeatMode.INFINITE.name),
            repeatCount = prefs.getInt("repeatCount", 1),
            showGerman = prefs.getBoolean("showGerman", true),
            showEnglish = prefs.getBoolean("showEnglish", true),
            showPronunciation = prefs.getBoolean("showPronunciation", true),
            testMode = prefs.getBoolean("testMode", true),
            touchMode = prefs.getBoolean("touchMode", false),
            playbackDirection = PlaybackDirection.valueOf(prefs.getString("playbackDirection", PlaybackDirection.DE_EN.name) ?: PlaybackDirection.DE_EN.name)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().apply {
            putString("playbackOrder", settings.playbackOrder.name)
            putLong("pauseAfterGermanMs", settings.pauseAfterFirstMs)
            putLong("pauseAfterEnglishMs", settings.pauseAfterSecondMs)
            putString("repeatMode", settings.repeatMode.name)
            putInt("repeatCount", settings.repeatCount)
            putBoolean("showGerman", settings.showGerman)
            putBoolean("showEnglish", settings.showEnglish)
            putBoolean("showPronunciation", settings.showPronunciation)
            putBoolean("testMode", settings.testMode)
            putBoolean("touchMode", settings.touchMode)
            putString("playbackDirection", settings.playbackDirection.name)
        }.apply()
    }
    fun getAiPrompt(): String {
        return prefs.getString("aiPrompt", null) ?: DEFAULT_PROMPT
    }

    fun saveAiPrompt(prompt: String) {
        prefs.edit().putString("aiPrompt", prompt).apply()
    }

    companion object {
        const val DEFAULT_PROMPT = "" +
            "I am creating a vocabulary dataset for my language learning app. Please generate a list of German words/phrases based on the parameters specified at the end of this message.\n\n" +
            "You MUST output the result as a raw JSON array of objects. Do not include any markdown formatting, backticks, or conversational text. Just output the JSON array.\n\n" +
            "Each object must follow this exact schema:\n" +
            "[\n" +
            "  {\n" +
            "    \"german\": \"[The German word or phrase]\",\n" +
            "    \"meaning\": \"[The English translation]\",\n" +
            "    \"pronunciation\": \"[An intuitive phonetic spelling for an English speaker]\"\n" +
            "  }\n" +
            "]\n\n" +
            "Example:\n" +
            "[\n" +
            "  {\n" +
            "    \"german\": \"Apfel\",\n" +
            "    \"meaning\": \"apple\",\n" +
            "    \"pronunciation\": \"ahp-fel\"\n" +
            "  },\n" +
            "  {\n" +
            "    \"german\": \"Tschüss\",\n" +
            "    \"meaning\": \"bye\",\n" +
            "    \"pronunciation\": \"choos\"\n" +
            "  }\n" +
            "]\n\n" +
            "---\n" +
            "Please generate the dataset using these details:\n" +
            "Number of words/phrases = \n" +
            "Topic = "
    }
}
