package com.example.sexymusic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

@Composable
fun ArtistsScreen(modifier: Modifier = Modifier, songCacheVersion: Int, navController: NavController) {
    val songs = songCache

    if (songs == null || songs.isEmpty()) {
        EmptyLibraryMessage(navController = navController)
    } else {
        val artists = songs
            .mapNotNull { it.artist }
            .distinct()
            .sorted()

        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Total artists: ${artists.size}",
                    modifier = Modifier.padding(bottom = 16.dp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp)
                LazyColumn {
                    items(artists) { artist ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null, // Ripple disabled for E-ink
                                    onClick = { /* TODO: Navigate to artist songs */ }
                                )
                                .padding(16.dp)
                        ) {
                            Text(
                                text = artist,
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