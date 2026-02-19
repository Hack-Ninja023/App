package com.dnd.campaignmanager.data.repository

import android.content.Context
import com.dnd.campaignmanager.api.ClaudeApiClient
import com.dnd.campaignmanager.data.database.AppDatabase
import com.dnd.campaignmanager.data.models.*
import com.dnd.campaignmanager.utils.FileScanner
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CampaignRepository(private val context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val contentDao = db.generatedContentDao()
    private val pinnedDao = db.pinnedItemDao()
    private val gson = Gson()

    // ─── Generated Content ────────────────────────────────────────
    fun getAllContent(): Flow<List<GeneratedContent>> = contentDao.getAll()
    fun getContentByType(type: String): Flow<List<GeneratedContent>> = contentDao.getByType(type)
    fun searchContent(query: String): Flow<List<GeneratedContent>> = contentDao.search(query)
    suspend fun saveContent(content: GeneratedContent) = contentDao.insert(content)
    suspend fun deleteContent(id: String) = contentDao.deleteById(id)

    // ─── Pinned Items ─────────────────────────────────────────────
    fun getPinnedItems(): Flow<List<PinnedItem>> = pinnedDao.getAll()
    suspend fun pinItem(item: PinnedItem) = pinnedDao.insert(item)
    suspend fun unpinItem(id: String) = pinnedDao.deleteById(id)
    suspend fun isPinned(path: String): Boolean = pinnedDao.isPinned(path) > 0

    // ─── Claude API ───────────────────────────────────────────────
    sealed class ApiResult {
        data class Success(val text: String, val sourceFiles: List<String> = emptyList()) : ApiResult()
        data class Error(val message: String) : ApiResult()
    }

    suspend fun chat(
        apiKey: String,
        userMessage: String,
        history: List<ChatMessage>,
        fileTree: FileNode?,
        campaignName: String
    ): ApiResult = withContext(Dispatchers.IO) {
        try {
            // Gather relevant file context
            val files = FileScanner.collectReadableFiles(context, fileTree, maxFiles = 15)
            val sourceFiles = files.map { it.first }

            val contextBlock = if (files.isNotEmpty()) {
                val sb = StringBuilder()
                sb.append("You are an AI assistant for the D&D campaign \"$campaignName\". ")
                sb.append("Here are relevant campaign files:\n\n")
                files.forEach { (name, content) ->
                    sb.append("--- FILE: $name ---\n$content\n\n")
                }
                sb.append("Answer the DM's question using this campaign context. ")
                sb.append("If you reference specific files, mention them.")
                sb.toString()
            } else {
                "You are an AI assistant for the D&D campaign \"$campaignName\". " +
                "Help the Dungeon Master with their questions. No campaign files are currently loaded."
            }

            val messages = buildList {
                history.takeLast(10).forEach { msg ->
                    if (msg.role != MessageRole.SYSTEM) {
                        add(ClaudeMessage(
                            role = if (msg.role == MessageRole.USER) "user" else "assistant",
                            content = msg.content
                        ))
                    }
                }
                add(ClaudeMessage(role = "user", content = userMessage))
            }

            val request = ClaudeRequest(
                model = "claude-opus-4-5",
                max_tokens = 2048,
                system = contextBlock,
                messages = messages
            )

            val response = ClaudeApiClient.service.sendMessage(
                apiKey = apiKey,
                request = request
            )

            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.content?.firstOrNull()?.text ?: "No response"
                ApiResult.Success(text, sourceFiles)
            } else {
                val errorBody = response.errorBody()?.string() ?: "Unknown error"
                ApiResult.Error("API Error ${response.code()}: $errorBody")
            }
        } catch (e: Exception) {
            ApiResult.Error("Network error: ${e.message}")
        }
    }

    suspend fun generateContent(
        apiKey: String,
        contentType: ContentType,
        parameters: Map<String, String>,
        campaignContext: String
    ): ApiResult = withContext(Dispatchers.IO) {
        try {
            val prompt = buildGenerationPrompt(contentType, parameters, campaignContext)
            val request = ClaudeRequest(
                model = "claude-opus-4-5",
                max_tokens = 2048,
                system = "You are a creative D&D content generator. Create detailed, usable content for tabletop RPG campaigns. Format your response clearly with headers and bullet points where appropriate.",
                messages = listOf(ClaudeMessage(role = "user", content = prompt))
            )

            val response = ClaudeApiClient.service.sendMessage(
                apiKey = apiKey,
                request = request
            )

            if (response.isSuccessful) {
                val text = response.body()?.content?.firstOrNull()?.text ?: "No response"
                ApiResult.Success(text)
            } else {
                ApiResult.Error("API Error ${response.code()}: ${response.errorBody()?.string()}")
            }
        } catch (e: Exception) {
            ApiResult.Error("Network error: ${e.message}")
        }
    }

    private fun buildGenerationPrompt(
        type: ContentType,
        params: Map<String, String>,
        campaignContext: String
    ): String {
        val contextLine = if (campaignContext.isNotBlank())
            "Campaign context: $campaignContext\n\n" else ""

        return when (type) {
            ContentType.NPC -> """
                ${contextLine}Create a detailed NPC for a D&D campaign with these parameters:
                Name: ${params["name"] ?: "a mysterious stranger"}
                Race: ${params["race"] ?: "human"}
                Role/Occupation: ${params["role"] ?: "villager"}
                Personality: ${params["personality"] ?: "neutral"}
                Location: ${params["location"] ?: "unknown"}
                Additional notes: ${params["notes"] ?: "none"}

                Include: appearance, personality traits, background, motivation, secrets, plot hooks, and sample dialogue.
            """.trimIndent()

            ContentType.MAGIC_ITEM -> """
                ${contextLine}Create a unique magic item for D&D 5e:
                Item type: ${params["type"] ?: "weapon"}
                Rarity: ${params["rarity"] ?: "uncommon"}
                Theme/concept: ${params["theme"] ?: "arcane"}
                Notes: ${params["notes"] ?: "none"}

                Include: name, description, lore, attunement requirements, and full mechanical effects/stats.
            """.trimIndent()

            ContentType.ENCOUNTER -> """
                ${contextLine}Design a D&D combat encounter:
                Party size: ${params["party_size"] ?: "4"}
                Party level: ${params["party_level"] ?: "5"}
                Environment: ${params["environment"] ?: "dungeon"}
                Difficulty: ${params["difficulty"] ?: "medium"}
                Theme: ${params["theme"] ?: "generic"}

                Include: enemy list with stat suggestions, tactics, environment features, rewards, and roleplaying hooks.
            """.trimIndent()

            ContentType.QUEST_HOOK -> """
                ${contextLine}Create a compelling quest hook:
                Quest type: ${params["type"] ?: "rescue"}
                Setting: ${params["setting"] ?: "city"}
                Patron/Source: ${params["patron"] ?: "mysterious stranger"}
                Tone: ${params["tone"] ?: "heroic"}

                Include: hook description, objectives, complications, rewards, and potential story branches.
            """.trimIndent()

            ContentType.LOCATION -> """
                ${contextLine}Describe a D&D location in detail:
                Location name: ${params["name"] ?: "The Forgotten Ruins"}
                Type: ${params["type"] ?: "dungeon"}
                Region: ${params["region"] ?: "wilderness"}
                Atmosphere: ${params["atmosphere"] ?: "eerie"}

                Include: read-aloud description, key areas, NPCs present, secrets, random encounter table, and notable loot.
            """.trimIndent()

            ContentType.FACTION -> """
                ${contextLine}Create a D&D faction or organization:
                Name: ${params["name"] ?: "The Order of the Veil"}
                Type: ${params["type"] ?: "thieves guild"}
                Alignment: ${params["alignment"] ?: "neutral"}
                Goals: ${params["goals"] ?: "power and wealth"}

                Include: history, structure, key members, resources, relationships with other factions, and how players can interact.
            """.trimIndent()

            ContentType.LORE -> """
                ${contextLine}Write a D&D lore entry:
                Topic: ${params["topic"] ?: "ancient history"}
                Era: ${params["era"] ?: "current"}
                Perspective: ${params["perspective"] ?: "scholarly"}

                Write as an in-world document or historical text. Include myths, facts, and at least one mystery or contradiction.
            """.trimIndent()

            ContentType.DIALOGUE -> """
                ${contextLine}Write NPC dialogue for D&D:
                NPC name/type: ${params["npc"] ?: "innkeeper"}
                Situation: ${params["situation"] ?: "first meeting"}
                NPC attitude: ${params["attitude"] ?: "friendly"}
                Topic: ${params["topic"] ?: "local rumors"}

                Provide multiple dialogue options for different player approaches (intimidate, persuade, deceive). Include information reveals and personality quirks.
            """.trimIndent()

            ContentType.PLOT_TWIST -> """
                ${contextLine}Generate a D&D plot twist:
                Current situation: ${params["situation"] ?: "the party is investigating a mystery"}
                Tone: ${params["tone"] ?: "dramatic"}
                Complexity: ${params["complexity"] ?: "moderate"}

                Create 3 different plot twist options, each with setup clues, reveal moment, and aftermath consequences.
            """.trimIndent()

            ContentType.RANDOM_TABLE -> """
                ${contextLine}Create a D&D random table:
                Table topic: ${params["topic"] ?: "tavern events"}
                Number of entries: ${params["entries"] ?: "20"}
                Die type: ${params["die"] ?: "d20"}

                Format as a numbered table with creative, varied entries. Include at least one result that creates a new adventure hook.
            """.trimIndent()

            ContentType.TRAP -> """
                ${contextLine}Design a D&D trap:
                Trap type: ${params["type"] ?: "mechanical"}
                Location: ${params["location"] ?: "dungeon corridor"}
                Lethality: ${params["lethality"] ?: "moderate"}

                Include: trigger, detection DC, disarm DC, effects on failure, effects on success, and possible creative solutions.
            """.trimIndent()

            ContentType.SHOP_INVENTORY -> """
                ${contextLine}Create a D&D shop inventory:
                Shop type: ${params["type"] ?: "general store"}
                Settlement size: ${params["size"] ?: "small town"}
                Shop quality: ${params["quality"] ?: "common"}
                Specialty: ${params["specialty"] ?: "none"}

                Include: shop description, shopkeeper NPC, 15-20 items with prices, special/rare stock, and services offered.
            """.trimIndent()
        }
    }
}
