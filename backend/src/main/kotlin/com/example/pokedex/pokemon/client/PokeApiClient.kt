package com.example.pokedex.pokemon.client

import com.example.pokedex.config.CacheConfig
import com.example.pokedex.pokemon.ExternalServiceException
import com.example.pokedex.pokemon.ExternalServiceTimeoutException
import com.example.pokedex.pokemon.PokemonNotFoundException
import com.example.pokedex.pokemon.client.dto.PokeApiPage
import com.example.pokedex.pokemon.client.dto.PokeApiPokemon
import com.example.pokedex.pokemon.client.dto.PokeApiType
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.cache.annotation.Cacheable
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.stereotype.Component
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.body
import java.net.SocketTimeoutException
import java.net.http.HttpTimeoutException

/**
 * Único punto del sistema que conoce las URLs, el formato JSON y los errores de PokéAPI
 * (principio abierto/cerrado: cambiar de proveedor no toca servicios ni controladores).
 */
@Component
class PokeApiClient(
    @param:Qualifier("pokeApiRestClient") private val restClient: RestClient,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Cacheable(cacheNames = [CacheConfig.POKEMON_PAGE], key = "#limit + '-' + #offset")
    fun fetchPage(limit: Int, offset: Int): PokeApiPage = call("page limit=$limit offset=$offset") {
        restClient.get()
            .uri("/pokemon?limit={limit}&offset={offset}", limit, offset)
            .retrieve()
            .onStatus(HttpStatusCode::isError) { _, response ->
                throw ExternalServiceException("PokeAPI responded with status ${response.statusCode.value()}.")
            }
            .body<PokeApiPage>()
    }

    @Cacheable(cacheNames = [CacheConfig.POKEMON_DETAIL], key = "#id")
    fun fetchPokemon(id: Int): PokeApiPokemon = call("pokemon $id") {
        restClient.get()
            .uri("/pokemon/{id}", id)
            .retrieve()
            .onStatus({ it.value() == HttpStatus.NOT_FOUND.value() }) { _, _ ->
                throw PokemonNotFoundException(id)
            }
            .onStatus(HttpStatusCode::isError) { _, response ->
                throw ExternalServiceException("PokeAPI responded with status ${response.statusCode.value()}.")
            }
            .body<PokeApiPokemon>()
    }

    /** Lista de tipos (incluye tipos especiales como "unknown" o "shadow"; el servicio los filtra). */
    @Cacheable(cacheNames = [CacheConfig.POKEMON_TYPES])
    fun fetchTypes(): PokeApiPage = call("types") {
        restClient.get()
            .uri("/type?limit={limit}", TYPES_LIMIT)
            .retrieve()
            .onStatus(HttpStatusCode::isError) { _, response ->
                throw ExternalServiceException("PokeAPI responded with status ${response.statusCode.value()}.")
            }
            .body<PokeApiPage>()
    }

    /** Todos los Pokémon de un tipo. */
    @Cacheable(cacheNames = [CacheConfig.POKEMON_TYPE], key = "#name")
    fun fetchType(name: String): PokeApiType = call("type $name") {
        restClient.get()
            .uri("/type/{name}", name)
            .retrieve()
            .onStatus(HttpStatusCode::isError) { _, response ->
                throw ExternalServiceException("PokeAPI responded with status ${response.statusCode.value()}.")
            }
            .body<PokeApiType>()
    }

    /** Lista completa de nombres (≈1.350 entradas), usada por la búsqueda. Se cachea una sola vez. */
    @Cacheable(cacheNames = [CacheConfig.POKEMON_NAMES])
    fun fetchAllNames(): PokeApiPage = fetchPageUncached(ALL_POKEMON_LIMIT, 0)

    private fun fetchPageUncached(limit: Int, offset: Int): PokeApiPage = call("all names") {
        restClient.get()
            .uri("/pokemon?limit={limit}&offset={offset}", limit, offset)
            .retrieve()
            .onStatus(HttpStatusCode::isError) { _, response ->
                throw ExternalServiceException("PokeAPI responded with status ${response.statusCode.value()}.")
            }
            .body<PokeApiPage>()
    }

    /** Ejecuta la petición traduciendo errores de red/timeout a excepciones de la API. */
    private fun <T : Any> call(description: String, request: () -> T?): T {
        try {
            return request() ?: throw ExternalServiceException("PokeAPI returned an empty body.")
        } catch (ex: ResourceAccessException) {
            if (ex.isTimeout()) {
                log.warn("PokeAPI timeout ({})", description)
                throw ExternalServiceTimeoutException(ex)
            }
            log.warn("PokeAPI unreachable ({}): {}", description, ex.message)
            throw ExternalServiceException("PokeAPI is unreachable.", ex)
        } catch (ex: RestClientException) {
            log.warn("PokeAPI error ({}): {}", description, ex.message)
            throw ExternalServiceException("PokeAPI request failed.", ex)
        }
    }

    private fun Throwable.isTimeout(): Boolean =
        generateSequence(this as Throwable?) { it.cause }
            .any { it is SocketTimeoutException || it is HttpTimeoutException }

    private companion object {
        const val ALL_POKEMON_LIMIT = 100_000
        const val TYPES_LIMIT = 100
    }
}
