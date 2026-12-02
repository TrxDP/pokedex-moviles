package com.example.pokedex.favorites

import com.example.pokedex.common.error.ApiException
import com.example.pokedex.common.error.ErrorCode

/** También se usa para favoritos de otro usuario: ajeno e inexistente son indistinguibles (404). */
class FavoriteNotFoundException(pokemonId: Int) :
    ApiException(ErrorCode.FAVORITE_NOT_FOUND, "Pokemon $pokemonId is not in your favorites.")

class FavoriteAlreadyExistsException(pokemonId: Int, cause: Throwable? = null) :
    ApiException(ErrorCode.FAVORITE_ALREADY_EXISTS, "Pokemon $pokemonId is already in your favorites.", cause)
