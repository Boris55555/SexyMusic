package com.example.sexymusic

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PlaylistsScreen(modifier: Modifier = Modifier, navController: NavController, mainActivity: MainActivity?) {
    var showDialog by remember { mutableStateOf(false) }
    val context = mainActivity as Context
    var playlists by remember { mutableStateOf(getPlaylists(context)) }

    if (showDialog) {
        CreatePlaylistDialog(
            onDismiss = { showDialog = false },
            onConfirm = { playlistName ->
                val sharedPref = context.getSharedPreferences("com.example.sexymusic.PLAYLISTS", Context.MODE_PRIVATE)
                val existingPlaylists = sharedPref.getStringSet("playlists", mutableSetOf()) ?: mutableSetOf()
                sharedPref.edit {
                    putStringSet("playlists", existingPlaylists.apply { add(playlistName) })
                }
                playlists = getPlaylists(context) // Update the list
                showDialog = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Playlists",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp)
            Spacer(modifier = Modifier.height(16.dp))
        }

        SmallMenuItem(
            text = "Create new playlist",
            onItemClick = { showDialog = true }
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(playlists) { playlistName ->
                MenuItem(
                    text = playlistName, 
                    onItemClick = { navController.navigate("playlist_songs/$playlistName") }
                )
            }
        }

        MenuItem(
            text = "Back to mainscreen",
            onItemClick = { navController.popBackStack() }
        )
    }
}

@Composable
fun PlaylistSongsScreen(
    modifier: Modifier = Modifier,
    playlistName: String,
    navController: NavController,
    onSongClicked: (Song) -> Unit,
    mainActivity: MainActivity?
) {
    val context = mainActivity as Context
    var songs by remember { mutableStateOf(getSongsForPlaylist(context, playlistName)) }
    var showAddMusicDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                val newSongs = uris.mapNotNull { uri ->
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                        val retriever = MediaMetadataRetriever()
                        retriever.setDataSource(context, uri)
                        val name = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: uri.lastPathSegment ?: "Unknown Title"
                        val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                        val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Unknown Album"
                        val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        val duration = durationStr?.toLongOrNull()
                        retriever.release()
                        Song(uri, name, artist, album, duration)
                    } catch (e: Exception) {
                        // Ignore files that can't be read
                        null
                    }
                }
                addSongsToPlaylist(context, playlistName, newSongs)
                songs = getSongsForPlaylist(context, playlistName) // Refresh the list
            }
        }
    )

    val openFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { treeUri ->
            treeUri?.let {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                coroutineScope.launch(Dispatchers.IO) {
                    val newSongs = getSongsFromDirectory(context, it) {}
                    if (newSongs.isNotEmpty()) {
                        addSongsToPlaylist(context, playlistName, newSongs)
                        withContext(Dispatchers.Main) {
                            songs = getSongsForPlaylist(context, playlistName) // Refresh UI
                            Toast.makeText(
                                context,
                                "${newSongs.size} songs added from folder",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                "No music files found in the selected folder.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    )

    if (showAddMusicDialog) {
        AddMusicChoiceDialog(
            onDismiss = { showAddMusicDialog = false },
            onAddFiles = { openDocumentLauncher.launch(arrayOf("audio/*")) },
            onAddFolder = { openFolderLauncher.launch(null) }
        )
    }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = playlistName,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            AddMusicButton(
                text = "Add music",
                onItemClick = { showAddMusicDialog = true },
                modifier = Modifier.padding(start = 16.dp)
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp, modifier = Modifier.padding(vertical = 16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SmallMenuItem(
                text = "Play",
                onItemClick = {
                    val mediaItems = songs.map { song ->
                        MediaItem.Builder()
                            .setUri(song.uri)
                            .setMediaMetadata(MediaMetadata.Builder().setTitle(song.name).setArtist(song.artist).build())
                            .build()
                    }
                    mainActivity?.controller?.setMediaItems(mediaItems)
                    mainActivity?.controller?.prepare()
                    navController.navigate("player")
                },
                modifier = Modifier.weight(1f)
            )
            SmallMenuItem(
                text = "Mix/Play",
                onItemClick = { /* TODO */ },
                modifier = Modifier.weight(1f)
            )
        }

        if (songs.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("This playlist is empty")
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(songs) { song ->
                    SongListItem(song = song, onClick = { onSongClicked(song) })
                }
            }
        }

        MenuItem(
            text = "Back to playlists",
            onItemClick = { navController.popBackStack() }
        )
    }
}

private fun getSongsForPlaylist(context: Context, playlistName: String): List<Song> {
    val sharedPref = context.getSharedPreferences("com.example.sexymusic.PLAYLIST_SONGS", Context.MODE_PRIVATE)
    val songUris = sharedPref.getStringSet(playlistName, emptySet()) ?: emptySet()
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
            null // Song URI might no longer be valid
        }
    }.also {
        retriever.release()
    }
}

private fun addSongsToPlaylist(context: Context, playlistName: String, songs: List<Song>) {
    val sharedPref = context.getSharedPreferences("com.example.sexymusic.PLAYLIST_SONGS", Context.MODE_PRIVATE)
    val existingUris = sharedPref.getStringSet(playlistName, mutableSetOf()) ?: mutableSetOf()
    val newUris = songs.map { it.uri.toString() }
    sharedPref.edit {
        putStringSet(playlistName, existingUris.apply { addAll(newUris) })
    }
}

private fun getPlaylists(context: Context): List<String> {
    val sharedPref = context.getSharedPreferences("com.example.sexymusic.PLAYLISTS", Context.MODE_PRIVATE)
    return sharedPref.getStringSet("playlists", emptySet())?.toList()?.sorted() ?: emptyList()
}

@Composable
fun CreatePlaylistDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Create New Playlist") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 25) text = it },
                label = { Text("Playlist Name") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onConfirm(text)
                    }
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddMusicButton(
    text: String,
    onItemClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,  // Ripple disabled for E-ink
                onClick = onItemClick
            )
            .border(2.dp, MaterialTheme.colorScheme.outline)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun AddMusicChoiceDialog(
    onDismiss: () -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Music") },
        text = { Text("How would you like to add music?") },
        confirmButton = {
            Button(onClick = {
                onAddFolder()
                onDismiss()
            }) {
                Text("Folder")
            }
        },
        dismissButton = {
            Button(onClick = {
                onAddFiles()
                onDismiss()
            }) {
                Text("Files")
            }
        }
    )
}
