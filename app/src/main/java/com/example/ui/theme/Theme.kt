package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SpaceDarkColorScheme = darkColorScheme(
    primary = CyanHighlight,
    onPrimary = SpaceVoid,
    primaryContainer = SpaceSurfaceElevated,
    onPrimaryContainer = CyanBright,
    secondary = SpaceBlue,
    onSecondary = TextPrimary,
    secondaryContainer = SpaceSurface,
    onSecondaryContainer = SpaceBlueGlow,
    tertiary = NebulaViolet,
    onTertiary = TextPrimary,
    background = SpaceVoid,
    onBackground = TextPrimary,
    surface = SpaceDeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = SpaceSurface,
    onSurfaceVariant = TextSecondary,
    outline = SpaceBorder,
    error = CrimsonAlert,
    onError = TextPrimary
)

val SpaceShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun SpaceShooterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SpaceDarkColorScheme,
        typography = SpaceTypography,
        shapes = SpaceShapes,
        content = content
    )
}
