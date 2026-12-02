package com.example.pokedex.auth

/**
 * Principal autenticado, construido a partir de un Firebase ID Token verificado.
 * Los controladores lo reciben con `@AuthenticationPrincipal`; el UID nunca llega del cliente.
 */
data class AuthenticatedUser(
    val uid: String,
    val email: String?,
    val name: String?,
)
