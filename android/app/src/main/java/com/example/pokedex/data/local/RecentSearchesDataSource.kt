package com.example.pokedex.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Búsquedas recientes guardadas con DataStore (preferencias clave-valor en el dispositivo),
 * separadas por usuario.
 */
@Singleton
class RecentSearchesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    fun observe(ownerUid: String): Flow<List<String>> =
        dataStore.data.map { prefs -> decode(prefs[key(ownerUid)]) }

    suspend fun add(ownerUid: String, query: String) {
        dataStore.edit { prefs ->
            prefs[key(ownerUid)] = encode(RecentSearches.add(decode(prefs[key(ownerUid)]), query))
        }
    }

    suspend fun clear(ownerUid: String) {
        dataStore.edit { prefs -> prefs.remove(key(ownerUid)) }
    }

    private fun key(ownerUid: String) = stringPreferencesKey("recent_searches_$ownerUid")

    private fun encode(list: List<String>): String = list.joinToString(SEPARATOR)

    private fun decode(raw: String?): List<String> =
        raw?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()

    private companion object {
        const val SEPARATOR = "\n"
    }
}

/** Reglas puras de la lista de búsquedas recientes (probadas en RecentSearchesTest). */
object RecentSearches {
    const val MAX_ITEMS = 5

    /** La consulta nueva va primero, sin duplicados (sin distinguir mayúsculas) y con máximo [MAX_ITEMS]. */
    fun add(current: List<String>, query: String): List<String> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return current
        return (listOf(normalized) + current.filterNot { it.equals(normalized, ignoreCase = true) })
            .take(MAX_ITEMS)
    }
}
