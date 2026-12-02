package com.example.pokedex.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = PokedexRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD3),
    onPrimaryContainer = Color(0xFF3E0500),
    secondary = PokedexBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDE8F6),
    onSecondaryContainer = Color(0xFF001F2A),
    tertiary = PokedexYellow,
    onTertiary = PokedexInk,
    background = PokedexSurfaceLight,
    surface = PokedexSurfaceLight,
    onBackground = PokedexInk,
    onSurface = PokedexInk,
)

private val DarkColors = darkColorScheme(
    primary = PokedexRedLight,
    onPrimary = Color(0xFF5F1500),
    primaryContainer = PokedexRedDark,
    onPrimaryContainer = Color(0xFFFFDAD3),
    secondary = Color(0xFF8BD0F0),
    onSecondary = Color(0xFF003547),
    secondaryContainer = Color(0xFF004D65),
    onSecondaryContainer = Color(0xFFCDE8F6),
    tertiary = PokedexYellow,
    onTertiary = PokedexInk,
    background = PokedexSurfaceDark,
    surface = PokedexSurfaceDark,
)

/** Tema de la app (claro/oscuro según el sistema). Sin color dinámico para mantener la identidad visual. */
@Composable
fun PokedexTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = PokedexTypography,
        content = content,
    )
}
