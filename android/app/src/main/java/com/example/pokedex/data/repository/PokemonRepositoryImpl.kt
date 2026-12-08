package com.example.pokedex.data.repository

import com.example.pokedex.core.AppResult
import com.example.pokedex.core.map
import com.example.pokedex.core.safeApiCall
import com.example.pokedex.data.mapper.toModel
import com.example.pokedex.data.remote.PokedexApiService
import com.example.pokedex.model.PokemonDetail
import com.example.pokedex.model.PokemonFilter
import com.example.pokedex.model.PokemonPage
import com.example.pokedex.model.PokemonSummary
import javax.inject.Inject

class PokemonRepositoryImpl @Inject constructor(
    private val api: PokedexApiService,
) : PokemonRepository {

    override suspend fun getPokemonPage(offset: Int, limit: Int, filter: PokemonFilter): AppResult<PokemonPage> =
        safeApiCall {
            api.getPokemonPage(limit = limit, offset = offset, type = filter.type, generation = filter.generation)
        }.map { it.toModel() }

    override suspend fun getTypes(): AppResult<List<String>> =
        safeApiCall { api.getPokemonTypes() }.map { it.types }

    override suspend fun getPokemon(id: Int): AppResult<PokemonDetail> =
        safeApiCall { api.getPokemon(id) }.map { it.toModel() }

    override suspend fun search(name: String): AppResult<List<PokemonSummary>> =
        safeApiCall { api.searchPokemon(name.trim()) }.map { page -> page.results.map { it.toModel() } }
}
