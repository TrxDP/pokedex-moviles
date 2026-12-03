package com.example.pokedex.data.mapper

import com.example.pokedex.data.local.entity.BattleRecordEntity
import com.example.pokedex.data.local.entity.CachedFavoriteEntity
import com.example.pokedex.model.BattleRecord
import com.example.pokedex.model.Favorite
import java.time.Instant

/* Conversión entre entidades Room y modelos de UI. */

fun BattleRecordEntity.toModel(): BattleRecord =
    BattleRecord(
        id = id,
        leftName = leftName,
        leftSpriteUrl = leftSpriteUrl,
        rightName = rightName,
        rightSpriteUrl = rightSpriteUrl,
        winnerName = winnerName,
        winnerIsLeft = winnerSide == SIDE_LEFT,
        turns = turns,
        createdAt = Instant.ofEpochMilli(createdAt),
    )

fun BattleRecord.toEntity(ownerUid: String): BattleRecordEntity =
    BattleRecordEntity(
        ownerUid = ownerUid,
        leftName = leftName,
        leftSpriteUrl = leftSpriteUrl,
        rightName = rightName,
        rightSpriteUrl = rightSpriteUrl,
        winnerName = winnerName,
        winnerSide = if (winnerIsLeft) SIDE_LEFT else SIDE_RIGHT,
        turns = turns,
        createdAt = createdAt.toEpochMilli(),
    )

fun CachedFavoriteEntity.toModel(): Favorite =
    Favorite(
        pokemonId = pokemonId,
        name = name,
        imageUrl = imageUrl,
        nickname = nickname,
        notes = notes,
        createdAt = createdAt?.let(Instant::ofEpochMilli),
    )

fun Favorite.toCacheEntity(ownerUid: String, cachedAt: Instant = Instant.now()): CachedFavoriteEntity =
    CachedFavoriteEntity(
        ownerUid = ownerUid,
        pokemonId = pokemonId,
        name = name,
        imageUrl = imageUrl,
        nickname = nickname,
        notes = notes,
        createdAt = createdAt?.toEpochMilli(),
        cachedAt = cachedAt.toEpochMilli(),
    )

private const val SIDE_LEFT = "LEFT"
private const val SIDE_RIGHT = "RIGHT"
