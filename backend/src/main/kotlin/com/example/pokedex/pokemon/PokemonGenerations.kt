package com.example.pokedex.pokemon

/**
 * Rangos de la Pokédex Nacional por generación. Las formas especiales de PokéAPI
 * (Mega, Gigamax, regionales…) tienen ids mayores a [MAX_NATIONAL_ID] y no pertenecen a ninguna.
 */
object PokemonGenerations {
    const val MAX_NATIONAL_ID = 1025

    private val ranges: Map<Int, IntRange> = mapOf(
        1 to 1..151,
        2 to 152..251,
        3 to 252..386,
        4 to 387..493,
        5 to 494..649,
        6 to 650..721,
        7 to 722..809,
        8 to 810..905,
        9 to 906..1025,
    )

    val FIRST = ranges.keys.min()
    val LAST = ranges.keys.max()

    /** Rango de ids de la generación, o null si no existe. */
    fun range(generation: Int): IntRange? = ranges[generation]
}
