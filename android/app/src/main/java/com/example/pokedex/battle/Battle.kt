package com.example.pokedex.battle

import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Reglas del combate por turnos (lógica pura, sin Android: se prueba con JUnit).
 *
 * - Inicia el de mayor Velocidad; si empatan, se sortea.
 * - Daño por turno (fórmula documentada en el README):
 *       base   = ATK * r1 - (DEF * r2) / 2      con r1, r2 aleatorios en [0, 1)
 *       daño   = max(1, redondear(base * crítico * efectividad))
 *   La defensa se divide entre 2 para que el daño medio sea positivo, y el mínimo de 1
 *   garantiza que el combate siempre termina.
 * - Crítico: 10 % de probabilidad, x1.5.
 * - Efectividad: ver [TypeEffectiveness].
 * - Los PS nunca son negativos.
 *
 * Cada acción se notifica al [BattleListener]; la UI no consulta el estado interno.
 */
class Battle(
    first: BattlePokemon,
    second: BattlePokemon,
    private val listener: BattleListener,
    private val random: Random = Random.Default,
) {
    private var attacker: BattlePokemon
    private var defender: BattlePokemon

    /** Quién atacó primero y si fue por sorteo (empate de velocidad). */
    val openingAttacker: BattlePokemon
    val openingWasTie: Boolean = first.speed == second.speed

    var isOver: Boolean = false
        private set

    var winner: BattlePokemon? = null
        private set

    var turnCount: Int = 0
        private set

    init {
        require(first.label != second.label) { "Both pokemon need distinct labels" }
        val firstStarts = when {
            first.speed > second.speed -> true
            first.speed < second.speed -> false
            else -> random.nextBoolean()
        }
        attacker = if (firstStarts) first else second
        defender = if (firstStarts) second else first
        openingAttacker = attacker
    }

    /** Ejecuta un turno: calcula daño, lo aplica, notifica y cambia de atacante. */
    fun nextTurn() {
        check(!isOver) { "The battle is already over" }
        turnCount++

        val critical = random.nextDouble() < CRITICAL_CHANCE
        val modifier = TypeEffectiveness.modifier(attacker.primaryType, defender.primaryType)
        val damage = calculateDamage(attacker, defender, critical, modifier)
        val remainingHp = defender.receiveDamage(damage)

        listener.onTurn(attacker.label, defender.label, damage, critical, modifier)
        listener.onHpChanged(defender.label, remainingHp)

        if (defender.isFainted) {
            isOver = true
            winner = attacker
            listener.onBattleEnded(attacker.label)
        } else {
            val previousAttacker = attacker
            attacker = defender
            defender = previousAttacker
        }
    }

    /** Ejecuta turnos hasta que haya ganador (útil en pruebas; la UI usa [nextTurn] con pausas). */
    fun runToEnd() {
        while (!isOver) nextTurn()
    }

    private fun calculateDamage(
        attacker: BattlePokemon,
        defender: BattlePokemon,
        critical: Boolean,
        modifier: Double,
    ): Int {
        val base = attacker.attack * random.nextDouble() - (defender.defense * random.nextDouble()) / 2.0
        val criticalMultiplier = if (critical) CRITICAL_MULTIPLIER else 1.0
        return max(MIN_DAMAGE, (base * criticalMultiplier * modifier).roundToInt())
    }

    companion object {
        const val CRITICAL_CHANCE = 0.10
        const val CRITICAL_MULTIPLIER = 1.5
        const val MIN_DAMAGE = 1
    }
}
