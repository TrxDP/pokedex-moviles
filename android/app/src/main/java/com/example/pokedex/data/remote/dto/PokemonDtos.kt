package com.example.pokedex.data.remote.dto

import kotlinx.serialization.Serializable

/* DTOs según el contrato del backend (backend/docs/api-contract.md, sección C.4). */

@Serializable
data class PokemonSummaryDto(
    val id: Int,
    val name: String,
    val spriteUrl: String = "",
)

@Serializable
data class PokemonPageDto(
    val count: Int = 0,
    val limit: Int = 0,
    val offset: Int = 0,
    val hasMore: Boolean = false,
    val results: List<PokemonSummaryDto> = emptyList(),
)

@Serializable
data class PokemonTypesDto(
    val types: List<String> = emptyList(),
)

@Serializable
data class PokemonSearchDto(
    val query: String = "",
    val results: List<PokemonSummaryDto> = emptyList(),
)

@Serializable
data class PokemonDetailDto(
    val id: Int,
    val name: String,
    val heightMeters: Double = 0.0,
    val weightKilograms: Double = 0.0,
    val baseExperience: Int? = null,
    val types: List<String> = emptyList(),
    val abilities: List<AbilityDto> = emptyList(),
    val stats: List<StatDto> = emptyList(),
    val spriteUrl: String = "",
    val artworkUrl: String? = null,
)

@Serializable
data class AbilityDto(
    val name: String,
    val hidden: Boolean = false,
)

@Serializable
data class StatDto(
    val name: String,
    val baseStat: Int,
)
