package com.dnd.campaignmanager.ui.dashboard

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnd.campaignmanager.data.models.CampaignStats
import com.dnd.campaignmanager.data.models.PinnedItem
import com.dnd.campaignmanager.utils.FileScanner
import com.dnd.campaignmanager.ui.theme.*

@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            // Persist the SAF permission so files remain readable after app restarts
            FileScanner.persistUriPermission(context, it)
            val uriString = it.toString()
            viewModel.scanFolder(uriString, persist = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DnDDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header
        HeaderSection(
            campaignName = state.campaignName,
            onPickFolder = { folderPicker.launch(null) }
        )

        Spacer(Modifier.height(20.dp))

        // Scan error banner
        if (state.scanError != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1A1A)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ErrorOutline, null, tint = Color(0xFFCF6679))
                    Spacer(Modifier.width(10.dp))
                    Text(state.scanError!!, color = Color(0xFFCF6679), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (!state.folderSet) {
            SetupPrompt { folderPicker.launch(null) }
        } else {
            if (state.isScanning) {
                LoadingIndicator()
            } else {
                StatsGrid(state.stats)
            }

            Spacer(Modifier.height(24.dp))

            if (state.pinnedItems.isNotEmpty()) {
                PinnedSection(
                    items = state.pinnedItems,
                    onUnpin = { viewModel.unpinItem(it) }
                )
            }
        }
    }
}

@Composable
private fun HeaderSection(campaignName: String, onPickFolder: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "⚔️ Campaign Manager",
                color = DnDGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(text = campaignName, color = DnDMuted, fontSize = 14.sp)
        }
        IconButton(
            onClick = onPickFolder,
            modifier = Modifier
                .background(Color(0xFF2D2D44), RoundedCornerShape(12.dp))
                .size(48.dp)
        ) {
            Icon(Icons.Default.FolderOpen, "Select Folder", tint = DnDGold)
        }
    }
}

@Composable
private fun SetupPrompt(onPickFolder: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E35)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🗺️", fontSize = 48.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                "Set Your Campaign Folder",
                color = DnDGold,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Point the app to your campaign files — PDFs, notes, maps, and more.",
                color = DnDMuted,
                fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onPickFolder,
                colors = ButtonDefaults.buttonColors(containerColor = DnDGold),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.FolderOpen, null, tint = DnDDark)
                Spacer(Modifier.width(8.dp))
                Text("Browse Folder", color = DnDDark, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LoadingIndicator() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = DnDGold)
            Spacer(Modifier.height(12.dp))
            Text("Scanning campaign files...", color = DnDMuted)
        }
    }
}

@Composable
private fun StatsGrid(stats: CampaignStats) {
    Text("Campaign Overview", color = DnDGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(12.dp))

    val statItems = listOf(
        Triple("Files", stats.totalFiles.toString(), Icons.Default.Article),
        Triple("Cities", stats.cities.toString(), Icons.Default.LocationCity),
        Triple("Players", stats.players.toString(), Icons.Default.People),
        Triple("Maps", stats.maps.toString(), Icons.Default.Map),
        Triple("NPCs", stats.npcs.toString(), Icons.Default.Person),
        Triple("Quests", stats.quests.toString(), Icons.Default.Flag)
    )

    statItems.chunked(3).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            row.forEach { (label, value, icon) ->
                StatCard(label = label, value = value, icon = icon, modifier = Modifier.weight(1f))
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E35)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = DnDGold, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(label, color = DnDMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PinnedSection(items: List<PinnedItem>, onUnpin: (String) -> Unit) {
    Text("📌 Pinned", color = DnDGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(12.dp))

    items.forEach { item ->
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E35)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (item.type == "file") Icons.Default.InsertDriveFile else Icons.Default.AutoFixHigh,
                    null,
                    tint = DnDGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(item.path, color = DnDMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { onUnpin(item.id) }) {
                    Icon(Icons.Default.PushPin, "Unpin", tint = DnDMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
