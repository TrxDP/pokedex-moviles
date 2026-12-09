package com.example.pokedex.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.pokedex.data.local.PokedexDatabase
import com.example.pokedex.data.local.dao.BattleHistoryDao
import com.example.pokedex.data.local.dao.FavoriteCacheDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provee el almacenamiento local: base de datos Room y DataStore de preferencias. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PokedexDatabase =
        Room.databaseBuilder(context, PokedexDatabase::class.java, PokedexDatabase.NAME).build()

    @Provides
    fun provideBattleHistoryDao(database: PokedexDatabase): BattleHistoryDao = database.battleHistoryDao()

    @Provides
    fun provideFavoriteCacheDao(database: PokedexDatabase): FavoriteCacheDao = database.favoriteCacheDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("pokedex_prefs") }
}
