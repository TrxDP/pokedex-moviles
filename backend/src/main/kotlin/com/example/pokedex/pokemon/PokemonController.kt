package com.example.pokedex.pokemon

import com.example.pokedex.pokemon.dto.PokemonDetailResponse
import com.example.pokedex.pokemon.dto.PokemonPageResponse
import com.example.pokedex.pokemon.dto.PokemonSearchResponse
import com.example.pokedex.pokemon.dto.PokemonTypesResponse
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** Solo traduce HTTP <-> servicio (responsabilidad única). */
@RestController
@RequestMapping("/api/v1/pokemon")
class PokemonController(
    private val pokemonService: PokemonService,
) {

    /** Listado paginado; filtros opcionales por tipo (`type=fire`) y generación (`generation=1`). */
    @GetMapping
    fun list(
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) limit: Int,
        @RequestParam(defaultValue = "0") @Min(0) offset: Int,
        @RequestParam(required = false) @Size(min = 2, max = 20) type: String?,
        @RequestParam(required = false) @Min(1) @Max(9) generation: Int?,
    ): PokemonPageResponse = pokemonService.list(limit, offset, type, generation)

    @GetMapping("/types")
    fun types(): PokemonTypesResponse = pokemonService.types()

    // La ruta literal /search tiene prioridad sobre /{id}.
    @GetMapping("/search")
    fun search(
        @RequestParam @NotBlank @Size(min = 2, max = 50) name: String,
    ): PokemonSearchResponse = pokemonService.search(name)

    @GetMapping("/{id}")
    fun detail(
        @PathVariable @Min(1) id: Int,
    ): PokemonDetailResponse = pokemonService.getDetail(id)
}
