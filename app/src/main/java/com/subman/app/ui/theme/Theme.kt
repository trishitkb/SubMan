package com.subman.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val SubManColors = lightColorScheme(
    primary = Color(0xFF5B72E7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8EBFF),
    onPrimaryContainer = Color(0xFF273A92),
    secondary = Color(0xFF22A699),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF7F3),
    onSecondaryContainer = Color(0xFF17665E),
    tertiary = Color(0xFFF6A84C),
    tertiaryContainer = Color(0xFFFFEDD4),
    error = Color(0xFFE45D78),
    errorContainer = Color(0xFFFFE5EA),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF171A26),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171A26),
    surfaceVariant = Color(0xFFF0F2F7),
    onSurfaceVariant = Color(0xFF727789),
    outline = Color(0xFFDDE1EC),
)

private val SubManTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun SubManTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SubManColors,
        typography = SubManTypography,
        content = content,
    )
}
