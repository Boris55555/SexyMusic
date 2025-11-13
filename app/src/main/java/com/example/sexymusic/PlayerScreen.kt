package com.example.sexymusic

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.navigation.NavController

@Composable
fun PlayerScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
    currentSong: MediaItem?,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Player",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Spacer(
            modifier = Modifier
                .height(1.dp)
                .fillMaxWidth()
                .background(Color.Black)
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, MaterialTheme.colorScheme.outline)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val artist = currentSong?.mediaMetadata?.artist?.toString() ?: "Unknown Artist"
            val title = currentSong?.mediaMetadata?.title?.toString() ?: "Unknown Title"
            Text(
                text = "$artist - $title",
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallPlayerMenuItem(text = "<<", onItemClick = onPrevious)
                SmallPlayerMenuItem(
                    text = if (isPlaying) "Pause" else "Play",
                    onItemClick = onPlayPause
                )
                SmallPlayerMenuItem(text = ">>", onItemClick = onNext)
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        PlayerMenuItem(
            text = "Back",
            onItemClick = { navController.popBackStack() }
        )
    }
}

@Composable
private fun PlayerMenuItem(text: String, modifier: Modifier = Modifier, onItemClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,  // Ripple disabled for E-ink
                onClick = onItemClick
            )
            .border(2.dp, MaterialTheme.colorScheme.outline)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SmallPlayerMenuItem(text: String, modifier: Modifier = Modifier, onItemClick: () -> Unit) {
    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,  // Ripple disabled for E-ink
                onClick = onItemClick
            )
            .border(2.dp, MaterialTheme.colorScheme.outline)
            .padding(8.dp), // Reduced padding for a thinner button
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
    }
}
