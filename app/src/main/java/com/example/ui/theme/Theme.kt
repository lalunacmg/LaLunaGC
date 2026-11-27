package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LaLunaDarkColorScheme = darkColorScheme(
    primary = LunaOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A1A08),
    onPrimaryContainer = LunaOrangeLight,
    secondary = LunaGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0E2A19),
    onSecondaryContainer = LunaEmerald,
    tertiary = LunaMessenger,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF08223D),
    onTertiaryContainer = LunaMessengerLight,
    background = LunaBg,
    onBackground = LunaTextPrimary,
    surface = LunaCard,
    onSurface = LunaTextPrimary,
    surfaceVariant = LunaCardElevated,
    onSurfaceVariant = LunaTextSecondary,
    surfaceContainerLowest = LunaBg,
    surfaceContainerLow = LunaSurfaceDark,
    surfaceContainer = LunaCard,
    surfaceContainerHigh = LunaCardElevated,
    surfaceContainerHighest = Color(0xFF282830),
    outline = LunaBorder,
    outlineVariant = LunaBorderSubtle,
    error = LunaRed,
    onError = Color.White,
    errorContainer = Color(0xFF3B1214),
    onErrorContainer = LunaRedSoft
)

private val LaLunaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LaLunaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LaLunaDarkColorScheme,
        typography = AppTypography,
        shapes = LaLunaShapes,
        content = content
    )
}
