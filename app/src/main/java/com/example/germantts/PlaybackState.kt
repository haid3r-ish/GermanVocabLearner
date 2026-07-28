package com.example.germantts

data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentItem: VocabItem? = null
)
