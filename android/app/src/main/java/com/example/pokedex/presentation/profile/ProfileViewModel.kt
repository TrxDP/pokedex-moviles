package com.example.pokedex.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.AuthRepository
import com.example.pokedex.model.AuthState
import com.example.pokedex.model.AuthUser
import com.example.pokedex.presentation.auth.AuthValidators
import com.example.pokedex.presentation.auth.FieldError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Estado del diálogo "Editar nick". */
data class NicknameEditState(
    val isOpen: Boolean = false,
    val input: String = "",
    val error: FieldError? = null,
    val saveError: AppError? = null,
    val isSaving: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val user: StateFlow<AuthUser?> = authRepository.authState
        .map { (it as? AuthState.Authenticated)?.user }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), authRepository.currentUser)

    private val _nicknameEdit = MutableStateFlow(NicknameEditState())
    val nicknameEdit: StateFlow<NicknameEditState> = _nicknameEdit.asStateFlow()

    /** Abre el diálogo con el nick actual precargado. */
    fun startEditNickname() {
        val current = user.value?.nickname ?: authRepository.currentUser?.nickname
        _nicknameEdit.value = NicknameEditState(isOpen = true, input = current.orEmpty())
    }

    fun onNicknameInputChange(value: String) =
        _nicknameEdit.update { it.copy(input = value.take(AuthValidators.NICKNAME_MAX_LENGTH), error = null, saveError = null) }

    fun cancelEditNickname() {
        if (!_nicknameEdit.value.isSaving) _nicknameEdit.value = NicknameEditState()
    }

    /** Valida y guarda el nick en Firebase; al terminar, el perfil y el saludo se actualizan solos. */
    fun saveNickname() {
        val state = _nicknameEdit.value
        if (state.isSaving) return
        val error = AuthValidators.validateNickname(state.input)
        if (error != null) {
            _nicknameEdit.update { it.copy(error = error) }
            return
        }
        _nicknameEdit.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            when (val result = authRepository.updateNickname(state.input)) {
                is AppResult.Success -> _nicknameEdit.value = NicknameEditState()
                is AppResult.Failure -> _nicknameEdit.update { it.copy(isSaving = false, saveError = result.error) }
            }
        }
    }

    /** Cierra la sesión en Firebase; el guard de navegación lleva a Login y limpia el back stack. */
    fun signOut() = authRepository.signOut()
}
