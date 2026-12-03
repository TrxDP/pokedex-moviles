package com.example.pokedex.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * Copia local de un favorito (tabla `cached_favorite`). El backend sigue siendo la fuente de verdad:
 * esta tabla solo permite consultar los favoritos cuando no hay conexión.
 */
@Entity(
    tableName = "cached_favorite",
    primaryKeys = ["owner_uid", "pokemon_id"],
)
data class CachedFavoriteEntity(
    @ColumnInfo(name = "owner_uid") val ownerUid: String,
    @ColumnInfo(name = "pokemon_id") val pokemonId: Int,
    val name: String,
    @ColumnInfo(name = "image_url") val imageUrl: String,
    val nickname: String?,
    val notes: String?,
    /** Fecha en que se marcó como favorito (milisegundos epoch), si el backend la envió. */
    @ColumnInfo(name = "created_at") val createdAt: Long?,
    /** Cuándo se guardó esta copia (milisegundos epoch). */
    @ColumnInfo(name = "cached_at") val cachedAt: Long,
)
