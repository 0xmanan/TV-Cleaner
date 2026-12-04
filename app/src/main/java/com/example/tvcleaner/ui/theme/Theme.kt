package com.example.tvcleaner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = MintGreenPrimary,
    onPrimary = MintGreenOnPrimary,
    primaryContainer = MintGreenContainer,
    onPrimaryContainer = MintGreenOnContainer,
    secondary = SecondaryTeal,
    tertiary = TertiaryEmerald,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = TextPrimaryDark,
    onSurface = TextPrimaryDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = ErrorRed,
    errorContainer = ErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = MintGreenPrimary,
    onPrimary = MintGreenOnPrimary,
    primaryContainer = MintGreenOnContainer,
    onPrimaryContainer = MintGreenContainer,
    secondary = SecondaryTeal,
    tertiary = TertiaryEmerald
)

@Composable
fun TvCleanerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
