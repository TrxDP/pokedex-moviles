package com.example.pokedex.presentation.battle.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.data.repository.BattleHistoryRepository
import com.example.pokedex.model.BattleRecord
import com.example.pokedex.model.BattleStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BattleHistoryUiState(
    val isLoading: Boolean = true,
    val records: List<BattleRecord> = emptyList(),
    val stats: BattleStats = BattleStats(total = 0, topWinner = null, topWinnerWins = 0),
    val confirmingClear: Boolean = false,
)

/**
 * Historial de combates leído de la base de datos local (Room). La lista se actualiza sola
 * porque el DAO devuelve un Flow que se re-emite cuando cambia la tabla.
 */
@HiltViewModel
class BattleHistoryViewModel @Inject constructor(
    private val repository: BattleHistoryRepository,
) : ViewModel() {

    private val confirmingClear = MutableStateFlow(false)

    val uiState: StateFlow<BattleHistoryUiState> =
        combine(repository.history, confirmingClear) { records, confirming ->
            BattleHistoryUiState(
                isLoading = false,
                records = records,
                stats = BattleStats.from(records),
                confirmingClear = confirming,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BattleHistoryUiState())

    fun requestClear() {
        confirmingClear.value = true
    }

    fun cancelClear() {
        confirmingClear.value = false
    }

    fun confirmClear() {
        confirmingClear.value = false
        viewModelScope.launch { repository.clear() }
    }
}
