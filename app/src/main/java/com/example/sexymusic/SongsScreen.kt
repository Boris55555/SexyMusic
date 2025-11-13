package com.example.sexymusic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.navigation.NavController

@Composable
fun SongListScreen(modifier: Modifier = Modifier, songCacheVersion: Int, onSongClicked: (Song) -> Unit, navController: NavController, mainActivity: MainActivity?) {
    val songs = songCache

    if (songs == null || songs.isEmpty()) {
        EmptyLibraryMessage(navController = navController)
    } else {
        val sortedSongs = songs.sortedBy { it.name }
        Column(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Songs total: ${songs.size}",
                    modifier = Modifier.padding(16.dp),
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = androidx.compose.material3.MaterialTheme.colorScheme.outline, thickness = 2.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SmallMenuItem(
                        text = "Play",
                        onItemClick = { 
                            val mediaItems = sortedSongs.map { song ->
                                MediaItem.Builder()
                                    .setUri(song.uri)
                                    .setMediaMetadata(MediaMetadata.Builder().setTitle(song.name).setArtist(song.artist).build())
                                    .build()
                            }
                            mainActivity?.controller?.setMediaItems(mediaItems)
                            mainActivity?.controller?.prepare()
                            mainActivity?.controller?.play()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SmallMenuItem(
                        text = "Mix/Play",
                        onItemClick = { /* TODO */ },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyColumn {
                    items(sortedSongs) { song ->
                        SongListItem(song = song, onClick = { onSongClicked(song) })
                    }
                }
            }
            
            Column(modifier = Modifier.padding(16.dp)) {
                MenuItem(
                    text = "Back to mainscreen",
                    onItemClick = { navController.popBackStack() }
                )
            }
        }
    }
}