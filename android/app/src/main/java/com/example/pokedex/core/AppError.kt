package com.example.pokedex.core

/**
 * Errores que la UI sabe mostrar. Es una jerarquía sellada: el `when` de
 * [com.example.pokedex.presentation.common.toMessageRes] es exhaustivo, así que el compilador
 * obliga a traducir cualquier error nuevo (principio abierto/cerrado).
 */
sealed interface AppError {
    /** Sin conexión, timeout o servidor inalcanzable. */
    data object Network : AppError

    /** 401 del backend: el token no se aceptó. */
    data object Unauthorized : AppError

    /** El refresco del token falló: hay que volver a iniciar sesión. */
    data object SessionExpired : AppError

    /** 404. [code] es el código del backend (p. ej. POKEMON_NOT_FOUND). */
    data class NotFound(val code: String? = null) : AppError

    /** 409. [code] es el código del backend (p. ej. FAVORITE_ALREADY_EXISTS). */
    data class Conflict(val code: String? = null) : AppError

    /** 400. */
    data class Validation(val code: String? = null) : AppError

    /** 5xx (incluye 502/504 cuando PokéAPI falla). */
    data object Server : AppError

    /** Cualquier otra situación (403, JSON inválido, etc.). */
    data object Unknown : AppError

    /** Errores de Firebase Authentication (solo login/registro). */
    sealed interface AuthError : AppError {
        data object InvalidCredentials : AuthError
        data object EmailInUse : AuthError
        data object WeakPassword : AuthError
        data object UserDisabled : AuthError
    }
}
