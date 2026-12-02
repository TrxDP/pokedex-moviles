package com.example.pokedex.common.error

import java.time.Instant

/** Cuerpo JSON de toda respuesta con status >= 400 (contrato C.2). */
data class ErrorResponse(
    val timestamp: Instant,
    val status: Int,
    val error: String,
    val code: String,
    val message: String,
    val path: String,
    val details: List<FieldErrorDetail> = emptyList(),
) {
    companion object {
        fun of(
            errorCode: ErrorCode,
            message: String,
            path: String,
            details: List<FieldErrorDetail> = emptyList(),
        ) = ErrorResponse(
            timestamp = Instant.now(),
            status = errorCode.status.value(),
            error = errorCode.status.reasonPhrase,
            code = errorCode.name,
            message = message,
            path = path,
            details = details,
        )
    }
}

/** Detalle de un campo inválido (solo en VALIDATION_ERROR / INVALID_PARAMETER). */
data class FieldErrorDetail(
    val field: String,
    val message: String,
)
