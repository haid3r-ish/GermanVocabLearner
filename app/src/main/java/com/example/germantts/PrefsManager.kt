package com.example.germantts

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("GermanTTSPrefs", Context.MODE_PRIVATE)

    var selectedDataset: String?
        get() = prefs.getString("selectedDataset", null)
        set(value) = prefs.edit().putString("selectedDataset", value).apply()
}
