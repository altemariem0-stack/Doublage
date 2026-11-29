package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DubStudioColorScheme = darkColorScheme(
    primary = ElectricCoral,
    onPrimary = TextPrimary,
    primaryContainer = ElectricCoralDark,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCyan,
    onSecondary = StageMidnight,
    secondaryContainer = NeonCyanDark,
    onSecondaryContainer = TextPrimary,
    tertiary = SpotlightGold,
    onTertiary = StageMidnight,
    background = StageMidnight,
    onBackground = TextPrimary,
    surface = StageIndigo,
    onSurface = TextPrimary,
    surfaceVariant = BoothSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = BoothSurfaceElevated,
    outline = BoothOutline,
    error = ErrorRed,
    onError = TextPrimary
)

private val DubShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DubTogetherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DubStudioColorScheme,
        typography = DubTypography,
        shapes = DubShapes,
        content = content
    )
}
