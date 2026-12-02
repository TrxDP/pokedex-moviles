package com.example.pokedex.auth

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Extrae el `Authorization: Bearer <token>`, lo verifica y deja el usuario en el SecurityContext.
 *
 * - Sin cabecera Bearer: continúa la cadena; las reglas de autorización responderán 401 si la ruta lo exige.
 * - Token inválido/expirado/revocado: limpia el contexto y responde 401 con el código concreto.
 *
 * No es un @Component a propósito (ver [com.example.pokedex.config.SecurityConfig]).
 */
class FirebaseAuthenticationFilter(
    private val tokenVerifier: FirebaseTokenVerifier,
    private val authenticationEntryPoint: AuthenticationEntryPoint,
) : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        request.requestURI.startsWith("/actuator")

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val token = extractBearerToken(request)
        if (token == null) {
            filterChain.doFilter(request, response)
            return
        }

        try {
            val user = tokenVerifier.verify(token)
            val context = SecurityContextHolder.createEmptyContext()
            context.authentication = FirebaseAuthenticationToken(user)
            SecurityContextHolder.setContext(context)
            log.debug("Authenticated request for uid={}", user.uid)
        } catch (ex: FirebaseAuthenticationException) {
            SecurityContextHolder.clearContext()
            authenticationEntryPoint.commence(request, response, ex)
            return
        }

        filterChain.doFilter(request, response)
    }

    private fun extractBearerToken(request: HttpServletRequest): String? {
        val header = request.getHeader(HttpHeaders.AUTHORIZATION) ?: return null
        if (!header.startsWith(BEARER_PREFIX, ignoreCase = true)) return null
        return header.substring(BEARER_PREFIX.length).trim().ifEmpty { null }
    }

    private companion object {
        const val BEARER_PREFIX = "Bearer "
    }
}
