package me.attos.mono.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FolderLibraryRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSavedFolders(): List<MusicFolder> {
        val raw = prefs.getStringSet(KEY_FOLDERS, emptySet()) ?: emptySet()
        return raw.mapNotNull { uriStr ->
            val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@mapNotNull null
            MusicFolder(
                uriString = uriStr,
                displayName = extractFolderLabel(uri)
            )
        }.sortedBy { it.displayName.lowercase() }
    }

    fun addFolder(treeUri: Uri): List<MusicFolder> {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        val current = prefs.getStringSet(KEY_FOLDERS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(treeUri.toString())
        prefs.edit().putStringSet(KEY_FOLDERS, current).apply()
        return getSavedFolders()
    }

    fun removeFolder(uriString: String): List<MusicFolder> {
        val current = prefs.getStringSet(KEY_FOLDERS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.remove(uriString)
        prefs.edit().putStringSet(KEY_FOLDERS, current).apply()
        return getSavedFolders()
    }

    fun replaceFolders(treeUri: Uri): List<MusicFolder> {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        prefs.edit().putStringSet(KEY_FOLDERS, setOf(treeUri.toString())).apply()
        return getSavedFolders()
    }

    suspend fun scanSavedFolders(): List<Track> = withContext(Dispatchers.IO) {
        val folders = getSavedFolders()
        val seenUris = HashSet<String>()
        val collected = mutableListOf<Track>()

        for (folder in folders) {
            val treeUri = runCatching { Uri.parse(folder.uriString) }.getOrNull() ?: continue
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: continue
            if (!rootDoc.exists() || !rootDoc.canRead()) continue
            scanDirectoryRecursive(rootDoc, folder.displayName, seenUris, collected, depth = 0)
        }

        collected.sortedBy { MediaFormats.normalizeForSearch(it.title) }
    }

    private fun scanDirectoryRecursive(
        dir: DocumentFile,
        rootFolderName: String,
        seenUris: MutableSet<String>,
        out: MutableList<Track>,
        depth: Int
    ) {
        if (depth > MAX_DEPTH) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (doc in children) {
            val name = doc.name ?: continue
            if (name.startsWith(".")) continue
            if (doc.isDirectory) {
                scanDirectoryRecursive(doc, rootFolderName, seenUris, out, depth + 1)
            } else if (doc.isFile && MediaFormats.isSupportedMedia(name, doc.type)) {
                val uriStr = doc.uri.toString()
                if (!seenUris.add(uriStr)) continue
                val meta = readMetadataSafe(doc.uri, name)
                out.add(
                    Track(
                        id = uriStr,
                        uriString = uriStr,
                        title = meta.title,
                        artist = meta.artist,
                        format = MediaFormats.formatBadge(name, doc.type),
                        durationMs = meta.durationMs,
                        folderName = rootFolderName
                    )
                )
            }
        }
    }

    private data class FastMeta(
        val title: String,
        val artist: String,
        val durationMs: Long
    )

    private fun readMetadataSafe(uri: Uri, fileName: String): FastMeta {
        val fallbackTitle = MediaFormats.cleanTitleFromFileName(fileName)
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val embeddedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val embeddedArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: ""
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L
            FastMeta(
                title = embeddedTitle ?: fallbackTitle,
                artist = embeddedArtist,
                durationMs = durationMs
            )
        } catch (_: Throwable) {
            FastMeta(title = fallbackTitle, artist = "", durationMs = 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractFolderLabel(uri: Uri): String {
        val doc = DocumentFile.fromTreeUri(context, uri)
        val docName = doc?.name?.trim()
        if (!docName.isNullOrEmpty()) return docName
        val decoded = Uri.decode(uri.lastPathSegment ?: uri.toString())
        return decoded.substringAfterLast(':').substringAfterLast('/').ifBlank { "Música" }
    }

    companion object {
        private const val PREFS_NAME = "mono_library_prefs"
        private const val KEY_FOLDERS = "selected_folder_uris"
        private const val MAX_DEPTH = 6
    }
}
