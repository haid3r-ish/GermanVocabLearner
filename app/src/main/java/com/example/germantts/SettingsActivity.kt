package com.example.germantts

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.germantts.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        settingsRepository = SettingsRepository(this)
        
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.rgRepeat.setOnCheckedChangeListener { _, checkedId ->
            binding.tilRepeatCount.visibility = if (checkedId == R.id.rbCount) View.VISIBLE else View.GONE
        }

        loadSettings()

        binding.btnSave.setOnClickListener {
            saveSettings()
        }
    }

    private fun loadSettings() {
        val settings = settingsRepository.getSettings()

        when (settings.playbackOrder) {
            PlaybackOrder.SEQUENTIAL -> binding.rbSequential.isChecked = true
            PlaybackOrder.RANDOM -> binding.rbRandom.isChecked = true
        }

        binding.etPauseGerman.setText(settings.pauseAfterGermanMs.toString())
        binding.etPauseEnglish.setText(settings.pauseAfterEnglishMs.toString())

        when (settings.repeatMode) {
            RepeatMode.INFINITE -> binding.rbInfinite.isChecked = true
            RepeatMode.ONCE -> binding.rbOnce.isChecked = true
            RepeatMode.COUNT -> {
                binding.rbCount.isChecked = true
                binding.tilRepeatCount.visibility = View.VISIBLE
            }
        }

        if (settings.repeatMode != RepeatMode.COUNT) {
            binding.tilRepeatCount.visibility = View.GONE
        }

        binding.etRepeatCount.setText(settings.repeatCount.toString())
        binding.cbShowGerman.isChecked = settings.showGerman
        binding.cbShowEnglish.isChecked = settings.showEnglish
        binding.cbShowPronunciation.isChecked = settings.showPronunciation
        binding.cbTestMode.isChecked = settings.testMode
        
        binding.cbShowGerman.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked && !binding.cbShowEnglish.isChecked) {
                binding.cbShowEnglish.isChecked = true
            }
        }
        
        binding.cbShowEnglish.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked && !binding.cbShowGerman.isChecked) {
                binding.cbShowGerman.isChecked = true
            }
        }
    }

    private fun saveSettings() {
        val order = if (binding.rbRandom.isChecked) PlaybackOrder.RANDOM else PlaybackOrder.SEQUENTIAL
        val pauseGer = binding.etPauseGerman.text.toString().toLongOrNull() ?: 1000L
        val pauseEng = binding.etPauseEnglish.text.toString().toLongOrNull() ?: 2000L
        
        val repeatMode = when {
            binding.rbOnce.isChecked -> RepeatMode.ONCE
            binding.rbCount.isChecked -> RepeatMode.COUNT
            else -> RepeatMode.INFINITE
        }
        
        val repeatCount = binding.etRepeatCount.text.toString().toIntOrNull() ?: 1

        val settings = AppSettings(
            playbackOrder = order,
            pauseAfterGermanMs = pauseGer,
            pauseAfterEnglishMs = pauseEng,
            repeatMode = repeatMode,
            repeatCount = repeatCount,
            showGerman = binding.cbShowGerman.isChecked,
            showEnglish = binding.cbShowEnglish.isChecked,
            showPronunciation = binding.cbShowPronunciation.isChecked,
            testMode = binding.cbTestMode.isChecked
        )

        settingsRepository.saveSettings(settings)
        Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show()
        finish()
    }
}
