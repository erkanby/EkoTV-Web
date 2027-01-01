package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AkisDarkColorScheme = darkColorScheme(
    primary = AmberCoralPrimary,
    onPrimary = OnAmberCoral,
    primaryContainer = AmberCoralContainer,
    onPrimaryContainer = AmberCoralSoft,
    secondary = SignalTealSecondary,
    onSecondary = OnSignalTeal,
    secondaryContainer = SignalTealContainer,
    onSecondaryContainer = SignalTealSoft,
    tertiary = WarmGoldTertiary,
    onTertiary = OnAmberCoral,
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = WarmGoldHighlight,
    background = ObsidianBackground,
    onBackground = CrispWhite,
    surface = ObsidianSurface,
    onSurface = CrispWhite,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SoftSlate,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = CrispOutline,
    outlineVariant = SubtleOutline,
    error = ErrorCoral,
    onError = OnAmberCoral,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorCoral,
)

// Crisp, structured TiviMate v5.x corner geometry
private val AkisShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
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
