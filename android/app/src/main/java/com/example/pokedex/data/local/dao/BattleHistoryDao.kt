package com.example.pokedex.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.pokedex.data.local.entity.BattleRecordEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de combates. Todas las consultas filtran por el usuario dueño. */
@Dao
interface BattleHistoryDao {

    /** Se re-emite automáticamente cada vez que cambia la tabla. */
    @Query("SELECT * FROM battle_history WHERE owner_uid = :ownerUid ORDER BY created_at DESC, id DESC")
    fun observeForUser(ownerUid: String): Flow<List<BattleRecordEntity>>

    @Insert
    suspend fun insert(record: BattleRecordEntity): Long

    @Query("DELETE FROM battle_history WHERE owner_uid = :ownerUid")
    suspend fun deleteAllForUser(ownerUid: String): Int
}
