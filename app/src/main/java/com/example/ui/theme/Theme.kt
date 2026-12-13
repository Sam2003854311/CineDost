package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CinePulseDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidNavy,
    primaryContainer = RoyalSapphire,
    onPrimaryContainer = TextPrimary,
    secondary = CinemaGold,
    onSecondary = VoidNavy,
    secondaryContainer = ElevatedCard,
    onSecondaryContainer = CinemaGold,
    tertiary = CoralCrimson,
    onTertiary = TextPrimary,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = MidnightSlate,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = MidnightSlate,
    surfaceContainer = ElevatedCard,
    surfaceContainerHigh = ElevatedCardHigh,
    surfaceContainerHighest = ElevatedCardHighest,
    outline = GlassBorder,
    outlineVariant = OutlineSubtle,
    error = CoralCrimson,
    onError = TextPrimary,
)

private val CinePulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CinePulseTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CinePulseDarkColorScheme,
        typography = CinePulseTypography,
        shapes = CinePulseShapes,
        content = content,
    )
}
