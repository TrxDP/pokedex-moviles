package com.example.pokedex.favorites.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Pokémon favorito de un usuario de Firebase (tabla `favorite_pokemon`, creada por Flyway V1).
 * Restricción única (firebase_uid, pokemon_id) en BD.
 */
@Entity
@Table(name = "favorite_pokemon")
class FavoritePokemon(
    @Column(name = "firebase_uid", nullable = false, length = 128, updatable = false)
    val firebaseUid: String,

    @Column(name = "pokemon_id", nullable = false, updatable = false)
    val pokemonId: Int,

    @Column(name = "pokemon_name", nullable = false, length = 100, updatable = false)
    val pokemonName: String,

    @Column(name = "nickname", length = 50)
    var nickname: String? = null,

    @Column(name = "notes", length = 500)
    var notes: String? = null,

    // PostgreSQL guarda microsegundos: se trunca para que la respuesta del POST coincida con lecturas posteriores.
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now().truncatedTo(ChronoUnit.MICROS),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)
