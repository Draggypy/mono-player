package me.attos.mono.data

import java.text.Normalizer
import java.util.Locale

data class Track(
    val id: String,
    val uriString: String,
    val title: String,
    val artist: String,
    val format: String,
    val durationMs: Long,
    val folderName: String
)

data class MusicFolder(
    val uriString: String,
    val displayName: String
)

object MediaFormats {
    /**
     * Complete set of audio and video-as-audio extensions decoded natively by Media3 / ExoPlayer.
     * Matching by extension in addition to MIME type guarantees playback even when Android SAF
     * reports application/octet-stream for .flac, .opus, .mkv, .m4a, etc.
     */
    val SUPPORTED_EXTENSIONS: Set<String> = setOf(
        "mp3", "mp4", "m4a", "m4b", "aac",
        "flac", "ogg", "oga", "opus", "wav",
        "webm", "mkv", "mka", "3gp", "3gpp",
        "amr", "wma", "aiff", "aif", "alac",
        "mov", "mid", "midi"
    )

    private val SUPPORTED_VIDEO_MIMES: Set<String> = setOf(
        "video/mp4",
        "video/webm",
        "video/x-matroska",
        "video/3gpp",
        "video/quicktime",
        "video/mp2t"
    )

    fun extractExtension(fileName: String?): String {
        if (fileName.isNullOrBlank()) return ""
        val dot = fileName.lastIndexOf('.')
        if (dot < 0 || dot == fileName.lastIndex) return ""
        return fileName.substring(dot + 1).lowercase(Locale.ROOT).trim()
    }

    fun isSupportedMedia(fileName: String?, mimeType: String?): Boolean {
        val ext = extractExtension(fileName)
        if (ext in SUPPORTED_EXTENSIONS) return true
        val mime = mimeType?.lowercase(Locale.ROOT)?.trim() ?: return false
        if (mime.startsWith("audio/")) return true
        return mime in SUPPORTED_VIDEO_MIMES
    }

    fun formatBadge(fileName: String?, mimeType: String?): String {
        val ext = extractExtension(fileName)
        if (ext.isNotEmpty()) return ext.uppercase(Locale.ROOT)
        val mime = mimeType?.lowercase(Locale.ROOT) ?: return "AUDIO"
        return when {
            "mpeg" in mime -> "MP3"
            "mp4" in mime -> "MP4"
            "flac" in mime -> "FLAC"
            "ogg" in mime -> "OGG"
            "opus" in mime -> "OPUS"
            "wav" in mime -> "WAV"
            "webm" in mime -> "WEBM"
            "matroska" in mime -> "MKV"
            else -> "AUDIO"
        }
    }

    fun cleanTitleFromFileName(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        return base.replace('_', ' ').trim().ifEmpty { fileName }
    }

    fun normalizeForSearch(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
            .trim()
    }

    fun filterTracks(tracks: List<Track>, query: String): List<Track> {
        val normQuery = normalizeForSearch(query)
        if (normQuery.isEmpty()) return tracks
        return tracks.filter { track ->
            normalizeForSearch(track.title).contains(normQuery) ||
                normalizeForSearch(track.artist).contains(normQuery) ||
                normalizeForSearch(track.format).contains(normQuery)
        }
    }

    fun formatTime(ms: Long): String {
        if (ms <= 0L) return "00:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
