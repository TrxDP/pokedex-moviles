package com.example.pokedex.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Resultado de un combate guardado en el dispositivo (tabla `battle_history`).
 * Cada registro pertenece al usuario de Firebase que jugó el combate.
 */
@Entity(
    tableName = "battle_history",
    indices = [Index(value = ["owner_uid", "created_at"])],
)
data class BattleRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "owner_uid") val ownerUid: String,
    @ColumnInfo(name = "left_name") val leftName: String,
    @ColumnInfo(name = "left_sprite_url") val leftSpriteUrl: String,
    @ColumnInfo(name = "right_name") val rightName: String,
    @ColumnInfo(name = "right_sprite_url") val rightSpriteUrl: String,
    @ColumnInfo(name = "winner_name") val winnerName: String,
    /** "LEFT" o "RIGHT". */
    @ColumnInfo(name = "winner_side") val winnerSide: String,
    val turns: Int,
    /** Momento del combate en milisegundos desde epoch (UTC). */
    @ColumnInfo(name = "created_at") val createdAt: Long,
)
