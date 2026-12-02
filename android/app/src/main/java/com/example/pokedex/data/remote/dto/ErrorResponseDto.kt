package com.example.pokedex.data.remote.dto

import kotlinx.serialization.Serializable

/** Cuerpo de error unificado del backend (contrato C.2). Solo se usan `status` y `code`. */
@Serializable
data class ErrorResponseDto(
    val status: Int = 0,
    val code: String? = null,
    val message: String? = null,
)
