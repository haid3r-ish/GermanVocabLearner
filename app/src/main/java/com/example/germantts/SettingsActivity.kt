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

        binding.btnEditPrompt.setOnClickListener {
            val currentPrompt = settingsRepository.getAiPrompt()
            val editText = android.widget.EditText(this)
            editText.setText(currentPrompt)
            editText.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            editText.gravity = android.view.Gravity.TOP
            editText.setLines(10)
            
            val margin = (16 * resources.displayMetrics.density).toInt()
            val container = android.widget.FrameLayout(this)
            val params = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(margin, margin, margin, margin)
            editText.layoutParams = params
            container.addView(editText)

            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Edit AI Prompt")
                .setView(container)
                .setPositiveButton("Save") { _, _ ->
                    settingsRepository.saveAiPrompt(editText.text.toString())
                    Toast.makeText(this, "Prompt saved", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun loadSettings() {
        val settings = settingsRepository.getSettings()

        when (settings.playbackOrder) {
            PlaybackOrder.SEQUENTIAL -> binding.rbSequential.isChecked = true
            PlaybackOrder.RANDOM -> binding.rbRandom.isChecked = true
        }

        binding.etPauseGerman.setText(settings.pauseAfterFirstMs.toString())
        binding.etPauseEnglish.setText(settings.pauseAfterSecondMs.toString())

        when (settings.repeatMode) {
            RepeatMode.INFINITE -> binding.rbInfinite.isChecked = true
            RepeatMode.ONCE -> binding.rbOnce.isChecked = true
            RepeatMode.COUNT -> {
                binding.rbCount.isChecked = true
                binding.tilRepeatCount.visibility = android.view.View.VISIBLE
            }
        }

        if (settings.repeatMode != RepeatMode.COUNT) {
            binding.tilRepeatCount.visibility = android.view.View.GONE
        }

        binding.etRepeatCount.setText(settings.repeatCount.toString())
        binding.cbShowGerman.isChecked = settings.showGerman
        binding.cbShowEnglish.isChecked = settings.showEnglish
        binding.cbShowPronunciation.isChecked = settings.showPronunciation
        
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

        val oldSettings = settingsRepository.getSettings()
        
        val settings = AppSettings(
            playbackOrder = order,
            pauseAfterFirstMs = pauseGer,
            pauseAfterSecondMs = pauseEng,
            repeatMode = repeatMode,
            repeatCount = repeatCount,
            showGerman = binding.cbShowGerman.isChecked,
            showEnglish = binding.cbShowEnglish.isChecked,
            showPronunciation = binding.cbShowPronunciation.isChecked,
            testMode = oldSettings.testMode,
            touchMode = oldSettings.touchMode,
            playbackDirection = oldSettings.playbackDirection
        )

        settingsRepository.saveSettings(settings)
        Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show()
        finish()
    }
}
