package com.omfgtv.docs.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omfgtv.docs.data.api.ServerSettings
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
    val serverUrl: String = "",
    val error: String? = null,
    val busy: Boolean = false,
    val registrationOpen: Boolean = false,
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val serverSettings: ServerSettings,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    init {
        viewModelScope.launch {
            val user = runCatching { authRepository.me() }.getOrNull()
            val registrationOpen = authRepository.registrationOpen()
            _state.update {
                it.copy(
                    ready = true,
                    user = user,
                    serverUrl = serverSettings.currentUrl().trimEnd('/'),
                    registrationOpen = registrationOpen,
                )
            }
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
            _state.update {
                AuthUiState(
                    ready = true,
                    serverUrl = serverSettings.currentUrl().trimEnd('/'),
                    registrationOpen = _state.value.registrationOpen,
                )
            }
        }
    }

    fun onServerChanged() {
        viewModelScope.launch {
            val registrationOpen = authRepository.registrationOpen()
            _state.update {
                it.copy(
                    user = null,
                    ready = true,
                    error = null,
                    serverUrl = serverSettings.currentUrl().trimEnd('/'),
                    registrationOpen = registrationOpen,
                )
            }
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
