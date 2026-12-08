package com.example.pokedex.presentation.auth

/** Error de validación de un campo del formulario (la UI lo traduce a texto). */
enum class FieldError {
    REQUIRED,
    INVALID_EMAIL,
    PASSWORD_TOO_SHORT,
    PASSWORDS_DONT_MATCH,
    NICKNAME_LENGTH,
    NICKNAME_CHARACTERS,
}

/**
 * Validaciones puras (sin Android) para login y registro. Se validan en el cliente
 * ANTES de llamar a Firebase. Probadas en AuthValidatorsTest.
 */
object AuthValidators {
    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(email: String): FieldError? = when {
        email.isBlank() -> FieldError.REQUIRED
        !EMAIL_REGEX.matches(email.trim()) -> FieldError.INVALID_EMAIL
        else -> null
    }

    /** Para registro: exige longitud mínima. */
    fun validateNewPassword(password: String): FieldError? = when {
        password.isEmpty() -> FieldError.REQUIRED
        password.length < MIN_PASSWORD_LENGTH -> FieldError.PASSWORD_TOO_SHORT
        else -> null
    }

    /** Para login: solo que no esté vacía (la regla de longitud es de Firebase). */
    fun validateLoginPassword(password: String): FieldError? =
        if (password.isEmpty()) FieldError.REQUIRED else null

    const val NICKNAME_MIN_LENGTH = 3
    const val NICKNAME_MAX_LENGTH = 20

    /** Letras (con tildes y ñ), números, espacios, guion y guion bajo. */
    private val NICKNAME_REGEX = Regex("^[\\p{L}0-9 _-]+$")

    /** Nick: obligatorio, de 3 a 20 caracteres (sin contar espacios de los extremos). */
    fun validateNickname(nickname: String): FieldError? {
        val trimmed = nickname.trim()
        return when {
            trimmed.isEmpty() -> FieldError.REQUIRED
            trimmed.length !in NICKNAME_MIN_LENGTH..NICKNAME_MAX_LENGTH -> FieldError.NICKNAME_LENGTH
            !NICKNAME_REGEX.matches(trimmed) -> FieldError.NICKNAME_CHARACTERS
            else -> null
        }
    }

    fun validateConfirmation(password: String, confirmation: String): FieldError? = when {
        confirmation.isEmpty() -> FieldError.REQUIRED
        confirmation != password -> FieldError.PASSWORDS_DONT_MATCH
        else -> null
    }
}
