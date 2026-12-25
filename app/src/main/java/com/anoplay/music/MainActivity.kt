package com.anoplay.music

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.launch
import org.json.JSONArray

private val Bg = Color(0xFF100D18)
private val Panel = Color(0xFF1B1626)
private val Purple = Color(0xFFA78BFA)
private val White = Color(0xFFF7F3FF)
private val Muted = Color(0xFFAAA2B8)

class MainActivity : ComponentActivity() {
    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null

    private val permission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val audioPermission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

        if (ContextCompat.checkSelfPermission(this, audioPermission) !=
            PackageManager.PERMISSION_GRANTED
        ) permission.launch(audioPermission)

        val token = SessionToken(
            this, ComponentName(this, PlaybackService::class.java)
        )
        future = MediaController.Builder(this, token).buildAsync()
        future?.addListener({
            try { controller = future?.get() } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(this))

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Purple,
                background = Bg,
                surface = Panel
            )) {
                PlayerScreen(this) { controller }
            }
        }
    }

    override fun onDestroy() {
        future?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }
}

@Composable
private fun PlayerScreen(
    context: ComponentActivity,
    getController: () -> MediaController?
) {
    val scope = rememberCoroutineScope()
    val repository = remember { JamendoRepository() }
    var query by remember { mutableStateOf("") }
    var tracks by remember { mutableStateOf(emptyList<MusicTrack>()) }
    var local by remember { mutableStateOf(emptyList<MusicTrack>()) }
    var favorites by remember { mutableStateOf(loadSet(context, "favorites")) }
    var playlist by remember { mutableStateOf(loadSet(context, "playlist")) }
    var tab by remember { mutableStateOf("Главная") }
    var current by remember { mutableStateOf<MusicTrack?>(null) }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var eqOpen by remember { mutableStateOf(false) }

    fun save(key: String, values: Set<String>) {
        context.getSharedPreferences("anoplay", 0).edit()
            .putString(key, JSONArray(values.toList()).toString()).apply()
    }

    fun search() {
        if (query.isBlank()) return
        loading = true
        error = ""
        scope.launch {
            try {
                tracks = repository.search(query)
                if (tracks.isEmpty()) error = "Ничего не найдено"
            } catch (e: Exception) {
                error = e.localizedMessage ?: "Ошибка сети"
            }
            loading = false
        }
    }

    fun play(track: MusicTrack) {
        val player = getController()
        if (player == null) {
            error = "Плеер ещё подключается"
            return
        }
        current = track
        player.setMediaItem(MediaItem.fromUri(track.audioUrl))
        player.prepare()
        player.play()
    }

    val shown = when (tab) {
        "Файлы" -> local
        "Избранное" -> tracks.filter { it.id in favorites } +
            local.filter { it.id in favorites }
        "Плейлист" -> tracks.filter { it.id in playlist } +
            local.filter { it.id in playlist }
        else -> tracks
    }

    Column(
        Modifier.fillMaxSize().background(Bg).padding(16.dp)
    ) {
        Text("AnoPlay", color = White, fontSize = 30.sp)
        Text("Твоя музыка. Твоё настроение.", color = Muted)
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Название трека или исполнитель") },
            trailingIcon = {
                TextButton(onClick = { search() }) {
                    Text("Найти", color = Purple)
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Главная", "Поиск", "Файлы", "Избранное", "Плейлист")
                .forEach { name ->
                    Text(
                        name,
                        color = if (tab == name) Bg else Muted,
                        modifier = Modifier
                            .background(
                                if (tab == name) Purple else Panel,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                tab = name
                                if (name == "Файлы") {
                                    local = MusicLibrary.load(context)
                                }
                            }
                            .padding(8.dp),
                        fontSize = 10.sp
                    )
                }
        }

        if (loading) LinearProgressIndicator(
            Modifier.fillMaxWidth(), color = Purple
        )
        if (error.isNotBlank()) Text(error, color = Color.Red)

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(shown, key = { it.id }) { track ->
                Row(
                    Modifier.fillMaxWidth()
                        .background(Panel, RoundedCornerShape(12.dp))
                        .clickable { play(track) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = White, maxLines = 1)
                        Text(track.artist, color = Muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = {
                        favorites = if (track.id in favorites)
                            favorites - track.id else favorites + track.id
                        save("favorites", favorites)
                    }) {
                        Text(if (track.id in favorites) "¦" else "?", color = Purple)
                    }
                    TextButton(onClick = {
                        playlist = playlist + track.id
                        save("playlist", playlist)
                    }) { Text("+", color = Purple) }
                }
            }
        }

        current?.let { track ->
            Column(
                Modifier.fillMaxWidth()
                    .background(Panel, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text("СЕЙЧАС ИГРАЕТ", color = Purple, fontSize = 10.sp)
                Text(track.title, color = White)
                Text(track.artist, color = Muted, fontSize = 12.sp)
                Row {
                    TextButton(onClick = {
                        getController()?.let {
                            if (it.isPlaying) it.pause() else it.play()
                        }
                    }) { Text("? / ?", color = Purple) }
                    TextButton(onClick = { eqOpen = true }) {
                        Text("EQ", color = Purple)
                    }
                }
            }
        }
    }

    if (eqOpen) {
        var bass by remember { mutableFloatStateOf(0f) }
        var mid by remember { mutableFloatStateOf(0f) }
        var treble by remember { mutableFloatStateOf(0f) }

        AlertDialog(
            onDismissRequest = { eqOpen = false },
            title = { Text("Эквалайзер", color = White) },
            text = {
                Column {
                    Text("Бас", color = White)
                    Slider(bass, { bass = it }, valueRange = -1f..1f)
                    Text("Средние", color = White)
                    Slider(mid, { mid = it }, valueRange = -1f..1f)
                    Text("Высокие", color = White)
                    Slider(treble, { treble = it }, valueRange = -1f..1f)
                    Text(
                        "Демонстрационные настройки интерфейса.",
                        color = Muted,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { eqOpen = false }) {
                    Text("Готово", color = Purple)
                }
            }
        )
    }
}

private fun loadSet(context: ComponentActivity, key: String): Set<String> {
    val raw = context.getSharedPreferences("anoplay", 0)
        .getString(key, "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        buildSet {
            for (i in 0 until array.length()) add(array.getString(i))
        }
    } catch (_: Exception) {
        emptySet()
    }
}