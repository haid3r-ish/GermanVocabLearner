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
    private var currentRelativePath = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDatasetPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = DatasetRepository(this)
        prefs = PrefsManager(this)
        repository.initializeDefaultDatasetIfNeeded(prefs)

        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentRelativePath.isNotEmpty()) {
                    val lastSlashIndex = currentRelativePath.lastIndexOf('/')
                    currentRelativePath = if (lastSlashIndex != -1) {
                        currentRelativePath.substring(0, lastSlashIndex)
                    } else {
                        ""
                    }
                    refreshList()
                } else {
                    finish()
                }
            }
        })

        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.fabAdd.setOnClickListener {
            if (currentRelativePath.isEmpty()) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Create New")
                    .setItems(arrayOf("New File", "New Folder")) { _, which ->
                        if (which == 0) {
                            launchEditor()
                        } else {
                            showCreateFolderDialog()
                        }
                    }
                    .show()
            } else {
                launchEditor()
            }
        }

        binding.btnCopyPrompt.setOnClickListener {
            val settingsRepo = SettingsRepository(this)
            val promptText = settingsRepo.getAiPrompt()
            
            val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("Prompt", promptText)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
        }

        setupRecyclerView()
    }

    private fun launchEditor() {
        val intent = Intent(this, DatasetEditorActivity::class.java)
        intent.putExtra("EXTRA_RELATIVE_PATH", currentRelativePath)
        startActivity(intent)
    }

    private fun showCreateFolderDialog() {
        val input = android.widget.EditText(this)
        val margin = (16 * resources.displayMetrics.density).toInt()
        val container = android.widget.FrameLayout(this)
        val params = android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(margin, margin, margin, margin)
        input.layoutParams = params
        input.hint = "Folder Name"
        container.addView(input)

        MaterialAlertDialogBuilder(this)
            .setTitle("New Folder")
            .setView(container)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (repository.createFolder(currentRelativePath, name)) {
                    refreshList()
                } else {
                    Toast.makeText(this, "Invalid name or folder exists", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    private fun setupRecyclerView() {
        adapter = DatasetPickerAdapter(emptyList(),
            onDatasetSelected = { file ->
                if (file.isDirectory) {
                    currentRelativePath = repository.getRelativePath(file)
                    refreshList()
                } else {
                    prefs.selectedDataset = repository.getRelativePath(file)
                    Toast.makeText(this, "Selected ${file.name}", Toast.LENGTH_SHORT).show()
                    finish()
                }
            },
            onDatasetDeleted = { file ->
                val relativePath = repository.getRelativePath(file)
                MaterialAlertDialogBuilder(this)
                    .setTitle("Delete Dataset")
                    .setMessage("Are you sure you want to delete ${file.name}?")
                    .setPositiveButton("Delete") { _, _ ->
                        if (repository.deleteDataset(relativePath)) {
                            if (prefs.selectedDataset == relativePath) {
                                prefs.selectedDataset = null
                            }
                            refreshList()
                            Toast.makeText(this, "Deleted ${file.name}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            },
            onDatasetLongClick = { file ->
                if (!file.isDirectory) {
                    val content = file.readText()
                    val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip = android.content.ClipData.newPlainText("JSON", content)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(this, "Content copied to clipboard", Toast.LENGTH_SHORT).show()
                }
            }
        )
        binding.rvDatasets.layoutManager = LinearLayoutManager(this)
        binding.rvDatasets.adapter = adapter
    }

    private fun refreshList() {
        binding.toolbar.title = if (currentRelativePath.isEmpty()) "Datasets" else currentRelativePath
        val list = repository.getAvailableDatasets(currentRelativePath)
        adapter.updateData(list)
    }
}
