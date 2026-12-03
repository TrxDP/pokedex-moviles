package com.example.pokedex.model

import java.time.Instant

/** Combate terminado y guardado en el dispositivo. */
data class BattleRecord(
    val id: Long = 0,
    val leftName: String,
    val leftSpriteUrl: String,
    val rightName: String,
    val rightSpriteUrl: String,
    val winnerName: String,
    val winnerIsLeft: Boolean,
    val turns: Int,
    val createdAt: Instant,
)

/** Resumen del historial para mostrar arriba de la lista. */
data class BattleStats(
    val total: Int,
    val topWinner: String?,
    val topWinnerWins: Int,
) {
    companion object {
        /** Cuenta los combates y el Pokémon con más victorias (empate: el que ganó más recientemente). */
        fun from(records: List<BattleRecord>): BattleStats {
            val wins = records.groupingBy { it.winnerName }.eachCount()
            val best = wins.maxByOrNull { it.value }
            return BattleStats(total = records.size, topWinner = best?.key, topWinnerWins = best?.value ?: 0)
        }
    }
}
