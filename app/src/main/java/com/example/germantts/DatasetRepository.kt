package com.example.germantts

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class DatasetRepository(private val context: Context) {
    val dataDir: File?
        get() = context.getExternalFilesDir(null)?.let {
            val dir = File(it, "VocabData")
            if (!dir.exists()) dir.mkdirs()
            dir
        }
        
    private val gson = Gson()
    
    fun getAvailableDatasets(relativePath: String = ""): List<File> {
        val rootDir = dataDir ?: return emptyList()
        val dir = if (relativePath.isEmpty()) rootDir else File(rootDir, relativePath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        
        return dir.listFiles { file -> 
            file.isDirectory || file.name.endsWith(".json") 
        }?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
    }
    
    fun getRelativePath(file: File): String {
        val rootDir = dataDir ?: return file.name
        return try {
            file.relativeTo(rootDir).path.replace('\\', '/')
        } catch (e: Exception) {
            file.name
        }
    }
    
    fun createFolder(parentRelativePath: String, folderName: String): Boolean {
        if (!folderName.matches(Regex("^[a-zA-Z0-9_ -]+$"))) return false
        val rootDir = dataDir ?: return false
        val parentDir = if (parentRelativePath.isEmpty()) rootDir else File(rootDir, parentRelativePath)
        val newFolder = File(parentDir, folderName)
        if (newFolder.exists()) return false
        return newFolder.mkdirs()
    }
    
    fun readDataset(filename: String): List<VocabItem> {
        val dir = dataDir ?: return emptyList()
        val file = File(dir, filename)
        if (!file.exists()) return emptyList()
        
        return try {
            val json = file.readText()
            val listType = object : TypeToken<List<VocabItem>>() {}.type
            gson.fromJson(json, listType) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    fun validateJson(jsonString: String): List<VocabItem>? {
        return try {
            val listType = object : TypeToken<List<VocabItem>>() {}.type
            val result: List<VocabItem>? = gson.fromJson(jsonString, listType)
            if (result.isNullOrEmpty()) null else result
        } catch (e: Exception) {
            null
        }
    }

    fun saveRawJson(filename: String, jsonContent: String): Boolean {
        val dir = dataDir ?: return false
        // Ensure ends with .json
        val finalName = if (filename.endsWith(".json")) filename else "$filename.json"
        val file = File(dir, finalName)
        file.parentFile?.mkdirs()
        return try {
            file.writeText(jsonContent)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun saveDataset(filename: String, items: List<VocabItem>): Boolean {
        val dir = dataDir ?: return false
        val finalName = if (filename.endsWith(".json")) filename else "$filename.json"
        val file = File(dir, finalName)
        file.parentFile?.mkdirs()
        
        return try {
            val json = gson.toJson(items)
            file.writeText(json)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun deleteDataset(filename: String): Boolean {
        val dir = dataDir ?: return false
        val file = File(dir, filename)
        return if (file.exists()) file.delete() else false
    }

    fun initializeDefaultDatasetIfNeeded(prefsManager: PrefsManager) {
        val datasets = getAvailableDatasets()
        if (datasets.isEmpty()) {
            val defaultList = listOf(
                VocabItem("Haus", "house", "hows"),
                VocabItem("Buch", "book", "booh"),
                VocabItem("Apfel", "apple", "ahp-fel")
            )
            saveDataset("default.json", defaultList)
            if (prefsManager.selectedDataset == null) {
                prefsManager.selectedDataset = "default.json"
            }
        }
    }
}
