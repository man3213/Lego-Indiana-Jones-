package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GoldenTempleColorScheme = darkColorScheme(
    primary = TempleGold,
    onPrimary = TempleOnAccent,
    primaryContainer = TempleGoldContainer,
    onPrimaryContainer = TempleGoldBright,
    secondary = JungleEmerald,
    onSecondary = TempleOnAccent,
    secondaryContainer = JungleEmeraldContainer,
    onSecondaryContainer = JungleEmerald,
    tertiary = TempleGoldBright,
    onTertiary = TempleOnAccent,
    background = TempleObsidian,
    onBackground = ParchmentPrimary,
    surface = TempleSurface,
    onSurface = ParchmentPrimary,
    surfaceVariant = TempleSurfaceElevated,
    onSurfaceVariant = ParchmentSecondary,
    outline = TempleOutline,
    outlineVariant = TempleGoldBorder,
    error = StatusError,
    onError = TempleObsidian
)

@Composable
fun IndianaJonesPspTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GoldenTempleColorScheme,
        typography = Typography,
        content = content
    )
}
