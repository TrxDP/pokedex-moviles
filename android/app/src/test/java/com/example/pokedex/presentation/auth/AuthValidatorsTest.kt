package com.example.pokedex.presentation.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorsTest {

    @Test
    fun `email validation`() {
        assertEquals(FieldError.REQUIRED, AuthValidators.validateEmail(""))
        assertEquals(FieldError.REQUIRED, AuthValidators.validateEmail("   "))
        assertEquals(FieldError.INVALID_EMAIL, AuthValidators.validateEmail("ash"))
        assertEquals(FieldError.INVALID_EMAIL, AuthValidators.validateEmail("ash@pallet"))
        assertNull(AuthValidators.validateEmail("ash@pallet.town"))
        assertNull(AuthValidators.validateEmail("  misty.water@cerulean.gym  "))
    }

    @Test
    fun `new password needs at least six characters`() {
        assertEquals(FieldError.REQUIRED, AuthValidators.validateNewPassword(""))
        assertEquals(FieldError.PASSWORD_TOO_SHORT, AuthValidators.validateNewPassword("12345"))
        assertNull(AuthValidators.validateNewPassword("123456"))
    }

    @Test
    fun `login password only has to be present`() {
        assertEquals(FieldError.REQUIRED, AuthValidators.validateLoginPassword(""))
        assertNull(AuthValidators.validateLoginPassword("1"))
    }

    @Test
    fun `nickname validation`() {
        assertEquals(FieldError.REQUIRED, AuthValidators.validateNickname("   "))
        assertEquals(FieldError.NICKNAME_LENGTH, AuthValidators.validateNickname("Al"))
        assertEquals(FieldError.NICKNAME_LENGTH, AuthValidators.validateNickname("a".repeat(21)))
        assertEquals(FieldError.NICKNAME_CHARACTERS, AuthValidators.validateNickname("Ash<script>"))
        assertNull(AuthValidators.validateNickname("Ash Ketchum"))
        assertNull(AuthValidators.validateNickname("  Pikachú_99  "))
    }

    @Test
    fun `confirmation must match`() {
        assertEquals(FieldError.REQUIRED, AuthValidators.validateConfirmation("secret1", ""))
        assertEquals(FieldError.PASSWORDS_DONT_MATCH, AuthValidators.validateConfirmation("secret1", "secret2"))
        assertNull(AuthValidators.validateConfirmation("secret1", "secret1"))
    }
}
