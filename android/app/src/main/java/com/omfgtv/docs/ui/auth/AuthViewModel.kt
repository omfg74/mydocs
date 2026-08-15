package com.omfgtv.docs.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omfgtv.docs.data.api.UserDto
import com.omfgtv.docs.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val ready: Boolean = false,
    val user: UserDto? = null,
    val email: String = "",
    val password: String = "",
    val error: String? = null,
    val busy: Boolean = false,
)

class AuthViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    init {
        viewModelScope.launch {
            val user = runCatching { authRepository.me() }.getOrNull()
            _state.update { it.copy(ready = true, user = user) }
        }
    }

    fun onEmail(value: String) {
        _state.update { it.copy(email = value, error = null) }
    }

    fun onPassword(value: String) {
        _state.update { it.copy(password = value, error = null) }
    }

    fun login() = submit(register = false)

    fun register() = submit(register = true)

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _state.update { AuthUiState(ready = true) }
        }
    }

    private fun submit(register: Boolean) {
        val current = _state.value
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            runCatching {
                if (register) {
                    authRepository.register(current.email, current.password)
                } else {
                    authRepository.login(current.email, current.password)
                }
            }.onSuccess { user ->
                _state.update { it.copy(busy = false, user = user, password = "") }
            }.onFailure { error ->
                _state.update { it.copy(busy = false, error = error.message) }
            }
        }
    }
}
