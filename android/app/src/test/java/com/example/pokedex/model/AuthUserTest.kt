package com.example.pokedex.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AuthUserTest {

    @Test
    fun `nickname is shown when present`() {
        assertEquals("Ash Ketchum", AuthUser("uid", "ash@pokedex.test", "Ash Ketchum").displayLabel)
    }

    @Test
    fun `without nickname the email name is shown`() {
        assertEquals("misty", AuthUser("uid", "misty@pokedex.test", null).displayLabel)
        assertEquals("misty", AuthUser("uid", "misty@pokedex.test", "   ").displayLabel)
    }

    @Test
    fun `without nickname nor email a generic label is shown`() {
        assertEquals(AuthUser.DEFAULT_LABEL, AuthUser("uid", null, null).displayLabel)
    }
}
