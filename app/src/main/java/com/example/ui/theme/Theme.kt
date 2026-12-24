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

private val MashfiLightColorScheme = lightColorScheme(
    primary = BdGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = BdGreenContainer,
    onPrimaryContainer = BdOnGreenContainer,
    secondary = BdRedPrimary,
    onSecondary = Color.White,
    secondaryContainer = BdRedContainer,
    onSecondaryContainer = BdOnRedContainer,
    tertiary = GoldAmber,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceWhite,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = BdRedDark,
    onError = Color.White,
)

private val MashfiDarkColorScheme = darkColorScheme(
    primary = BdGreenPrimaryDark,
    onPrimary = BdGreenDeepest,
    primaryContainer = BdGreenContainerDark,
    onPrimaryContainer = BdGreenContainer,
    secondary = BdRedPrimaryDark,
    onSecondary = Color(0xFF4F000B),
    secondaryContainer = BdRedContainerDark,
    onSecondaryContainer = BdRedContainer,
    tertiary = Color(0xFFFFC857),
    onTertiary = Color(0xFF3E2600),
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceCardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF284237),
    error = BdRedPrimaryDark,
    onError = Color(0xFF4F000B),
)

val MashfiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MashfiOnlineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MashfiDarkColorScheme else MashfiLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MashfiShapes,
        content = content,
    )
}
