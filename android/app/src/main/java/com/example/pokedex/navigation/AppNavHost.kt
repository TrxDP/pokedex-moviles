package com.example.pokedex.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.pokedex.model.AuthState
import com.example.pokedex.presentation.auth.ForgotPasswordScreen
import com.example.pokedex.presentation.auth.LoginScreen
import com.example.pokedex.presentation.auth.RegisterScreen
import com.example.pokedex.presentation.battle.BattleScreen
import com.example.pokedex.presentation.battle.history.BattleHistoryScreen
import com.example.pokedex.presentation.favorites.FavoritesScreen
import com.example.pokedex.presentation.pokemon.detail.PokemonDetailScreen
import com.example.pokedex.presentation.pokemon.list.PokemonListScreen
import com.example.pokedex.presentation.profile.ProfileScreen
import com.example.pokedex.presentation.splash.SplashScreen

/**
 * Grafo de navegación + guard de autenticación:
 * - Loading -> se queda en Splash.
 * - Authenticated estando en Splash/Login/Registro -> Pokédex, limpiando el back stack.
 * - Unauthenticated en una ruta protegida -> Login, limpiando el back stack
 *   (el botón "atrás" ya no puede volver a pantallas protegidas).
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    authState: AuthState,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(authState) {
        val destination = navController.currentDestination
        when (authState) {
            AuthState.Loading -> Unit
            is AuthState.Authenticated -> if (destination == null || destination.isPublic()) {
                navController.navigate(Routes.PokemonList) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
            AuthState.Unauthenticated -> if (destination == null || !destination.isAuthScreen()) {
                navController.navigate(Routes.Login) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.Splash,
        modifier = modifier,
    ) {
        composable<Routes.Splash> { SplashScreen() }

        composable<Routes.Login> {
            LoginScreen(
                onNavigateToRegister = { navController.navigate(Routes.Register) },
                onNavigateToForgotPassword = { email -> navController.navigate(Routes.ForgotPassword(email)) },
            )
        }

        composable<Routes.ForgotPassword> {
            ForgotPasswordScreen(onBack = { navController.popBackStack() })
        }

        composable<Routes.Register> {
            RegisterScreen(
                onNavigateToLogin = {
                    if (!navController.popBackStack()) navController.navigate(Routes.Login)
                },
            )
        }

        composable<Routes.PokemonList> {
            PokemonListScreen(
                onPokemonClick = { id -> navController.navigate(Routes.PokemonDetail(id)) },
                greetingName = (authState as? AuthState.Authenticated)?.user?.displayLabel,
            )
        }

        composable<Routes.PokemonDetail> {
            PokemonDetailScreen(
                onBack = { navController.popBackStack() },
                snackbarHostState = snackbarHostState,
            )
        }

        composable<Routes.Battle> {
            BattleScreen(onOpenHistory = { navController.navigate(Routes.BattleHistory) })
        }

        composable<Routes.BattleHistory> {
            BattleHistoryScreen(onBack = { navController.popBackStack() })
        }

        composable<Routes.Favorites> {
            FavoritesScreen(
                onPokemonClick = { id -> navController.navigate(Routes.PokemonDetail(id)) },
                snackbarHostState = snackbarHostState,
            )
        }

        composable<Routes.Profile> { ProfileScreen() }
    }
}

private fun NavDestination.isAuthScreen(): Boolean =
    hasRoute(Routes.Login::class) || hasRoute(Routes.Register::class) || hasRoute(Routes.ForgotPassword::class)

private fun NavDestination.isPublic(): Boolean =
    hasRoute(Routes.Splash::class) || isAuthScreen()
