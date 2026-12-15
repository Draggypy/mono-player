package me.attos.mono.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

enum class DownloadMode {
    AUDIO,
    VIDEO
}

data class DownloadResult(
    val savedFiles: List<String>,
    val error: String? = null
)

object MediaDownloader {

    @Volatile
    private var initialized = false
    private const val ACTIVE_PROCESS_ID = "mono_active_dl"

    fun looksLikePlaylist(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return "list=" in lower || "/playlist" in lower
    }

    suspend fun ensureInitialized(context: Context) = withContext(Dispatchers.IO) {
        if (!initialized) {
            YoutubeDL.getInstance().init(context.applicationContext)
            initialized = true
        }
    }

    fun cancelActive() {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(ACTIVE_PROCESS_ID)
        }
    }

    suspend fun updateEngine(context: Context): String = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val status = YoutubeDL.getInstance().updateYoutubeDL(
            context.applicationContext,
            YoutubeDL.UpdateChannel._STABLE
        )
        when (status) {
            YoutubeDL.UpdateStatus.DONE -> "Motor actualizado."
            YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Motor al día."
            else -> "Sin cambios."
        }
    }

    suspend fun download(
        context: Context,
        rawUrl: String,
        mode: DownloadMode,
        downloadPlaylist: Boolean,
        targetFolderUri: Uri?,
        onProgress: (percent: Float, statusLine: String) -> Unit
    ): DownloadResult = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            return@withContext DownloadResult(emptyList(), "Pegá un enlace válido (https://...).")
        }

        val workDir = File(context.cacheDir, "mono_dl_${System.currentTimeMillis()}")
        workDir.mkdirs()

        try {
            onProgress(0f, "Iniciando motor...")
            ensureInitialized(context)

            val request = YoutubeDLRequest(url)
            request.addOption("-o", File(workDir, "%(title).120B.%(ext)s").absolutePath)
            request.addOption("--restrict-filenames")
            request.addOption("--no-mtime")
            request.addOption("--ignore-errors")

            if (downloadPlaylist) {
                request.addOption("--yes-playlist")
            } else {
                request.addOption("--no-playlist")
            }

            when (mode) {
                DownloadMode.AUDIO -> {
                    // Direct native audio streams (M4A/OPUS/WEBM/MP3) playable immediately by Media3
                    request.addOption("-f", "bestaudio[ext=m4a]/bestaudio[ext=webm]/bestaudio/best")
                }
                DownloadMode.VIDEO -> {
                    // Direct progressive MP4 stream playable immediately by Media3
                    request.addOption("-f", "best[ext=mp4]/best")
                }
            }

            onProgress(0.02f, if (downloadPlaylist) "Leyendo playlist..." else "Conectando...")

            YoutubeDL.getInstance().execute(request, ACTIVE_PROCESS_ID) { progress, _, line ->
                val cleanLine = line.trim().take(90)
                val pct = if (progress >= 0f) (progress / 100f).coerceIn(0f, 1f) else -1f
                onProgress(pct, cleanLine.ifBlank { "Descargando..." })
            }

            val downloaded = workDir.listFiles()
                ?.filter { it.isFile && it.length() > 0L && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                ?.sortedBy { it.name.lowercase(Locale.ROOT) }
                ?: emptyList()

            if (downloaded.isEmpty()) {
                return@withContext DownloadResult(
                    emptyList(),
                    "No se pudo descargar el archivo. Probá actualizar el motor o revisar el enlace."
                )
            }

            onProgress(0.98f, "Guardando en tu carpeta...")
            val savedNames = mutableListOf<String>()
            for (file in downloaded) {
                val ok = if (targetFolderUri != null) {
                    saveToSafFolder(context, targetFolderUri, file)
                } else {
                    saveToPublicMusic(context, file)
                }
                if (ok) savedNames.add(file.name)
            }

            onProgress(1f, "Listo: ${savedNames.size} archivo(s) guardado(s).")
            DownloadResult(savedNames, null)
        } catch (t: Throwable) {
            val msg = t.message?.take(140) ?: "Error al descargar."
            DownloadResult(emptyList(), msg)
        } finally {
            runCatching { workDir.deleteRecursively() }
        }
    }

    private fun guessMime(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "mp4" -> "video/mp4"
            "webm" -> "audio/webm"
            "opus", "ogg" -> "audio/ogg"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            else -> "application/octet-stream"
        }
    }

    private fun saveToSafFolder(context: Context, treeUri: Uri, source: File): Boolean {
        val dir = DocumentFile.fromTreeUri(context, treeUri) ?: return false
        if (!dir.exists() || !dir.canWrite()) return false
        // Avoid duplicate overwrite conflict by removing existing same-name file if present
        dir.findFile(source.name)?.delete()
        val dest = dir.createFile(guessMime(source.name), source.name) ?: return false
        context.contentResolver.openOutputStream(dest.uri)?.use { out ->
            source.inputStream().use { input -> input.copyTo(out) }
        } ?: return false
        return true
    }

    private fun saveToPublicMusic(context: Context, source: File): Boolean {
        val resolver = context.contentResolver
        val isVideo = source.name.endsWith(".mp4", ignoreCase = true)
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (isVideo) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, source.name)
            put(MediaStore.MediaColumns.MIME_TYPE, guessMime(source.name))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rel = if (isVideo) "${Environment.DIRECTORY_MOVIES}/Mono" else "${Environment.DIRECTORY_MUSIC}/Mono"
                put(MediaStore.MediaColumns.RELATIVE_PATH, rel)
            }
        }
        val uri = resolver.insert(collection, values) ?: return false
        resolver.openOutputStream(uri)?.use { out ->
            source.inputStream().use { input -> input.copyTo(out) }
        } ?: return false
        return true
    }
}
