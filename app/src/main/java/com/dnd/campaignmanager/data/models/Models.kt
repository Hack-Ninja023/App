package com.dnd.campaignmanager.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

// ─── Campaign Stats ───────────────────────────────────────────────
data class CampaignStats(
    val totalFiles: Int = 0,
    val cities: Int = 0,
    val players: Int = 0,
    val maps: Int = 0,
    val npcs: Int = 0,
    val quests: Int = 0,
    val sessions: Int = 0
)

// ─── File Node (tree view) ────────────────────────────────────────
data class FileNode(
    val name: String,
    val path: String,
    val uri: String,
    val isDirectory: Boolean,
    val fileType: FileType,
    val size: Long = 0L,
    val children: MutableList<FileNode> = mutableListOf()
)

enum class FileType {
    FOLDER, PDF, TEXT, IMAGE, MARKDOWN, DOCX, UNKNOWN
}

fun String.toFileType(): FileType = when (lowercase().substringAfterLast('.')) {
    "pdf" -> FileType.PDF
    "txt", "rtf" -> FileType.TEXT
    "md", "markdown" -> FileType.MARKDOWN
    "jpg", "jpeg", "png", "webp", "gif", "bmp" -> FileType.IMAGE
    "docx", "doc", "odt" -> FileType.DOCX
    else -> FileType.UNKNOWN
}

// ─── Chat Messages ────────────────────────────────────────────────
data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val sourceFiles: List<String> = emptyList(),
    val isLoading: Boolean = false
)

enum class MessageRole { USER, ASSISTANT, SYSTEM }

// ─── Generated Content ────────────────────────────────────────────
@Entity(tableName = "generated_content")
data class GeneratedContent(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val type: String,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val tags: String = ""  // comma-separated
)

enum class ContentType(val displayName: String, val icon: String) {
    NPC("NPC", "person"),
    MAGIC_ITEM("Magic Item", "auto_fix_high"),
    ENCOUNTER("Encounter", "sports_kabaddi"),
    QUEST_HOOK("Quest Hook", "map"),
    LOCATION("Location", "location_city"),
    FACTION("Faction", "groups"),
    LORE("Lore Entry", "history_edu"),
    DIALOGUE("Dialogue", "chat_bubble"),
    PLOT_TWIST("Plot Twist", "movie_filter"),
    RANDOM_TABLE("Random Table", "casino"),
    TRAP("Trap", "warning"),
    SHOP_INVENTORY("Shop Inventory", "storefront")
}

// ─── Pinned Items ─────────────────────────────────────────────────
@Entity(tableName = "pinned_items")
data class PinnedItem(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val path: String,
    val type: String,   // "file" or "generated"
    val pinnedAt: Long = System.currentTimeMillis()
)

// ─── Claude API Models ────────────────────────────────────────────
data class ClaudeRequest(
    val model: String = "claude-opus-4-5",
    val max_tokens: Int = 4096,
    val system: String? = null,
    val messages: List<ClaudeMessage>
)

data class ClaudeMessage(
    val role: String,
    val content: Any  // String or List<ContentBlock>
)

data class ContentBlock(
    val type: String,
    val text: String? = null
)

data class ClaudeResponse(
    val id: String,
    val type: String,
    val role: String,
    val content: List<ClaudeResponseContent>,
    val model: String,
    val usage: UsageInfo
)

data class ClaudeResponseContent(
    val type: String,
    val text: String
)

data class UsageInfo(
    val input_tokens: Int,
    val output_tokens: Int
)

data class ClaudeError(
    val type: String,
    val error: ErrorDetail
)

data class ErrorDetail(
    val type: String,
    val message: String
)
