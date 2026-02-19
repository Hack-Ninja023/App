package com.dnd.campaignmanager.utils

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.dnd.campaignmanager.data.models.CampaignStats
import com.dnd.campaignmanager.data.models.FileNode
import com.dnd.campaignmanager.data.models.FileType
import com.dnd.campaignmanager.data.models.toFileType

object FileScanner {

    // Keywords that suggest cities/locations in file names
    private val cityKeywords = listOf(
        "city", "town", "village", "hamlet", "fort", "keep", "castle",
        "inn", "tavern", "port", "harbor", "ruins", "dungeon", "lair",
        "settlement", "outpost", "district"
    )
    private val playerKeywords = listOf(
        "player", "pc", "character", "sheet", "party"
    )
    private val mapKeywords = listOf(
        "map", "battle", "grid", "hex", "region", "world", "overworld"
    )
    private val npcKeywords = listOf("npc", "npc_", "villain", "ally", "merchant")
    private val questKeywords = listOf("quest", "mission", "adventure", "hook", "plot")
    private val sessionKeywords = listOf("session", "log", "notes", "recap", "summary")

    fun buildFileTree(context: Context, folderUri: String): FileNode? {
        if (folderUri.isEmpty()) return null
        val uri = Uri.parse(folderUri)
        val root = DocumentFile.fromTreeUri(context, uri) ?: return null
        return buildNode(context, root, "")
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
        var totalFiles = 0
        var cities = 0
        var players = 0
        var maps = 0
        var npcs = 0
        var quests = 0
        var sessions = 0

        fun walk(node: FileNode) {
            if (!node.isDirectory) {
                totalFiles++
                val nameLow = node.name.lowercase()
                if (cityKeywords.any { nameLow.contains(it) }) cities++
                if (playerKeywords.any { nameLow.contains(it) }) players++
                if (mapKeywords.any { nameLow.contains(it) }) maps++
                if (npcKeywords.any { nameLow.contains(it) }) npcs++
                if (questKeywords.any { nameLow.contains(it) }) quests++
                if (sessionKeywords.any { nameLow.contains(it) }) sessions++
            }
            node.children.forEach { walk(it) }
        }
        walk(root)
        return CampaignStats(totalFiles, cities, players, maps, npcs, quests, sessions)
    }

    fun collectReadableFiles(context: Context, root: FileNode?, maxFiles: Int = 20): List<Pair<String, String>> {
        if (root == null) return emptyList()
        val results = mutableListOf<Pair<String, String>>()

        fun walk(node: FileNode) {
            if (results.size >= maxFiles) return
            if (!node.isDirectory && node.fileType in listOf(FileType.TEXT, FileType.MARKDOWN)) {
                try {
                    val uri = Uri.parse(node.uri)
                    val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader().readText().take(8000)
                    } ?: ""
                    if (text.isNotBlank()) {
                        results.add(Pair(node.name, text))
                    }
                } catch (_: Exception) {}
            }
            node.children.forEach { walk(it) }
        }
        walk(root)
        return results
    }

    fun searchFiles(root: FileNode?, query: String): List<FileNode> {
        if (root == null || query.isBlank()) return emptyList()
        val results = mutableListOf<FileNode>()
        val q = query.lowercase()

        fun walk(node: FileNode) {
            if (node.name.lowercase().contains(q)) results.add(node)
            node.children.forEach { walk(it) }
        }
        walk(root)
        return results
    }

    fun readFileContent(context: Context, fileUri: String): String? {
        return try {
            val uri = Uri.parse(fileUri)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().readText().take(12000)
            }
        } catch (_: Exception) { null }
    }
}
