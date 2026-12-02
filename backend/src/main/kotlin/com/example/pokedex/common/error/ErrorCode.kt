package com.example.pokedex.common.error

import org.springframework.http.HttpStatus

/**
 * Catálogo de códigos de error estables de la API. El frontend decide con [name] (campo `code`),
 * nunca con el mensaje, que puede cambiar.
 */
enum class ErrorCode(val status: HttpStatus) {
    AUTH_TOKEN_MISSING(HttpStatus.UNAUTHORIZED),
    AUTH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED),
    AUTH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED),
    AUTH_TOKEN_REVOKED(HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(HttpStatus.FORBIDDEN),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST),
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST),
    POKEMON_NOT_FOUND(HttpStatus.NOT_FOUND),
    FAVORITE_NOT_FOUND(HttpStatus.NOT_FOUND),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    FAVORITE_ALREADY_EXISTS(HttpStatus.CONFLICT),
    EXTERNAL_SERVICE_ERROR(HttpStatus.BAD_GATEWAY),
    EXTERNAL_SERVICE_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),
}
