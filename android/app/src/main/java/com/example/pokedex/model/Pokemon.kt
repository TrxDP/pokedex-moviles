package com.example.pokedex.model

/** Modelos que ve la UI (sin anotaciones de serialización: la UI nunca ve DTOs). */

data class PokemonSummary(
    val id: Int,
    val name: String,
    val imageUrl: String,
)

data class PokemonPage(
    val items: List<PokemonSummary>,
    val total: Int,
    val hasMore: Boolean,
)

data class PokemonDetail(
    val id: Int,
    val name: String,
    /** Ilustración oficial (o sprite si no existe). */
    val imageUrl: String,
    val spriteUrl: String,
    val heightMeters: Double,
    val weightKilograms: Double,
    val baseExperience: Int?,
    val types: List<String>,
    val abilities: List<PokemonAbility>,
    val stats: List<PokemonStat>,
) {
    fun stat(name: String): Int = stats.firstOrNull { it.name == name }?.baseStat ?: 0
}

data class PokemonAbility(
    val name: String,
    val hidden: Boolean,
)

data class PokemonStat(
    val name: String,
    val baseStat: Int,
)
