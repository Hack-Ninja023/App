package com.dnd.campaignmanager.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnd.campaignmanager.utils.FileScanner
import com.dnd.campaignmanager.ui.theme.*

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onFolderSelected: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showApiKey by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            // Persist SAF permission so files remain readable after app restart
            FileScanner.persistUriPermission(context, it)
            viewModel.saveFolderUri(it.toString())
            onFolderSelected(it.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DnDDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "⚙️ Settings",
            color = DnDGold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Campaign Info Section
        SettingsSection(title = "Campaign") {
            OutlinedTextField(
                value = state.campaignName,
                onValueChange = { viewModel.updateCampaignName(it) },
                label = { Text("Campaign Name", color = DnDMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = { Icon(Icons.Default.Campaign, null, tint = DnDMuted) }
            )
        }

        // API Key Section
        SettingsSection(title = "Claude API Key") {
            Text(
                "Your API key from console.anthropic.com. Stored locally on device only.",
                color = DnDMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.apiKey,
                onValueChange = { viewModel.updateApiKey(it) },
                label = { Text("API Key", color = DnDMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
                shape = RoundedCornerShape(12.dp),
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            null,
                            tint = DnDMuted
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                placeholder = { Text("sk-ant-...", color = Color(0xFF5A5A6E)) }
            )

            if (state.apiKey.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CheckCircle,
                        null,
                        tint = Color(0xFF69F0AE),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("API key set", color = Color(0xFF69F0AE), fontSize = 12.sp)
                }
            }
        }

        // Campaign Folder Section
        SettingsSection(title = "Campaign Folder") {
            Text(
                "Point to your folder containing PDFs, notes, maps, and campaign files.",
                color = DnDMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))

            if (state.campaignFolderUri.isNotBlank()) {
                Surface(
                    color = Color(0xFF1A2E1A),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FolderOpen, null, tint = DnDGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Folder selected",
                            color = Color(0xFF69F0AE),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.Check, null, tint = Color(0xFF69F0AE), modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            OutlinedButton(
                onClick = { folderPicker.launch(null) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DnDGold),
                border = BorderStroke(1.dp, DnDGold),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.FolderOpen, null, tint = DnDGold)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.campaignFolderUri.isBlank()) "Select Campaign Folder" else "Change Folder",
                    color = DnDGold
                )
            }
        }

        // About Section
        SettingsSection(title = "About") {
            InfoRow(icon = "⚔️", label = "App", value = "D&D Campaign Manager")
            InfoRow(icon = "🤖", label = "AI Model", value = "Claude (Anthropic)")
            InfoRow(icon = "💰", label = "Cost", value = "~\$5–20/month API usage only")
            InfoRow(icon = "🔒", label = "Privacy", value = "All data stored locally")
        }

        // Save button
        Button(
            onClick = { viewModel.save() },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DnDGold),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Save, null, tint = DnDDark)
            Spacer(Modifier.width(8.dp))
            Text("Save Settings", color = DnDDark, fontWeight = FontWeight.Bold)
        }

        if (state.saved) {
            Text(
                "✓ Settings saved",
                color = Color(0xFF69F0AE),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            title,
            color = DnDGold,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E35)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
private fun InfoRow(icon: String, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text(label, color = DnDMuted, fontSize = 13.sp)
        }
        Text(value, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = DnDGold,
    unfocusedBorderColor = Color(0xFF3D3D5E),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = DnDGold,
    focusedContainerColor = Color(0xFF121224),
    unfocusedContainerColor = Color(0xFF121224)
)
