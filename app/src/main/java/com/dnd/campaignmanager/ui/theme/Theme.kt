package com.dnd.campaignmanager.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Deep burgundy/crimson D&D palette
val DnDPurple = Color(0xFF6B2D8B)
val DnDGold = Color(0xFFD4AF37)
val DnDCrimson = Color(0xFF8B1A1A)
val DnDDark = Color(0xFF1A1A2E)
val DnDDeep = Color(0xFF16213E)
val DnDSurface = Color(0xFF0F3460)
val DnDParchment = Color(0xFFF5E6C8)
val DnDText = Color(0xFFE8D5B0)
val DnDMuted = Color(0xFFB8A890)

private val DarkColorScheme = darkColorScheme(
    primary = DnDGold,
    onPrimary = DnDDark,
    primaryContainer = Color(0xFF4A3800),
    onPrimaryContainer = DnDGold,
    secondary = DnDPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3D1A5E),
    onSecondaryContainer = Color(0xFFE0AAFF),
    tertiary = DnDCrimson,
    onTertiary = Color.White,
    background = DnDDark,
    onBackground = DnDText,
    surface = DnDDeep,
    onSurface = DnDText,
    surfaceVariant = Color(0xFF2D2D44),
    onSurfaceVariant = DnDMuted,
    error = Color(0xFFCF6679),
    onError = Color.Black,
    outline = Color(0xFF5A5A6E)
)

@Composable
fun DnDCampaignManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography(),
        content = content
    )
}
