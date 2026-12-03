package com.example.pokedex.data.auth

import kotlinx.coroutines.flow.Flow

/**
 * Quién es el usuario activo. Lo usan los repositorios locales para separar los datos de cada usuario
 * en el dispositivo. Al ser una interfaz, las pruebas pueden reemplazarlo por un doble sin Firebase.
 */
interface CurrentUserProvider {
    /** UID del usuario con sesión iniciada, o null. */
    val currentUid: String?

    /** Emite el UID cada vez que cambia la sesión (null al cerrar sesión). */
    val uidChanges: Flow<String?>
}
