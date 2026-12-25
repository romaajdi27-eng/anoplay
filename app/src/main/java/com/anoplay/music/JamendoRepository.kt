package com.anoplay.music

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class JamendoRepository {
    suspend fun search(query: String): List<MusicTrack> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()

            val uri = Uri.parse("https://api.jamendo.com/v3.0/tracks/")
                .buildUpon()
                .appendQueryParameter("client_id", BuildConfig.JAMENDO_CLIENT_ID)
                .appendQueryParameter("format", "json")
                .appendQueryParameter("namesearch", query)
                .appendQueryParameter("limit", "40")
                .appendQueryParameter("audioformat", "mp32")
                .build()

            val connection = URL(uri.toString()).openConnection()
                as HttpURLConnection

            try {
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                val body = connection.inputStream.bufferedReader().use {
                    it.readText()
                }
                val array = JSONObject(body).optJSONArray("results")
                    ?: return@withContext emptyList()

                buildList {
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        val audio = item.optString("audio")
                        if (audio.isBlank() || audio == "null") continue

                        add(
                            MusicTrack(
                                id = item.optString("id"),
                                title = item.optString("name", "Unknown"),
                                artist = item.optString("artist_name", "Unknown"),
                                audioUrl = audio,
                                imageUrl = item.optString("image"),
                                durationMs = item.optLong("duration") * 1000L
                            )
                        )
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
}