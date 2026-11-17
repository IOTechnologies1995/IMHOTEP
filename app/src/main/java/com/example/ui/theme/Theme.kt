package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ImhotepDarkColorScheme = darkColorScheme(
    primary = ScarabCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ScarabCyanContainer,
    onPrimaryContainer = ScarabCyanBright,
    secondary = PharaohGold,
    onSecondary = ObsidianVoid,
    secondaryContainer = PharaohGoldContainer,
    onSecondaryContainer = PharaohGoldLight,
    tertiary = LotusEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = LotusEmeraldContainer,
    onTertiaryContainer = LotusEmerald,
    background = ObsidianVoid,
    onBackground = AlabasterText,
    surface = BasaltSurface,
    onSurface = AlabasterText,
    surfaceVariant = NileSlate,
    onSurfaceVariant = SandstoneMuted,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = BasaltSurface,
    surfaceContainer = NileSlate,
    surfaceContainerHigh = NileSlateElevated,
    outline = PapyrusBorder,
    outlineVariant = AnkhGoldHairline,
    error = AlertCoral,
    onError = ObsidianVoid,
    errorContainer = AlertCoralContainer,
    onErrorContainer = AlertCoral
)

val ImhotepShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ImhotepTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ImhotepDarkColorScheme,
        typography = ImhotepTypography,
        shapes = ImhotepShapes,
        content = content
    )
}
