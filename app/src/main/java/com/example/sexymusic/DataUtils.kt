package com.example.sexymusic

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract

internal fun getSongsFromDirectory(context: Context, treeUri: Uri, onSongFound: () -> Unit): List<Song> {
    val documentId = DocumentsContract.getTreeDocumentId(treeUri)
    return getSongsFromDirectoryRecursive(context, treeUri, documentId, onSongFound)
}

private fun getSongsFromDirectoryRecursive(context: Context, treeUri: Uri, parentDocumentId: String, onSongFound: () -> Unit): List<Song> {
    val songList = mutableListOf<Song>()
    val contentResolver = context.contentResolver
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
    val retriever = MediaMetadataRetriever()

    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE
    )

    contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)

        while (cursor.moveToNext()) {
            val docId = cursor.getString(idColumn)
            val name = cursor.getString(nameColumn)
            val mimeType = cursor.getString(mimeColumn)

            if (DocumentsContract.Document.MIME_TYPE_DIR == mimeType) {
                songList.addAll(getSongsFromDirectoryRecursive(context, treeUri, docId, onSongFound))
            } else if (mimeType.startsWith("audio/")) {
                val songUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                try {
                    retriever.setDataSource(context, songUri)
                    val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                    val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Unknown Album"
                    val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    val duration = durationStr?.toLongOrNull()
                    songList.add(Song(songUri, name, artist, album, duration))
                    onSongFound()
                } catch (_: Exception) {
                    // Ignore files that can't be read
                }
            }
        }
    }
    retriever.release()
    return songList
}

internal fun saveMusicLibrary(context: Context, songs: List<Song>) {
    val sharedPref = context.getSharedPreferences("com.example.sexymusic.MUSIC_LIBRARY", Context.MODE_PRIVATE)
    val songUris = songs.map { it.uri.toString() }.toSet()
    sharedPref.edit().putStringSet("main_library_songs", songUris).apply()
}

internal fun loadMusicLibrary(context: Context): List<Song> {
    val sharedPref = context.getSharedPreferences("com.example.sexymusic.MUSIC_LIBRARY", Context.MODE_PRIVATE)
    val songUris = sharedPref.getStringSet("main_library_songs", emptySet()) ?: emptySet()
    if (songUris.isEmpty()) return emptyList()

    val retriever = MediaMetadataRetriever()

    return songUris.mapNotNull { uriString ->
        try {
            val uri = Uri.parse(uriString)
            retriever.setDataSource(context, uri)
            val name = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: uri.lastPathSegment ?: "Unknown Title"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Unknown Album"
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val duration = durationStr?.toLongOrNull()
            Song(uri, name, artist, album, duration)
        } catch (e: Exception) {
            null
        }
    }.also {
        retriever.release()
    }
}
