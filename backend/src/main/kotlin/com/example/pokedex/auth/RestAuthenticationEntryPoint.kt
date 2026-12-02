package com.example.pokedex.auth

import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.common.error.ErrorResponseWriter
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.stereotype.Component

/** Responde 401 con el formato de error unificado. */
@Component
class RestAuthenticationEntryPoint(
    private val errorResponseWriter: ErrorResponseWriter,
) : AuthenticationEntryPoint {

    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException,
    ) {
        if (authException is FirebaseAuthenticationException) {
            errorResponseWriter.write(request, response, authException.errorCode, authException.message ?: "Unauthorized.")
        } else {
            errorResponseWriter.write(
                request,
                response,
                ErrorCode.AUTH_TOKEN_MISSING,
                "Missing Authorization header with a Bearer token.",
            )
        }
    }
}
