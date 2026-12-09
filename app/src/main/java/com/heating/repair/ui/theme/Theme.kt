package com.heating.repair.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.heating.repair.model.ThemeMode

private val WarmOrange = Color(0xFFB34722)
private val WarmOrangeLight = Color(0xFFFFDBCF)
private val WarmOrangeDark = Color(0xFF5B1A00)

private val LightColors = lightColorScheme(
    primary = WarmOrange,
    onPrimary = Color.White,
    primaryContainer = WarmOrangeLight,
    onPrimaryContainer = WarmOrangeDark,
    secondary = Color(0xFF6B5A50),
    background = Color(0xFFFBF8F3),
    surface = Color(0xFFFBF8F3),
    surfaceVariant = Color(0xFFF0E6DC)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB59B),
    onPrimary = Color(0xFF5F1600),
    primaryContainer = Color(0xFF8A3A1B),
    onPrimaryContainer = Color(0xFFFFDBCF),
    background = Color(0xFF121212),
    surface = Color(0xFF121212),
    surfaceVariant = Color(0xFF2B2622),
    onSurfaceVariant = Color(0xFFD6C6BC)
)

@Composable
fun HeatingRepairTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content
    )
}
