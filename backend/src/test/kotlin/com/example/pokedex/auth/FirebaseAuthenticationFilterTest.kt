package com.example.pokedex.auth

import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.common.error.ErrorResponseWriter
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpHeaders
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder

class FirebaseAuthenticationFilterTest {

    private val objectMapper = jacksonObjectMapper()
        .findAndRegisterModules()
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    private val verifier: FirebaseTokenVerifier = mock()
    private val entryPoint = RestAuthenticationEntryPoint(ErrorResponseWriter(objectMapper))
    private val filter = FirebaseAuthenticationFilter(verifier, entryPoint)

    @AfterEach
    fun clearContext() = SecurityContextHolder.clearContext()

    @Test
    fun `without authorization header the chain continues unauthenticated`() {
        val request = MockHttpServletRequest("GET", "/api/v1/me")
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        assertNotNull(chain.request, "the filter chain must continue")
        assertNull(SecurityContextHolder.getContext().authentication)
        verify(verifier, never()).verify(any())
    }

    @Test
    fun `invalid token returns 401 with AUTH_TOKEN_INVALID code`() {
        whenever(verifier.verify("garbage")).thenThrow(
            FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_INVALID, "ID token is invalid."),
        )
        val request = MockHttpServletRequest("GET", "/api/v1/me").apply {
            addHeader(HttpHeaders.AUTHORIZATION, "Bearer garbage")
        }
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        assertNull(chain.request, "the chain must stop on an invalid token")
        assertEquals(401, response.status)
        val body: Map<String, Any?> = objectMapper.readValue(response.contentAsString)
        assertEquals("AUTH_TOKEN_INVALID", body["code"])
        assertEquals("/api/v1/me", body["path"])
        assertNull(SecurityContextHolder.getContext().authentication)
    }

    @Test
    fun `expired token returns 401 with AUTH_TOKEN_EXPIRED code`() {
        whenever(verifier.verify("old")).thenThrow(
            FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_EXPIRED, "ID token has expired."),
        )
        val request = MockHttpServletRequest("GET", "/api/v1/pokemon").apply {
            addHeader(HttpHeaders.AUTHORIZATION, "Bearer old")
        }
        val response = MockHttpServletResponse()

        filter.doFilter(request, response, MockFilterChain())

        assertEquals(401, response.status)
        val body: Map<String, Any?> = objectMapper.readValue(response.contentAsString)
        assertEquals("AUTH_TOKEN_EXPIRED", body["code"])
    }

    @Test
    fun `valid token stores the authenticated user as principal`() {
        val user = AuthenticatedUser(uid = "uid-123", email = "ash@example.com", name = null)
        whenever(verifier.verify("good-token")).thenReturn(user)
        val request = MockHttpServletRequest("GET", "/api/v1/me").apply {
            addHeader(HttpHeaders.AUTHORIZATION, "Bearer good-token")
        }
        var principalSeenByChain: Any? = null
        val capturingChain = FilterChain { _, _ ->
            principalSeenByChain = SecurityContextHolder.getContext().authentication?.principal
        }

        filter.doFilter(request, MockHttpServletResponse(), capturingChain)

        assertEquals(user, principalSeenByChain)
    }
}
