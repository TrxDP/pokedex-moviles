package com.example.pokedex.presentation.battle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.battle.Battle
import com.example.pokedex.battle.BattleListener
import com.example.pokedex.battle.BattlePokemon
import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.BattleHistoryRepository
import com.example.pokedex.data.repository.PokemonRepository
import com.example.pokedex.model.BattleRecord
import com.example.pokedex.presentation.common.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject
import kotlin.random.Random

enum class BattleSide { LEFT, RIGHT }

data class FighterUiState(
    val input: String = "",
    val pokemon: BattlePokemon? = null,
    val currentHp: Int = 0,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

/** Entradas del registro de batalla (la pantalla las convierte a texto con strings.xml). */
sealed interface BattleLogEntry {
    data class Opening(val attacker: String, val attackerSpeed: Int, val defenderSpeed: Int, val tie: Boolean) : BattleLogEntry
    data class Turn(
        val attacker: String,
        val defender: String,
        val damage: Int,
        val critical: Boolean,
        val modifier: Double,
        val remainingHp: Int? = null,
    ) : BattleLogEntry
    data class Winner(val name: String) : BattleLogEntry
}

data class BattleUiState(
    val left: FighterUiState = FighterUiState(),
    val right: FighterUiState = FighterUiState(),
    val log: List<BattleLogEntry> = emptyList(),
    val isFighting: Boolean = false,
    val winner: String? = null,
    val winnerSide: BattleSide? = null,
) {
    /** "¡Pelear!" solo se habilita cuando ambos Pokémon están cargados correctamente. */
    val canFight: Boolean
        get() = left.pokemon != null && right.pokemon != null && !isFighting && !left.isLoading && !right.isLoading
}

/**
 * Pokémon Stadium Lite: carga dos Pokémon (por nombre/número o aleatorio) desde el backend
 * y ejecuta el combate por turnos.
 *
 * - Concurrencia: las peticiones son `suspend` (fuera del hilo principal) y las pausas entre turnos
 *   usan `delay`, que no bloquea la UI.
 * - Desacoplamiento: la lógica vive en [Battle]; el estado de la UI se actualiza SOLO desde los
 *   eventos del [BattleListener].
 */
@HiltViewModel
class BattleViewModel @Inject constructor(
    private val pokemonRepository: PokemonRepository,
    private val battleHistoryRepository: BattleHistoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BattleUiState())
    val uiState: StateFlow<BattleUiState> = _uiState.asStateFlow()

    private var battleJob: Job? = null
    private val loadJobs = mutableMapOf<BattleSide, Job>()
    private var labelToSide: Map<String, BattleSide> = emptyMap()

    /** Listener que traduce los eventos del combate a estado de UI. */
    private val battleListener = object : BattleListener {
        override fun onTurn(attacker: String, defender: String, damage: Int, critical: Boolean, modifier: Double) {
            _uiState.update { it.copy(log = it.log + BattleLogEntry.Turn(attacker, defender, damage, critical, modifier)) }
        }

        override fun onHpChanged(pokemon: String, hpActual: Int) {
            val side = labelToSide[pokemon] ?: return
            _uiState.update { state ->
                // Completa la última entrada de turno con los PS restantes del defensor.
                val log = state.log.toMutableList()
                val last = log.lastOrNull()
                if (last is BattleLogEntry.Turn && last.defender == pokemon) {
                    log[log.lastIndex] = last.copy(remainingHp = hpActual)
                }
                state.updateFighter(side) { it.copy(currentHp = hpActual) }.copy(log = log)
            }
        }

        override fun onBattleEnded(winner: String) {
            _uiState.update {
                it.copy(winner = winner, winnerSide = labelToSide[winner], log = it.log + BattleLogEntry.Winner(winner))
            }
        }
    }

    fun onInputChange(side: BattleSide, value: String) =
        _uiState.update { state -> state.updateFighter(side) { it.copy(input = value, error = null) } }

    /** Botón "Cargar": por número de Pokédex o por nombre (usa la búsqueda del backend). */
    fun load(side: BattleSide) {
        val input = _uiState.value.fighter(side).input.trim()
        if (input.isEmpty()) {
            _uiState.update { state -> state.updateFighter(side) { it.copy(error = AppError.Validation()) } }
            return
        }
        launchLoad(side) {
            val id = input.toIntOrNull()
            if (id != null) AppResult.Success(id) else resolveIdByName(input)
        }
    }

    /** Botón "Aleatorio". */
    fun loadRandom(side: BattleSide) {
        launchLoad(side) { AppResult.Success(Random.nextInt(1, MAX_POKEMON_ID + 1)) }
    }

    private fun launchLoad(side: BattleSide, resolveId: suspend () -> AppResult<Int>) {
        if (_uiState.value.isFighting) return
        loadJobs[side]?.cancel()
        _uiState.update { state -> state.updateFighter(side) { it.copy(isLoading = true, error = null) } }
        loadJobs[side] = viewModelScope.launch {
            val result = when (val idResult = resolveId()) {
                is AppResult.Success -> pokemonRepository.getPokemon(idResult.data)
                is AppResult.Failure -> idResult
            }
            _uiState.update { state ->
                when (result) {
                    is AppResult.Success -> {
                        val name = Formatters.displayName(result.data.name)
                        val pokemon = BattlePokemon.from(result.data, label = name)
                        state.updateFighter(side) {
                            it.copy(isLoading = false, pokemon = pokemon, currentHp = pokemon.maxHp, input = name)
                        }.copy(winner = null, winnerSide = null)
                    }
                    is AppResult.Failure -> state.updateFighter(side) { it.copy(isLoading = false, error = result.error) }
                }
            }
        }
    }

    /** Busca por nombre: coincidencia exacta si existe, si no el primer resultado. */
    private suspend fun resolveIdByName(input: String): AppResult<Int> {
        val slug = Formatters.toSlug(input)
        if (slug.length < 2) return AppResult.Failure(AppError.NotFound(POKEMON_NOT_FOUND))
        return when (val result = pokemonRepository.search(slug)) {
            is AppResult.Success -> {
                val match = result.data.firstOrNull { it.name == slug } ?: result.data.firstOrNull()
                if (match != null) AppResult.Success(match.id) else AppResult.Failure(AppError.NotFound(POKEMON_NOT_FOUND))
            }
            is AppResult.Failure -> result
        }
    }

    /** Botón "¡Pelear!". */
    fun fight() {
        val state = _uiState.value
        if (!state.canFight) return
        var first = requireNotNull(state.left.pokemon).healed()
        var second = requireNotNull(state.right.pokemon).healed()
        if (first.label == second.label) {
            first = first.withLabel("${first.label} (1)")
            second = second.withLabel("${second.label} (2)")
        }
        labelToSide = mapOf(first.label to BattleSide.LEFT, second.label to BattleSide.RIGHT)

        val battle = Battle(first, second, battleListener)
        val opener = battle.openingAttacker
        val other = if (opener === first) second else first

        _uiState.update {
            it.copy(
                isFighting = true,
                winner = null,
                winnerSide = null,
                log = listOf(BattleLogEntry.Opening(opener.label, opener.speed, other.speed, battle.openingWasTie)),
                left = it.left.copy(currentHp = first.maxHp),
                right = it.right.copy(currentHp = second.maxHp),
            )
        }

        battleJob?.cancel()
        battleJob = viewModelScope.launch {
            while (!battle.isOver) {
                delay(TURN_DELAY_MS) // pausa no bloqueante para que se vea cada turno
                battle.nextTurn()
            }
            _uiState.update { it.copy(isFighting = false) }
            saveResult(battle, first, second)
        }
    }

    /** Guarda el resultado en la base de datos local (Room) para el historial de combates. */
    private suspend fun saveResult(battle: Battle, first: BattlePokemon, second: BattlePokemon) {
        val winner = battle.winner ?: return
        battleHistoryRepository.save(
            BattleRecord(
                leftName = first.label,
                leftSpriteUrl = first.spriteUrl,
                rightName = second.label,
                rightSpriteUrl = second.spriteUrl,
                winnerName = winner.label,
                winnerIsLeft = winner === first,
                turns = battle.turnCount,
                createdAt = Instant.now(),
            ),
        )
    }

    private fun BattleUiState.fighter(side: BattleSide): FighterUiState = if (side == BattleSide.LEFT) left else right

    private fun BattleUiState.updateFighter(side: BattleSide, transform: (FighterUiState) -> FighterUiState): BattleUiState =
        if (side == BattleSide.LEFT) copy(left = transform(left)) else copy(right = transform(right))

    private companion object {
        /** Último Pokémon de la Pokédex nacional con datos completos en PokéAPI. */
        const val MAX_POKEMON_ID = 1025
        const val TURN_DELAY_MS = 900L
        const val POKEMON_NOT_FOUND = "POKEMON_NOT_FOUND"
    }
}
