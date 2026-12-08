package com.example.pokedex.presentation.auth

import androidx.lifecycle.SavedStateHandle
import com.example.pokedex.core.AppError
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {

    /** Repositorio falso: registra los correos enviados y devuelve [result]. */
    private class FakeAuthRepository(var result: AppResult<Unit> = AppResult.Success(Unit)) : AuthRepository {
        val sentEmails = mutableListOf<String>()
        override val authState: Flow<AuthState> = emptyFlow()
        override val sessionExpired: Flow<Unit> = emptyFlow()
        override val currentUser: AuthUser? = null
        override suspend fun signIn(email: String, password: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun signUp(email: String, password: String, nickname: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun updateNickname(nickname: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun sendPasswordReset(email: String): AppResult<Unit> { sentEmails += email; return result }
        override fun signOut() = Unit
    }

    private val repository = FakeAuthRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(prefilled: String = "") =
        ForgotPasswordViewModel(SavedStateHandle(mapOf("email" to prefilled)), repository)

    @Test
    fun `email from the login form is prefilled`() {
        assertEquals("ash@pokedex.test", viewModel("ash@pokedex.test").uiState.value.email)
    }

    @Test
    fun `invalid email is rejected without calling firebase`() {
        val vm = viewModel()
        vm.onEmailChange("no-es-un-correo")

        vm.submit()

        assertEquals(FieldError.INVALID_EMAIL, vm.uiState.value.emailError)
        assertEquals(emptyList<String>(), repository.sentEmails)
    }

    @Test
    fun `valid email sends the reset link and shows the confirmation`() {
        val vm = viewModel()
        vm.onEmailChange("  misty@cerulean.gym ")

        vm.submit()

        assertEquals(listOf("misty@cerulean.gym"), repository.sentEmails)
        assertEquals("misty@cerulean.gym", vm.uiState.value.sentTo)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `network failure keeps the form and shows the error`() {
        repository.result = AppResult.Failure(AppError.Network)
        val vm = viewModel("ash@pokedex.test")

        vm.submit()

        assertEquals(AppError.Network, vm.uiState.value.error)
        assertNull(vm.uiState.value.sentTo)
    }
}
