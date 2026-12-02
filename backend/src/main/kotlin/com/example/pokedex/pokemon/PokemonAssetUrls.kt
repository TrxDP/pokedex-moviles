package com.example.pokedex.pokemon

/** URLs deterministas de imágenes de Pokémon (repositorio público de sprites de PokéAPI). */
object PokemonAssetUrls {
    private const val BASE = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon"

    fun sprite(id: Int): String = "$BASE/$id.png"

    fun artwork(id: Int): String = "$BASE/other/official-artwork/$id.png"
}
