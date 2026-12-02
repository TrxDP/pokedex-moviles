package com.example.pokedex.di

import com.example.pokedex.data.repository.AuthRepository
import com.example.pokedex.data.repository.AuthRepositoryImpl
import com.example.pokedex.data.repository.FavoritesRepository
import com.example.pokedex.data.repository.FavoritesRepositoryImpl
import com.example.pokedex.data.repository.PokemonRepository
import com.example.pokedex.data.repository.PokemonRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Inversión de dependencias: los ViewModels dependen de las interfaces;
 * aquí se decide qué implementación concreta se inyecta.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindPokemonRepository(impl: PokemonRepositoryImpl): PokemonRepository

    @Binds
    @Singleton
    abstract fun bindFavoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository
}
