package com.example.pokedex.core

import com.example.pokedex.data.remote.dto.ErrorResponseDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

private val errorJson = Json { ignoreUnknownKeys = true }

/**
 * Ejecuta una llamada Retrofit y la convierte en [AppResult], traduciendo excepciones a [AppError].
 * Nunca traga [CancellationException] (rompería la cancelación estructurada de coroutines).
 */
suspend fun <T> safeApiCall(call: suspend () -> T): AppResult<T> =
    try {
        AppResult.Success(call())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        val code = parseErrorCode(e.response()?.errorBody()?.string())
        AppResult.Failure(mapHttpError(e.code(), code))
    } catch (e: IOException) {
        AppResult.Failure(AppError.Network)
    } catch (e: SerializationException) {
        AppResult.Failure(AppError.Unknown)
    }

/** Traduce un status HTTP (y el `code` estable del backend, si existe) a [AppError]. */
fun mapHttpError(status: Int, code: String?): AppError = when (status) {
    400 -> AppError.Validation(code)
    401 -> AppError.Unauthorized
    404 -> AppError.NotFound(code)
    409 -> AppError.Conflict(code)
    in 500..599 -> AppError.Server
    else -> AppError.Unknown
}

/** Extrae el campo `code` del cuerpo de error del backend; null si no hay cuerpo o no es JSON válido. */
fun parseErrorCode(body: String?): String? {
    if (body.isNullOrBlank()) return null
    return try {
        errorJson.decodeFromString<ErrorResponseDto>(body).code
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}
