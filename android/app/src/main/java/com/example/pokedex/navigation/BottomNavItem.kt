package com.example.pokedex.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.pokedex.R

/** Pestañas de la barra inferior (destinos de nivel superior). */
enum class BottomNavItem(
    val route: Any,
    val icon: ImageVector,
    @StringRes val label: Int,
) {
    POKEDEX(Routes.PokemonList, Icons.Filled.Home, R.string.nav_pokedex),
    BATTLE(Routes.Battle, Icons.Filled.Star, R.string.nav_battle),
    FAVORITES(Routes.Favorites, Icons.Filled.Favorite, R.string.nav_favorites),
    PROFILE(Routes.Profile, Icons.Filled.Person, R.string.nav_profile),
}
