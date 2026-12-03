package com.example.pokedex.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class BattleStatsTest {

    private fun record(winner: String) = BattleRecord(
        leftName = "A", leftSpriteUrl = "", rightName = "B", rightSpriteUrl = "",
        winnerName = winner, winnerIsLeft = true, turns = 3, createdAt = Instant.EPOCH,
    )

    @Test
    fun `empty history has no top winner`() {
        val stats = BattleStats.from(emptyList())

        assertEquals(0, stats.total)
        assertNull(stats.topWinner)
    }

    @Test
    fun `counts battles and finds the pokemon with most wins`() {
        val stats = BattleStats.from(listOf(record("Blastoise"), record("Pikachu"), record("Blastoise")))

        assertEquals(3, stats.total)
        assertEquals("Blastoise", stats.topWinner)
        assertEquals(2, stats.topWinnerWins)
    }
}
