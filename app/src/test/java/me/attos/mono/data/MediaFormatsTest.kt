package me.attos.mono.data

import me.attos.mono.download.MediaDownloader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaFormatsTest {

    @Test
    fun detectsPlaylistUrlsCorrectly() {
        assertTrue(MediaDownloader.looksLikePlaylist("https://www.youtube.com/playlist?list=PL12345"))
        assertTrue(MediaDownloader.looksLikePlaylist("https://www.youtube.com/watch?v=abc&list=RD123"))
        assertFalse(MediaDownloader.looksLikePlaylist("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun recognizesAllCommonAndRareAudioAndVideoFormats() {
        val validFiles = listOf(
            "track.mp3" to "audio/mpeg",
            "video_song.mp4" to "video/mp4",
            "lossless.flac" to "application/octet-stream",
            "voice.opus" to null,
            "album.m4a" to "audio/mp4",
            "studio.wav" to "audio/wav",
            "concert.mkv" to "video/x-matroska",
            "clip.webm" to "video/webm",
            "indie.ogg" to "application/octet-stream",
            "demo.aac" to null,
            "retro.MID" to null,
            "old.3gp" to null,
            "archive.wma" to null,
            "master.aiff" to null
        )
        for ((name, mime) in validFiles) {
            assertTrue("Expected $name ($mime) to be supported", MediaFormats.isSupportedMedia(name, mime))
        }
    }

    @Test
    fun rejectsNonMediaFiles() {
        val invalidFiles = listOf(
            "cover.jpg" to "image/jpeg",
            "lyrics.txt" to "text/plain",
            "notes.pdf" to "application/pdf",
            "archive.zip" to "application/zip",
            ".nomedia" to null
        )
        for ((name, mime) in invalidFiles) {
            assertFalse("Expected $name to be rejected", MediaFormats.isSupportedMedia(name, mime))
        }
    }

    @Test
    fun filtersTracksCaseAndAccentInsensitive() {
        val tracks = listOf(
            Track("1", "u1", "Canción de Invierno", "Soda Stereo", "FLAC", 210_000, "Music"),
            Track("2", "u2", "Midnight City", "M83", "MP3", 243_000, "Music"),
            Track("3", "u3", "Live Session", "Gustavo Cerati", "MP4", 315_000, "Videos")
        )
        assertEquals(1, MediaFormats.filterTracks(tracks, "cancion").size)
        assertEquals("1", MediaFormats.filterTracks(tracks, "CANCIÓN").first().id)
        assertEquals("3", MediaFormats.filterTracks(tracks, "mp4").first().id)
        assertEquals("2", MediaFormats.filterTracks(tracks, "m83").first().id)
        assertEquals(3, MediaFormats.filterTracks(tracks, "").size)
    }

    @Test
    fun formatsTimeCleanly() {
        assertEquals("00:00", MediaFormats.formatTime(0L))
        assertEquals("00:00", MediaFormats.formatTime(-500L))
        assertEquals("00:09", MediaFormats.formatTime(9_000L))
        assertEquals("03:45", MediaFormats.formatTime(225_000L))
        assertEquals("1:02:05", MediaFormats.formatTime(3_725_000L))
    }

    @Test
    fun cleansTrackTitleFromFileName() {
        assertEquals("01 Daft Punk - Instant Crush", MediaFormats.cleanTitleFromFileName("01_Daft_Punk_-_Instant_Crush.flac"))
        assertEquals("session", MediaFormats.cleanTitleFromFileName("session.mp4"))
    }
}
