package com.example.pokedex.pokemon

import com.example.pokedex.common.error.ApiException
import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.pokemon.client.PokeApiClient
import com.example.pokedex.pokemon.dto.PokemonDetailResponse
import com.example.pokedex.pokemon.dto.PokemonPageResponse
import com.example.pokedex.pokemon.dto.PokemonSearchResponse
import com.example.pokedex.pokemon.dto.PokemonTypesResponse
import org.springframework.stereotype.Service
import java.util.Locale

/** Orquesta el catálogo: listado paginado (con filtros por tipo y generación), detalle, tipos y búsqueda. */
@Service
class PokemonService(
    private val client: PokeApiClient,
    private val mapper: PokemonMapper,
) {

    /**
     * Listado paginado. Sin filtros se pagina directamente sobre PokéAPI; con [type] y/o [generation]
     * se filtra la lista completa (cacheada), se ordena por número y se pagina en memoria.
     */
    fun list(limit: Int, offset: Int, type: String? = null, generation: Int? = null): PokemonPageResponse {
        if (type == null && generation == null) return listAll(limit, offset)

        val range = generation?.let {
            PokemonGenerations.range(it)
                ?: throw ApiException(ErrorCode.INVALID_PARAMETER, "Generation must be between ${PokemonGenerations.FIRST} and ${PokemonGenerations.LAST}.")
        } ?: 1..PokemonGenerations.MAX_NATIONAL_ID

        val candidates = if (type != null) {
            val normalized = type.trim().lowercase(Locale.ROOT)
            if (normalized !in types().types) {
                throw ApiException(ErrorCode.INVALID_PARAMETER, "Unknown Pokémon type '$type'.")
            }
            client.fetchType(normalized).pokemon.map { it.pokemon }
        } else {
            client.fetchAllNames().results
        }

        val filtered = candidates
            .mapNotNull(mapper::toSummary)
            .filter { it.id in range }
            .distinctBy { it.id }
            .sortedBy { it.id }
        val page = filtered.drop(offset).take(limit)
        return PokemonPageResponse(
            count = filtered.size,
            limit = limit,
            offset = offset,
            hasMore = offset + page.size < filtered.size,
            results = page,
        )
    }

    /** Los 18 tipos jugables (se descartan "unknown", "shadow" y "stellar", que no tienen Pokémon normales). */
    fun types(): PokemonTypesResponse =
        PokemonTypesResponse(
            client.fetchTypes().results
                .filter { (mapper.extractTypeId(it.url) ?: Int.MAX_VALUE) <= PLAYABLE_TYPES }
                .map { it.name },
        )

    /**
     * Listado sin filtros paginado sobre PokéAPI. Se limita a la Pokédex Nacional (1–1025): PokéAPI lista
     * después las formas especiales (Mega, Gigamax, regionales…) con ids mayores, y esas se ocultan.
     */
    private fun listAll(limit: Int, offset: Int): PokemonPageResponse {
        val total = minOf(PokemonGenerations.MAX_NATIONAL_ID, client.fetchPage(1, 0).count)
        if (offset >= total) {
            return PokemonPageResponse(count = total, limit = limit, offset = offset, hasMore = false, results = emptyList())
        }
        val page = client.fetchPage(minOf(limit, total - offset), offset)
        val results = page.results.mapNotNull(mapper::toSummary).filter { it.id <= PokemonGenerations.MAX_NATIONAL_ID }
        return PokemonPageResponse(
            count = total,
            limit = limit,
            offset = offset,
            hasMore = offset + results.size < total,
            results = results,
        )
    }

    fun getDetail(id: Int): PokemonDetailResponse = mapper.toDetail(client.fetchPokemon(id))

    /**
     * Búsqueda por nombre: primero coincidencias por prefijo, luego las que contienen el texto.
     * Orden alfabético dentro de cada grupo y máximo [MAX_SEARCH_RESULTS] resultados.
     * Las formas especiales (ids mayores a la Pokédex Nacional) se excluyen.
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
            .filter { it.id <= PokemonGenerations.MAX_NATIONAL_ID }
            .take(MAX_SEARCH_RESULTS)
            .toList()

        return PokemonSearchResponse(query = query, results = results)
    }

    companion object {
        const val MIN_QUERY_LENGTH = 2
        const val MAX_QUERY_LENGTH = 50
        const val MAX_SEARCH_RESULTS = 20
        const val PLAYABLE_TYPES = 18
    }
}
