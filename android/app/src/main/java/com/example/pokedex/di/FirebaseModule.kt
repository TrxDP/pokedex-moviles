package com.example.pokedex.di

import com.example.pokedex.data.auth.CurrentUserProvider
import com.example.pokedex.data.auth.FirebaseAuthDataSource
import com.google.firebase.auth.FirebaseAuth
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provee FirebaseAuth. FirebaseAuthDataSource se inyecta por constructor (@Singleton). */
@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    fun provideCurrentUserProvider(dataSource: FirebaseAuthDataSource): CurrentUserProvider = dataSource
}
