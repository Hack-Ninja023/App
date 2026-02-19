package com.dnd.campaignmanager.ui.filebrowser

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnd.campaignmanager.data.models.FileNode
import com.dnd.campaignmanager.data.models.FileType
import com.dnd.campaignmanager.utils.FileScanner
import com.dnd.campaignmanager.ui.theme.*

@Composable
fun FileBrowserScreen(
    viewModel: FileBrowserViewModel,
    onAskAboutFile: (FileNode, String?) -> Unit
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DnDDark)
    ) {
        SearchBar(
            query = state.searchQuery,
            onQueryChange = { viewModel.search(it) },
            modifier = Modifier.fillMaxWidth()
        )

        when {
            state.root == null -> EmptyState(modifier = Modifier.fillMaxSize())

            state.isSearching -> SearchResultsList(
                results = state.searchResults,
                isLoading = state.isSearchLoading,
                query = state.searchQuery,
                pinnedPaths = state.pinnedPaths,
                onFileClick = { viewModel.selectFile(it) },
                onPin = { viewModel.pinFile(it) },
                onAskAI = { node -> onAskAboutFile(node, null) }
            )

            else -> FileTree(
                root = state.root!!,
                expandedPaths = state.expandedPaths,
                pinnedPaths = state.pinnedPaths,
                onToggle = { viewModel.toggleExpand(it) },
                onFileClick = { viewModel.selectFile(it) },
                onPin = { viewModel.pinFile(it) },
                onAskAI = { node -> onAskAboutFile(node, null) }
            )
        }
    }

    // File preview dialog
    if (state.selectedFile != null) {
        FilePreviewDialog(
            file = state.selectedFile!!,
            content = state.fileContent,
            isLoading = state.isLoadingContent,
            onDismiss = { viewModel.clearSelection() },
            onAskAI = {
                val node = state.selectedFile!!
                val content = state.fileContent
                viewModel.clearSelection()
                onAskAboutFile(node, content)
            },
            onPin = {
                viewModel.pinFile(state.selectedFile!!)
                viewModel.clearSelection()
            }
        )
    }
}

// ─── Search bar ───────────────────────────────────────────────────

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(color = DnDDeep, modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            placeholder = { Text("Search files & content...", color = DnDMuted) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = DnDMuted) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, "Clear", tint = DnDMuted)
                    }
                }
            },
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
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            singleLine = true
        )
    }
}

// ─── Empty state ──────────────────────────────────────────────────

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text("📂", fontSize = 56.sp)
            Spacer(Modifier.height(16.dp))
            Text("No Campaign Folder Selected", color = DnDGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Go to the Dashboard and select your campaign folder to browse files.",
                color = DnDMuted,
                fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ─── Tree view ────────────────────────────────────────────────────

@Composable
private fun FileTree(
    root: FileNode,
    expandedPaths: Set<String>,
    pinnedPaths: Set<String>,
    onToggle: (FileNode) -> Unit,
    onFileClick: (FileNode) -> Unit,
    onPin: (FileNode) -> Unit,
    onAskAI: (FileNode) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            FileTreeNode(
                node = root,
                depth = 0,
                expandedPaths = expandedPaths,
                pinnedPaths = pinnedPaths,
                onToggle = onToggle,
                onFileClick = onFileClick,
                onPin = onPin,
                onAskAI = onAskAI
            )
        }
    }
}

@Composable
private fun FileTreeNode(
    node: FileNode,
    depth: Int,
    expandedPaths: Set<String>,
    pinnedPaths: Set<String>,
    onToggle: (FileNode) -> Unit,
    onFileClick: (FileNode) -> Unit,
    onPin: (FileNode) -> Unit,
    onAskAI: (FileNode) -> Unit
) {
    var showContextMenu by remember(node.path) { mutableStateOf(false) }
    val isPinned = node.path in pinnedPaths
    val isExpanded = node.path in expandedPaths

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (node.isDirectory) onToggle(node) else onFileClick(node) },
                onLongClick = { showContextMenu = true }
            )
            .padding(start = (depth * 16 + 8).dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (node.isDirectory) {
            Icon(
                if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                null,
                tint = DnDMuted,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Spacer(Modifier.width(18.dp))
        }

        Spacer(Modifier.width(4.dp))
        Icon(fileIcon(node.fileType), null, tint = fileIconColor(node.fileType), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            node.name,
            color = if (node.isDirectory) Color.White else DnDText,
            fontSize = 14.sp,
            fontWeight = if (node.isDirectory) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (isPinned) {
            Icon(Icons.Default.PushPin, null, tint = DnDGold, modifier = Modifier.size(14.dp))
        }
    }

    if (showContextMenu) {
        DropdownMenu(
            expanded = true,
            onDismissRequest = { showContextMenu = false },
            modifier = Modifier.background(Color(0xFF1E1E35))
        ) {
            DropdownMenuItem(
                text = { Text("Ask AI about this", color = Color.White) },
                onClick = { showContextMenu = false; onAskAI(node) },
                leadingIcon = { Icon(Icons.Default.SmartToy, null, tint = DnDGold) }
            )
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin" else "Pin to Dashboard", color = Color.White) },
                onClick = { showContextMenu = false; onPin(node) },
                leadingIcon = { Icon(Icons.Default.PushPin, null, tint = DnDGold) }
            )
        }
    }

    // Children — driven entirely by expandedPaths, not a mutable field on FileNode
    if (node.isDirectory && isExpanded) {
        node.children.forEach { child ->
            FileTreeNode(
                node = child,
                depth = depth + 1,
                expandedPaths = expandedPaths,
                pinnedPaths = pinnedPaths,
                onToggle = onToggle,
                onFileClick = onFileClick,
                onPin = onPin,
                onAskAI = onAskAI
            )
        }
    }
}

// ─── Search results ───────────────────────────────────────────────

@Composable
private fun SearchResultsList(
    results: List<FileScanner.SearchResult>,
    isLoading: Boolean,
    query: String,
    pinnedPaths: Set<String>,
    onFileClick: (FileNode) -> Unit,
    onPin: (FileNode) -> Unit,
    onAskAI: (FileNode) -> Unit
) {
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = DnDGold)
                Spacer(Modifier.height(12.dp))
                Text("Searching files & content...", color = DnDMuted, fontSize = 13.sp)
            }
        }
        return
    }

    if (results.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🔍", fontSize = 40.sp)
                Spacer(Modifier.height(12.dp))
                Text("No results for \"$query\"", color = DnDMuted)
                Text(
                    "Searched file names and text file contents.",
                    color = DnDMuted,
                    fontSize = 12.sp
                )
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text(
                "${results.size} result(s) for \"$query\"",
                color = DnDMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        items(results, key = { it.node.path }) { result ->
            SearchResultCard(
                result = result,
                isPinned = result.node.path in pinnedPaths,
                onClick = { onFileClick(result.node) },
                onPin = { onPin(result.node) },
                onAskAI = { onAskAI(result.node) }
            )
        }
    }
}

@Composable
private fun SearchResultCard(
    result: FileScanner.SearchResult,
    isPinned: Boolean,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onAskAI: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E35)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                fileIcon(result.node.fileType),
                null,
                tint = fileIconColor(result.node.fileType),
                modifier = Modifier.size(22.dp).padding(top = 2.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(result.node.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    result.node.path,
                    color = DnDMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Show content snippet when the match was inside the file body
                if (result.matchSnippet != null) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = Color(0xFF0F1A2E),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            result.matchSnippet,
                            color = DnDText,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Column {
                IconButton(onClick = onPin, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.PushPin,
                        null,
                        tint = if (isPinned) DnDGold else DnDMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onAskAI, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.SmartToy, null, tint = DnDGold, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ─── File preview dialog ──────────────────────────────────────────

@Composable
private fun FilePreviewDialog(
    file: FileNode,
    content: String?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onAskAI: () -> Unit,
    onPin: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(fileIcon(file.fileType), null, tint = fileIconColor(file.fileType))
                Spacer(Modifier.width(8.dp))
                Text(file.name, color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = DnDGold, modifier = Modifier.size(28.dp))
                        }
                    }
                    content != null -> {
                        Text(
                            content.take(600) + if (content.length > 600) "\n…" else "",
                            color = DnDText,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .heightIn(max = 300.dp)
                        )
                    }
                    else -> {
                        Text(
                            "File: ${file.path}\nType: ${file.fileType.name}\nSize: ${file.size} bytes",
                            color = DnDMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAskAI) {
                Icon(Icons.Default.SmartToy, null, tint = DnDGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ask AI", color = DnDGold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onPin) {
                    Icon(Icons.Default.PushPin, null, tint = DnDMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pin", color = DnDMuted)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = DnDMuted)
                }
            }
        },
        containerColor = Color(0xFF1E1E35),
        shape = RoundedCornerShape(16.dp)
    )
}

// ─── Icon helpers ─────────────────────────────────────────────────

private fun fileIcon(type: FileType): ImageVector = when (type) {
    FileType.FOLDER -> Icons.Default.Folder
    FileType.PDF -> Icons.Default.PictureAsPdf
    FileType.IMAGE -> Icons.Default.Image
    FileType.TEXT -> Icons.Default.Article
    FileType.MARKDOWN -> Icons.Default.Notes
    FileType.DOCX -> Icons.Default.Description
    FileType.UNKNOWN -> Icons.Default.InsertDriveFile
}

private fun fileIconColor(type: FileType): Color = when (type) {
    FileType.FOLDER -> Color(0xFFFFCC02)
    FileType.PDF -> Color(0xFFFF5252)
    FileType.IMAGE -> Color(0xFF69F0AE)
    FileType.TEXT -> Color(0xFF82AAFF)
    FileType.MARKDOWN -> Color(0xFFB39DDB)
    FileType.DOCX -> Color(0xFF4FC3F7)
    FileType.UNKNOWN -> Color(0xFF9E9E9E)
}
