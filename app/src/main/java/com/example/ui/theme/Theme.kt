package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeonGravesColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidObsidian,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = TextIce,
    secondary = NeonMagenta,
    onSecondary = VoidObsidian,
    secondaryContainer = NeonMagentaDim,
    onSecondaryContainer = TextIce,
    tertiary = CyberAmber,
    onTertiary = VoidObsidian,
    background = VoidObsidian,
    onBackground = TextIce,
    surface = NightPanel,
    onSurface = TextIce,
    surfaceVariant = NightSurface,
    onSurfaceVariant = TextMuted,
    outline = OutlineCyber,
    error = CrimsonAlert,
    onError = TextIce
)

private val NeonGravesShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(6.dp),
    medium = CutCornerShape(10.dp),
    large = CutCornerShape(14.dp),
    extraLarge = CutCornerShape(18.dp)
)

@Composable
fun NeonGravesTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonGravesColorScheme,
        typography = NeonGravesTypography,
        shapes = NeonGravesShapes,
        content = content
    )
}
