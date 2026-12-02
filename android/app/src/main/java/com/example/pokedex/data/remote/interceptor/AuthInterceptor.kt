package com.example.pokedex.data.remote.interceptor

import com.example.pokedex.data.auth.FirebaseAuthDataSource
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Añade `Authorization: Bearer <Firebase ID Token>` a cada petición al backend.
 *
 * `runBlocking` es aceptable aquí porque los interceptores de OkHttp se ejecutan en hilos de red,
 * nunca en el hilo principal.
 */
class AuthInterceptor @Inject constructor(
    private val authDataSource: FirebaseAuthDataSource,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { authDataSource.getIdToken(forceRefresh = false) }
        val request = if (token != null) {
            chain.request().newBuilder()
                .header(HEADER_AUTHORIZATION, "Bearer $token")
                .build()
        } else {
            chain.request()
        }
        return chain.proceed(request)
    }

    companion object {
        const val HEADER_AUTHORIZATION = "Authorization"
    }
}
