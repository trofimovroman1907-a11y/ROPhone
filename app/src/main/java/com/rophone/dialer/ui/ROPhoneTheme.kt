package com.rophone.dialer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ConcreteLight = lightColorScheme(
    primary = Color(0xFF45494D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8DADD),
    onPrimaryContainer = Color(0xFF202326),
    secondary = Color(0xFF62686D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E2E3),
    onSecondaryContainer = Color(0xFF292D30),
    background = Color(0xFFF0F0EE),
    onBackground = Color(0xFF1D2022),
    surface = Color(0xFFF8F8F6),
    onSurface = Color(0xFF1D2022),
    surfaceVariant = Color(0xFFE2E3E1),
    onSurfaceVariant = Color(0xFF565B5F),
    outline = Color(0xFF85898C),
    error = Color(0xFFBA1A1A)
)

private val ConcreteDark = darkColorScheme(
    primary = Color(0xFFD0D3D5),
    onPrimary = Color(0xFF292D30),
    primaryContainer = Color(0xFF44494D),
    onPrimaryContainer = Color(0xFFE8E9E8),
    secondary = Color(0xFFC1C6C9),
    onSecondary = Color(0xFF2C3033),
    secondaryContainer = Color(0xFF3A3F43),
    onSecondaryContainer = Color(0xFFE1E3E3),
    background = Color(0xFF17191B),
    onBackground = Color(0xFFE5E6E5),
    surface = Color(0xFF202326),
    onSurface = Color(0xFFE5E6E5),
    surfaceVariant = Color(0xFF34393D),
    onSurfaceVariant = Color(0xFFC0C4C6),
    outline = Color(0xFF858B8E),
    error = Color(0xFFFFB4AB)
)

@Composable
fun ROPhoneTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) ConcreteDark else ConcreteLight,
        content = content
    )
}
