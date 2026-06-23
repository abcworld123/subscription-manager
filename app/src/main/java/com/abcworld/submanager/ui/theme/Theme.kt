package com.abcworld.submanager.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Lavender600,
    onPrimary = Color.White,
    primaryContainer = LavenderContainer,
    onPrimaryContainer = Lavender900,

    secondary = Periwinkle600,
    onSecondary = Color.White,
    secondaryContainer = PeriwinkleContainer,
    onSecondaryContainer = Periwinkle900,

    tertiary = Rose600,
    onTertiary = Color.White,
    tertiaryContainer = RoseContainer,
    onTertiaryContainer = Rose900,

    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B),

    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = Lavender300,
    onPrimary = Lavender900,
    primaryContainer = Lavender700,
    onPrimaryContainer = LavenderContainer,

    secondary = Periwinkle300,
    onSecondary = Periwinkle900,
    secondaryContainer = Periwinkle700,
    onSecondaryContainer = PeriwinkleContainer,

    tertiary = Rose300,
    onTertiary = Rose900,
    tertiaryContainer = Rose700,
    onTertiaryContainer = RoseContainer,

    error = ErrorRedDark,
    onError = Color(0xFF601410),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFF9DEDC),

    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
)

@Composable
fun SubmanagerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
