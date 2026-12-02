package com.example.pokedex.auth

import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority

/**
 * [org.springframework.security.core.Authentication] para un usuario de Firebase ya verificado.
 * No retiene el token (credentials = null).
 */
class FirebaseAuthenticationToken(
    private val user: AuthenticatedUser,
) : AbstractAuthenticationToken(listOf(SimpleGrantedAuthority("ROLE_USER"))) {

    init {
        isAuthenticated = true
    }

    override fun getPrincipal(): AuthenticatedUser = user

    override fun getCredentials(): Any? = null

    override fun getName(): String = user.uid
}
