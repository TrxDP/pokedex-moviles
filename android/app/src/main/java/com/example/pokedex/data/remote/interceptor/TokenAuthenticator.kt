package com.example.pokedex.data.remote.interceptor

import com.example.pokedex.data.auth.FirebaseAuthDataSource
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject

/**
 * Ante un 401 del backend: fuerza UN refresco del ID Token (`getIdToken(true)`) y reintenta UNA vez.
 * Si vuelve a fallar, la sesión se considera expirada: se cierra y la UI vuelve a Login.
 */
class TokenAuthenticator @Inject constructor(
    private val authDataSource: FirebaseAuthDataSource,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // Petición anónima (sin sesión): no hay nada que refrescar.
        if (response.request.header(AuthInterceptor.HEADER_AUTHORIZATION) == null) return null

        // Ya se reintentó una vez con un token recién emitido -> sesión expirada.
        if (response.priorResponse != null) {
            authDataSource.expireSession()
            return null
        }

        val freshToken = runBlocking { authDataSource.getIdToken(forceRefresh = true) }
        if (freshToken == null) {
            authDataSource.expireSession()
            return null
        }

        return response.request.newBuilder()
            .header(AuthInterceptor.HEADER_AUTHORIZATION, "Bearer $freshToken")
            .build()
    }
}
