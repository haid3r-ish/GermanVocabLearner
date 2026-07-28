package com.example.germantts

data class VocabItem(
    val german: String,
    val meaning: String,
    val pronunciation: String? = null,
    val meaningLanguage: String = "en"
)
