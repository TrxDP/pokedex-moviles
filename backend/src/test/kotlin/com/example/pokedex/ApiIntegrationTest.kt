package com.example.pokedex

import com.example.pokedex.auth.AuthenticatedUser
import com.example.pokedex.auth.FirebaseAuthenticationException
import com.example.pokedex.auth.FirebaseTokenVerifier
import com.example.pokedex.common.error.ErrorCode
import com.example.pokedex.demo.DemoData
import com.example.pokedex.demo.DemoDataSeeder
import com.example.pokedex.favorites.repository.FavoritePokemonRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserRecord
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post

/**
 * Prueba de extremo a extremo: Spring Boot completo + PostgreSQL real (Flyway) + PokéAPI real.
 * Solo se simula Firebase (dos tokens de prueba: "token-a" y "token-b").
 *
 * Requiere `docker compose up -d db` y acceso a Internet, por eso se ejecuta solo con:
 *   POKEDEX_IT=true ./gradlew test
 */
@SpringBootTest(properties = ["app.demo.enabled=false"])
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@EnabledIfEnvironmentVariable(named = "POKEDEX_IT", matches = "true")
class ApiIntegrationTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var repository: FavoritePokemonRepository

    @MockitoBean
    lateinit var tokenVerifier: FirebaseTokenVerifier

    // Evitan inicializar Firebase Admin SDK con credenciales reales.
    @MockitoBean
    lateinit var firebaseApp: FirebaseApp

    @MockitoBean
    lateinit var firebaseAuth: FirebaseAuth

    @BeforeEach
    fun setUp() {
        repository.deleteAll()
        whenever(tokenVerifier.verify(any())).thenAnswer { invocation ->
            when (val token = invocation.getArgument<String>(0)) {
                "token-a" -> AuthenticatedUser("uid-a", "a@example.com", null)
                "token-b" -> AuthenticatedUser("uid-b", "b@example.com", null)
                "token-ash" -> AuthenticatedUser("demo-ash", "ash@pokedex.test", "Ash Ketchum")
                "expired" -> throw FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_EXPIRED, "ID token has expired.")
                else -> throw FirebaseAuthenticationException(ErrorCode.AUTH_TOKEN_INVALID, "Invalid token $token")
            }
        }
    }

    @Test
    fun `health is public and api requires a token`() {
        mockMvc.get("/actuator/health").andExpect { status { isOk() } }
        mockMvc.get("/api/v1/pokemon").andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("AUTH_TOKEN_MISSING") }
        }
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer garbage") }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("AUTH_TOKEN_INVALID") }
        }
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer expired") }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("AUTH_TOKEN_EXPIRED") }
        }
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.uid") { value("uid-a") }
        }
    }

    @Test
    fun `pokemon catalog endpoints`() {
        mockMvc.get("/api/v1/pokemon?limit=5") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.results.length()") { value(5) }
            jsonPath("$.results[0].name") { value("bulbasaur") }
            jsonPath("$.hasMore") { value(true) }
        }
        mockMvc.get("/api/v1/pokemon/25") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.name") { value("pikachu") }
            jsonPath("$.types[0]") { value("electric") }
            jsonPath("$.heightMeters") { value(0.4) }
        }
        mockMvc.get("/api/v1/pokemon/search?name=pika") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.results[0].name") { value("pikachu") }
        }
        mockMvc.get("/api/v1/pokemon/9999999") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("POKEMON_NOT_FOUND") }
        }
        mockMvc.get("/api/v1/pokemon/abc") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_PARAMETER") }
        }
        mockMvc.get("/api/v1/pokemon?limit=0") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_PARAMETER") }
        }
        mockMvc.get("/api/v1/pokemon/search?name=a") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isBadRequest() }
        }
        // Sin formas especiales: la Pokédex Nacional termina en Pecharunt (#1025)
        mockMvc.get("/api/v1/pokemon?limit=5&offset=1024") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.count") { value(1025) }
            jsonPath("$.results.length()") { value(1) }
            jsonPath("$.results[0].name") { value("pecharunt") }
            jsonPath("$.hasMore") { value(false) }
        }
        mockMvc.get("/api/v1/pokemon/search?name=charizard") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.results.length()") { value(1) }
        }
        // Filtros por tipo y generación
        mockMvc.get("/api/v1/pokemon/types") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.types.length()") { value(18) }
        }
        mockMvc.get("/api/v1/pokemon?type=fire&limit=3") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.results[0].name") { value("charmander") }
            jsonPath("$.hasMore") { value(true) }
        }
        mockMvc.get("/api/v1/pokemon?generation=2&limit=1") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.results[0].name") { value("chikorita") }
            jsonPath("$.count") { value(100) }
        }
        mockMvc.get("/api/v1/pokemon?type=fire&generation=1") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isOk() }
            jsonPath("$.count") { value(12) }
        }
        mockMvc.get("/api/v1/pokemon?type=dinosaurio") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_PARAMETER") }
        }
        mockMvc.get("/api/v1/pokemon?generation=10") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isBadRequest() }
        }
        mockMvc.get("/api/v1/nope") { header("Authorization", "Bearer token-a") }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("RESOURCE_NOT_FOUND") }
        }
    }

    @Test
    fun `favorites crud with ownership isolation`() {
        val a = "Bearer token-a"
        val b = "Bearer token-b"

        // Crear (el firebaseUid del body se ignora: manda el token)
        mockMvc.post("/api/v1/me/favorites") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{"pokemonId": 25, "firebaseUid": "uid-b"}"""
        }.andExpect {
            status { isCreated() }
            header { string("Location", "/api/v1/me/favorites/25") }
            jsonPath("$.pokemonName") { value("pikachu") }
        }
        // Duplicado
        mockMvc.post("/api/v1/me/favorites") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{"pokemonId": 25}"""
        }.andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("FAVORITE_ALREADY_EXISTS") }
        }
        // Pokémon inexistente / body inválido / JSON roto
        mockMvc.post("/api/v1/me/favorites") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{"pokemonId": 9999999}"""
        }.andExpect { status { isNotFound() } }
        mockMvc.post("/api/v1/me/favorites") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("VALIDATION_ERROR") }
            jsonPath("$.details[0].field") { value("pokemonId") }
        }
        mockMvc.post("/api/v1/me/favorites") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{"pokemonId": """
        }.andExpect { jsonPath("$.code") { value("MALFORMED_REQUEST") } }

        // Listar / obtener / modificar
        mockMvc.get("/api/v1/me/favorites") { header("Authorization", a) }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
        }
        mockMvc.patch("/api/v1/me/favorites/25") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{"nickname": "  Sparky ", "notes": "Starter"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.nickname") { value("Sparky") }
            jsonPath("$.notes") { value("Starter") }
        }
        mockMvc.patch("/api/v1/me/favorites/25") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{"notes": ""}"""
        }.andExpect {
            jsonPath("$.nickname") { value("Sparky") }
            jsonPath("$.notes") { doesNotExist() }
        }
        mockMvc.patch("/api/v1/me/favorites/25") {
            header("Authorization", a)
            contentType = MediaType.APPLICATION_JSON
            content = """{}"""
        }.andExpect { jsonPath("$.code") { value("VALIDATION_ERROR") } }

        // Aislamiento: B no ve ni toca el favorito de A
        mockMvc.get("/api/v1/me/favorites") { header("Authorization", b) }.andExpect { jsonPath("$.length()") { value(0) } }
        mockMvc.get("/api/v1/me/favorites/25") { header("Authorization", b) }.andExpect { status { isNotFound() } }
        mockMvc.delete("/api/v1/me/favorites/25") { header("Authorization", b) }.andExpect { status { isNotFound() } }

        // Eliminar
        mockMvc.delete("/api/v1/me/favorites/25") { header("Authorization", a) }.andExpect { status { isNoContent() } }
        mockMvc.get("/api/v1/me/favorites/25") { header("Authorization", a) }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("FAVORITE_NOT_FOUND") }
        }
    }

    @Test
    fun `demo seeder loads favorites that the api serves to the demo user, without duplicates`() {
        DemoData.users.forEach { user ->
            val record: UserRecord = mock { on { uid } doReturn user.uid }
            whenever(firebaseAuth.getUser(user.uid)).thenReturn(record)
        }
        val seeder = DemoDataSeeder(firebaseAuth, repository)

        seeder.run(org.springframework.boot.DefaultApplicationArguments())
        seeder.run(org.springframework.boot.DefaultApplicationArguments()) // segundo arranque: no duplica

        mockMvc.get("/api/v1/me/favorites") { header("Authorization", "Bearer token-ash") }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(5) }
            jsonPath("$[0].pokemonName") { value("pikachu") }
            jsonPath("$[0].nickname") { value("Sparky") }
        }
        val total = DemoData.users.sumOf { it.favorites.size }
        org.junit.jupiter.api.Assertions.assertEquals(total.toLong(), repository.count())
    }
}
