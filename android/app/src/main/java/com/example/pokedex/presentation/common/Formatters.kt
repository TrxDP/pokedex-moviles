package com.example.pokedex.presentation.common

import androidx.annotation.StringRes
import com.example.pokedex.R
import java.util.Locale

/** Funciones puras de formato para la UI (probadas en FormattersTest). */
object Formatters {

    /** 25 -> "#025". */
    fun pokemonNumber(id: Int): String = "#" + id.toString().padStart(3, '0')

    /** "mr-mime" -> "Mr Mime"; "pikachu" -> "Pikachu". */
    fun displayName(slug: String): String =
        slug.split('-')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.titlecase(Locale.getDefault()) } }

    /** Texto del usuario -> slug de PokéAPI ("Mr Mime " -> "mr-mime"). */
    fun toSlug(input: String): String =
        input.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "-")
}

/** Etiqueta en español de una estadística; null si no es una de las 6 conocidas (se muestra el nombre crudo). */
@StringRes
fun statLabelRes(statName: String): Int? = when (statName) {
    "hp" -> R.string.stat_hp
    "attack" -> R.string.stat_attack
    "defense" -> R.string.stat_defense
    "special-attack" -> R.string.stat_special_attack
    "special-defense" -> R.string.stat_special_defense
    "speed" -> R.string.stat_speed
    else -> null
}

/** Nombre en español de un tipo; null si es desconocido. */
@StringRes
fun typeLabelRes(type: String): Int? = when (type) {
    "normal" -> R.string.type_normal
    "fire" -> R.string.type_fire
    "water" -> R.string.type_water
    "grass" -> R.string.type_grass
    "electric" -> R.string.type_electric
    "ice" -> R.string.type_ice
    "fighting" -> R.string.type_fighting
    "poison" -> R.string.type_poison
    "ground" -> R.string.type_ground
    "flying" -> R.string.type_flying
    "psychic" -> R.string.type_psychic
    "bug" -> R.string.type_bug
    "rock" -> R.string.type_rock
    "ghost" -> R.string.type_ghost
    "dragon" -> R.string.type_dragon
    "dark" -> R.string.type_dark
    "steel" -> R.string.type_steel
    "fairy" -> R.string.type_fairy
    else -> null
}
