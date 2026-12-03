package com.example.pokedex.model

import java.time.Instant

data class Favorite(
    val pokemonId: Int,
    val name: String,
    val imageUrl: String,
    val nickname: String?,
    val notes: String?,
    val createdAt: Instant?,
)

/** Lista de favoritos junto con su origen: el backend o la copia local del dispositivo. */
data class FavoritesSnapshot(
    val items: List<Favorite>,
    /** true si el backend no respondió y se muestra la copia guardada en el dispositivo. */
    val fromCache: Boolean,
)
