package com.example.pokedex.battle

import com.example.pokedex.model.PokemonDetail
import kotlin.math.max

/**
 * Pokémon dentro de un combate: stats, tipos, sprite y PS actuales.
 * Encapsula su estado: los PS solo cambian a través de [receiveDamage] y nunca son negativos.
 */
class BattlePokemon(
    /** Nombre visible y único dentro del combate (p. ej. "Pikachu" o "Pikachu (2)"). */
    val label: String,
    val spriteUrl: String,
    val types: List<String>,
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val speed: Int,
) {
    init {
        require(maxHp > 0) { "maxHp must be positive" }
    }

    var currentHp: Int = maxHp
        private set

    val isFainted: Boolean get() = currentHp == 0

    /** Solo se usa el primer tipo para la efectividad (regla simplificada). */
    val primaryType: String? get() = types.firstOrNull()

    /** Aplica daño y devuelve los PS restantes (mínimo 0). */
    fun receiveDamage(damage: Int): Int {
        require(damage >= 0) { "damage must not be negative" }
        currentHp = max(0, currentHp - damage)
        return currentHp
    }

    /** Copia con los PS al máximo (para repetir un combate con los mismos Pokémon). */
    fun healed(): BattlePokemon = BattlePokemon(label, spriteUrl, types, maxHp, attack, defense, speed)

    fun withLabel(newLabel: String): BattlePokemon =
        BattlePokemon(newLabel, spriteUrl, types, maxHp, attack, defense, speed)

    companion object {
        fun from(detail: PokemonDetail, label: String): BattlePokemon =
            BattlePokemon(
                label = label,
                spriteUrl = detail.spriteUrl.ifBlank { detail.imageUrl },
                types = detail.types,
                maxHp = detail.stat("hp").coerceAtLeast(1),
                attack = detail.stat("attack"),
                defense = detail.stat("defense"),
                speed = detail.stat("speed"),
            )
    }
}
