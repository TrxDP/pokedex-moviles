package com.example.pokedex.favorites

import com.example.pokedex.common.error.ApiException
import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.favorites.dto.UpdateFavoriteRequest
import com.example.pokedex.favorites.model.FavoritePokemon
import com.example.pokedex.favorites.repository.FavoritePokemonRepository
import com.example.pokedex.pokemon.PokemonNotFoundException
import com.example.pokedex.pokemon.PokemonService
import com.example.pokedex.pokemon.dto.PokemonDetailResponse
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.dao.DataIntegrityViolationException

class FavoriteServiceTest {

    private val repository: FavoritePokemonRepository = mock()
    private val pokemonService: PokemonService = mock()
    private val service = FavoriteService(repository, pokemonService, FavoriteMapper())

    private val pikachu = PokemonDetailResponse(
        id = 25,
        name = "pikachu",
        heightMeters = 0.4,
        weightKilograms = 6.0,
        baseExperience = 112,
        types = listOf("electric"),
        abilities = emptyList(),
        stats = emptyList(),
        spriteUrl = "sprite",
        artworkUrl = null,
    )

    @Test
    fun `create stores the favorite with the name from PokeAPI`() {
        whenever(repository.existsByFirebaseUidAndPokemonId("uid-a", 25)).thenReturn(false)
        whenever(pokemonService.getDetail(25)).thenReturn(pikachu)
        whenever(repository.saveAndFlush(any<FavoritePokemon>())).thenAnswer { it.arguments[0] }

        val result = service.create("uid-a", 25)

        assertEquals(25, result.pokemonId)
        assertEquals("pikachu", result.pokemonName)
        verify(repository).saveAndFlush(argThat<FavoritePokemon> { firebaseUid == "uid-a" && pokemonId == 25 })
    }

    @Test
    fun `duplicate favorite is rejected with 409 before calling PokeAPI`() {
        whenever(repository.existsByFirebaseUidAndPokemonId("uid-a", 25)).thenReturn(true)

        val ex = assertThrows<FavoriteAlreadyExistsException> { service.create("uid-a", 25) }

        assertEquals(ErrorCode.FAVORITE_ALREADY_EXISTS, ex.errorCode)
        verify(pokemonService, never()).getDetail(any())
    }

    @Test
    fun `concurrent duplicate detected by the unique constraint maps to 409`() {
        whenever(repository.existsByFirebaseUidAndPokemonId("uid-a", 25)).thenReturn(false)
        whenever(pokemonService.getDetail(25)).thenReturn(pikachu)
        whenever(repository.saveAndFlush(any<FavoritePokemon>())).thenThrow(DataIntegrityViolationException("uk"))

        assertThrows<FavoriteAlreadyExistsException> { service.create("uid-a", 25) }
    }

    @Test
    fun `unknown pokemon is not persisted`() {
        whenever(repository.existsByFirebaseUidAndPokemonId("uid-a", 9_999_999)).thenReturn(false)
        whenever(pokemonService.getDetail(9_999_999)).thenThrow(PokemonNotFoundException(9_999_999))

        assertThrows<PokemonNotFoundException> { service.create("uid-a", 9_999_999) }
        verify(repository, never()).saveAndFlush(any<FavoritePokemon>())
    }

    @Test
    fun `favorite of another user is indistinguishable from a missing one (404)`() {
        // El repositorio filtra por UID: para "uid-b" el favorito de "uid-a" no existe.
        whenever(repository.findByFirebaseUidAndPokemonId("uid-b", 25)).thenReturn(null)
        whenever(repository.deleteByFirebaseUidAndPokemonId("uid-b", 25)).thenReturn(0L)

        assertThrows<FavoriteNotFoundException> { service.get("uid-b", 25) }
        assertThrows<FavoriteNotFoundException> {
            service.update("uid-b", 25, UpdateFavoriteRequest(nickname = "Sparky"))
        }
        assertThrows<FavoriteNotFoundException> { service.delete("uid-b", 25) }
    }

    @Test
    fun `empty patch is rejected with VALIDATION_ERROR`() {
        val ex = assertThrows<ApiException> { service.update("uid-a", 25, UpdateFavoriteRequest()) }

        assertEquals(ErrorCode.VALIDATION_ERROR, ex.errorCode)
        verify(repository, never()).findByFirebaseUidAndPokemonId(any(), any())
    }

    @Test
    fun `patch trims values and blank strings clear the field`() {
        val entity = FavoritePokemon(firebaseUid = "uid-a", pokemonId = 25, pokemonName = "pikachu", notes = "old")
        whenever(repository.findByFirebaseUidAndPokemonId("uid-a", 25)).thenReturn(entity)
        whenever(repository.save(any<FavoritePokemon>())).thenAnswer { it.arguments[0] }

        val result = service.update("uid-a", 25, UpdateFavoriteRequest(nickname = "  Sparky  ", notes = "   "))

        assertEquals("Sparky", result.nickname)
        assertNull(result.notes)
    }
}
