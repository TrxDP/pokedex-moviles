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

/** Filtros del listado. null = sin filtrar por ese criterio. */
data class PokemonFilter(
    val type: String? = null,
    val generation: Int? = null,
) {
    val isActive: Boolean get() = type != null || generation != null
}

/** Valores conocidos para los filtros (se usan si el backend no responde la lista de tipos). */
object PokemonCatalog {
    val TYPES = listOf(
        "normal", "fighting", "flying", "poison", "ground", "rock", "bug", "ghost", "steel",
        "fire", "water", "grass", "electric", "psychic", "ice", "dragon", "dark", "fairy",
    )
    val GENERATIONS = 1..9
}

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
