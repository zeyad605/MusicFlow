package com.zeyad.musicflow

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** بيحفظ القوائم في ملف JSON جوه مساحة التطبيق. */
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

    private fun Playlist.toJson(): JSONObject = JSONObject()
        .put(KEY_ID, id)
        .put(KEY_NAME, name)
        .put(KEY_SONGS, JSONArray(songIds))

    private fun JSONObject.toPlaylist(): Playlist {
        val ids = getJSONArray(KEY_SONGS)
        return Playlist(
            id = getString(KEY_ID),
            name = getString(KEY_NAME),
            songIds = (0 until ids.length()).map { ids.getLong(it) },
        )
    }

    private companion object {
        const val FILE_NAME = "playlists.json"
        const val KEY_ID = "id"
        const val KEY_NAME = "name"
        const val KEY_SONGS = "songs"
    }
}
