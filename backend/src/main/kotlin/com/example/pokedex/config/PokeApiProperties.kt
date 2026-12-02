package com.example.pokedex.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/** Configuración del cliente de PokéAPI (`app.pokeapi.*`). */
@ConfigurationProperties("app.pokeapi")
data class PokeApiProperties(
    val baseUrl: String = "https://pokeapi.co/api/v2",
    val connectTimeout: Duration = Duration.ofSeconds(3),
    val readTimeout: Duration = Duration.ofSeconds(5),
)
