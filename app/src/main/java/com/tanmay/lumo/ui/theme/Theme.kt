package com.tanmay.lumo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LumoColorScheme = darkColorScheme(
    primary = LumoPrimary,
    onPrimary = Color.White,
    primaryContainer = LumoPrimarySoft,
    onPrimaryContainer = Color(0xFFC4B5FD),
    background = LumoBg,
    onBackground = LumoTextPrimary,
    surface = LumoSurface,
    onSurface = LumoTextPrimary,
    surfaceVariant = LumoSurfaceGlass,
    onSurfaceVariant = LumoTextSecondary,
    outline = LumoBorder,
    error = LumoDanger
)

@Composable
fun LumoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LumoColorScheme,
        typography = Typography,
        content = content
    )
}
