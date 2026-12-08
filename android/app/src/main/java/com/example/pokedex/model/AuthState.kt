package com.example.pokedex.model

data class AuthUser(
    val uid: String,
    val email: String?,
    /** Nick elegido por el usuario (nombre visible de Firebase). */
    val nickname: String? = null,
) {
    /** Lo que se muestra en la app: el nick o, si no tiene, la parte del correo antes de la @. */
    val displayLabel: String
        get() = nickname?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@')?.takeIf { it.isNotBlank() } ?: DEFAULT_LABEL

    companion object {
        const val DEFAULT_LABEL = "Entrenador"
    }
}

/** Estado de sesión observado por la navegación (guard de autenticación). */
sealed interface AuthState {
    data object Loading : AuthState
    data class Authenticated(val user: AuthUser) : AuthState
    data object Unauthenticated : AuthState
}
