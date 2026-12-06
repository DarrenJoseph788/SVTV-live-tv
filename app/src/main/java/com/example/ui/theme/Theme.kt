package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AppleTvColorScheme = darkColorScheme(
    primary = AppleTvFocusWhite,
    onPrimary = AppleTvFocusBlack,
    primaryContainer = AppleTvBlueContainer,
    onPrimaryContainer = AppleTvBlueGlow,
    secondary = AppleTvBlue,
    onSecondary = Color.White,
    secondaryContainer = AppleTvGlassElevated,
    onSecondaryContainer = AppleTvTextPrimary,
    tertiary = AppleTvAmber,
    onTertiary = AppleTvFocusBlack,
    background = AppleTvBlack,
    onBackground = AppleTvTextPrimary,
    surface = AppleTvCharcoal,
    onSurface = AppleTvTextPrimary,
    surfaceVariant = AppleTvGlass,
    onSurfaceVariant = AppleTvTextSecondary,
    surfaceContainerLowest = AppleTvBlack,
    surfaceContainerLow = AppleTvCanvas,
    surfaceContainer = AppleTvCharcoal,
    surfaceContainerHigh = AppleTvGlass,
    surfaceContainerHighest = AppleTvGlassElevated,
    outline = AppleTvHairline,
    outlineVariant = AppleTvHairlineSubtle,
    error = AppleTvRed,
    onError = Color.White
)

val StreamVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun StreamVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AppleTvColorScheme,
        typography = StreamVaultTypography,
        shapes = StreamVaultShapes,
        content = content
    )
}
