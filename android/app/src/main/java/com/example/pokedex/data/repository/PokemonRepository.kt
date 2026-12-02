package com.example.pokedex.data.repository

import com.example.pokedex.core.AppResult
import com.example.pokedex.model.PokemonDetail
import com.example.pokedex.model.PokemonPage
import com.example.pokedex.model.PokemonSummary

/** Catálogo de Pokémon a través del backend (el frontend nunca consume PokéAPI directamente). */
interface PokemonRepository {
    suspend fun getPokemonPage(offset: Int, limit: Int): AppResult<PokemonPage>
    suspend fun getPokemon(id: Int): AppResult<PokemonDetail>
    suspend fun search(name: String): AppResult<List<PokemonSummary>>
}
