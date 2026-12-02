package com.example.pokedex.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class SafeCallTest {

    private fun httpError(status: Int, body: String = ""): HttpException =
        HttpException(Response.error<Any>(status, body.toResponseBody("application/json".toMediaType())))

    @Test
    fun `success is wrapped`() = runTest {
        assertEquals(AppResult.Success(42), safeApiCall { 42 })
    }

    @Test
    fun `http status codes map to app errors`() {
        assertEquals(AppError.Validation(null), mapHttpError(400, null))
        assertEquals(AppError.Unauthorized, mapHttpError(401, "AUTH_TOKEN_EXPIRED"))
        assertEquals(AppError.Unknown, mapHttpError(403, "ACCESS_DENIED"))
        assertEquals(AppError.NotFound("POKEMON_NOT_FOUND"), mapHttpError(404, "POKEMON_NOT_FOUND"))
        assertEquals(AppError.Conflict("FAVORITE_ALREADY_EXISTS"), mapHttpError(409, "FAVORITE_ALREADY_EXISTS"))
        assertEquals(AppError.Server, mapHttpError(502, "EXTERNAL_SERVICE_ERROR"))
        assertEquals(AppError.Server, mapHttpError(504, null))
    }

    @Test
    fun `backend error code is parsed from the body`() = runTest {
        val body = """{"status":409,"code":"FAVORITE_ALREADY_EXISTS","message":"x","extra":true}"""

        val result = safeApiCall<Unit> { throw httpError(409, body) }

        assertEquals(AppResult.Failure(AppError.Conflict("FAVORITE_ALREADY_EXISTS")), result)
    }

    @Test
    fun `unparseable error body falls back to the status code`() = runTest {
        val result = safeApiCall<Unit> { throw httpError(404, "<html>not json</html>") }

        assertEquals(AppResult.Failure(AppError.NotFound(null)), result)
        assertNull(parseErrorCode(""))
    }

    @Test
    fun `io exceptions are network errors`() = runTest {
        val result = safeApiCall<Unit> { throw IOException("offline") }

        assertEquals(AppResult.Failure(AppError.Network), result)
    }

    @Test(expected = CancellationException::class)
    fun `cancellation is never swallowed`() = runTest {
        safeApiCall<Unit> { throw CancellationException("cancelled") }
    }
}
