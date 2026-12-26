package com.vis.morsetorche.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NavyBg = Color(0xFF0B1220)
val NavySurface = Color(0xFF131D31)
val NavySurfaceVariant = Color(0xFF1C2942)
val TorchAmber = Color(0xFFFFB300)
val TorchGlow = Color(0xFFFFE082)
val CyanAccent = Color(0xFF38BDF8)
val EmeraldOk = Color(0xFF34D399)
val CoralError = Color(0xFFF87171)

private val DarkColors = darkColorScheme(
    primary = TorchAmber,
    onPrimary = Color(0xFF1A1200),
    secondary = CyanAccent,
    onSecondary = Color(0xFF001F2A),
    background = NavyBg,
    onBackground = Color(0xFFF1F5F9),
    surface = NavySurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    error = CoralError
)

@Composable
fun MorseTorcheTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
