package com.dnd.campaignmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.dnd.campaignmanager.ui.chat.ChatScreen
import com.dnd.campaignmanager.ui.chat.ChatViewModel
import com.dnd.campaignmanager.ui.dashboard.DashboardScreen
import com.dnd.campaignmanager.ui.dashboard.DashboardViewModel
import com.dnd.campaignmanager.ui.filebrowser.FileBrowserScreen
import com.dnd.campaignmanager.ui.filebrowser.FileBrowserViewModel
import com.dnd.campaignmanager.ui.generate.GenerateScreen
import com.dnd.campaignmanager.ui.generate.GenerateViewModel
import com.dnd.campaignmanager.ui.settings.SettingsScreen
import com.dnd.campaignmanager.ui.settings.SettingsViewModel
import com.dnd.campaignmanager.ui.theme.DnDCampaignManagerTheme
import com.dnd.campaignmanager.ui.theme.*

sealed class NavRoute(val route: String, val label: String, val icon: ImageVector) {
    object Dashboard : NavRoute("dashboard", "Home", Icons.Default.Home)
    object Chat : NavRoute("chat", "Chat", Icons.Default.Chat)
    object Generate : NavRoute("generate", "Generate", Icons.Default.AutoFixHigh)
    object Files : NavRoute("files", "Files", Icons.Default.Folder)
    object Settings : NavRoute("settings", "Settings", Icons.Default.Settings)
}

val bottomNavItems = listOf(
    NavRoute.Dashboard,
    NavRoute.Chat,
    NavRoute.Generate,
    NavRoute.Files,
    NavRoute.Settings
)

class MainActivity : ComponentActivity() {
    private val dashboardViewModel: DashboardViewModel by viewModels()
    private val chatViewModel: ChatViewModel by viewModels()
    private val generateViewModel: GenerateViewModel by viewModels()
    private val fileBrowserViewModel: FileBrowserViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DnDCampaignManagerTheme {
                MainApp(
                    dashboardViewModel = dashboardViewModel,
                    chatViewModel = chatViewModel,
                    generateViewModel = generateViewModel,
                    fileBrowserViewModel = fileBrowserViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}

@Composable
fun MainApp(
    dashboardViewModel: DashboardViewModel,
    chatViewModel: ChatViewModel,
    generateViewModel: GenerateViewModel,
    fileBrowserViewModel: FileBrowserViewModel,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()

    // Keep file tree in sync across screens
    LaunchedEffect(dashboardViewModel.fileTree) {
        chatViewModel.fileTree = dashboardViewModel.fileTree
        fileBrowserViewModel.setRoot(dashboardViewModel.fileTree)
    }

    Scaffold(
        containerColor = DnDDark,
        bottomBar = {
            DnDBottomBar(navController = navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoute.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoute.Dashboard.route) {
                DashboardScreen(
                    viewModel = dashboardViewModel,
                    onFolderSelected = { uri ->
                        chatViewModel.fileTree = dashboardViewModel.fileTree
                        fileBrowserViewModel.setRoot(dashboardViewModel.fileTree)
                    }
                )
            }
            composable(NavRoute.Chat.route) {
                ChatScreen(viewModel = chatViewModel)
            }
            composable(NavRoute.Generate.route) {
                GenerateScreen(viewModel = generateViewModel)
            }
            composable(NavRoute.Files.route) {
                FileBrowserScreen(
                    viewModel = fileBrowserViewModel,
                    onAskAboutFile = { node, content ->
                        val msg = if (content != null)
                            "Tell me about this file \"${node.name}\":\n\n$content"
                        else
                            "Tell me about \"${node.name}\" in my campaign files."
                        chatViewModel.sendMessage(msg)
                        navController.navigate(NavRoute.Chat.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(NavRoute.Settings.route) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onFolderSelected = { uri ->
                        dashboardViewModel.scanFolder(uri)
                    }
                )
            }
        }
    }
}

@Composable
private fun DnDBottomBar(navController: androidx.navigation.NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(
        containerColor = DnDDeep,
        contentColor = DnDGold,
        tonalElevation = 0.dp
    ) {
        bottomNavItems.forEach { item ->
            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
            NavigationBarItem(
                icon = {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        item.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                selected = selected,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DnDGold,
                    selectedTextColor = DnDGold,
                    unselectedIconColor = DnDMuted,
                    unselectedTextColor = DnDMuted,
                    indicatorColor = Color(0xFF2D2D44)
                )
            )
        }
    }
}
