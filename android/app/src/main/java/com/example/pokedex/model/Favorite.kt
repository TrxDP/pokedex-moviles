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
