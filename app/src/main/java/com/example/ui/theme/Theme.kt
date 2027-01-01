package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AkisDarkColorScheme = darkColorScheme(
    primary = AmberCoralPrimary,
    onPrimary = AmberCoralOnPrimary,
    primaryContainer = AmberCoralContainer,
    onPrimaryContainer = AmberCoralOnContainer,
    secondary = SignalTealSecondary,
    onSecondary = AmberCoralOnPrimary,
    secondaryContainer = SignalTealContainer,
    onSecondaryContainer = SignalTealOnContainer,
    tertiary = WarmGoldTertiary,
    onTertiary = MidnightCanvas,
    tertiaryContainer = MidnightSurfaceHigh,
    onTertiaryContainer = WarmGoldHighlight,
    background = MidnightCanvas,
    onBackground = TextPrimaryDark,
    surface = MidnightSurfaceLow,
    onSurface = TextPrimaryDark,
    surfaceVariant = MidnightSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = MidnightSurfaceLow,
    surfaceContainerLow = MidnightCanvas,
    surfaceContainer = TiviMatePanelBg,
    surfaceContainerHigh = MidnightSurfaceHigh,
    surfaceContainerHighest = MidnightSurfaceHighest,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineSubtle,
    error = ErrorRose,
    onError = AmberCoralOnPrimary,
    errorContainer = androidx.compose.ui.graphics.Color(0xFF3A161A),
    onErrorContainer = androidx.compose.ui.graphics.Color(0xFFFFB4B4),
)

// Crisp, structured TiviMate v5.x corner geometry
private val AkisShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp),
)

@Composable
fun AkisTvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AkisDarkColorScheme,
        typography = AkisTypography,
        shapes = AkisShapes,
        content = content
    )
}
