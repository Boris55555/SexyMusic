package com.example.sexymusic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.navigation.NavController

@Composable
fun AlbumsScreen(modifier: Modifier = Modifier, songCacheVersion: Int, navController: NavController, mainActivity: MainActivity?) {
    val songs = songCache

    if (songs == null || songs.isEmpty()) {
        EmptyLibraryMessage(navController = navController)
    } else {
        val albums = songs
            .mapNotNull { it.album }
            .distinct()
            .sorted()

        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Total albums: ${albums.size}",
                    modifier = Modifier.padding(bottom = 16.dp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp)
                LazyColumn {
                    items(albums) { album ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null, // For E-ink
                                    onClick = { navController.navigate("album_songs/$album") }
                                )
                                .padding(16.dp)
                        ) {
                            Text(
                                text = album,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                    }
                }
            }
             MenuItem(
                text = "Back to mainscreen",
                onItemClick = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun AlbumSongsScreen(
    modifier: Modifier = Modifier,
    albumName: String,
    navController: NavController,
    onSongClicked: (Song) -> Unit,
    mainActivity: MainActivity?
) {
    val songsForAlbum = songCache?.filter { it.album == albumName }?.sortedBy { it.name }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = albumName,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SmallMenuItem(
                text = "Play",
                onItemClick = { 
                    if (songsForAlbum != null) {
                        val mediaItems = songsForAlbum.map { song ->
                            MediaItem.Builder()
                                .setUri(song.uri)
                                .setMediaMetadata(MediaMetadata.Builder().setTitle(song.name).setArtist(song.artist).build())
                                .build()
                        }
                        mainActivity?.controller?.setMediaItems(mediaItems)
                        mainActivity?.controller?.prepare()
                        mainActivity?.controller?.play()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            SmallMenuItem(
                text = "Mix/Play",
                onItemClick = { /* TODO */ },
                modifier = Modifier.weight(1f)
            )
        }

        if (songsForAlbum.isNullOrEmpty()) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("This album is empty")
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(songsForAlbum) { song ->
                    SongListItem(song = song, onClick = { onSongClicked(song) })
                }
            }
        }

        Column(modifier = Modifier.padding(16.dp)) {
            MenuItem(
                text = "Back to albums",
                onItemClick = { navController.popBackStack() }
            )
        }
    }
}