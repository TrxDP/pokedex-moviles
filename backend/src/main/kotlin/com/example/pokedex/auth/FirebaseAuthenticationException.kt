package com.example.pokedex.auth

import com.example.pokedex.common.error.ErrorCode
import org.springframework.security.core.AuthenticationException

/** Fallo de autenticación con el [ErrorCode] concreto que se devolverá al cliente (401). */
class FirebaseAuthenticationException(
    val errorCode: ErrorCode,
    message: String,
    cause: Throwable? = null,
) : AuthenticationException(message, cause)
