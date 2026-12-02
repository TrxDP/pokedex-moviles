package com.example.pokedex.demo

import com.example.pokedex.favorites.model.FavoritePokemon
import com.example.pokedex.favorites.repository.FavoritePokemonRepository
import com.google.firebase.auth.AuthErrorCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class DemoDataSeederTest {

    private val firebaseAuth: FirebaseAuth = mock()
    private val repository: FavoritePokemonRepository = mock()
    private val seeder = DemoDataSeeder(firebaseAuth, repository)
    private val ash = DemoData.users.first { it.uid == "demo-ash" }

    private fun notFound(): FirebaseAuthException = mock { on { authErrorCode } doReturn AuthErrorCode.USER_NOT_FOUND }

    private fun userRecord(uid: String): UserRecord = mock { on { this.uid } doReturn uid }

    @Test
    fun `creates the firebase user and its favorites when nothing exists`() {
        val notFound = notFound()
        whenever(firebaseAuth.getUser("demo-ash")).thenThrow(notFound)
        whenever(firebaseAuth.getUserByEmail(ash.email)).thenThrow(notFound)
        val created = userRecord("demo-ash")
        whenever(firebaseAuth.createUser(any())).thenReturn(created)
        whenever(repository.findAllByFirebaseUidOrderByCreatedAtDesc("demo-ash")).thenReturn(emptyList())

        seeder.seedUser(ash)

        verify(firebaseAuth).createUser(any())
        val captor = argumentCaptor<List<FavoritePokemon>>()
        verify(repository).saveAll(captor.capture())
        val saved = captor.firstValue
        assertEquals(ash.favorites.size, saved.size)
        assertTrue(saved.all { it.firebaseUid == "demo-ash" })
        assertEquals("Sparky", saved.first { it.pokemonId == 25 }.nickname)
    }

    @Test
    fun `existing user with favorites is left untouched (idempotent)`() {
        val existing = userRecord("demo-ash")
        whenever(firebaseAuth.getUser("demo-ash")).thenReturn(existing)
        whenever(repository.findAllByFirebaseUidOrderByCreatedAtDesc("demo-ash"))
            .thenReturn(listOf(FavoritePokemon("demo-ash", 25, "pikachu")))

        seeder.seedUser(ash)

        verify(firebaseAuth, never()).createUser(any())
        verify(repository, never()).saveAll(any<List<FavoritePokemon>>())
    }

    @Test
    fun `email registered by hand reuses its uid`() {
        val notFound = notFound()
        whenever(firebaseAuth.getUser("demo-ash")).thenThrow(notFound)
        val manual = userRecord("manual-uid")
        whenever(firebaseAuth.getUserByEmail(ash.email)).thenReturn(manual)
        whenever(repository.findAllByFirebaseUidOrderByCreatedAtDesc("manual-uid")).thenReturn(emptyList())

        seeder.seedUser(ash)

        val captor = argumentCaptor<List<FavoritePokemon>>()
        verify(repository).saveAll(captor.capture())
        assertTrue(captor.firstValue.all { it.firebaseUid == "manual-uid" })
        verify(firebaseAuth, never()).createUser(any())
    }
}
