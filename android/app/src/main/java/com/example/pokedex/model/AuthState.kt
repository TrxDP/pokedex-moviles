package com.example.pokedex.model

data class AuthUser(
    val uid: String,
    val email: String?,
)

/** Estado de sesión observado por la navegación (guard de autenticación). */
sealed interface AuthState {
    data object Loading : AuthState
    data class Authenticated(val user: AuthUser) : AuthState
    data object Unauthenticated : AuthState
}
