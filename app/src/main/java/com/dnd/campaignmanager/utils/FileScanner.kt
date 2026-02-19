package com.dnd.campaignmanager.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.dnd.campaignmanager.data.models.CampaignStats
import com.dnd.campaignmanager.data.models.FileNode
import com.dnd.campaignmanager.data.models.FileType
import com.dnd.campaignmanager.data.models.toFileType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.zip.ZipInputStream

object FileScanner {

    private val cityKeywords = listOf(
        "city", "town", "village", "hamlet", "fort", "keep", "castle",
        "inn", "tavern", "port", "harbor", "ruins", "dungeon", "lair",
        "settlement", "outpost", "district"
    )
    private val playerKeywords = listOf("player", "pc", "character", "sheet", "party")
    private val mapKeywords = listOf("map", "battle", "grid", "hex", "region", "world", "overworld")
    private val npcKeywords = listOf("npc", "npc_", "villain", "ally", "merchant")
    private val questKeywords = listOf("quest", "mission", "adventure", "hook", "plot")
    private val sessionKeywords = listOf("session", "log", "notes", "recap", "summary")

    // File types whose content can be read as plain text
    private val readableTypes = setOf(FileType.TEXT, FileType.MARKDOWN, FileType.DOCX)

    /**
     * MUST be called immediately after the user picks a folder with OpenDocumentTree.
     * Without this the SAF permission is transient and the app loses access on restart.
     */
    fun persistUriPermission(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {}
    }

    /** Builds the full file tree from a persisted SAF folder URI. Runs on IO. */
    suspend fun buildFileTree(context: Context, folderUri: String): FileNode? =
        withContext(Dispatchers.IO) {
            if (folderUri.isEmpty()) return@withContext null
            val uri = Uri.parse(folderUri)
            val root = DocumentFile.fromTreeUri(context, uri) ?: return@withContext null
            buildNode(context, root, "")
        }

    private fun buildNode(context: Context, doc: DocumentFile, parentPath: String): FileNode {
        val path = if (parentPath.isEmpty()) doc.name ?: "root" else "$parentPath/${doc.name}"
        val node = FileNode(
            name = doc.name ?: "unknown",
            path = path,
            uri = doc.uri.toString(),
            isDirectory = doc.isDirectory,
            fileType = if (doc.isDirectory) FileType.FOLDER else (doc.name ?: "").toFileType(),
            size = if (!doc.isDirectory) doc.length() else 0L
        )
        if (doc.isDirectory) {
            doc.listFiles().forEach { child ->
                node.children.add(buildNode(context, child, path))
            }
            node.children.sortWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        }
        return node
    }

    fun computeStats(root: FileNode?): CampaignStats {
        if (root == null) return CampaignStats()
        var totalFiles = 0; var cities = 0; var players = 0
        var maps = 0; var npcs = 0; var quests = 0; var sessions = 0

        fun walk(node: FileNode) {
            if (!node.isDirectory) {
                totalFiles++
                val n = node.name.lowercase()
                if (cityKeywords.any { n.contains(it) }) cities++
                if (playerKeywords.any { n.contains(it) }) players++
                if (mapKeywords.any { n.contains(it) }) maps++
                if (npcKeywords.any { n.contains(it) }) npcs++
                if (questKeywords.any { n.contains(it) }) quests++
                if (sessionKeywords.any { n.contains(it) }) sessions++
            }
            node.children.forEach { walk(it) }
        }
        walk(root)
        return CampaignStats(totalFiles, cities, players, maps, npcs, quests, sessions)
    }

    // ─── Text extraction ──────────────────────────────────────────────

    /**
     * Extracts plain text from a .docx / .odt file (both are ZIP+XML).
     * Reads word/document.xml and strips all XML tags, preserving paragraph breaks.
     */
    private fun extractDocxText(stream: InputStream): String {
        return try {
            val zip = ZipInputStream(stream)
            var entry = zip.nextEntry
            var result = ""
            while (entry != null) {
                if (entry.name == "word/document.xml" || entry.name == "content.xml") {
                    val xml = zip.bufferedReader(Charsets.UTF_8).readText()
                    result = xml
                        // Paragraph and line breaks → real newlines
                        .replace(Regex("<w:p[ />][^>]*>|<w:p>|</w:p>"), "\n")
                        .replace(Regex("<w:br[^>]*/?>"), "\n")
                        // Strip remaining tags
                        .replace(Regex("<[^>]+>"), "")
                        // Decode XML entities
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&quot;", "\"")
                        .replace("&apos;", "'")
                        // Collapse excessive whitespace
                        .replace(Regex("[ \t]+"), " ")
                        .replace(Regex("\n{3,}"), "\n\n")
                        .trim()
                    break
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
            result
        } catch (_: Exception) { "" }
    }

    /**
     * Reads a single file's content as a string.
     * Handles plain text AND .docx/.odt files. Runs on IO.
     */
    suspend fun readFileContent(context: Context, fileUri: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(fileUri)
                val fileType = fileUri.substringAfterLast('.').lowercase().let {
                    when (it) {
                        "docx", "doc", "odt" -> FileType.DOCX
                        "txt", "rtf" -> FileType.TEXT
                        "md", "markdown" -> FileType.MARKDOWN
                        else -> FileType.UNKNOWN
                    }
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    when (fileType) {
                        FileType.DOCX -> extractDocxText(stream).take(12000).ifBlank { null }
                        FileType.TEXT, FileType.MARKDOWN ->
                            stream.bufferedReader().readText().take(12000)
                        else -> null
                    }
                }
            } catch (_: Exception) { null }
        }

    /** Reads up to [maxFiles] readable files for AI context. Runs on IO. */
    suspend fun collectReadableFiles(
        context: Context,
        root: FileNode?,
        maxFiles: Int = 20
    ): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        if (root == null) return@withContext emptyList()
        val results = mutableListOf<Pair<String, String>>()

        fun walk(node: FileNode) {
            if (results.size >= maxFiles) return
            if (!node.isDirectory && node.fileType in readableTypes) {
                try {
                    val uri = Uri.parse(node.uri)
                    val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                        when (node.fileType) {
                            FileType.DOCX -> extractDocxText(stream).take(8000)
                            else -> stream.bufferedReader().readText().take(8000)
                        }
                    } ?: ""
                    if (text.isNotBlank()) results.add(Pair(node.name, text))
                } catch (_: Exception) {}
            }
            node.children.forEach { walk(it) }
        }
        walk(root)
        results
    }

    /**
     * Searches file/folder names AND the text body of every readable file
     * (including .docx). Returns results with a content snippet when the match
     * was inside the file rather than just the name.
     * Runs on IO.
     */
    data class SearchResult(
        val node: FileNode,
        /** ~160-char excerpt around the first content match; null for name-only matches. */
        val matchSnippet: String? = null
    )

    suspend fun searchFiles(
        context: Context,
        root: FileNode?,
        query: String
    ): List<SearchResult> = withContext(Dispatchers.IO) {
        if (root == null || query.isBlank()) return@withContext emptyList()
        val q = query.lowercase()
        val results = mutableListOf<SearchResult>()

        fun walk(node: FileNode) {
            val nameMatch = node.name.lowercase().contains(q)

            if (!node.isDirectory && node.fileType in readableTypes) {
                var contentSnippet: String? = null
                try {
                    val uri = Uri.parse(node.uri)
                    val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                        when (node.fileType) {
                            FileType.DOCX -> extractDocxText(stream)
                            else -> stream.bufferedReader().readText()
                        }
                    } ?: ""
                    if (!nameMatch && text.lowercase().contains(q)) {
                        val idx = text.lowercase().indexOf(q)
                        val start = maxOf(0, idx - 80)
                        val end = minOf(text.length, idx + q.length + 80)
                        contentSnippet = "...${text.substring(start, end).trim()}..."
                    }
                } catch (_: Exception) {}

                if (nameMatch || contentSnippet != null) {
                    results.add(SearchResult(node, contentSnippet))
                }
            } else if (nameMatch) {
                results.add(SearchResult(node))
            }

            node.children.forEach { walk(it) }
        }
        walk(root)
        results
    }
}
