package com.example.pokedex.pokemon

import com.example.pokedex.pokemon.client.PokeApiClient
import com.example.pokedex.pokemon.client.dto.PokeApiNamedResource
import com.example.pokedex.pokemon.client.dto.PokeApiPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/** Las formas especiales de PokéAPI (ids > 1025) no deben aparecer en el listado ni en la búsqueda. */
class PokemonServiceSpecialFormsTest {

    private val client: PokeApiClient = mock()
    private val service = PokemonService(client, PokemonMapper())

    private fun pokemon(id: Int, name: String) = PokeApiNamedResource(name, "https://pokeapi.co/api/v2/pokemon/$id/")

    init {
        // PokéAPI informa 1351 entradas: 1025 de la Pokédex Nacional + 326 formas especiales.
        whenever(client.fetchPage(1, 0)).thenReturn(PokeApiPage(count = 1351, results = listOf(pokemon(1, "bulbasaur"))))
    }

    @Test
    fun `unfiltered list counts only the national dex`() {
        whenever(client.fetchPage(20, 0)).thenReturn(PokeApiPage(count = 1351, results = (1..20).map { pokemon(it, "p$it") }))

        val page = service.list(limit = 20, offset = 0)

        assertEquals(1025, page.count)
        assertTrue(page.hasMore)
    }

    @Test
    fun `last page stops at pecharunt and hides the forms that follow`() {
        whenever(client.fetchPage(5, 1020)).thenReturn(PokeApiPage(count = 1351, results = (1021..1025).map { pokemon(it, "p$it") }))

        val page = service.list(limit = 20, offset = 1020)

        assertEquals((1021..1025).toList(), page.results.map { it.id })
        assertFalse(page.hasMore)
    }

    @Test
    fun `offset beyond the national dex returns an empty last page`() {
        val page = service.list(limit = 20, offset = 1025)

        assertTrue(page.results.isEmpty())
        assertFalse(page.hasMore)
    }

    @Test
    fun `search excludes mega and gigantamax forms`() {
        whenever(client.fetchAllNames()).thenReturn(
            PokeApiPage(
                count = 4,
                results = listOf(pokemon(6, "charizard"), pokemon(10034, "charizard-mega-x"), pokemon(10035, "charizard-mega-y"), pokemon(10196, "charizard-gmax")),
            ),
        )

        val result = service.search("charizard")

        assertEquals(listOf("charizard"), result.results.map { it.name })
    }
}
