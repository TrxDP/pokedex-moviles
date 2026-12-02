package com.example.pokedex.favorites

import com.example.pokedex.common.error.ApiException
import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.favorites.dto.FavoriteResponse
import com.example.pokedex.favorites.dto.UpdateFavoriteRequest
import com.example.pokedex.favorites.model.FavoritePokemon
import com.example.pokedex.favorites.repository.FavoritePokemonRepository
import com.example.pokedex.pokemon.PokemonService
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Reglas de negocio de favoritos. Toda operación recibe el UID del token (nunca del cliente),
 * por lo que un usuario no puede ver ni modificar favoritos de otro.
 */
@Service
class FavoriteService(
    private val repository: FavoritePokemonRepository,
    private val pokemonService: PokemonService,
    private val mapper: FavoriteMapper,
) {

    fun list(uid: String): List<FavoriteResponse> =
        repository.findAllByFirebaseUidOrderByCreatedAtDesc(uid).map(mapper::toResponse)

    fun get(uid: String, pokemonId: Int): FavoriteResponse =
        mapper.toResponse(findOwned(uid, pokemonId))

    /**
     * Flujo: (1) duplicado -> 409; (2) valida existencia en PokéAPI (404/502/504) sin transacción abierta;
     * (3) persiste; (4) si una petición concurrente ganó la carrera, la restricción única produce 409.
     */
    fun create(uid: String, pokemonId: Int): FavoriteResponse {
        if (repository.existsByFirebaseUidAndPokemonId(uid, pokemonId)) {
            throw FavoriteAlreadyExistsException(pokemonId)
        }

        val pokemon = pokemonService.getDetail(pokemonId)

        try {
            val saved = repository.saveAndFlush(
                FavoritePokemon(firebaseUid = uid, pokemonId = pokemonId, pokemonName = pokemon.name),
            )
            return mapper.toResponse(saved)
        } catch (ex: DataIntegrityViolationException) {
            throw FavoriteAlreadyExistsException(pokemonId, ex)
        }
    }

    @Transactional
    fun update(uid: String, pokemonId: Int, request: UpdateFavoriteRequest): FavoriteResponse {
        if (request.nickname == null && request.notes == null) {
            throw ApiException(ErrorCode.VALIDATION_ERROR, "At least one of nickname or notes must be provided.")
        }

        val favorite = findOwned(uid, pokemonId)
        request.nickname?.let { favorite.nickname = normalize(it) }
        request.notes?.let { favorite.notes = normalize(it) }
        return mapper.toResponse(repository.save(favorite))
    }

    @Transactional
    fun delete(uid: String, pokemonId: Int) {
        val deleted = repository.deleteByFirebaseUidAndPokemonId(uid, pokemonId)
        if (deleted == 0L) {
            throw FavoriteNotFoundException(pokemonId)
        }
    }

    private fun findOwned(uid: String, pokemonId: Int): FavoritePokemon =
        repository.findByFirebaseUidAndPokemonId(uid, pokemonId) ?: throw FavoriteNotFoundException(pokemonId)

    /** Recorta; una cadena vacía o en blanco borra el valor (NULL). */
    private fun normalize(value: String): String? = value.trim().ifEmpty { null }
}
