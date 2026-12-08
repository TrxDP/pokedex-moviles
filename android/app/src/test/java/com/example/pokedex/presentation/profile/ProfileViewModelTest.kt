package com.example.pokedex.presentation.profile

import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.AuthRepository
import com.example.pokedex.model.AuthState
import com.example.pokedex.model.AuthUser
import com.example.pokedex.presentation.auth.FieldError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private class FakeAuthRepository : AuthRepository {
        val savedNicknames = mutableListOf<String>()
        var updateResult: AppResult<Unit> = AppResult.Success(Unit)
        override val authState: Flow<AuthState> = emptyFlow()
        override val sessionExpired: Flow<Unit> = emptyFlow()
        override val currentUser: AuthUser? = AuthUser("demo-ash", "ash@pokedex.test", "Ash Ketchum")
        override suspend fun signIn(email: String, password: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun signUp(email: String, password: String, nickname: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun updateNickname(nickname: String): AppResult<Unit> { savedNicknames += nickname; return updateResult }
        override suspend fun sendPasswordReset(email: String): AppResult<Unit> = AppResult.Success(Unit)
        override fun signOut() = Unit
    }

    private val repository = FakeAuthRepository()
    private val viewModel by lazy { ProfileViewModel(repository) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `edit dialog opens with the current nickname`() {
        viewModel.startEditNickname()

        assertTrue(viewModel.nicknameEdit.value.isOpen)
        assertEquals("Ash Ketchum", viewModel.nicknameEdit.value.input)
    }

    @Test
    fun `valid nickname is saved and the dialog closes`() {
        viewModel.startEditNickname()
        viewModel.onNicknameInputChange("Ash de Pueblo Paleta")

        viewModel.saveNickname()

        assertEquals(listOf("Ash de Pueblo Paleta"), repository.savedNicknames)
        assertFalse(viewModel.nicknameEdit.value.isOpen)
    }

    @Test
    fun `invalid nickname shows an error and is not saved`() {
        viewModel.startEditNickname()
        viewModel.onNicknameInputChange("A")

        viewModel.saveNickname()

        assertEquals(FieldError.NICKNAME_LENGTH, viewModel.nicknameEdit.value.error)
        assertTrue(repository.savedNicknames.isEmpty())
    }

    @Test
    fun `save failure keeps the dialog open with the error`() {
        repository.updateResult = AppResult.Failure(AppError.Network)
        viewModel.startEditNickname()
        viewModel.onNicknameInputChange("Ash")

        viewModel.saveNickname()

        val state = viewModel.nicknameEdit.value
        assertTrue(state.isOpen)
        assertFalse(state.isSaving)
        assertEquals(AppError.Network, state.saveError)
    }
}
