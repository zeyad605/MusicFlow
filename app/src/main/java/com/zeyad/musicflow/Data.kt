package com.zeyad.musicflow

import android.net.Uri
import androidx.annotation.StringRes
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/** الأغنية بتتعرّف بالـ uri بتاعها، سواء جاية من مكتبة الجهاز أو من ملف اخترته بنفسك. */
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val uri: Uri,
    val durationMs: Long,
)

data class Playlist(
    val id: String,
    val name: String,
    val songs: List<Song>,
)

/** طريقة ترتيب الأغاني وقت تشغيل قائمة. */
enum class Mode(@StringRes val labelRes: Int) {
    ORDER(R.string.mode_order),
    SHUFFLE(R.string.mode_shuffle),
    ARTIST(R.string.mode_artist),
}

fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(uri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .build()
    )
    .build()
