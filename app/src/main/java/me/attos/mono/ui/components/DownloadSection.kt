package me.attos.mono.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.attos.mono.download.DownloadMode
import me.attos.mono.download.MediaDownloader
import me.attos.mono.ui.theme.MonoColors

@Composable
fun DownloadSection(
    targetFolderUri: Uri?,
    targetFolderName: String?,
    onDownloadCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var urlText by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(DownloadMode.AUDIO) }
    var downloadPlaylist by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var recentDownloads by remember { mutableStateOf<List<String>>(emptyList()) }
    var isUpdatingEngine by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 4.dp)
    ) {
        // Minimalist URL input box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MonoColors.Surface1)
                .padding(16.dp)
        ) {
            Text(
                text = "DESCARGAR DESDE ENLACE",
                color = MonoColors.InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.8.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MonoColors.Surface2)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = MonoColors.InkMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (urlText.isEmpty()) {
                        Text(
                            text = "Pegá un enlace de música o playlist...",
                            color = MonoColors.InkMuted,
                            fontSize = 13.sp
                        )
                    }
                    BasicTextField(
                        value = urlText,
                        onValueChange = { incoming ->
                            urlText = incoming
                            if (MediaDownloader.looksLikePlaylist(incoming)) {
                                downloadPlaylist = true
                            }
                        },
                        singleLine = true,
                        enabled = !isDownloading,
                        textStyle = TextStyle(
                            color = MonoColors.InkPrimary,
                            fontSize = 13.sp
                        ),
                        cursorBrush = SolidColor(MonoColors.AccentWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (urlText.isNotEmpty() && !isDownloading) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Limpiar",
                        tint = MonoColors.InkSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { urlText = "" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mode selector: Audio / Video MP4
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModePill(
                    label = "Audio",
                    icon = Icons.Rounded.Audiotrack,
                    selected = mode == DownloadMode.AUDIO,
                    enabled = !isDownloading,
                    onClick = { mode = DownloadMode.AUDIO },
                    modifier = Modifier.weight(1f)
                )
                ModePill(
                    label = "Video MP4",
                    icon = Icons.Rounded.Videocam,
                    selected = mode == DownloadMode.VIDEO,
                    enabled = !isDownloading,
                    onClick = { mode = DownloadMode.VIDEO },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Playlist toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MonoColors.Surface2)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = if (downloadPlaylist) MonoColors.AccentWhite else MonoColors.InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Playlist completa",
                            color = MonoColors.InkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Baja todas las pistas del enlace",
                            color = MonoColors.InkMuted,
                            fontSize = 11.sp
                        )
                    }
                }
                Switch(
                    checked = downloadPlaylist,
                    onCheckedChange = { downloadPlaylist = it },
                    enabled = !isDownloading,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MonoColors.Black,
                        checkedTrackColor = MonoColors.AccentWhite,
                        uncheckedThumbColor = MonoColors.InkMuted,
                        uncheckedTrackColor = MonoColors.Surface4
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (targetFolderName != null) {
                    "Destino: carpeta \"$targetFolderName\""
                } else {
                    "Destino: Music/Mono (elegí tu carpeta arriba para sumar directo)"
                },
                color = MonoColors.InkMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary action button (Download / Cancel)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDownloading) MonoColors.Surface3 else MonoColors.AccentWhite)
                    .clickable {
                        if (isDownloading) {
                            MediaDownloader.cancelActive()
                            isDownloading = false
                            statusText = "Cancelado."
                        } else {
                            errorText = null
                            isDownloading = true
                            progress = 0f
                            statusText = "Preparando..."
                            scope.launch {
                                val res = MediaDownloader.download(
                                    context = context,
                                    rawUrl = urlText,
                                    mode = mode,
                                    downloadPlaylist = downloadPlaylist,
                                    targetFolderUri = targetFolderUri,
                                    onProgress = { pct, line ->
                                        if (pct >= 0f) progress = pct
                                        statusText = line
                                    }
                                )
                                isDownloading = false
                                if (res.error != null) {
                                    errorText = res.error
                                } else {
                                    recentDownloads = (res.savedFiles + recentDownloads).take(25)
                                    urlText = ""
                                    onDownloadCompleted()
                                }
                            }
                        }
                    }
                    .padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isDownloading) Icons.Rounded.Close else Icons.Rounded.Download,
                    contentDescription = null,
                    tint = if (isDownloading) MonoColors.InkPrimary else MonoColors.Black,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isDownloading) "Cancelar" else "Descargar",
                    color = if (isDownloading) MonoColors.InkPrimary else MonoColors.Black,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isDownloading || statusText.isNotEmpty() || errorText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = progress.coerceIn(0f, 1f),
                        color = MonoColors.AccentWhite,
                        trackColor = MonoColors.TrackLine,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = errorText ?: statusText,
                    color = if (errorText != null) MonoColors.InkPrimary else MonoColors.InkSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Subtle engine updater row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (recentDownloads.isEmpty()) "DESCARGAS RECIENTES" else "DESCARGADOS (${recentDownloads.size})",
                color = MonoColors.InkMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.4.sp
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MonoColors.Surface2)
                    .clickable(enabled = !isDownloading && !isUpdatingEngine) {
                        isUpdatingEngine = true
                        statusText = "Actualizando motor..."
                        scope.launch {
                            statusText = runCatching {
                                MediaDownloader.updateEngine(context)
                            }.getOrElse { "No se pudo actualizar." }
                            isUpdatingEngine = false
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = MonoColors.InkSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (isUpdatingEngine) "Actualizando..." else "Actualizar motor",
                    color = MonoColors.InkSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(recentDownloads) { fileName ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MonoColors.Surface1)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = MonoColors.AccentWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = fileName,
                        color = MonoColors.InkPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MonoColors.AccentWhite else MonoColors.Surface2)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MonoColors.Black else MonoColors.InkSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) MonoColors.Black else MonoColors.InkSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
