package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltLight,
    onPrimaryContainer = InkNavy,
    secondary = AmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = Color(0xFF452300),
    tertiary = CoralTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CoralSoft,
    onTertiaryContainer = Color(0xFF5C0B10),
    background = CreamBackground,
    onBackground = OnCreamText,
    surface = WarmSurface,
    onSurface = OnCreamText,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    outline = WarmOutline
)

private val DarkColors = darkColorScheme(
    primary = NightCobalt,
    onPrimary = Color(0xFF0A1B4D),
    primaryContainer = NightCobaltContainer,
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = NightAmber,
    onSecondary = Color(0xFF3A2500),
    secondaryContainer = NightAmberContainer,
    onSecondaryContainer = AmberSoft,
    tertiary = NightCoral,
    onTertiary = Color(0xFF4D0A0E),
    tertiaryContainer = NightCoralContainer,
    onTertiaryContainer = CoralSoft,
    background = NightBackground,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightMutedText,
    outline = NightOutline
)

val TableCraftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TableCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TableCraftTypography,
        shapes = TableCraftShapes,
        content = content
    )
}
