package com.example.pokedex.pokemon.dto

/** Elemento de listado/búsqueda. */
data class PokemonSummaryResponse(
    val id: Int,
    val name: String,
    val spriteUrl: String,
)

/** Respuesta de GET /api/v1/pokemon. */
data class PokemonPageResponse(
    val count: Int,
    val limit: Int,
    val offset: Int,
    val hasMore: Boolean,
    val results: List<PokemonSummaryResponse>,
)

/** Respuesta de GET /api/v1/pokemon/types: los 18 tipos jugables, en el orden de PokéAPI. */
data class PokemonTypesResponse(
    val types: List<String>,
)

/** Respuesta de GET /api/v1/pokemon/search. */
data class PokemonSearchResponse(
    val query: String,
    val results: List<PokemonSummaryResponse>,
)

/** Respuesta de GET /api/v1/pokemon/{id}. Altura en metros y peso en kilogramos. */
data class PokemonDetailResponse(
    val id: Int,
    val name: String,
    val heightMeters: Double,
    val weightKilograms: Double,
    val baseExperience: Int?,
    val types: List<String>,
    val abilities: List<AbilityResponse>,
    val stats: List<StatResponse>,
    val spriteUrl: String,
    val artworkUrl: String?,
)

data class AbilityResponse(
    val name: String,
    val hidden: Boolean,
)

data class StatResponse(
    val name: String,
    val baseStat: Int,
)
