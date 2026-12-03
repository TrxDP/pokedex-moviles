package com.example.pokedex.data.repository

import com.example.pokedex.data.auth.CurrentUserProvider
import com.example.pokedex.data.local.RecentSearchesDataSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/** Últimas búsquedas del usuario activo, guardadas en el dispositivo con DataStore. */
interface RecentSearchesRepository {
    val recent: Flow<List<String>>

    suspend fun add(query: String)

    suspend fun clear()
}

class RecentSearchesRepositoryImpl @Inject constructor(
    private val dataSource: RecentSearchesDataSource,
    private val currentUser: CurrentUserProvider,
) : RecentSearchesRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val recent: Flow<List<String>> =
        currentUser.uidChanges.flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else dataSource.observe(uid) }

    override suspend fun add(query: String) {
        val uid = currentUser.currentUid ?: return
        dataSource.add(uid, query)
    }

    override suspend fun clear() {
        val uid = currentUser.currentUid ?: return
        dataSource.clear(uid)
    }
}
