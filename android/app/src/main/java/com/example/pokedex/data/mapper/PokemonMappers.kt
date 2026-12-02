package com.example.pokedex.data.mapper

import com.example.pokedex.data.remote.dto.PokemonDetailDto
import com.example.pokedex.data.remote.dto.PokemonPageDto
import com.example.pokedex.data.remote.dto.PokemonSummaryDto
import com.example.pokedex.model.PokemonAbility
import com.example.pokedex.model.PokemonDetail
import com.example.pokedex.model.PokemonPage
import com.example.pokedex.model.PokemonStat
import com.example.pokedex.model.PokemonSummary

/* DTO -> modelo de UI. */

fun PokemonSummaryDto.toModel(): PokemonSummary =
    PokemonSummary(id = id, name = name, imageUrl = spriteUrl)

fun PokemonPageDto.toModel(): PokemonPage =
    PokemonPage(items = results.map { it.toModel() }, total = count, hasMore = hasMore)

fun PokemonDetailDto.toModel(): PokemonDetail =
    PokemonDetail(
        id = id,
        name = name,
        imageUrl = artworkUrl ?: spriteUrl,
        spriteUrl = spriteUrl,
        heightMeters = heightMeters,
        weightKilograms = weightKilograms,
        baseExperience = baseExperience,
        types = types,
        abilities = abilities.map { PokemonAbility(name = it.name, hidden = it.hidden) },
        stats = stats.map { PokemonStat(name = it.name, baseStat = it.baseStat) },
    )
