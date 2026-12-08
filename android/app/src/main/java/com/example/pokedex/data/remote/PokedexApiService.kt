package com.example.pokedex.data.remote

import com.example.pokedex.data.remote.dto.AddFavoriteRequest
import com.example.pokedex.data.remote.dto.FavoriteDto
import com.example.pokedex.data.remote.dto.PokemonDetailDto
import com.example.pokedex.data.remote.dto.PokemonPageDto
import com.example.pokedex.data.remote.dto.PokemonSearchDto
import com.example.pokedex.data.remote.dto.PokemonTypesDto
import com.example.pokedex.data.remote.dto.UpdateFavoriteRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints REST del backend. Todas las funciones son `suspend`: Retrofit ejecuta la petición
 * fuera del hilo principal, así la UI nunca se bloquea.
 * El header Authorization lo añade [com.example.pokedex.data.remote.interceptor.AuthInterceptor].
 */
interface PokedexApiService {

    /** [type] y [generation] son filtros opcionales: Retrofit omite los parámetros nulos. */
    @GET("api/v1/pokemon")
    suspend fun getPokemonPage(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Query("type") type: String?,
        @Query("generation") generation: Int?,
    ): PokemonPageDto

    @GET("api/v1/pokemon/types")
    suspend fun getPokemonTypes(): PokemonTypesDto

    @GET("api/v1/pokemon/{id}")
    suspend fun getPokemon(@Path("id") id: Int): PokemonDetailDto

    @GET("api/v1/pokemon/search")
    suspend fun searchPokemon(@Query("name") name: String): PokemonSearchDto

    @GET("api/v1/me/favorites")
    suspend fun getFavorites(): List<FavoriteDto>

    @GET("api/v1/me/favorites/{pokemonId}")
    suspend fun getFavorite(@Path("pokemonId") pokemonId: Int): FavoriteDto

    @POST("api/v1/me/favorites")
    suspend fun addFavorite(@Body body: AddFavoriteRequest): FavoriteDto

    @PATCH("api/v1/me/favorites/{pokemonId}")
    suspend fun updateFavorite(
        @Path("pokemonId") pokemonId: Int,
        @Body body: UpdateFavoriteRequest,
    ): FavoriteDto

    @DELETE("api/v1/me/favorites/{pokemonId}")
    suspend fun removeFavorite(@Path("pokemonId") pokemonId: Int)
}
