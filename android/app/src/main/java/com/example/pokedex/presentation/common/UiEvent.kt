package com.example.pokedex.presentation.common

import androidx.annotation.StringRes

/**
 * Eventos de un solo uso (one-shot) que un ViewModel envía a su pantalla por un Channel:
 * no forman parte del estado porque no deben repetirse al rotar la pantalla.
 */
sealed interface UiEvent {
    data class ShowMessage(@StringRes val messageRes: Int, val args: List<Any> = emptyList()) : UiEvent
}
