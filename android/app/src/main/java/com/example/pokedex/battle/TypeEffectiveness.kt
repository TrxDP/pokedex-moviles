package com.example.pokedex.battle

/**
 * Efectividad simple usando solo el primer tipo:
 * Agua > Fuego, Fuego > Planta, Planta > Agua (x1.3); la inversa x0.7; el resto x1.0.
 */
object TypeEffectiveness {
    const val SUPER_EFFECTIVE = 1.3
    const val NOT_VERY_EFFECTIVE = 0.7
    const val NEUTRAL = 1.0

    private val strongAgainst = mapOf(
        "water" to "fire",
        "fire" to "grass",
        "grass" to "water",
    )

    fun modifier(attackerType: String?, defenderType: String?): Double = when {
        attackerType == null || defenderType == null -> NEUTRAL
        strongAgainst[attackerType] == defenderType -> SUPER_EFFECTIVE
        strongAgainst[defenderType] == attackerType -> NOT_VERY_EFFECTIVE
        else -> NEUTRAL
    }
}
