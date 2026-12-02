package com.example.pokedex.presentation.common

import androidx.annotation.StringRes
import com.example.pokedex.R
import com.example.pokedex.core.AppError

/**
 * Único lugar donde un [AppError] se traduce a texto. El `when` es exhaustivo:
 * si se añade un error nuevo, el código no compila hasta darle un mensaje.
 */
@StringRes
fun AppError.toMessageRes(): Int = when (this) {
    AppError.Network -> R.string.error_network
    AppError.Unauthorized -> R.string.error_unauthorized
    AppError.SessionExpired -> R.string.error_session_expired
    is AppError.NotFound -> if (code == "POKEMON_NOT_FOUND") R.string.error_pokemon_not_found else R.string.error_not_found
    is AppError.Conflict -> if (code == "FAVORITE_ALREADY_EXISTS") R.string.error_favorite_exists else R.string.error_conflict
    is AppError.Validation -> R.string.error_validation
    AppError.Server -> R.string.error_server
    AppError.Unknown -> R.string.error_unknown
    AppError.AuthError.InvalidCredentials -> R.string.error_invalid_credentials
    AppError.AuthError.EmailInUse -> R.string.error_email_in_use
    AppError.AuthError.WeakPassword -> R.string.error_weak_password
    AppError.AuthError.UserDisabled -> R.string.error_user_disabled
}
