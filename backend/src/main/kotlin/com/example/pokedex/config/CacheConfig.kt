package com.example.pokedex.config

import org.springframework.cache.annotation.EnableCaching
import org.springframework.context.annotation.Configuration

/**
 * Caché en memoria (ConcurrentMapCacheManager, `spring.cache.type=simple`) para respuestas de PokéAPI.
 * Reduce latencia en el móvil y respeta la política de uso justo de PokéAPI.
 * Las excepciones no se cachean.
 */
@Configuration
@EnableCaching
class CacheConfig {
    companion object {
        const val POKEMON_PAGE = "pokemon-page"
        const val POKEMON_DETAIL = "pokemon-detail"
        const val POKEMON_NAMES = "pokemon-names"
        const val POKEMON_TYPES = "pokemon-types"
        const val POKEMON_TYPE = "pokemon-type"
    }
}
