package com.example.pokedex.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Configuración de Firebase Admin SDK (`app.firebase.*`).
 *
 * @property credentialsPath ruta al JSON de la cuenta de servicio (variable FIREBASE_CREDENTIALS_PATH).
 * @property checkRevoked si es true se consulta a Firebase en cada petición para detectar tokens revocados.
 */
@ConfigurationProperties("app.firebase")
data class FirebaseProperties(
    val credentialsPath: String = "",
    val checkRevoked: Boolean = false,
)
