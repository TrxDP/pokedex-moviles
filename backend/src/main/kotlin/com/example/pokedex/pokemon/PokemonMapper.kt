package com.example.pokedex.pokemon

import com.example.pokedex.pokemon.client.dto.PokeApiNamedResource
import com.example.pokedex.pokemon.client.dto.PokeApiPokemon
import com.example.pokedex.pokemon.dto.AbilityResponse
import com.example.pokedex.pokemon.dto.PokemonDetailResponse
import com.example.pokedex.pokemon.dto.PokemonSummaryResponse
import com.example.pokedex.pokemon.dto.StatResponse
import org.springframework.stereotype.Component

/** Transforma DTOs crudos de PokéAPI en DTOs propios de la API. Sin lógica de negocio. */
@Component
class PokemonMapper {

    fun toSummary(resource: PokeApiNamedResource): PokemonSummaryResponse? {
        val id = extractId(resource.url) ?: return null
        return PokemonSummaryResponse(id = id, name = resource.name, spriteUrl = PokemonAssetUrls.sprite(id))
    }

    fun toDetail(pokemon: PokeApiPokemon): PokemonDetailResponse =
        PokemonDetailResponse(
            id = pokemon.id,
            name = pokemon.name,
            heightMeters = pokemon.height / 10.0, // decímetros -> metros
            weightKilograms = pokemon.weight / 10.0, // hectogramos -> kilogramos
            baseExperience = pokemon.baseExperience,
            types = pokemon.types.sortedBy { it.slot }.map { it.type.name },
            abilities = pokemon.abilities.sortedBy { it.slot }.map { AbilityResponse(it.ability.name, it.isHidden) },
            stats = pokemon.stats.map { StatResponse(it.stat.name, it.baseStat) },
            spriteUrl = pokemon.sprites?.frontDefault ?: PokemonAssetUrls.sprite(pokemon.id),
            artworkUrl = pokemon.sprites?.other?.get("official-artwork")?.frontDefault,
        )

    /** Extrae el id numérico de una URL de tipo como `https://pokeapi.co/api/v2/type/10/`. */
    fun extractTypeId(url: String): Int? = TYPE_ID_REGEX.find(url)?.groupValues?.get(1)?.toIntOrNull()

    /** Extrae el id numérico de una URL como `https://pokeapi.co/api/v2/pokemon/25/`. */
    fun extractId(url: String): Int? = ID_REGEX.find(url)?.groupValues?.get(1)?.toIntOrNull()

    private companion object {
        val ID_REGEX = Regex("/pokemon/(\\d+)/?$")
        val TYPE_ID_REGEX = Regex("/type/(\\d+)/?$")
    }
}
