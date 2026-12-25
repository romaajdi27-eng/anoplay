package com.anoplay.music

import android.content.Context
import android.provider.MediaStore

object MusicLibrary {
    fun load(context: Context): List<MusicTrack> {
        val result = mutableListOf<MusicTrack>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION
        )

        context.contentResolver.query(
            collection,
            columns,
            "{MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "{MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                result.add(
                    MusicTrack(
                        id = "local:id",
                        title = cursor.getString(titleCol) ?: "Unknown",
                        artist = cursor.getString(artistCol) ?: "Unknown",
                        audioUrl = "collection/id",
                        durationMs = cursor.getLong(durationCol),
                        isLocal = true
                    )
                )
            }
        }
        return result
    }
}