package com.example.pokedex.presentation.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `pokemon number is padded to three digits`() {
        assertEquals("#001", Formatters.pokemonNumber(1))
        assertEquals("#025", Formatters.pokemonNumber(25))
        assertEquals("#1025", Formatters.pokemonNumber(1025))
    }

    @Test
    fun `slugs become display names`() {
        assertEquals("Pikachu", Formatters.displayName("pikachu"))
        assertEquals("Mr Mime", Formatters.displayName("mr-mime"))
    }

    @Test
    fun `user input becomes a pokeapi slug`() {
        assertEquals("mr-mime", Formatters.toSlug("  Mr   Mime "))
        assertEquals("pikachu", Formatters.toSlug("PIKACHU"))
    }
}
