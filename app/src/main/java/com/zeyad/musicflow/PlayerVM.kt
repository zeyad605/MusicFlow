package com.zeyad.musicflow

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * نقطة الاتصال الوحيدة بين الواجهة والمشغّل (PlaybackService) وتخزين القوائم.
 */
class PlayerVM(app: Application) : AndroidViewModel(app) {

    private val appContext: Application = app
    private val store = PlaylistStore(app)
    private var controller: MediaController? = null
    private val knownSongs = mutableMapOf<String, Song>()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = syncState()
    }

    // ---- المكتبة والقوائم ----
    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var playlists by mutableStateOf(store.load())
        private set
    var isImporting by mutableStateOf(false)
        private set

    // ---- حالة التشغيل ----
    var queue by mutableStateOf<List<Song>>(emptyList())
        private set
    var current by mutableStateOf<Song?>(null)
        private set
    var currentIndex by mutableStateOf(-1)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set

    val progressFraction: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    init {
        AudioFx.init(app)
        connectToPlaybackService()
        startProgressTicker()
    }

    // ---------------------------------------------------------------- الاتصال بالمشغّل
    private fun connectToPlaybackService() {
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener(
            {
                controller = future.get().also { it.addListener(playerListener) }
                syncState()
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (true) {
                controller?.let {
                    positionMs = it.currentPosition
                    durationMs = it.duration.coerceAtLeast(0L)
                }
                delay(PROGRESS_TICK_MS)
            }
        }
    }

    private fun syncState() {
        val player = controller ?: return
        queue = (0 until player.mediaItemCount).map { songFor(player.getMediaItemAt(it)) }
        current = player.currentMediaItem?.let { songFor(it) }
        currentIndex = player.currentMediaItemIndex
        isPlaying = player.isPlaying
    }

    private fun songFor(item: MediaItem): Song = knownSongs[item.mediaId] ?: Song(
        id = item.mediaId,
        title = item.mediaMetadata.title?.toString().orEmpty(),
        artist = item.mediaMetadata.artist?.toString().orEmpty(),
        album = item.mediaMetadata.albumTitle?.toString().orEmpty(),
        uri = item.localConfiguration?.uri ?: Uri.EMPTY,
        durationMs = 0L,
    )

    // ---------------------------------------------------------------- المكتبة
    fun loadSongs() {
        viewModelScope.launch {
            songs = withContext(Dispatchers.IO) { MediaRepository.loadSongs(appContext) }
        }
    }

    // ---------------------------------------------------------------- التشغيل
    fun play(list: List<Song>, startIndex: Int = 0) {
        val player = controller ?: return
        if (list.isEmpty()) return
        list.forEach { knownSongs[it.id] = it }
        player.setMediaItems(list.map { it.toMediaItem() }, startIndex, 0L)
        player.prepare()
        player.play()
    }

    fun shuffleAll() = play(orderFor(Mode.SHUFFLE, songs))

    fun playPlaylist(playlist: Playlist, mode: Mode, artist: String?) {
        val candidates = playlist.songs.filter { artist == null || it.artist == artist }
        play(orderFor(mode, candidates))
    }

    /** الخلط بيستخدم Random.Default، فبيطلع ترتيب مختلف في كل تشغيل. */
    private fun orderFor(mode: Mode, list: List<Song>): List<Song> = when (mode) {
        Mode.ORDER -> list
        Mode.SHUFFLE -> list.shuffled()
        Mode.ARTIST -> list.sortedBy { it.artist.lowercase() } // الترتيب جوه كل مغني زي ما هو
    }

    fun togglePlayback() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun skipToNext() { controller?.seekToNextMediaItem() }
    fun skipToPrevious() { controller?.seekToPreviousMediaItem() }
    fun skipToIndex(index: Int) { controller?.seekToDefaultPosition(index) }
    fun seekTo(positionMs: Long) { controller?.seekTo(positionMs) }

    // ---------------------------------------------------------------- ترتيب التشغيل (مش بيأثر على القوائم)
    fun moveInQueue(from: Int, to: Int) { controller?.moveMediaItem(from, to) }
    fun removeFromQueue(index: Int) { controller?.removeMediaItem(index) }

    // ---------------------------------------------------------------- القوائم
    fun createPlaylist(name: String) =
        updatePlaylists(playlists + Playlist(UUID.randomUUID().toString(), name.trim(), emptyList()))

    fun deletePlaylist(id: String) =
        updatePlaylists(playlists.filterNot { it.id == id })

    fun addToPlaylist(id: String, newSongs: List<Song>) = updatePlaylists(
        playlists.map {
            if (it.id == id) it.copy(songs = (it.songs + newSongs).distinctBy { song -> song.id }) else it
        }
    )

    fun removeFromPlaylist(id: String, songId: String) = updatePlaylists(
        playlists.map { if (it.id == id) it.copy(songs = it.songs.filterNot { song -> song.id == songId }) else it }
    )

    fun importFiles(playlistId: String, uris: List<Uri>) =
        runImport(playlistId) { AudioImporter.importFiles(appContext, uris) }

    fun importFolder(playlistId: String, treeUri: Uri) =
        runImport(playlistId) { AudioImporter.importFolder(appContext, treeUri) }

    private fun runImport(playlistId: String, load: () -> List<Song>) {
        viewModelScope.launch {
            isImporting = true
            try {
                addToPlaylist(playlistId, withContext(Dispatchers.IO) { load() })
            } finally {
                isImporting = false
            }
        }
    }

    private fun updatePlaylists(updated: List<Playlist>) {
        playlists = updated
        store.save(updated)
    }

    override fun onCleared() {
        controller?.run {
            removeListener(playerListener)
            release()
        }
    }

    private companion object {
        const val PROGRESS_TICK_MS = 500L
    }
}
