package com.dnd.campaignmanager.ui.generate

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnd.campaignmanager.data.models.ContentType
import com.dnd.campaignmanager.data.models.GeneratedContent
import com.dnd.campaignmanager.ui.theme.*

@Composable
fun GenerateScreen(viewModel: GenerateViewModel) {
    val state by viewModel.state.collectAsState()
    var selectedType by remember { mutableStateOf<ContentType?>(null) }
    var showSaved by remember { mutableStateOf(false) }
    var showResult by remember { mutableStateOf(false) }
    var resultContent by remember { mutableStateOf("") }

    LaunchedEffect(state.showResult) {
        if (state.showResult) {
            showResult = true
            resultContent = state.generatedText
        }
    }

    if (showResult) {
        GeneratedResultScreen(
            content = resultContent,
            contentType = selectedType ?: ContentType.NPC,
            onSave = { title ->
                // Pass resultContent directly — never re-read from ViewModel state,
                // which may already be cleared by the time the coroutine runs.
                selectedType?.let { viewModel.saveContent(it, title, resultContent) }
                showResult = false
                viewModel.clearResult()
                selectedType = null
            },
            onDismiss = {
                showResult = false
                viewModel.clearResult()
            }
        )
        return
    }

    if (selectedType != null) {
        GenerationFormScreen(
            contentType = selectedType!!,
            isGenerating = state.isGenerating,
            onGenerate = { params -> viewModel.generate(selectedType!!, params) },
            onBack = { selectedType = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DnDDark)
    ) {
        // Tab row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DnDDeep)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showSaved,
                onClick = { showSaved = false },
                label = { Text("Generate", color = if (!showSaved) DnDDark else DnDMuted) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = DnDGold,
                    containerColor = Color(0xFF2D2D44)
                )
            )
            FilterChip(
                selected = showSaved,
                onClick = { showSaved = true },
                label = { Text("Saved (${state.savedItems.size})", color = if (showSaved) DnDDark else DnDMuted) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = DnDGold,
                    containerColor = Color(0xFF2D2D44)
                )
            )
        }

        if (showSaved) {
            SavedContentList(
                items = state.savedItems,
                onDelete = { viewModel.deleteContent(it) }
            )
        } else {
            ContentTypeGrid(onSelect = { selectedType = it })
        }
    }
}

@Composable
private fun ContentTypeGrid(onSelect: (ContentType) -> Unit) {
    val types = ContentType.values()
    val emojis = mapOf(
        ContentType.NPC to "🧙",
        ContentType.MAGIC_ITEM to "✨",
        ContentType.ENCOUNTER to "⚔️",
        ContentType.QUEST_HOOK to "📜",
        ContentType.LOCATION to "🏰",
        ContentType.FACTION to "🛡️",
        ContentType.LORE to "📖",
        ContentType.DIALOGUE to "💬",
        ContentType.PLOT_TWIST to "🎭",
        ContentType.RANDOM_TABLE to "🎲",
        ContentType.TRAP to "⚠️",
        ContentType.SHOP_INVENTORY to "🏪"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "What would you like to create?",
            color = DnDGold,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(16.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(types) { type ->
                ContentTypeCard(
                    type = type,
                    emoji = emojis[type] ?: "🎲",
                    onClick = { onSelect(type) }
                )
            }
        }
    }
}

@Composable
private fun ContentTypeCard(type: ContentType, emoji: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E35)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF3D3D5E))
    ) {
        Column(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 36.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                type.displayName,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun GenerationFormScreen(
    contentType: ContentType,
    isGenerating: Boolean,
    onGenerate: (Map<String, String>) -> Unit,
    onBack: () -> Unit
) {
    val fields = remember(contentType) { getFieldsForType(contentType) }
    val values = remember(contentType) { mutableStateMapOf<String, String>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DnDDark)
    ) {
        // Header
        Surface(color = DnDDeep) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = DnDGold)
                }
                Text(
                    "Generate ${contentType.displayName}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            fields.forEach { (key, label, hint) ->
                OutlinedTextField(
                    value = values[key] ?: "",
                    onValueChange = { values[key] = it },
                    label = { Text(label, color = DnDMuted) },
                    placeholder = { Text(hint, color = Color(0xFF5A5A6E)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DnDGold,
                        unfocusedBorderColor = Color(0xFF3D3D5E),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = DnDGold,
                        focusedContainerColor = Color(0xFF1E1E35),
                        unfocusedContainerColor = Color(0xFF1E1E35)
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Generate button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DnDDeep)
                .padding(16.dp)
        ) {
            Button(
                onClick = { onGenerate(values.toMap()) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DnDGold),
                shape = RoundedCornerShape(14.dp),
                enabled = !isGenerating
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(color = DnDDark, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Generating...", color = DnDDark, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.AutoFixHigh, null, tint = DnDDark)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate with AI", color = DnDDark, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GeneratedResultScreen(
    content: String,
    contentType: ContentType,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var saveTitle by remember { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Content", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = saveTitle,
                    onValueChange = { saveTitle = it },
                    label = { Text("Title", color = DnDMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DnDGold,
                        unfocusedBorderColor = Color(0xFF3D3D5E),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = DnDGold
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSave(saveTitle)
                    showSaveDialog = false
                }) { Text("Save", color = DnDGold) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = DnDMuted)
                }
            },
            containerColor = Color(0xFF1E1E35)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DnDDark)
    ) {
        Surface(color = DnDDeep) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = DnDGold)
                }
                Text(
                    contentType.displayName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Default.Save, "Save", tint = DnDGold)
                }
            }
        }

        SelectionContainer {
            Text(
                text = content,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            )
        }
    }
}

@Composable
fun SelectionContainer(content: @Composable () -> Unit) {
    // Wrapper for text selection
    content()
}

@Composable
private fun SavedContentList(items: List<GeneratedContent>, onDelete: (String) -> Unit) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📦", fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text("No saved content yet", color = DnDMuted)
                Text("Generate and save content to see it here.", color = DnDMuted, fontSize = 12.sp)
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.id }) { item ->
            SavedContentCard(item = item, onDelete = { onDelete(item.id) })
        }
    }
}

@Composable
private fun SavedContentCard(item: GeneratedContent, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E35)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        item.title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        item.type.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                        color = DnDGold,
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        null,
                        tint = DnDMuted
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFCF6679))
                }
            }
            if (expanded) {
                Divider(color = Color(0xFF3D3D5E), modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    item.content,
                    color = DnDText,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

// ─── Form field definitions per content type ─────────────────────
private data class FormField(val key: String, val label: String, val hint: String)

private fun getFieldsForType(type: ContentType): List<FormField> = when (type) {
    ContentType.NPC -> listOf(
        FormField("name", "NPC Name", "e.g. Brother Aldric"),
        FormField("race", "Race", "e.g. Human, Elf, Dwarf"),
        FormField("role", "Role / Occupation", "e.g. Innkeeper, Guard Captain"),
        FormField("personality", "Personality", "e.g. Gruff but kind-hearted"),
        FormField("location", "Location", "e.g. Phandalin"),
        FormField("notes", "Additional Notes", "e.g. Knows a secret about the mayor")
    )
    ContentType.MAGIC_ITEM -> listOf(
        FormField("type", "Item Type", "e.g. Sword, Ring, Cloak"),
        FormField("rarity", "Rarity", "e.g. Uncommon, Rare, Legendary"),
        FormField("theme", "Theme / Concept", "e.g. Shadow, Fire, Time"),
        FormField("notes", "Additional Notes", "e.g. Cursed, requires attunement")
    )
    ContentType.ENCOUNTER -> listOf(
        FormField("party_size", "Party Size", "e.g. 4"),
        FormField("party_level", "Party Level", "e.g. 5"),
        FormField("environment", "Environment", "e.g. Forest, Dungeon, City Rooftop"),
        FormField("difficulty", "Difficulty", "e.g. Easy, Medium, Hard, Deadly"),
        FormField("theme", "Encounter Theme", "e.g. Ambush, Boss fight, Social encounter")
    )
    ContentType.QUEST_HOOK -> listOf(
        FormField("type", "Quest Type", "e.g. Rescue, Investigation, Heist"),
        FormField("setting", "Setting", "e.g. City, Dungeon, Wilderness"),
        FormField("patron", "Quest Giver", "e.g. The mayor, a mysterious cloaked figure"),
        FormField("tone", "Tone", "e.g. Heroic, Dark, Comedic")
    )
    ContentType.LOCATION -> listOf(
        FormField("name", "Location Name", "e.g. The Shattered Keep"),
        FormField("type", "Location Type", "e.g. Dungeon, City District, Wilderness"),
        FormField("region", "Region", "e.g. Northern Mountains, Merchant Quarter"),
        FormField("atmosphere", "Atmosphere", "e.g. Eerie, Bustling, Abandoned")
    )
    ContentType.FACTION -> listOf(
        FormField("name", "Faction Name", "e.g. The Iron Brotherhood"),
        FormField("type", "Faction Type", "e.g. Thieves Guild, Noble House, Cult"),
        FormField("alignment", "Alignment", "e.g. Lawful Neutral, Chaotic Evil"),
        FormField("goals", "Goals", "e.g. Dominate trade routes, restore the old gods")
    )
    ContentType.LORE -> listOf(
        FormField("topic", "Lore Topic", "e.g. The War of Shadows, Origin of the Elves"),
        FormField("era", "Time Period", "e.g. Ancient history, 50 years ago, Current events"),
        FormField("perspective", "Perspective", "e.g. Scholarly, Rumor, Propaganda")
    )
    ContentType.DIALOGUE -> listOf(
        FormField("npc", "NPC Name / Type", "e.g. Grumpy blacksmith named Harlan"),
        FormField("situation", "Situation", "e.g. First meeting, Party just saved their village"),
        FormField("attitude", "NPC Attitude", "e.g. Suspicious, Friendly, Desperate"),
        FormField("topic", "Dialogue Topic", "e.g. Local rumors, Asking for help, Warning")
    )
    ContentType.PLOT_TWIST -> listOf(
        FormField("situation", "Current Situation", "e.g. Party investigates the baron's disappearance"),
        FormField("tone", "Tone", "e.g. Dramatic, Shocking, Bittersweet"),
        FormField("complexity", "Complexity", "e.g. Simple reveal, Multi-layer conspiracy")
    )
    ContentType.RANDOM_TABLE -> listOf(
        FormField("topic", "Table Topic", "e.g. Tavern events, Forest encounters, NPC quirks"),
        FormField("entries", "Number of Entries", "e.g. 10, 20, 100"),
        FormField("die", "Die Type", "e.g. d6, d10, d20, d100")
    )
    ContentType.TRAP -> listOf(
        FormField("type", "Trap Type", "e.g. Mechanical, Magical, Environmental"),
        FormField("location", "Location", "e.g. Dungeon corridor, Treasure chest, Door"),
        FormField("lethality", "Lethality", "e.g. Lethal, Moderate, Warning/Alert")
    )
    ContentType.SHOP_INVENTORY -> listOf(
        FormField("type", "Shop Type", "e.g. General Store, Alchemist, Blacksmith"),
        FormField("size", "Settlement Size", "e.g. Small village, Large city"),
        FormField("quality", "Shop Quality", "e.g. Shabby, Common, Fine, Luxury"),
        FormField("specialty", "Specialty / Quirk", "e.g. Sells exotic imports, run by a retired adventurer")
    )
}
