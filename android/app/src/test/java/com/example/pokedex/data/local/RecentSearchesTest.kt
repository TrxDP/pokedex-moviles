package com.example.pokedex.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentSearchesTest {

    @Test
    fun `new query goes first and is normalized`() {
        assertEquals(listOf("pika", "char"), RecentSearches.add(listOf("char"), "  Pika "))
    }

    @Test
    fun `repeated query moves to the top without duplicates`() {
        assertEquals(listOf("char", "pika", "eevee"), RecentSearches.add(listOf("pika", "char", "eevee"), "CHAR"))
    }

    @Test
    fun `list keeps at most five items`() {
        val full = listOf("a1", "a2", "a3", "a4", "a5")

        val result = RecentSearches.add(full, "nuevo")

        assertEquals(RecentSearches.MAX_ITEMS, result.size)
        assertEquals("nuevo", result.first())
        assertEquals(false, result.contains("a5"))
    }

    @Test
    fun `blank query is ignored`() {
        assertEquals(listOf("pika"), RecentSearches.add(listOf("pika"), "   "))
    }
}
