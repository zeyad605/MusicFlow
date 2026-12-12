package com.zeyad.musicflow

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore

/** بيقرأ الأغاني المحمّلة على الجهاز من MediaStore. */
object MediaRepository {
    private const val MIN_DURATION_MS = 30_000
    private const val UNKNOWN_ARTIST_MARKER = "<unknown>"

    private val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    private val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
    )
    private val selection =
        "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > $MIN_DURATION_MS"
    private val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

    fun loadSongs(context: Context): List<Song> =
        runCatching { query(context) }.getOrDefault(emptyList())

    private fun query(context: Context): List<Song> {
        val unknownArtist = context.getString(R.string.unknown_artist)
        val untitled = context.getString(R.string.untitled)
        val songs = mutableListOf<Song>()

        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val artist = cursor.getString(artistCol)
                    ?.takeIf { it.isNotBlank() && it != UNKNOWN_ARTIST_MARKER }
                    ?: unknownArtist
                val uri = ContentUris.withAppendedId(collection, id)
                songs += Song(
                    id = uri.toString(),
                    title = cursor.getString(titleCol) ?: untitled,
                    artist = artist,
                    album = cursor.getString(albumCol).orEmpty(),
                    uri = uri,
                    durationMs = cursor.getLong(durationCol),
                )
            }
        }
        return songs
    }
}
