package com.example.pokedex.favorites.repository

import com.example.pokedex.favorites.model.FavoritePokemon
import org.springframework.data.jpa.repository.JpaRepository

/**
 * Todos los métodos filtran por `firebaseUid`: es imposible tocar favoritos de otro usuario por descuido.
 */
interface FavoritePokemonRepository : JpaRepository<FavoritePokemon, Long> {

    fun findAllByFirebaseUidOrderByCreatedAtDesc(firebaseUid: String): List<FavoritePokemon>

    fun findByFirebaseUidAndPokemonId(firebaseUid: String, pokemonId: Int): FavoritePokemon?

    fun existsByFirebaseUidAndPokemonId(firebaseUid: String, pokemonId: Int): Boolean

    fun deleteByFirebaseUidAndPokemonId(firebaseUid: String, pokemonId: Int): Long
}
