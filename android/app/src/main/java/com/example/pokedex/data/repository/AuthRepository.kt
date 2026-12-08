package com.example.pokedex.data.repository

import com.example.pokedex.core.AppResult
import com.example.pokedex.model.AuthState
import com.example.pokedex.model.AuthUser
import kotlinx.coroutines.flow.Flow

/** Autenticación con Firebase (registro, login, logout y estado de sesión). No llama al backend. */
interface AuthRepository {
    val authState: Flow<AuthState>
    val sessionExpired: Flow<Unit>
    val currentUser: AuthUser?

    suspend fun signIn(email: String, password: String): AppResult<Unit>
    suspend fun signUp(email: String, password: String, nickname: String): AppResult<Unit>

    /** Cambia el nick que se muestra en la app. */
    suspend fun updateNickname(nickname: String): AppResult<Unit>

    /** Pide a Firebase enviar el enlace para restablecer la contraseña. */
    suspend fun sendPasswordReset(email: String): AppResult<Unit>
    fun signOut()
}
