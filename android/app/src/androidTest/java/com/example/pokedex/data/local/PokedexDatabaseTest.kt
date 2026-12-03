package com.example.pokedex.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pokedex.data.local.entity.BattleRecordEntity
import com.example.pokedex.data.local.entity.CachedFavoriteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba instrumentada: usa SQLite real de Android (base de datos en memoria) en el emulador o dispositivo.
 * Ejecutar con: gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class PokedexDatabaseTest {

    private lateinit var database: PokedexDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PokedexDatabase::class.java).build()
    }

    @After
    fun closeDatabase() = database.close()

    private fun battle(owner: String, winner: String, at: Long) = BattleRecordEntity(
        ownerUid = owner, leftName = "Charizard", leftSpriteUrl = "", rightName = "Blastoise", rightSpriteUrl = "",
        winnerName = winner, winnerSide = "RIGHT", turns = 6, createdAt = at,
    )

    private fun favorite(owner: String, id: Int, name: String) = CachedFavoriteEntity(
        ownerUid = owner, pokemonId = id, name = name, imageUrl = "", nickname = null, notes = null,
        createdAt = id.toLong(), cachedAt = 0,
    )

    @Test
    fun battleHistory_isFilteredByUserAndOrderedNewestFirst() = runTest {
        val dao = database.battleHistoryDao()
        dao.insert(battle("ash", "Blastoise", at = 1_000))
        dao.insert(battle("ash", "Charizard", at = 2_000))
        dao.insert(battle("misty", "Starmie", at = 3_000))

        val ashHistory = dao.observeForUser("ash").first()

        assertEquals(listOf("Charizard", "Blastoise"), ashHistory.map { it.winnerName })
    }

    @Test
    fun battleHistory_clearOnlyRemovesThatUser() = runTest {
        val dao = database.battleHistoryDao()
        dao.insert(battle("ash", "Blastoise", at = 1_000))
        dao.insert(battle("misty", "Starmie", at = 2_000))

        assertEquals(1, dao.deleteAllForUser("ash"))

        assertTrue(dao.observeForUser("ash").first().isEmpty())
        assertEquals(1, dao.observeForUser("misty").first().size)
    }

    @Test
    fun favoriteCache_replaceUpsertAndDelete() = runTest {
        val dao = database.favoriteCacheDao()
        dao.replaceForUser("ash", listOf(favorite("ash", 25, "pikachu"), favorite("ash", 6, "charizard")))
        dao.upsert(favorite("ash", 25, "pikachu").copy(nickname = "Sparky"))
        dao.delete("ash", 6)

        val cached = dao.getForUser("ash")

        assertEquals(1, cached.size)
        assertEquals("Sparky", cached.single().nickname)

        dao.replaceForUser("ash", listOf(favorite("ash", 1, "bulbasaur")))
        assertEquals(listOf("bulbasaur"), dao.getForUser("ash").map { it.name })
    }
}
