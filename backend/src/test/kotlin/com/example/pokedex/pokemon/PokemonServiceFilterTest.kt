package com.example.pokedex.pokemon

import com.example.pokedex.common.error.ApiException
import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.pokemon.client.PokeApiClient
import com.example.pokedex.pokemon.client.dto.PokeApiNamedResource
import com.example.pokedex.pokemon.client.dto.PokeApiPage
import com.example.pokedex.pokemon.client.dto.PokeApiType
import com.example.pokedex.pokemon.client.dto.PokeApiTypePokemon
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class PokemonServiceFilterTest {

    private val client: PokeApiClient = mock()
    private val service = PokemonService(client, PokemonMapper())

    private fun pokemon(id: Int, name: String) = PokeApiNamedResource(name, "https://pokeapi.co/api/v2/pokemon/$id/")
    private fun type(id: Int, name: String) = PokeApiNamedResource(name, "https://pokeapi.co/api/v2/type/$id/")

    init {
        whenever(client.fetchTypes()).thenReturn(
            PokeApiPage(
                count = 21,
                results = listOf(type(1, "normal"), type(10, "fire"), type(11, "water"), type(19, "stellar"), type(10001, "unknown")),
            ),
        )
        // PokéAPI devuelve los Pokémon de un tipo sin orden garantizado e incluye formas especiales (ids > 10000).
        whenever(client.fetchType("fire")).thenReturn(
            PokeApiType(
                id = 10,
                name = "fire",
                pokemon = listOf(
                    PokeApiTypePokemon(1, pokemon(155, "cyndaquil")),
                    PokeApiTypePokemon(1, pokemon(4, "charmander")),
                    PokeApiTypePokemon(1, pokemon(6, "charizard")),
                    PokeApiTypePokemon(1, pokemon(10034, "charizard-mega-x")),
                    PokeApiTypePokemon(2, pokemon(5, "charmeleon")),
                ),
            ),
        )
        whenever(client.fetchAllNames()).thenReturn(
            PokeApiPage(
                count = 6,
                results = listOf(pokemon(1, "bulbasaur"), pokemon(151, "mew"), pokemon(152, "chikorita"), pokemon(155, "cyndaquil"), pokemon(252, "treecko"), pokemon(10001, "deoxys-attack")),
            ),
        )
    }

    @Test
    fun `types only include the playable ones`() {
        assertEquals(listOf("normal", "fire", "water"), service.types().types)
    }

    @Test
    fun `type filter sorts by number and hides special forms`() {
        val page = service.list(limit = 20, offset = 0, type = "Fire")

        assertEquals(listOf(4, 5, 6, 155), page.results.map { it.id })
        assertEquals(4, page.count)
        assertFalse(page.hasMore)
    }

    @Test
    fun `generation filter uses the national dex range`() {
        val page = service.list(limit = 20, offset = 0, generation = 2)

        assertEquals(listOf("chikorita", "cyndaquil"), page.results.map { it.name })
    }

    @Test
    fun `type and generation filters can be combined`() {
        val page = service.list(limit = 20, offset = 0, type = "fire", generation = 1)

        assertEquals(listOf(4, 5, 6), page.results.map { it.id })
    }

    @Test
    fun `filtered results are paginated in memory`() {
        val first = service.list(limit = 2, offset = 0, type = "fire")
        val second = service.list(limit = 2, offset = 2, type = "fire")

        assertEquals(listOf(4, 5), first.results.map { it.id })
        assertTrue(first.hasMore)
        assertEquals(listOf(6, 155), second.results.map { it.id })
        assertFalse(second.hasMore)
    }

    @Test
    fun `unknown type is rejected with INVALID_PARAMETER`() {
        val ex = assertThrows<ApiException> { service.list(limit = 20, offset = 0, type = "stellar") }

        assertEquals(ErrorCode.INVALID_PARAMETER, ex.errorCode)
    }
}
