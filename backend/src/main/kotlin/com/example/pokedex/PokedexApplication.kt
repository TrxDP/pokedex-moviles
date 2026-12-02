package com.example.pokedex

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/**
 * Punto de entrada del backend (monolito modular: auth, pokemon, favorites).
 *
 * Se excluye [UserDetailsServiceAutoConfiguration] porque la identidad la emite Firebase:
 * no existen usuarios ni contraseñas locales.
 */
@SpringBootApplication(exclude = [UserDetailsServiceAutoConfiguration::class])
@ConfigurationPropertiesScan
class PokedexApplication

fun main(args: Array<String>) {
    runApplication<PokedexApplication>(*args)
}
