package com.example.pokedex.presentation.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: FieldError? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
    /** Correo al que se envió el enlace; no nulo = mostrar la confirmación. */
    val sentTo: String? = null,
)

/**
 * Recuperación de contraseña: valida el correo y pide a Firebase enviar el enlace de restablecimiento.
 * El correo llega precargado desde el formulario de inicio de sesión (argumento de navegación `email`).
 */
@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState(email = savedStateHandle.get<String>("email").orEmpty()))
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, emailError = null, error = null) }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailError = AuthValidators.validateEmail(state.email)
        if (emailError != null) {
            _uiState.update { it.copy(emailError = emailError) }
            return
        }

        val email = state.email.trim()
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = authRepository.sendPasswordReset(email)) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false, sentTo = email) }
                is AppResult.Failure -> _uiState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
