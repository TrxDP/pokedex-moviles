package com.example.pokedex.data.auth

import com.example.pokedex.model.AuthState
import com.example.pokedex.model.AuthUser
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ÚNICO archivo que habla con el SDK de Firebase Authentication.
 *
 * El estado de sesión se expone como Flow a partir de un `AuthStateListener`
 * (patrón listener del curso, adaptado a coroutines con `callbackFlow`).
 */
@Singleton
class FirebaseAuthDataSource @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
) : CurrentUserProvider {

    override val currentUid: String?
        get() = firebaseAuth.currentUser?.uid

    override val uidChanges: Flow<String?>
        get() = authState.map { (it as? AuthState.Authenticated)?.user?.uid }.distinctUntilChanged()

    /** Emite cuando cambia el perfil (nick): el AuthStateListener de Firebase no avisa esos cambios. */
    private val profileUpdates = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val authState: Flow<AuthState> = merge(
        callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { trySend(snapshot()) }
            firebaseAuth.addAuthStateListener(listener)
            awaitClose { firebaseAuth.removeAuthStateListener(listener) }
        },
        profileUpdates.map { snapshot() },
    ).distinctUntilChanged()

    private fun snapshot(): AuthState =
        currentUser?.let { AuthState.Authenticated(it) } ?: AuthState.Unauthenticated

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emite cuando el backend rechaza el token incluso después de refrescarlo. */
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    val currentUser: AuthUser?
        get() = firebaseAuth.currentUser?.let { AuthUser(uid = it.uid, email = it.email, nickname = it.displayName) }

    suspend fun signIn(email: String, password: String) {
        firebaseAuth.signInWithEmailAndPassword(email, password).await()
    }

    /** Crea la cuenta y guarda el [nickname] como nombre visible del perfil de Firebase. */
    suspend fun signUp(email: String, password: String, nickname: String) {
        firebaseAuth.createUserWithEmailAndPassword(email, password).await()
        updateNickname(nickname)
    }

    /** Cambia el nick (nombre visible) del usuario con sesión iniciada. */
    suspend fun updateNickname(nickname: String) {
        val user = firebaseAuth.currentUser ?: return
        user.updateProfile(userProfileChangeRequest { displayName = nickname }).await()
        profileUpdates.tryEmit(Unit)
    }

    /**
     * Envía el correo de restablecimiento de contraseña de Firebase (en español).
     * Por seguridad, Firebase puede no indicar si el correo existe (protección contra enumeración).
     */
    suspend fun sendPasswordReset(email: String) {
        firebaseAuth.setLanguageCode("es")
        firebaseAuth.sendPasswordResetEmail(email).await()
    }

    fun signOut() {
        firebaseAuth.signOut()
    }

    /**
     * ID Token actual. Con [forceRefresh] = false el SDK lo reutiliza y solo lo renueva cuando va a expirar.
     * Devuelve null si no hay sesión o si Firebase no puede emitirlo (p. ej. usuario eliminado).
     */
    suspend fun getIdToken(forceRefresh: Boolean): String? {
        val user = firebaseAuth.currentUser ?: return null
        return try {
            user.getIdToken(forceRefresh).await().token
        } catch (e: FirebaseException) {
            null
        }
    }

    /** Cierra la sesión por expiración y avisa a la UI (solo la primera vez si hay varias peticiones fallando). */
    fun expireSession() {
        if (firebaseAuth.currentUser != null) {
            firebaseAuth.signOut()
            _sessionExpired.tryEmit(Unit)
        }
    }
}
