package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = CoralVermilion,
    onPrimary = StudioObsidian,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = CoralSoft,
    secondary = AmberGold,
    onSecondary = StudioObsidian,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberGold,
    tertiary = MintEmerald,
    onTertiary = StudioObsidian,
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = MintEmerald,
    background = StudioObsidian,
    onBackground = Alabaster,
    surface = StudioCharcoal,
    onSurface = Alabaster,
    surfaceVariant = StudioSlate,
    onSurfaceVariant = MutedStone,
    surfaceContainerLow = StudioCharcoal,
    surfaceContainer = StudioSlate,
    surfaceContainerHigh = StudioElevated,
    outline = StudioBorder,
    outlineVariant = StudioBorder,
    error = ErrorCrimson,
    onError = StudioObsidian
)

private val StudioLightColorScheme = lightColorScheme(
    primary = CoralDeep,
    onPrimary = PaperCard,
    primaryContainer = CoralContainerLight,
    onPrimaryContainer = CoralDeep,
    secondary = AmberDeep,
    onSecondary = PaperCard,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = AmberDeep,
    tertiary = MintDeep,
    onTertiary = PaperCard,
    tertiaryContainer = MintContainerLight,
    onTertiaryContainer = MintDeep,
    background = PaperCream,
    onBackground = InkDark,
    surface = PaperCard,
    onSurface = InkDark,
    surfaceVariant = PaperSubtle,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = PaperCream,
    surfaceContainer = PaperSubtle,
    surfaceContainerHigh = PaperCard,
    outline = PaperOutline,
    outlineVariant = PaperOutline,
    error = ErrorCrimson,
    onError = PaperCard
)

val FolioCraftShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FolioCraftTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FolioCraftTypography,
        shapes = FolioCraftShapes,
        content = content
    )
}
