package com.example.pokedex.demo

import com.example.pokedex.favorites.model.FavoritePokemon
import com.example.pokedex.favorites.repository.FavoritePokemonRepository
import com.google.firebase.auth.AuthErrorCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserRecord
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Carga los datos de demostración al arrancar la aplicación:
 * 1. Crea en Firebase los usuarios de [DemoData] si todavía no existen.
 * 2. Inserta sus favoritos en PostgreSQL si ese usuario aún no tiene ninguno.
 *
 * Es idempotente: reiniciar el backend (o `docker compose up` otra vez) no duplica nada.
 * Si Firebase no responde, se registra un aviso y el backend arranca igual.
 * Se activa con `app.demo.enabled=true` (por defecto en Docker Compose y en el perfil dev).
 */
@Component
@ConditionalOnProperty(prefix = "app.demo", name = ["enabled"], havingValue = "true")
class DemoDataSeeder(
    private val firebaseAuth: FirebaseAuth,
    private val repository: FavoritePokemonRepository,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        log.info("Loading demo data ({} users)", DemoData.users.size)
        DemoData.users.forEach(::seedUser)
    }

    fun seedUser(user: DemoData.DemoUser) {
        val uid = ensureFirebaseUser(user)
        if (repository.findAllByFirebaseUidOrderByCreatedAtDesc(uid).isNotEmpty()) {
            log.info("Demo user {} already has favorites, skipping", user.email)
            return
        }

        // Fechas escalonadas para que la lista se vea natural (el primero de la lista queda como el más reciente).
        val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
        val favorites = user.favorites.mapIndexed { index, favorite ->
            FavoritePokemon(
                firebaseUid = uid,
                pokemonId = favorite.pokemonId,
                pokemonName = favorite.pokemonName,
                nickname = favorite.nickname,
                notes = favorite.notes,
                createdAt = now.minus((index + 1).toLong(), ChronoUnit.HOURS),
            )
        }
        repository.saveAll(favorites)
        log.info("Demo user {} seeded with {} favorites", user.email, favorites.size)
    }

    /**
     * Devuelve el UID del usuario demo, creándolo en Firebase si hace falta.
     * Si el correo ya estaba registrado (p. ej. creado a mano), se reutiliza ese UID.
     */
    private fun ensureFirebaseUser(user: DemoData.DemoUser): String {
        return try {
            firebaseAuth.getUser(user.uid).uid
        } catch (ex: FirebaseAuthException) {
            if (ex.authErrorCode != AuthErrorCode.USER_NOT_FOUND) return fallback(user, ex)
            try {
                firebaseAuth.getUserByEmail(user.email).uid
            } catch (byEmail: FirebaseAuthException) {
                if (byEmail.authErrorCode != AuthErrorCode.USER_NOT_FOUND) return fallback(user, byEmail)
                createFirebaseUser(user)
            }
        }
    }

    private fun createFirebaseUser(user: DemoData.DemoUser): String =
        try {
            val request = UserRecord.CreateRequest()
                .setUid(user.uid)
                .setEmail(user.email)
                .setPassword(user.password)
                .setDisplayName(user.displayName)
                .setEmailVerified(true)
            firebaseAuth.createUser(request).uid.also { log.info("Demo Firebase user created: {}", user.email) }
        } catch (ex: FirebaseAuthException) {
            fallback(user, ex)
        }

    /** Sin Firebase disponible se usa el UID fijo: los favoritos quedan listos para cuando exista el usuario. */
    private fun fallback(user: DemoData.DemoUser, ex: FirebaseAuthException): String {
        log.warn("Could not verify/create demo user {} in Firebase: {}", user.email, ex.message)
        return user.uid
    }
}
