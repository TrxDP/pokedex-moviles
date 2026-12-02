package com.example.pokedex.auth

import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.config.FirebaseProperties
import com.google.firebase.auth.AuthErrorCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import org.springframework.stereotype.Component

/**
 * Única responsabilidad: verificar un Firebase ID Token y traducir los fallos a [ErrorCode].
 */
@Component
class FirebaseTokenVerifier(
    private val firebaseAuth: FirebaseAuth,
    private val properties: FirebaseProperties,
) {

    /** @throws FirebaseAuthenticationException si el token no es válido. */
    fun verify(idToken: String): AuthenticatedUser {
        try {
            val decoded = firebaseAuth.verifyIdToken(idToken, properties.checkRevoked)
            return AuthenticatedUser(uid = decoded.uid, email = decoded.email, name = decoded.name)
        } catch (ex: FirebaseAuthException) {
            throw when (ex.authErrorCode) {
                AuthErrorCode.EXPIRED_ID_TOKEN ->
                    FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_EXPIRED, "ID token has expired.", ex)
                AuthErrorCode.REVOKED_ID_TOKEN ->
                    FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_REVOKED, "ID token has been revoked.", ex)
                else ->
                    FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_INVALID, "ID token is invalid.", ex)
            }
        } catch (ex: IllegalArgumentException) {
            throw FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_INVALID, "ID token is invalid.", ex)
        }
    }
}
