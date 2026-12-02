package com.example.pokedex.favorites.dto

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.Instant

/**
 * Cuerpo de POST /api/v1/me/favorites. `pokemonId` es nullable para que un campo ausente
 * produzca VALIDATION_ERROR (y no un error de Jackson). El UID nunca viaja en el cuerpo.
 */
data class CreateFavoriteRequest(
    @field:NotNull
    @field:Min(1)
    val pokemonId: Int? = null,
)

/**
 * Cuerpo de PATCH. Ausente/null = no cambia; "" o en blanco = se borra; texto = se guarda recortado.
 */
data class UpdateFavoriteRequest(
    @field:Size(max = 50)
    val nickname: String? = null,

    @field:Size(max = 500)
    val notes: String? = null,
)

/** Representación de un favorito. El UID del propietario nunca aparece. */
data class FavoriteResponse(
    val pokemonId: Int,
    val pokemonName: String,
    val nickname: String?,
    val notes: String?,
    val spriteUrl: String,
    val createdAt: Instant,
)
