package com.anoplay.music

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val audioUrl: String,
    val imageUrl: String = "",
    val durationMs: Long = 0L,
    val isLocal: Boolean = false
)