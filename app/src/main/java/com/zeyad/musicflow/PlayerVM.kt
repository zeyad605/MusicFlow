package com.zeyad.musicflow

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import java.util.UUID
import kotlin.random.Random

class PlayerVM(app: Application) : AndroidViewModel(app) {
    var songs by mutableStateOf<List<Song>>(emptyList()); private set
    var songById by mutableStateOf<Map<Long, Song>>(emptyMap()); private set
    var playlists by mutableStateOf<List<Playlist>>(emptyList()); private set
    var queue by mutableStateOf<List<Song>>(emptyList()); private set
    var current by mutableStateOf<Song?>(null); private set
    var currentIndex by mutableStateOf(-1); private set
    var isPlaying by mutableStateOf(false); private set

    private val store = Store(app)
    private var controller: MediaController? = null
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync()
    }

    init {
        playlists = store.load()
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            controller = future.get().also { it.addListener(listener) }
            sync()
        }, ContextCompat.getMainExecutor(app))
    }

    fun loadSongs() {
        songs = Repo.loadSongs(getApplication())
        songById = songs.associateBy { it.id }
        sync()
    }

    private fun sync() {
        val c = controller ?: return
        queue = (0 until c.mediaItemCount).mapNotNull { songById[c.getMediaItemAt(it).mediaId.toLongOrNull()] }
        current = c.currentMediaItem?.mediaId?.toLongOrNull()?.let { songById[it] }
        currentIndex = c.currentMediaItemIndex
        isPlaying = c.isPlaying
    }

    // ---------- Playback ----------
    fun play(list: List<Song>, start: Int = 0) {
        val c = controller ?: return
        if (list.isEmpty()) return
        c.setMediaItems(list.map { it.toItem() }, start, 0L)
        c.prepare()
        c.play()
    }

    fun shuffleAll() = play(songs.shuffled(Random(System.nanoTime())))

    /** كل مرة بيتعمل خلط جديد بـ seed مختلف، فالعشوائي بيتغير في كل تشغيل */
    fun playPlaylist(p: Playlist, mode: Mode, artist: String?) {
        var list = p.songIds.mapNotNull { songById[it] }
        if (artist != null) list = list.filter { it.artist == artist }
        list = when (mode) {
            Mode.ORDER -> list
            Mode.SHUFFLE -> list.shuffled(Random(System.nanoTime()))
            Mode.ARTIST -> list.sortedBy { it.artist.lowercase() } // الترتيب جوه كل مغني زي ما هو في القائمة
        }
        play(list)
    }

    fun toggle() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seek(ms: Long) { controller?.seekTo(ms) }
    fun skipTo(index: Int) { controller?.seekToDefaultPosition(index) }

    // ---------- Queue (مش بيأثر على الـ Playlist) ----------
    fun move(from: Int, to: Int) { controller?.moveMediaItem(from, to) }
    fun removeFromQueue(index: Int) { controller?.removeMediaItem(index) }

    val position: Long get() = controller?.currentPosition ?: 0L
    val duration: Long get() = controller?.duration?.takeIf { it > 0 } ?: 0L

    // ---------- Playlists ----------
    private fun update(list: List<Playlist>) { playlists = list; store.save(list) }

    fun createPlaylist(name: String) = update(playlists + Playlist(UUID.randomUUID().toString(), name.trim(), emptyList()))
    fun deletePlaylist(id: String) = update(playlists.filterNot { it.id == id })
    fun addToPlaylist(id: String, ids: List<Long>) =
        update(playlists.map { if (it.id == id) it.copy(songIds = (it.songIds + ids).distinct()) else it })
    fun removeFromPlaylist(id: String, songId: Long) =
        update(playlists.map { if (it.id == id) it.copy(songIds = it.songIds - songId) else it })

    override fun onCleared() {
        controller?.removeListener(listener)
        controller?.release()
    }
}
