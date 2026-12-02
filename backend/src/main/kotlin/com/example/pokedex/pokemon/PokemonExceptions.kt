package com.example.pokedex.pokemon

import com.example.pokedex.common.error.ApiException
import com.example.pokedex.common.error.ErrorCode

class PokemonNotFoundException(id: Any) :
    ApiException(ErrorCode.POKEMON_NOT_FOUND, "Pokemon $id was not found.")

class ExternalServiceException(message: String, cause: Throwable? = null) :
    ApiException(ErrorCode.EXTERNAL_SERVICE_ERROR, message, cause)

class ExternalServiceTimeoutException(cause: Throwable? = null) :
    ApiException(ErrorCode.EXTERNAL_SERVICE_TIMEOUT, "PokeAPI did not respond in time.", cause)
