package com.dnd.campaignmanager.ui.chat

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnd.campaignmanager.data.models.ChatMessage
import com.dnd.campaignmanager.data.models.MessageRole
import com.dnd.campaignmanager.ui.theme.*

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }

    // Auto-scroll to bottom on new messages
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DnDDark)
    ) {
        // Top bar
        ChatTopBar(onClear = { viewModel.clearChat() })

        // Messages list
        if (state.messages.isEmpty()) {
            WelcomePrompt(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(state.messages) { message ->
                    MessageBubble(message = message)
                }
            }
        }

        // Input area
        ChatInput(
            value = inputText,
            onValueChange = { inputText = it },
            onSend = {
                if (inputText.isNotBlank()) {
                    viewModel.sendMessage(inputText)
                    inputText = ""
                }
            },
            isLoading = state.isLoading,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ChatTopBar(onClear: () -> Unit) {
    Surface(
        color = DnDDeep,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(DnDGold),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🤖", fontSize = 18.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("AI Dungeon Master", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Claude-powered", color = DnDGold, fontSize = 11.sp)
                }
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Default.DeleteSweep, "Clear chat", tint = DnDMuted)
            }
        }
    }
}

@Composable
private fun WelcomePrompt(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🐉", fontSize = 64.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Ask Your Dungeon Master",
            color = DnDGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Ask anything about your campaign, NPCs, lore, or let Claude help you improvise.",
            color = DnDMuted,
            fontSize = 14.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        // Suggestion chips
        val suggestions = listOf(
            "Who runs the local tavern?",
            "What happened in the last session?",
            "Describe the villain's motivation",
            "What loot fits this encounter?"
        )
        suggestions.forEach { suggestion ->
            SuggestionChip(text = suggestion, modifier = Modifier.padding(vertical = 3.dp))
        }
    }
}

@Composable
private fun SuggestionChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1E1E35),
        border = BorderStroke(1.dp, Color(0xFF3D3D5E))
    ) {
        Text(
            text = text,
            color = DnDMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == MessageRole.USER
    val isLoading = message.isLoading

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(DnDGold),
                contentAlignment = Alignment.Center
            ) {
                Text("⚔️", fontSize = 14.sp)
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = if (isUser) 18.dp else 4.dp,
                    topEnd = if (isUser) 4.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                color = if (isUser) Color(0xFF3D2A6E) else Color(0xFF1E1E35)
            ) {
                if (isLoading) {
                    LoadingDots()
                } else {
                    Text(
                        text = message.content,
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Source files
            if (message.sourceFiles.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Source, null, tint = DnDMuted, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Sources: ${message.sourceFiles.take(3).joinToString(", ")}",
                        color = DnDMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }

        if (isUser) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF3D2A6E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, null, tint = DnDGold, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun LoadingDots() {
    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(DnDGold.copy(alpha = alpha))
            )
        }
    }
}

@Composable
fun ChatInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = DnDDeep,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask about your campaign...", color = DnDMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DnDGold,
                    unfocusedBorderColor = Color(0xFF3D3D5E),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = DnDGold,
                    focusedContainerColor = Color(0xFF1E1E35),
                    unfocusedContainerColor = Color(0xFF1E1E35)
                ),
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                maxLines = 4
            )
            Spacer(Modifier.width(8.dp))
            FloatingActionButton(
                onClick = { if (!isLoading) onSend() },
                containerColor = DnDGold,
                contentColor = DnDDark,
                modifier = Modifier.size(48.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = DnDDark,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Send, "Send")
                }
            }
        }
    }
}
