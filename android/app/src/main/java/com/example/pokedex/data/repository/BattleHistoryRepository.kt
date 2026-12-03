package com.example.pokedex.data.repository

import com.example.pokedex.data.auth.CurrentUserProvider
import com.example.pokedex.data.local.dao.BattleHistoryDao
import com.example.pokedex.data.mapper.toEntity
import com.example.pokedex.data.mapper.toModel
import com.example.pokedex.model.BattleRecord
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Historial de combates guardado SOLO en el dispositivo (Room), separado por usuario. */
interface BattleHistoryRepository {
    /** Combates del usuario activo, del más reciente al más antiguo. Se actualiza solo. */
    val history: Flow<List<BattleRecord>>

    suspend fun save(record: BattleRecord)

    suspend fun clear()
}

class BattleHistoryRepositoryImpl @Inject constructor(
    private val dao: BattleHistoryDao,
    private val currentUser: CurrentUserProvider,
) : BattleHistoryRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val history: Flow<List<BattleRecord>> =
        currentUser.uidChanges.flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList()) else dao.observeForUser(uid).map { list -> list.map { it.toModel() } }
        }

    override suspend fun save(record: BattleRecord) {
        val uid = currentUser.currentUid ?: return
        dao.insert(record.toEntity(uid))
    }

    override suspend fun clear() {
        val uid = currentUser.currentUid ?: return
        dao.deleteAllForUser(uid)
    }
}
