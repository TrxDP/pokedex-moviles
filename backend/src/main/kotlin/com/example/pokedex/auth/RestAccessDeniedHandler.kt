package com.example.pokedex.auth

import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.common.error.ErrorResponseWriter
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.stereotype.Component

/** Responde 403 con el formato de error unificado. */
@Component
class RestAccessDeniedHandler(
    private val errorResponseWriter: ErrorResponseWriter,
) : AccessDeniedHandler {

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException,
    ) {
        errorResponseWriter.write(request, response, ErrorCode.ACCESS_DENIED, "Access denied.")
    }
}
