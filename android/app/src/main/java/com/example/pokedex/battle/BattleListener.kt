package com.example.pokedex.battle

/**
 * Listener propio que desacopla la UI de la lógica del combate (requisito del "Repaso API").
 * La UI se actualiza SOLO a partir de estos eventos.
 *
 * Los nombres que se reciben son [BattlePokemon.label], únicos dentro de un combate.
 */
interface BattleListener {

    /**
     * @param damage daño final aplicado (ya incluye crítico y efectividad).
     * @param critical si el golpe fue crítico (x1.5).
     * @param modifier multiplicador por efectividad de tipos (1.3, 1.0 o 0.7).
     */
    fun onTurn(attacker: String, defender: String, damage: Int, critical: Boolean, modifier: Double)

    fun onHpChanged(pokemon: String, hpActual: Int)

    fun onBattleEnded(winner: String)
}
