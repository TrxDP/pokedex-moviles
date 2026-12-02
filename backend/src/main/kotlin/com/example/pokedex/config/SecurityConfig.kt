package com.example.pokedex.config

import com.example.pokedex.auth.FirebaseAuthenticationFilter
import com.example.pokedex.auth.FirebaseTokenVerifier
import com.example.pokedex.auth.RestAccessDeniedHandler
import com.example.pokedex.auth.RestAuthenticationEntryPoint
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

/**
 * Reglas de seguridad:
 * - API stateless con Bearer token (sin sesión, sin CSRF, sin formulario de login).
 * - `/actuator/health` es público; todo `/api/v1/` exige un Firebase ID Token válido; el resto se deniega.
 */
@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val tokenVerifier: FirebaseTokenVerifier,
    private val authenticationEntryPoint: RestAuthenticationEntryPoint,
    private val accessDeniedHandler: RestAccessDeniedHandler,
) {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        // Se instancia aquí (no es @Component) para que Spring Boot no lo registre
        // además como filtro de servlet y se ejecute dos veces.
        val firebaseFilter = FirebaseAuthenticationFilter(tokenVerifier, authenticationEntryPoint)

        http
            .csrf { it.disable() }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .exceptionHandling {
                it.authenticationEntryPoint(authenticationEntryPoint)
                it.accessDeniedHandler(accessDeniedHandler)
            }
            .authorizeHttpRequests {
                it.requestMatchers("/actuator/health", "/actuator/health/**", "/error").permitAll()
                it.requestMatchers("/api/v1/**").authenticated()
                it.anyRequest().denyAll()
            }
            .addFilterBefore(firebaseFilter, UsernamePasswordAuthenticationFilter::class.java)

        return http.build()
    }
}
