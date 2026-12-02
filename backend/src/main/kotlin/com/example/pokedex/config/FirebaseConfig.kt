package com.example.pokedex.config

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Files
import java.nio.file.Path

/**
 * Inicializa Firebase Admin SDK con la cuenta de servicio.
 *
 * Falla rápido (aborta el arranque) si el archivo de credenciales no existe, con un mensaje claro.
 * El JSON nunca se versiona ni se incluye en la imagen Docker.
 */
@Configuration
class FirebaseConfig(
    private val properties: FirebaseProperties,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun firebaseApp(): FirebaseApp {
        // Protección contra doble inicialización (p. ej. reinicios de DevTools o tests).
        if (FirebaseApp.getApps().isNotEmpty()) {
            return FirebaseApp.getInstance()
        }

        val rawPath = properties.credentialsPath
        check(rawPath.isNotBlank()) {
            "Firebase credentials path is not configured. Set FIREBASE_CREDENTIALS_PATH " +
                "(or app.firebase.credentials-path) to the service account JSON file."
        }
        val path = Path.of(rawPath)
        check(Files.isRegularFile(path)) {
            "Firebase service account file not found at '${path.toAbsolutePath()}'. " +
                "Download it from Firebase Console > Project settings > Service accounts " +
                "and place it in backend/secrets/firebase-service-account.json."
        }

        val options = Files.newInputStream(path).use { stream ->
            FirebaseOptions.builder()
                .setCredentials(GoogleCredentials.fromStream(stream))
                .build()
        }
        log.info("Firebase Admin SDK initialized")
        return FirebaseApp.initializeApp(options)
    }

    @Bean
    fun firebaseAuth(firebaseApp: FirebaseApp): FirebaseAuth = FirebaseAuth.getInstance(firebaseApp)
}
