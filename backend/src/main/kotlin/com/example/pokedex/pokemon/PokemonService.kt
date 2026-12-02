package com.example.pokedex.pokemon

import com.example.pokedex.common.error.ApiException
import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.pokemon.client.PokeApiClient
import com.example.pokedex.pokemon.dto.PokemonDetailResponse
import com.example.pokedex.pokemon.dto.PokemonPageResponse
import com.example.pokedex.pokemon.dto.PokemonSearchResponse
import org.springframework.stereotype.Service
import java.util.Locale

/** Orquesta el catálogo: listado paginado, detalle y búsqueda por nombre. */
@Service
class PokemonService(
    private val client: PokeApiClient,
    private val mapper: PokemonMapper,
) {

    fun list(limit: Int, offset: Int): PokemonPageResponse {
        val page = client.fetchPage(limit, offset)
        val results = page.results.mapNotNull(mapper::toSummary)
        return PokemonPageResponse(
            count = page.count,
            limit = limit,
            offset = offset,
            hasMore = offset + page.results.size < page.count,
            results = results,
        )
    }

    fun getDetail(id: Int): PokemonDetailResponse = mapper.toDetail(client.fetchPokemon(id))

    /**
     * Búsqueda por nombre: primero coincidencias por prefijo, luego las que contienen el texto.
     * Orden alfabético dentro de cada grupo y máximo [MAX_SEARCH_RESULTS] resultados.
     */
    fun search(rawName: String): PokemonSearchResponse {
        val query = rawName.trim().lowercase(Locale.ROOT)
        if (query.length !in MIN_QUERY_LENGTH..MAX_QUERY_LENGTH) {
            throw ApiException(
                ErrorCode.INVALID_PARAMETER,
                "Parameter 'name' must have between $MIN_QUERY_LENGTH and $MAX_QUERY_LENGTH characters.",
            )
        }

        val all = client.fetchAllNames().results
        val prefixMatches = all.filter { it.name.startsWith(query) }.sortedBy { it.name }
        val containsMatches = all.filter { !it.name.startsWith(query) && it.name.contains(query) }.sortedBy { it.name }

        val results = (prefixMatches + containsMatches)
            .asSequence()
            .mapNotNull(mapper::toSummary)
            .take(MAX_SEARCH_RESULTS)
            .toList()

        return PokemonSearchResponse(query = query, results = results)
    }

    companion object {
        const val MIN_QUERY_LENGTH = 2
        const val MAX_QUERY_LENGTH = 50
        const val MAX_SEARCH_RESULTS = 20
    }
}
