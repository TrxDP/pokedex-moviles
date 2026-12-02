package com.example.pokedex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.pokedex.navigation.PokedexApp
import com.example.pokedex.presentation.splash.FirebaseNotConfiguredScreen
import com.example.pokedex.presentation.theme.PokedexTheme
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint

/** Única Activity: solo aloja Compose. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Sin google-services.json Firebase no se inicializa: se muestra una guía en lugar de fallar.
        val firebaseConfigured = FirebaseApp.getApps(this).isNotEmpty()

        setContent {
            PokedexTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    if (firebaseConfigured) PokedexApp() else FirebaseNotConfiguredScreen()
                }
            }
        }
    }
}
