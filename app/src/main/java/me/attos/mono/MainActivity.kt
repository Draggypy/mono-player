package me.attos.mono

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.attos.mono.data.FolderLibraryRepository
import me.attos.mono.data.MediaFormats
import me.attos.mono.data.MusicFolder
import me.attos.mono.data.Track
import me.attos.mono.playback.PlaybackService
import me.attos.mono.ui.components.DownloadSection
import me.attos.mono.ui.components.RetroTapeDeck
import me.attos.mono.ui.theme.MonoColors
import me.attos.mono.ui.theme.MonoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            MonoTheme {
                MonoApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonoApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { FolderLibraryRepository(context) }

    var folders by remember { mutableStateOf(repo.getSavedFolders()) }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showFolderSheet by remember { mutableStateOf(false) }
    var showDownloadView by remember { mutableStateOf(false) }

    // Media3 controller state
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentMediaId by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_ALL) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }

    // Request notification permission on Android 13+ so lockscreen controls appear
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Bind MediaController to PlaybackService
    DisposableEffect(context) {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        var playerListener: Player.Listener? = null

        controllerFuture.addListener(
            {
                val mc = runCatching { controllerFuture.get() }.getOrNull() ?: return@addListener
                controller = mc
                mc.repeatMode = repeatMode
                isPlaying = mc.isPlaying
                currentMediaId = mc.currentMediaItem?.mediaId
                durationMs = mc.duration.coerceAtLeast(0L)
                currentPositionMs = mc.currentPosition.coerceAtLeast(0L)
                shuffleEnabled = mc.shuffleModeEnabled

                val listener = object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        currentMediaId = mediaItem?.mediaId
                        durationMs = mc.duration.coerceAtLeast(0L)
                        currentPositionMs = mc.currentPosition.coerceAtLeast(0L)
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_READY) {
                            durationMs = mc.duration.coerceAtLeast(0L)
                        }
                    }

                    override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                        shuffleEnabled = enabled
                    }

                    override fun onRepeatModeChanged(mode: Int) {
                        repeatMode = mode
                    }
                }
                playerListener = listener
                mc.addListener(listener)
            },
            MoreExecutors.directExecutor()
        )

        onDispose {
            playerListener?.let { controller?.removeListener(it) }
            MediaController.releaseFuture(controllerFuture)
            controller = null
        }
    }

    // Smooth playback position ticker
    LaunchedEffect(controller, isPlaying) {
        while (true) {
            val mc = controller
            if (mc != null && !isSeeking) {
                currentPositionMs = mc.currentPosition.coerceAtLeast(0L)
                val d = mc.duration
                if (d > 0L) durationMs = d
            }
            delay(if (isPlaying) 250L else 600L)
        }
    }

    fun refreshLibrary() {
        scope.launch {
            isScanning = true
            tracks = repo.scanSavedFolders()
            isScanning = false
        }
    }

    LaunchedEffect(folders) {
        if (folders.isNotEmpty()) {
            refreshLibrary()
        } else {
            tracks = emptyList()
        }
    }

    // SAF folder picker (only reads user-selected folders, never WhatsApp/system junk)
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            folders = repo.addFolder(uri)
        }
    }

    val filteredTracks = remember(tracks, searchQuery) {
        MediaFormats.filterTracks(tracks, searchQuery)
    }

    val currentTrack = remember(tracks, currentMediaId) {
        tracks.firstOrNull { it.id == currentMediaId }
    }

    fun playFromList(list: List<Track>, startIndex: Int) {
        val mc = controller ?: return
        if (list.isEmpty() || startIndex !in list.indices) return
        val items = list.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(Uri.parse(track.uriString))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist.ifBlank { track.folderName })
                        .build()
                )
                .build()
        }
        mc.setMediaItems(items, startIndex, 0L)
        mc.prepare()
        mc.play()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoColors.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (folders.isEmpty() && !showDownloadView) {
            EmptyOnboardingScreen(
                onPickFolder = { folderPickerLauncher.launch(null) },
                onOpenDownloads = { showDownloadView = true }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Minimalist Header: wordmark + 2 icon-only buttons (Player/Download + Folder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "mono.",
                            color = MonoColors.AccentWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.8).sp,
                            modifier = Modifier.clickable { showDownloadView = false }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (showDownloadView) {
                                "descargas"
                            } else if (isScanning) {
                                "escaneando..."
                            } else {
                                "${tracks.size} pistas"
                            },
                            color = MonoColors.InkMuted,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Icon 1: Player / Link Downloader (no text, clean CRM-style pill)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (showDownloadView) MonoColors.AccentWhite else MonoColors.Surface2
                                )
                                .clickable { showDownloadView = !showDownloadView },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartDisplay,
                                contentDescription = "Descargar",
                                tint = if (showDownloadView) MonoColors.Black else MonoColors.InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Icon 2: Music Folders (no text)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MonoColors.Surface2)
                                .clickable { showFolderSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = "Carpetas",
                                tint = MonoColors.InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                if (showDownloadView) {
                    val primaryFolder = folders.firstOrNull()
                    DownloadSection(
                        targetFolderUri = primaryFolder?.let { runCatching { Uri.parse(it.uriString) }.getOrNull() },
                        targetFolderName = primaryFolder?.displayName,
                        onDownloadCompleted = { refreshLibrary() },
                        modifier = Modifier.weight(1f)
                    )
                } else {

                // Cinematic Retro Tape Deck + Minimal Player Controls
                val effectiveDuration = if (durationMs > 0L) durationMs else (currentTrack?.durationMs ?: 0L)
                val progress = if (effectiveDuration > 0L) {
                    (currentPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
                } else 0f

                RetroTapeDeck(
                    isPlaying = isPlaying,
                    progress = if (isSeeking) seekSliderValue else progress,
                    formatBadge = currentTrack?.format ?: "READY"
                )

                // Track info + seekbar + 5 clean controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = currentTrack?.title ?: "Elegí una pista para reproducir",
                        color = if (currentTrack != null) MonoColors.AccentWhite else MonoColors.InkMuted,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!currentTrack?.artist.isNullOrBlank()) {
                        Text(
                            text = currentTrack!!.artist,
                            color = MonoColors.InkSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Slider(
                        value = if (isSeeking) seekSliderValue else progress,
                        onValueChange = { value ->
                            isSeeking = true
                            seekSliderValue = value
                        },
                        onValueChangeFinished = {
                            val target = (seekSliderValue * effectiveDuration).toLong()
                            controller?.seekTo(target)
                            currentPositionMs = target
                            isSeeking = false
                        },
                        enabled = currentTrack != null && effectiveDuration > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = MonoColors.AccentWhite,
                            activeTrackColor = MonoColors.AccentWhite,
                            inactiveTrackColor = MonoColors.TrackLine,
                            disabledThumbColor = MonoColors.InkMuted,
                            disabledActiveTrackColor = MonoColors.TrackLine,
                            disabledInactiveTrackColor = MonoColors.Surface2
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val shownPos = if (isSeeking) (seekSliderValue * effectiveDuration).toLong() else currentPositionMs
                        Text(
                            text = MediaFormats.formatTime(shownPos),
                            color = MonoColors.InkMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = MediaFormats.formatTime(effectiveDuration),
                            color = MonoColors.InkMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // 5 essential controls only
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Aleatorio",
                                tint = if (shuffleEnabled) MonoColors.AccentWhite else MonoColors.InkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { controller?.seekToPrevious() },
                            enabled = currentTrack != null
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Anterior",
                                tint = if (currentTrack != null) MonoColors.InkPrimary else MonoColors.InkMuted,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MonoColors.AccentWhite)
                                .clickable {
                                    val mc = controller ?: return@clickable
                                    if (currentTrack == null) {
                                        if (filteredTracks.isNotEmpty()) {
                                            playFromList(filteredTracks, 0)
                                        }
                                    } else if (mc.isPlaying) {
                                        mc.pause()
                                    } else {
                                        mc.play()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                tint = MonoColors.Black,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(
                            onClick = { controller?.seekToNext() },
                            enabled = currentTrack != null
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Siguiente",
                                tint = if (currentTrack != null) MonoColors.InkPrimary else MonoColors.InkMuted,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                controller?.let { mc ->
                                    mc.repeatMode = when (mc.repeatMode) {
                                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                        Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_OFF
                                        else -> Player.REPEAT_MODE_ALL
                                    }
                                }
                            }
                        ) {
                            val icon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            }
                            val tint = if (repeatMode == Player.REPEAT_MODE_OFF) {
                                MonoColors.InkMuted
                            } else {
                                MonoColors.AccentWhite
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = "Repetir",
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Minimalist Search Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MonoColors.Surface2)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MonoColors.InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Buscar música...",
                                color = MonoColors.InkMuted,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MonoColors.InkPrimary,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(MonoColors.AccentWhite),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Limpiar",
                            tint = MonoColors.InkSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }

                // Track List
                if (isScanning && tracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MonoColors.AccentWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else if (filteredTracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tracks.isEmpty()) {
                                "No se encontraron audios en la carpeta elegida.\nProbá elegir otra carpeta arriba."
                            } else {
                                "Sin coincidencias para \"$searchQuery\""
                            },
                            color = MonoColors.InkMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        itemsIndexed(filteredTracks, key = { _, item -> item.id }) { index, track ->
                            val isActive = track.id == currentMediaId
                            TrackRow(
                                track = track,
                                isActive = isActive,
                                onClick = { playFromList(filteredTracks, index) }
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (showFolderSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFolderSheet = false },
            sheetState = sheetState,
            containerColor = MonoColors.Surface1,
            contentColor = MonoColors.InkPrimary
        ) {
            FolderSheetContent(
                folders = folders,
                onAddFolder = {
                    showFolderSheet = false
                    folderPickerLauncher.launch(null)
                },
                onRemoveFolder = { uriStr ->
                    folders = repo.removeFolder(uriStr)
                    if (folders.isEmpty()) showFolderSheet = false
                }
            )
        }
    }
}

@Composable
private fun EmptyOnboardingScreen(
    onPickFolder: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "mono.",
            color = MonoColors.AccentWhite,
            fontSize = 38.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.5).sp
        )
        Spacer(modifier = Modifier.height(22.dp))
        RetroTapeDeck(
            isPlaying = false,
            progress = 0.35f,
            formatBadge = "MP3 · MP4 · FLAC · OGG"
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Elegí únicamente la carpeta donde guardás tu música.\nSin audios de WhatsApp ni ruido del teléfono.",
            color = MonoColors.InkSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(26.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MonoColors.AccentWhite)
                .clickable(onClick = onPickFolder)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = MonoColors.Black,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Elegir carpeta de música",
                color = MonoColors.Black,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MonoColors.Surface2)
                .clickable(onClick = onOpenDownloads)
                .padding(horizontal = 20.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SmartDisplay,
                contentDescription = null,
                tint = MonoColors.InkPrimary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = "Descargar desde enlace",
                color = MonoColors.InkPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TrackRow(
    track: Track,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) MonoColors.Surface3 else MonoColors.Surface1)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isActive) MonoColors.AccentWhite else MonoColors.Surface4)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isActive) MonoColors.AccentWhite else MonoColors.InkPrimary,
                fontSize = 14.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = buildString {
                if (track.artist.isNotBlank()) {
                    append(track.artist)
                    append(" · ")
                }
                append(track.format)
            }
            Text(
                text = subtitle,
                color = MonoColors.InkMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (track.durationMs > 0L) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = MediaFormats.formatTime(track.durationMs),
                color = if (isActive) MonoColors.InkPrimary else MonoColors.InkMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun FolderSheetContent(
    folders: List<MusicFolder>,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = "Carpetas de música",
            color = MonoColors.AccentWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Solo se leen archivos dentro de las carpetas elegidas.",
            color = MonoColors.InkMuted,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))
        folders.forEach { folder ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MonoColors.Surface2)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MonoColors.InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = folder.displayName,
                    color = MonoColors.InkPrimary,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = { onRemoveFolder(folder.uriString) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Quitar carpeta",
                        tint = MonoColors.InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MonoColors.AccentWhite)
                .clickable(onClick = onAddFolder)
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MonoColors.Black,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Agregar otra carpeta",
                color = MonoColors.Black,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
