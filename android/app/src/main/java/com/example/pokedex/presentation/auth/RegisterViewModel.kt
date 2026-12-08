package com.example.pokedex.presentation.auth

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

data class RegisterUiState(
    val nickname: String = "",
    val nicknameError: FieldError? = null,
    val email: String = "",
    val password: String = "",
    val confirmation: String = "",
    val emailError: FieldError? = null,
    val passwordError: FieldError? = null,
    val confirmationError: FieldError? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNicknameChange(value: String) =
        _uiState.update { it.copy(nickname = value.take(AuthValidators.NICKNAME_MAX_LENGTH), nicknameError = null, error = null) }

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, emailError = null, error = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }

    fun onConfirmationChange(value: String) =
        _uiState.update { it.copy(confirmation = value, confirmationError = null, error = null) }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return

        val nicknameError = AuthValidators.validateNickname(state.nickname)
        val emailError = AuthValidators.validateEmail(state.email)
        val passwordError = AuthValidators.validateNewPassword(state.password)
        val confirmationError = AuthValidators.validateConfirmation(state.password, state.confirmation)
        if (nicknameError != null || emailError != null || passwordError != null || confirmationError != null) {
            _uiState.update {
                it.copy(
                    nicknameError = nicknameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmationError = confirmationError,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = authRepository.signUp(state.email, state.password, state.nickname)) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false) }
                is AppResult.Failure -> _uiState.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
