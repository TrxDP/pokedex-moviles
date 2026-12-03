package com.example.pokedex.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.pokedex.data.local.entity.CachedFavoriteEntity

/** Copia local de los favoritos de cada usuario. */
@Dao
interface FavoriteCacheDao {

    @Query("SELECT * FROM cached_favorite WHERE owner_uid = :ownerUid ORDER BY created_at DESC")
    suspend fun getForUser(ownerUid: String): List<CachedFavoriteEntity>

    @Upsert
    suspend fun upsert(favorite: CachedFavoriteEntity)

    @Query("DELETE FROM cached_favorite WHERE owner_uid = :ownerUid AND pokemon_id = :pokemonId")
    suspend fun delete(ownerUid: String, pokemonId: Int)

    @Query("DELETE FROM cached_favorite WHERE owner_uid = :ownerUid")
    suspend fun deleteAllForUser(ownerUid: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favorites: List<CachedFavoriteEntity>)

    /** Reemplaza de forma atómica la copia local por la lista recién recibida del backend. */
    @Transaction
    suspend fun replaceForUser(ownerUid: String, favorites: List<CachedFavoriteEntity>) {
        deleteAllForUser(ownerUid)
        insertAll(favorites)
    }
}
