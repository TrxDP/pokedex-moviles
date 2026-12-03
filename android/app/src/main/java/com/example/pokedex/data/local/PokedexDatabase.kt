package com.example.pokedex.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.pokedex.data.local.dao.BattleHistoryDao
import com.example.pokedex.data.local.dao.FavoriteCacheDao
import com.example.pokedex.data.local.entity.BattleRecordEntity
import com.example.pokedex.data.local.entity.CachedFavoriteEntity

/**
 * Base de datos local (SQLite mediante Room), archivo `pokedex.db` en el dispositivo.
 * El esquema se exporta a app/schemas para versionarlo.
 */
@Database(
    entities = [BattleRecordEntity::class, CachedFavoriteEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PokedexDatabase : RoomDatabase() {
    abstract fun battleHistoryDao(): BattleHistoryDao
    abstract fun favoriteCacheDao(): FavoriteCacheDao

    companion object {
        const val NAME = "pokedex.db"
    }
}
