package com.example.pokedex.data.mapper

import com.example.pokedex.data.remote.dto.FavoriteDto
import com.example.pokedex.model.Favorite
import java.time.Instant
import java.time.format.DateTimeParseException

fun FavoriteDto.toModel(): Favorite =
    Favorite(
        pokemonId = pokemonId,
        name = pokemonName,
        imageUrl = spriteUrl,
        nickname = nickname,
        notes = notes,
        createdAt = createdAt?.let {
            try {
                Instant.parse(it)
            } catch (e: DateTimeParseException) {
                null
            }
        },
    )
