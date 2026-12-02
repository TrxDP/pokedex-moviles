package com.example.pokedex.data.remote.dto

import kotlinx.serialization.Serializable

/* DTOs de favoritos (contrato C.6). El UID nunca se envía: el backend lo deriva del token. */

@Serializable
data class FavoriteDto(
    val pokemonId: Int,
    val pokemonName: String,
    val nickname: String? = null,
    val notes: String? = null,
    val spriteUrl: String = "",
    val createdAt: String? = null,
)

@Serializable
data class AddFavoriteRequest(
    val pokemonId: Int,
)

/**
 * PATCH: un campo null se OMITE del JSON (Json.explicitNulls = false) y el backend no lo modifica;
 * "" borra el valor.
 */
@Serializable
data class UpdateFavoriteRequest(
    val nickname: String? = null,
    val notes: String? = null,
)
