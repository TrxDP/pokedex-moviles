package com.example.pokedex.favorites

import com.example.pokedex.auth.AuthenticatedUser
import com.example.pokedex.favorites.dto.CreateFavoriteRequest
import com.example.pokedex.favorites.dto.FavoriteResponse
import com.example.pokedex.favorites.dto.UpdateFavoriteRequest
import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.net.URI

/**
 * CRUD de favoritos del usuario autenticado. El UID se obtiene SOLO de `@AuthenticationPrincipal`,
 * nunca del body, query o path.
 */
@RestController
@RequestMapping("/api/v1/me/favorites")
class FavoriteController(
    private val favoriteService: FavoriteService,
) {

    @GetMapping
    fun list(@AuthenticationPrincipal user: AuthenticatedUser): List<FavoriteResponse> =
        favoriteService.list(user.uid)

    @GetMapping("/{pokemonId}")
    fun get(
        @AuthenticationPrincipal user: AuthenticatedUser,
        @PathVariable @Min(1) pokemonId: Int,
    ): FavoriteResponse = favoriteService.get(user.uid, pokemonId)

    @PostMapping
    fun create(
        @AuthenticationPrincipal user: AuthenticatedUser,
        @Valid @RequestBody request: CreateFavoriteRequest,
    ): ResponseEntity<FavoriteResponse> {
        val created = favoriteService.create(user.uid, requireNotNull(request.pokemonId))
        return ResponseEntity
            .created(URI.create("/api/v1/me/favorites/${created.pokemonId}"))
            .body(created)
    }

    @PatchMapping("/{pokemonId}")
    fun update(
        @AuthenticationPrincipal user: AuthenticatedUser,
        @PathVariable @Min(1) pokemonId: Int,
        @Valid @RequestBody request: UpdateFavoriteRequest,
    ): FavoriteResponse = favoriteService.update(user.uid, pokemonId, request)

    @DeleteMapping("/{pokemonId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal user: AuthenticatedUser,
        @PathVariable @Min(1) pokemonId: Int,
    ) {
        favoriteService.delete(user.uid, pokemonId)
    }
}
