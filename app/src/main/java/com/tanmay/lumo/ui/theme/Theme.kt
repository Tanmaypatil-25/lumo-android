package com.tanmay.lumo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LumoColorScheme = darkColorScheme(
    primary = LumoPrimary,
    onPrimary = Color.White,
    primaryContainer = LumoPrimarySoft,
    onPrimaryContainer = Color(0xFFC4B5FD),
    secondary = LumoIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0x246366F1),
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = LumoPrimaryHover,
    onTertiary = Color.White,
    background = LumoBg,
    onBackground = LumoTextPrimary,
    surface = LumoSurface,
    onSurface = LumoTextPrimary,
    surfaceVariant = LumoSurfaceGlass,
    onSurfaceVariant = LumoTextSecondary,
    outline = LumoBorder,
    outlineVariant = LumoBorderStrong,
    error = LumoDanger,
    onError = Color.White,
    errorContainer = LumoDangerBg,
    onErrorContainer = LumoDanger
)

val LumoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
        shapes = LumoShapes,
        content = content
    )
}
