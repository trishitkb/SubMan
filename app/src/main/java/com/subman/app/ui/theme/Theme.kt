package com.subman.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SubManColors = lightColorScheme(
    primary = Color(0xFF6686A8),
    onPrimary = Color.White,
    secondary = Color(0xFF718E6C),
    tertiary = Color(0xFFD4A45C),
    error = Color(0xFFC66F6A),
    background = Color(0xFFF5F6F8),
    surface = Color.White,
    onBackground = Color(0xFF242A33),
    onSurface = Color(0xFF242A33),
)

@Composable
fun SubManTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SubManColors,
        content = content,
    )
}
