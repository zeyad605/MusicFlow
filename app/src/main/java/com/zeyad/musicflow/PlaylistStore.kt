package com.zeyad.musicflow

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** بيحفظ القوائم (بأغانيها) في ملف JSON جوه مساحة التطبيق. */
class PlaylistStore(context: Context) {
    private val file = File(context.filesDir, FILE_NAME)

    fun load(): List<Playlist> =
        runCatching { parse(file.readText()) }.getOrDefault(emptyList())

    fun save(playlists: List<Playlist>) {
        val json = JSONArray()
        playlists.forEach { json.put(it.toJson()) }
        file.writeText(json.toString())
    }

    private fun parse(text: String): List<Playlist> {
        val array = JSONArray(text)
        return (0 until array.length()).map { array.getJSONObject(it).toPlaylist() }
    }

    private fun Playlist.toJson(): JSONObject {
        val songsJson = JSONArray()
        songs.forEach { songsJson.put(it.toJson()) }
        return JSONObject().put(KEY_ID, id).put(KEY_NAME, name).put(KEY_SONGS, songsJson)
    }

    private fun Song.toJson(): JSONObject = JSONObject()
        .put(KEY_URI, uri.toString())
        .put(KEY_TITLE, title)
        .put(KEY_ARTIST, artist)
        .put(KEY_ALBUM, album)
        .put(KEY_DURATION, durationMs)

    private fun JSONObject.toPlaylist(): Playlist {
        val array = getJSONArray(KEY_SONGS)
        // أي عنصر قديم أو تالف بيتخطى من غير ما يضيّع القائمة كلها
        val songs = (0 until array.length()).mapNotNull { index ->
            runCatching { array.getJSONObject(index).toSong() }.getOrNull()
        }
        return Playlist(getString(KEY_ID), getString(KEY_NAME), songs)
    }

    private fun JSONObject.toSong(): Song {
        val uri = Uri.parse(getString(KEY_URI))
        return Song(
            id = uri.toString(),
            title = getString(KEY_TITLE),
            artist = getString(KEY_ARTIST),
            album = optString(KEY_ALBUM),
            uri = uri,
            durationMs = optLong(KEY_DURATION),
        )
    }

    private companion object {
        const val FILE_NAME = "playlists.json"
        const val KEY_ID = "id"
        const val KEY_NAME = "name"
        const val KEY_SONGS = "songs"
        const val KEY_URI = "uri"
        const val KEY_TITLE = "title"
        const val KEY_ARTIST = "artist"
        const val KEY_ALBUM = "album"
        const val KEY_DURATION = "duration"
    }
}
