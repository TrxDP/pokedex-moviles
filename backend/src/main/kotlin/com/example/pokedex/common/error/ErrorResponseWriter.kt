package com.example.pokedex.common.error

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets

/**
 * Escribe un [ErrorResponse] directamente en la respuesta HTTP.
 *
 * Lo usan los componentes de Spring Security (filtro, entry point, access denied handler),
 * porque sus excepciones ocurren antes de llegar a los controladores y por tanto
 * el `@RestControllerAdvice` no las intercepta.
 */
@Component
class ErrorResponseWriter(
    private val objectMapper: ObjectMapper,
) {
    fun write(
        request: HttpServletRequest,
        response: HttpServletResponse,
        errorCode: ErrorCode,
        message: String,
    ) {
        val body = ErrorResponse.of(errorCode, message, request.requestURI)
        response.status = errorCode.status.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = StandardCharsets.UTF_8.name()
        objectMapper.writeValue(response.outputStream, body)
    }
}
