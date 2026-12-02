package com.example.pokedex.presentation.theme

import androidx.compose.ui.graphics.Color

// Paleta inspirada en la Pokédex clásica
val PokedexRed = Color(0xFFE3350D)
val PokedexRedDark = Color(0xFFB3200A)
val PokedexRedLight = Color(0xFFFF8A65)
val PokedexBlue = Color(0xFF30A7D7)
val PokedexYellow = Color(0xFFFFCB05)
val PokedexInk = Color(0xFF1D1D1F)
val PokedexSurfaceLight = Color(0xFFFFFBFA)
val PokedexSurfaceDark = Color(0xFF151213)

/** Color representativo de cada tipo Pokémon (fallback gris para tipos desconocidos). */
private val typeColors = mapOf(
    "normal" to Color(0xFFA8A77A),
    "fire" to Color(0xFFEE8130),
    "water" to Color(0xFF6390F0),
    "grass" to Color(0xFF7AC74C),
    "electric" to Color(0xFFF7D02C),
    "ice" to Color(0xFF96D9D6),
    "fighting" to Color(0xFFC22E28),
    "poison" to Color(0xFFA33EA1),
    "ground" to Color(0xFFE2BF65),
    "flying" to Color(0xFFA98FF3),
    "psychic" to Color(0xFFF95587),
    "bug" to Color(0xFFA6B91A),
    "rock" to Color(0xFFB6A136),
    "ghost" to Color(0xFF735797),
    "dragon" to Color(0xFF6F35FC),
    "dark" to Color(0xFF705746),
    "steel" to Color(0xFFB7B7CE),
    "fairy" to Color(0xFFD685AD),
)

val UnknownTypeColor = Color(0xFF9E9E9E)

fun typeColor(type: String): Color = typeColors[type.lowercase()] ?: UnknownTypeColor
