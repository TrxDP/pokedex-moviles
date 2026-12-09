package com.example.pokedex.pokemon.client.dto

import com.fasterxml.jackson.annotation.JsonProperty

/*
 * Respuestas crudas de PokéAPI. Solo se declaran los campos que se usan; Jackson ignora el resto.
 * Son internas al módulo pokemon y nunca se exponen en la API propia.
 */

data class PokeApiNamedResource(
    val name: String,
    val url: String,
)

data class PokeApiPage(
    val count: Int,
    val next: String? = null,
    val results: List<PokeApiNamedResource> = emptyList(),
)

data class PokeApiPokemon(
    val id: Int,
    val name: String,
    val height: Int,
    val weight: Int,
    @param:JsonProperty("base_experience")
    val baseExperience: Int? = null,
    val types: List<PokeApiTypeSlot> = emptyList(),
    val abilities: List<PokeApiAbilitySlot> = emptyList(),
    val stats: List<PokeApiStatSlot> = emptyList(),
    val sprites: PokeApiSprites? = null,
)

/** Respuesta de GET /type/{name}: todos los Pokémon de ese tipo. */
data class PokeApiType(
    val id: Int,
    val name: String,
    val pokemon: List<PokeApiTypePokemon> = emptyList(),
)

data class PokeApiTypePokemon(
    val slot: Int,
    val pokemon: PokeApiNamedResource,
)

data class PokeApiTypeSlot(
    val slot: Int,
    val type: PokeApiNamedResource,
)

data class PokeApiAbilitySlot(
    val ability: PokeApiNamedResource,
    @param:JsonProperty("is_hidden")
    val isHidden: Boolean = false,
    val slot: Int = 0,
)

data class PokeApiStatSlot(
    @param:JsonProperty("base_stat")
    val baseStat: Int,
    val stat: PokeApiNamedResource,
)

data class PokeApiSprites(
    @param:JsonProperty("front_default")
    val frontDefault: String? = null,
    val other: Map<String, PokeApiSpriteSet?>? = null,
)

data class PokeApiSpriteSet(
    @param:JsonProperty("front_default")
    val frontDefault: String? = null,
)
