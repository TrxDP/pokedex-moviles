package com.example.pokedex.data.repository

import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.auth.FirebaseAuthDataSource
import com.example.pokedex.model.AuthState
import com.example.pokedex.model.AuthUser
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val dataSource: FirebaseAuthDataSource,
) : AuthRepository {

    override val authState: Flow<AuthState> = dataSource.authState
    override val sessionExpired: Flow<Unit> = dataSource.sessionExpired
    override val currentUser: AuthUser? get() = dataSource.currentUser

    override suspend fun signIn(email: String, password: String): AppResult<Unit> =
        runFirebase { dataSource.signIn(email.trim(), password) }

    override suspend fun signUp(email: String, password: String, nickname: String): AppResult<Unit> =
        runFirebase { dataSource.signUp(email.trim(), password, nickname.trim()) }

    override suspend fun updateNickname(nickname: String): AppResult<Unit> =
        runFirebase { dataSource.updateNickname(nickname.trim()) }

    override suspend fun sendPasswordReset(email: String): AppResult<Unit> =
        when (val result = runFirebase { dataSource.sendPasswordReset(email.trim()) }) {
            // Un correo no registrado se trata como éxito: no se revela qué cuentas existen.
            is AppResult.Failure -> if (result.error == AppError.AuthError.InvalidCredentials) AppResult.Success(Unit) else result
            is AppResult.Success -> result
        }

    override fun signOut() = dataSource.signOut()

    /** Traduce excepciones concretas de Firebase a [AppError.AuthError] (tabla C.6 del plan). */
    private suspend fun runFirebase(block: suspend () -> Unit): AppResult<Unit> =
        try {
            block()
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthWeakPasswordException) {
            // Debe ir antes que InvalidCredentials: es una subclase suya.
            AppResult.Failure(AppError.AuthError.WeakPassword)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AppResult.Failure(AppError.AuthError.InvalidCredentials)
        } catch (e: FirebaseAuthUserCollisionException) {
            AppResult.Failure(AppError.AuthError.EmailInUse)
        } catch (e: FirebaseAuthInvalidUserException) {
            val error = if (e.errorCode == "ERROR_USER_DISABLED") {
                AppError.AuthError.UserDisabled
            } else {
                AppError.AuthError.InvalidCredentials
            }
            AppResult.Failure(error)
        } catch (e: FirebaseNetworkException) {
            AppResult.Failure(AppError.Network)
        } catch (e: FirebaseException) {
            AppResult.Failure(AppError.Unknown)
        }
}
