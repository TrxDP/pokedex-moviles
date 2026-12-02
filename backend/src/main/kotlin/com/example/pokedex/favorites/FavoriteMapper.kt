package com.example.pokedex.favorites

import com.example.pokedex.favorites.dto.FavoriteResponse
import com.example.pokedex.favorites.model.FavoritePokemon
import com.example.pokedex.pokemon.PokemonAssetUrls
import org.springframework.stereotype.Component

/** Entidad JPA -> DTO de API (el modelo de persistencia nunca se expone). */
@Component
class FavoriteMapper {

    fun toResponse(entity: FavoritePokemon): FavoriteResponse =
        FavoriteResponse(
            pokemonId = entity.pokemonId,
            pokemonName = entity.pokemonName,
            nickname = entity.nickname,
            notes = entity.notes,
            spriteUrl = PokemonAssetUrls.sprite(entity.pokemonId),
            createdAt = entity.createdAt,
        )
}
