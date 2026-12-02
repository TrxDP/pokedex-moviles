package com.example.pokedex.battle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BattleTest {

    /** Listener de prueba que registra los eventos recibidos. */
    private class RecordingListener : BattleListener {
        val turns = mutableListOf<String>()
        val hpChanges = mutableListOf<Pair<String, Int>>()
        var winner: String? = null

        override fun onTurn(attacker: String, defender: String, damage: Int, critical: Boolean, modifier: Double) {
            turns += "$attacker->$defender:$damage"
            assertTrue("damage must be at least 1", damage >= Battle.MIN_DAMAGE)
        }

        override fun onHpChanged(pokemon: String, hpActual: Int) {
            hpChanges += pokemon to hpActual
        }

        override fun onBattleEnded(winner: String) {
            this.winner = winner
        }
    }

    private fun pokemon(label: String, type: String, hp: Int = 50, atk: Int = 50, def: Int = 50, speed: Int = 50) =
        BattlePokemon(label, "", listOf(type), maxHp = hp, attack = atk, defense = def, speed = speed)

    @Test
    fun `faster pokemon attacks first`() {
        val listener = RecordingListener()
        val slow = pokemon("Slowpoke", "water", speed = 15)
        val fast = pokemon("Jolteon", "electric", speed = 130)

        val battle = Battle(slow, fast, listener, Random(1))
        battle.nextTurn()

        assertEquals("Jolteon", battle.openingAttacker.label)
        assertTrue(listener.turns.first().startsWith("Jolteon->Slowpoke"))
    }

    @Test
    fun `speed tie is decided randomly but always picks one of the two`() {
        val starters = (0 until 50).map { seed ->
            Battle(pokemon("A", "normal"), pokemon("B", "normal"), RecordingListener(), Random(seed)).openingAttacker.label
        }.toSet()

        assertEquals(setOf("A", "B"), starters)
    }

    @Test
    fun `battle ends with a winner and hp never goes negative`() {
        val listener = RecordingListener()
        val battle = Battle(pokemon("Charmander", "fire", hp = 39), pokemon("Bulbasaur", "grass", hp = 45), listener, Random(42))

        battle.runToEnd()

        assertTrue(battle.isOver)
        assertNotNull(listener.winner)
        assertTrue(listener.hpChanges.all { it.second >= 0 })
        assertEquals(0, listener.hpChanges.last().second)
        assertEquals(battle.winner?.label, listener.winner)
    }

    @Test
    fun `turns alternate between attackers`() {
        val listener = RecordingListener()
        val battle = Battle(pokemon("A", "normal", hp = 255, speed = 60), pokemon("B", "normal", hp = 255, speed = 40), listener, Random(7))

        repeat(4) { battle.nextTurn() }

        val attackers = listener.turns.map { it.substringBefore("->") }
        assertEquals(listOf("A", "B", "A", "B"), attackers)
    }

    @Test
    fun `type effectiveness follows water fire grass triangle`() {
        assertEquals(1.3, TypeEffectiveness.modifier("water", "fire"), 0.0)
        assertEquals(1.3, TypeEffectiveness.modifier("fire", "grass"), 0.0)
        assertEquals(1.3, TypeEffectiveness.modifier("grass", "water"), 0.0)
        assertEquals(0.7, TypeEffectiveness.modifier("fire", "water"), 0.0)
        assertEquals(0.7, TypeEffectiveness.modifier("water", "grass"), 0.0)
        assertEquals(1.0, TypeEffectiveness.modifier("electric", "water"), 0.0)
        assertEquals(1.0, TypeEffectiveness.modifier(null, "water"), 0.0)
    }

    @Test
    fun `receive damage clamps hp at zero`() {
        val target = pokemon("Target", "normal", hp = 10)

        assertEquals(0, target.receiveDamage(999))
        assertTrue(target.isFainted)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fighters need distinct labels`() {
        Battle(pokemon("Pikachu", "electric"), pokemon("Pikachu", "electric"), RecordingListener())
    }
}
