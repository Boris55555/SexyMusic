package com.example.sexymusic

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.sexymusic.ui.theme.SexyMusicTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SCANNING_CHANNEL_ID = "scanning_channel"
private const val SCANNING_NOTIFICATION_ID = 456

data class Song(
    val uri: Uri,
    val name: String,
    val artist: String?,
    val album: String?,
    val duration: Long?
)

internal var songCache: List<Song>? = null

class MainActivity : ComponentActivity() {

    internal var controllerFuture: com.google.common.util.concurrent.ListenableFuture<androidx.media3.session.MediaController>? = null
    val controller: androidx.media3.session.MediaController?
        get() = if (controllerFuture?.isDone == true) controllerFuture?.get() else null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        createScanningNotificationChannel()
        setContent {
            SexyMusicTheme {
                MainApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = androidx.media3.session.MediaController.Builder(this, sessionToken).buildAsync()
    }

    override fun onStop() {
        super.onStop()
        controllerFuture?.let { androidx.media3.session.MediaController.releaseFuture(it) }
    }

    private fun createScanningNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Music Scanning"
            val descriptionText = "Shows progress when scanning for music"
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(SCANNING_CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}

@Composable
fun MainApp() {
    val context = LocalContext.current
    val mainActivity = context as? MainActivity
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()

    var mediaController by remember { mutableStateOf<androidx.media3.session.MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentSong by remember { mutableStateOf<MediaItem?>(null) }

    LaunchedEffect(mainActivity) {
        mainActivity?.controllerFuture?.addListener({
            mediaController = mainActivity.controller
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(mediaController) {
        val player = mediaController ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentSong = mediaItem
            }
        }
        player.addListener(listener)

        currentSong = player.currentMediaItem
        isPlaying = player.isPlaying

        onDispose {
            player.removeListener(listener)
        }
    }

    var isScanning by remember { mutableStateOf(false) }
    var songsFound by remember { mutableStateOf(0) }
    var songCacheVersion by remember { mutableStateOf(0) }
    var showMusicAddedMessage by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (songCache == null) {
            songCache = withContext(Dispatchers.IO) {
                loadMusicLibrary(context)
            }
            if (songCache?.isNotEmpty() == true) {
                songCacheVersion++
            }
        }
    }

    val directoryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri ->
            uri?.let {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.getSharedPreferences("com.example.sexymusic.PREFERENCES", Context.MODE_PRIVATE).edit().putString("music_library_uri", it.toString()).apply()
                songCache = null
                songCacheVersion++
                songsFound = 0
                isScanning = true
                coroutineScope.launch(Dispatchers.IO) {
                    val notificationManager = NotificationManagerCompat.from(context)
                    val builder = NotificationCompat.Builder(context, SCANNING_CHANNEL_ID).apply {
                        setContentTitle("Scanning Music")
                        setContentText("Starting scan...")
                        setSmallIcon(R.drawable.ic_notification)
                        priority = NotificationCompat.PRIORITY_LOW
                        setOngoing(true)
                    }
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                        notificationManager.notify(SCANNING_NOTIFICATION_ID, builder.build())
                    }
                    val songs = getSongsFromDirectory(context, it) {
                        songsFound++
                        builder.setContentText("Found $songsFound songs")
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                            notificationManager.notify(SCANNING_NOTIFICATION_ID, builder.build())
                        }
                    }
                    saveMusicLibrary(context, songs)
                    withContext(Dispatchers.Main) {
                        songCache = songs
                        isScanning = false
                        songCacheVersion++
                        showMusicAddedMessage = true
                        navController.popBackStack()
                        Toast.makeText(context, "Music library updated!", Toast.LENGTH_SHORT).show()
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                            builder.setContentTitle("Scan Complete").setContentText("Found $songsFound songs.").setOngoing(false)
                            notificationManager.notify(SCANNING_NOTIFICATION_ID, builder.build())
                        }
                    }
                }
            }
        }
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                directoryPickerLauncher.launch(null)
            } else {
                Toast.makeText(context, "Permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    )

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = "main",
                modifier = Modifier.padding(innerPadding),
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None }
            ) {
                composable("main") {
                    MainScreen(
                        navController = navController,
                        showMusicAddedMessage = showMusicAddedMessage,
                        onClearMusicAddedMessage = { showMusicAddedMessage = false }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        navController = navController,
                        onMusicLibraryClicked = {
                            val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Manifest.permission.READ_MEDIA_AUDIO
                            } else {
                                Manifest.permission.READ_EXTERNAL_STORAGE
                            }
                            when {
                                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED -> {
                                    directoryPickerLauncher.launch(null)
                                }
                                else -> {
                                    permissionLauncher.launch(permission)
                                }
                            }
                        }
                    )
                }
                composable("songs") {
                    SongListScreen(
                        songCacheVersion = songCacheVersion,
                        onSongClicked = { song ->
                            val mediaItem = MediaItem.Builder()
                                .setUri(song.uri)
                                .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(song.name).setArtist(song.artist).build())
                                .build()
                            mediaController?.setMediaItem(mediaItem)
                            mediaController?.prepare()
                            navController.navigate("player")
                        },
                        navController = navController,
                        mainActivity = mainActivity
                    )
                }
                composable("albums") {
                    AlbumsScreen(
                        songCacheVersion = songCacheVersion,
                        navController = navController,
                        mainActivity = mainActivity
                    )
                }
                composable("artists") {
                    ArtistsScreen(
                        songCacheVersion = songCacheVersion,
                        navController = navController
                    )
                }
                composable("playlists") {
                    PlaylistsScreen(navController = navController, mainActivity = mainActivity)
                }
                composable(
                    "playlist_songs/{playlistName}",
                    arguments = listOf(navArgument("playlistName") { type = NavType.StringType })
                ) { backStackEntry ->
                    PlaylistSongsScreen(
                        playlistName = backStackEntry.arguments?.getString("playlistName") ?: "",
                        navController = navController,
                        onSongClicked = { song ->
                            val mediaItem = MediaItem.Builder()
                                .setUri(song.uri)
                                .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(song.name).setArtist(song.artist).build())
                                .build()
                            mediaController?.setMediaItem(mediaItem)
                            mediaController?.prepare()
                            navController.navigate("player")
                        },
                        mainActivity = mainActivity
                    )
                }
                composable(
                    "album_songs/{albumName}",
                    arguments = listOf(navArgument("albumName") { type = NavType.StringType })
                ) { backStackEntry ->
                    AlbumSongsScreen(
                        albumName = backStackEntry.arguments?.getString("albumName") ?: "",
                        navController = navController,
                        onSongClicked = { song ->
                            val mediaItem = MediaItem.Builder()
                                .setUri(song.uri)
                                .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(song.name).setArtist(song.artist).build())
                                .build()
                            mediaController?.setMediaItem(mediaItem)
                            mediaController?.prepare()
                            navController.navigate("player")
                        },
                        mainActivity = mainActivity
                    )
                }
                composable("player") {
                    PlayerScreen(
                        navController = navController,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onPlayPause = {
                            if (mediaController?.isPlaying == true) {
                                mediaController?.pause()
                            } else {
                                mediaController?.play()
                            }
                        },
                        onNext = { mediaController?.seekToNextMediaItem() },
                        onPrevious = { mediaController?.seekToPreviousMediaItem() }
                    )
                }
            }
            if (isScanning) {
                GettingMusicDialog(songsFound = songsFound)
            }
        }
    }
}

@Composable
fun GettingMusicDialog(modifier: Modifier = Modifier, songsFound: Int) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .background(MaterialTheme.colorScheme.background)
                .border(2.dp, MaterialTheme.colorScheme.outline)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Scanning for music...", fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = "Found $songsFound songs",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier, 
    navController: NavController, 
    showMusicAddedMessage: Boolean,
    onClearMusicAddedMessage: () -> Unit
) {
    val context = LocalContext.current
    val menuItems = listOf("Albums", "Artists", "Songs", "Playlists", "Settings", "Close")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        Image(
            painter = painterResource(id = R.mipmap.sexyicon),
            contentDescription = "App Logo",
            modifier = Modifier.size(80.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        if (showMusicAddedMessage) {
            Text(
                text = "Music added",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            menuItems.forEach { item ->
                MenuItem(
                    text = item,
                    onItemClick = {
                        onClearMusicAddedMessage()
                        when (item) {
                            "Albums" -> navController.navigate("albums")
                            "Artists" -> navController.navigate("artists")
                            "Songs" -> navController.navigate("songs")
                            "Playlists" -> navController.navigate("playlists")
                            "Settings" -> navController.navigate("settings")
                            "Close" -> (context as? Activity)?.finish()
                        }
                    }
                )
            }
        }
    }
}