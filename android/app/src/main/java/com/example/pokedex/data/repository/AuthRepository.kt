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
    suspend fun signUp(email: String, password: String): AppResult<Unit>
    fun signOut()
}
