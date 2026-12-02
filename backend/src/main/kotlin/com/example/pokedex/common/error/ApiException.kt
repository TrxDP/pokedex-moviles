package com.example.pokedex.common.error

/**
 * Base de todas las excepciones de negocio. [GlobalExceptionHandler] las trata de forma uniforme
 * (principio de sustitución de Liskov): añadir un error nuevo = crear una subclase, sin tocar el handler.
 */
open class ApiException(
    val errorCode: ErrorCode,
    override val message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
