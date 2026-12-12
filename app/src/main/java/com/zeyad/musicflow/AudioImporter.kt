package com.zeyad.musicflow

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns

/** بيحوّل ملفات أو فولدر اخترتهم من الجهاز لأغاني جاهزة تتضاف في قائمة. */
object AudioImporter {
    private val audioExtensions = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "amr")

    fun importFiles(context: Context, uris: List<Uri>): List<Song> =
        uris.mapNotNull { uri ->
            runCatching { keepAccess(context, uri) } // بعض المصادر مش بتدعم الحفظ الدائم، ومش مشكلة
            runCatching { readSong(context, uri) }.getOrNull()
        }

    fun importFolder(context: Context, treeUri: Uri): List<Song> {
        runCatching { keepAccess(context, treeUri) }
        val audioUris = mutableListOf<Uri>()
        collectAudio(context, treeUri, DocumentsContract.getTreeDocumentId(treeUri), audioUris)
        return audioUris.mapNotNull { uri -> runCatching { readSong(context, uri) }.getOrNull() }
    }

    /** عشان الأغاني تفضل شغالة بعد ما تقفل التطبيق وتفتحه تاني. */
    private fun keepAccess(context: Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private data class Child(val documentId: String, val mimeType: String?, val name: String?)

    private fun collectAudio(context: Context, treeUri: Uri, parentId: String, out: MutableList<Uri>) {
        for (child in listChildren(context, treeUri, parentId).sortedBy { it.documentId }) {
            when {
                child.mimeType == DocumentsContract.Document.MIME_TYPE_DIR ->
                    collectAudio(context, treeUri, child.documentId, out)
                isAudio(child) ->
                    out += DocumentsContract.buildDocumentUriUsingTree(treeUri, child.documentId)
            }
        }
    }

    private fun isAudio(child: Child): Boolean {
        val extension = child.name.orEmpty().substringAfterLast('.', "").lowercase()
        return child.mimeType?.startsWith("audio/") == true || extension in audioExtensions
    }

    private fun listChildren(context: Context, treeUri: Uri, parentId: String): List<Child> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        val children = mutableListOf<Child>()
        context.contentResolver.query(childrenUri, columns, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                children += Child(cursor.getString(0), cursor.getString(1), cursor.getString(2))
            }
        }
        return children
    }

    private fun readSong(context: Context, uri: Uri): Song {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            fun meta(key: Int): String? = retriever.extractMetadata(key)?.takeIf { it.isNotBlank() }
            return Song(
                id = uri.toString(),
                title = meta(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: displayName(context, uri),
                artist = meta(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: context.getString(R.string.unknown_artist),
                album = meta(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty(),
                uri = uri,
                durationMs = meta(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
            )
        } finally {
            retriever.release()
        }
    }

    private fun displayName(context: Context, uri: Uri): String {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        return name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.untitled)
    }
}
