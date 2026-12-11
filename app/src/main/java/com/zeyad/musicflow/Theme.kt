package com.zeyad.musicflow

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val Purple = Color(0xFF8B6CFF)
val Pink = Color(0xFFFF5C93)
val AppBackground = Color(0xFF0D0D14)
val CardBackground = Color(0xFF181824)
val MutedText = Color.White.copy(alpha = 0.6f)

val AccentBrush = Brush.linearGradient(listOf(Purple, Pink))
val PlayerBackdrop = Brush.verticalGradient(listOf(Color(0xFF2A1B5E), AppBackground))

@Composable
fun MusicFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            secondary = Pink,
            background = AppBackground,
            surface = CardBackground,
            onBackground = Color.White,
            onSurface = Color.White,
        ),
        content = content,
    )
}
