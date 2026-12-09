package com.example.pokedex.navigation

import kotlinx.serialization.Serializable

/** Rutas type-safe de Navigation Compose (sin strings mágicos). */
object Routes {
    @Serializable
    data object Splash

    @Serializable
    data object Login

    @Serializable
    data object Register

    /** [email] llega precargado desde el formulario de inicio de sesión. */
    @Serializable
    data class ForgotPassword(val email: String = "")

    @Serializable
    data object PokemonList

    @Serializable
    data class PokemonDetail(val id: Int)

    @Serializable
    data object Battle

    @Serializable
    data object BattleHistory

    @Serializable
    data object Favorites

    @Serializable
    data object Profile
}
