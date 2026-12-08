package com.example.pokedex.presentation.auth

import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.AuthRepository
import com.example.pokedex.model.AuthState
import com.example.pokedex.model.AuthUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterViewModelTest {

    private class FakeAuthRepository : AuthRepository {
        val signUps = mutableListOf<Triple<String, String, String>>()
        override val authState: Flow<AuthState> = emptyFlow()
        override val sessionExpired: Flow<Unit> = emptyFlow()
        override val currentUser: AuthUser? = null
        override suspend fun signIn(email: String, password: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun signUp(email: String, password: String, nickname: String): AppResult<Unit> {
            signUps += Triple(email, password, nickname)
            return AppResult.Success(Unit)
        }
        override suspend fun updateNickname(nickname: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun sendPasswordReset(email: String): AppResult<Unit> = AppResult.Success(Unit)
        override fun signOut() = Unit
    }

    private val repository = FakeAuthRepository()
    private val viewModel by lazy { RegisterViewModel(repository) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun fillValidForm(nickname: String) {
        viewModel.onNicknameChange(nickname)
        viewModel.onEmailChange("ash@pallet.town")
        viewModel.onPasswordChange("pikachu")
        viewModel.onConfirmationChange("pikachu")
    }

    @Test
    fun `sign up sends the nickname to firebase`() {
        fillValidForm("Ash Ketchum")

        viewModel.submit()

        assertEquals(listOf(Triple("ash@pallet.town", "pikachu", "Ash Ketchum")), repository.signUps)
    }

    @Test
    fun `invalid nickname blocks the sign up`() {
        fillValidForm("Al")

        viewModel.submit()

        assertEquals(FieldError.NICKNAME_LENGTH, viewModel.uiState.value.nicknameError)
        assertTrue(repository.signUps.isEmpty())
    }

    @Test
    fun `nickname input is capped at the maximum length`() {
        viewModel.onNicknameChange("x".repeat(40))

        assertEquals(AuthValidators.NICKNAME_MAX_LENGTH, viewModel.uiState.value.nickname.length)
    }
}
