package com.example.pokedex.config

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient

/**
 * RestClient síncrono hacia PokéAPI con URL base y timeouts configurables.
 * (Se usa RestClient y no WebClient porque la aplicación es Spring MVC bloqueante.)
 */
@Configuration
class PokeApiClientConfig {

    @Bean
    fun pokeApiRestClient(builder: RestClient.Builder, properties: PokeApiProperties): RestClient {
        val settings = ClientHttpRequestFactorySettings.defaults()
            .withConnectTimeout(properties.connectTimeout)
            .withReadTimeout(properties.readTimeout)

        return builder
            .baseUrl(properties.baseUrl)
            .requestFactory(ClientHttpRequestFactoryBuilder.jdk().build(settings))
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader(HttpHeaders.USER_AGENT, "pokedex-backend/1.0 (academic project)")
            .build()
    }
}
