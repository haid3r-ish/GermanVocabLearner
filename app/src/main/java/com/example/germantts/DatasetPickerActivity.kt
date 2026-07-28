package com.example.germantts

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.germantts.databinding.ActivityDatasetPickerBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class DatasetPickerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDatasetPickerBinding
    private lateinit var repository: DatasetRepository
    private lateinit var prefs: PrefsManager
    private lateinit var adapter: DatasetPickerAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDatasetPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = DatasetRepository(this)
        prefs = PrefsManager(this)
        repository.initializeDefaultDatasetIfNeeded(prefs)

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.fabAdd.setOnClickListener {
            val intent = Intent(this, DatasetEditorActivity::class.java)
            startActivity(intent)
        }

        binding.btnCopyPrompt.setOnClickListener {
            val promptText = """
I am creating a vocabulary dataset for my language learning app. Please generate a list of German words/phrases based on the parameters specified at the end of this message.

You MUST output the result as a raw JSON array of objects. Do not include any markdown formatting, backticks, or conversational text. Just output the JSON array.

Each object must follow this exact schema:
[
  {
    "german": "[The German word or phrase]",
    "meaning": "[The English translation]",
    "pronunciation": "[An intuitive phonetic spelling for an English speaker]"
  }
]

Example:
[
  {
    "german": "Apfel",
    "meaning": "apple",
    "pronunciation": "ahp-fel"
  },
  {
    "german": "Tschüss",
    "meaning": "bye",
    "pronunciation": "choos"
  }
]

---
Please generate the dataset using these details:
Number of words/phrases = 
Topic = 
            """.trimIndent()
            
            val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("Prompt", promptText)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
        }

        setupRecyclerView()
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    private fun setupRecyclerView() {
        adapter = DatasetPickerAdapter(emptyList(),
            onDatasetSelected = { file ->
                prefs.selectedDataset = file.name
                Toast.makeText(this, "Selected ${file.name}", Toast.LENGTH_SHORT).show()
                
                // Let MainActivity know we changed dataset (will be handled by binding there)
                finish()
            },
            onDatasetDeleted = { file ->
                MaterialAlertDialogBuilder(this)
                    .setTitle("Delete Dataset")
                    .setMessage("Are you sure you want to delete ${file.name}?")
                    .setPositiveButton("Delete") { _, _ ->
                        if (repository.deleteDataset(file.name)) {
                            if (prefs.selectedDataset == file.name) {
                                prefs.selectedDataset = null
                            }
                            refreshList()
                            Toast.makeText(this, "Deleted ${file.name}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.rvDatasets.layoutManager = LinearLayoutManager(this)
        binding.rvDatasets.adapter = adapter
    }

    private fun refreshList() {
        val list = repository.getAvailableDatasets()
        adapter.updateData(list)
    }
}
