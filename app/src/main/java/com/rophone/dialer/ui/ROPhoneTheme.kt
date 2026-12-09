package com.rophone.dialer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BrickLight = lightColorScheme(
    primary = Color(0xFFC62828),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF765A52),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBD0),
    onSecondaryContainer = Color(0xFF2C160F),
    background = Color(0xFFF6F0ED),
    onBackground = Color(0xFF201A18),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF201A18),
    surfaceVariant = Color(0xFFEDE0DB),
    onSurfaceVariant = Color(0xFF594E49),
    outline = Color(0xFF8A7770),
    error = Color(0xFFBA1A1A)
)

private val BrickDark = darkColorScheme(
    primary = Color(0xFFE0443D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF742520),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFD8B8AD),
    onSecondary = Color(0xFF3E2923),
    secondaryContainer = Color(0xFF563B34),
    onSecondaryContainer = Color(0xFFF4DED7),
    background = Color(0xFF100B09),
    onBackground = Color(0xFFF5EEEA),
    surface = Color(0xFF1A1210),
    onSurface = Color(0xFFF5EEEA),
    surfaceVariant = Color(0xFF2B1D19),
    onSurfaceVariant = Color(0xFFC8B8B1),
    outline = Color(0xFF604B43),
    error = Color(0xFFFF6B63)
)

@Composable
fun ROPhoneTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) BrickDark else BrickLight,
        content = content
    )
}
