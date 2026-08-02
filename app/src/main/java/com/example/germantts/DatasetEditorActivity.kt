package com.example.germantts

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.germantts.databinding.ActivityDatasetEditorBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class DatasetEditorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDatasetEditorBinding
    private lateinit var repository: DatasetRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDatasetEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = DatasetRepository(this)

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.btnValidate.setOnClickListener {
            val json = binding.etJsonContent.text.toString()
            val parsed = repository.validateJson(json)
            if (parsed != null) {
                binding.btnSave.isEnabled = true
                Toast.makeText(this, "Valid JSON! Found ${parsed.size} words.", Toast.LENGTH_SHORT).show()
            } else {
                binding.btnSave.isEnabled = false
                MaterialAlertDialogBuilder(this)
                    .setTitle("Invalid JSON")
                    .setMessage("The provided JSON is invalid or does not match the required schema:\n[\n  {\"german\": \"...\", \"meaning\": \"...\", \"pronunciation\": \"...\"}\n]")
                    .setPositiveButton("OK", null)
                    .show()
            }
        }

        binding.btnSave.setOnClickListener {
            val rawFilename = binding.etFilename.text.toString().trim()
            val json = binding.etJsonContent.text.toString()
            
            if (rawFilename.isEmpty()) {
                Toast.makeText(this, "Please enter a filename", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val relativePath = intent.getStringExtra("EXTRA_RELATIVE_PATH") ?: ""
            val filename = if (relativePath.isEmpty()) rawFilename else "$relativePath/$rawFilename"

            if (repository.saveRawJson(filename, json)) {
                Toast.makeText(this, "Dataset saved successfully", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Error saving dataset", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
