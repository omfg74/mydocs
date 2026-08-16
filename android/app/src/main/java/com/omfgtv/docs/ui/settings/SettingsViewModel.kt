package com.omfgtv.docs.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omfgtv.docs.data.api.ServerSettings
import com.omfgtv.docs.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val url: String = "",
    val error: String? = null,
    val saved: Boolean = false,
    val sessionCleared: Boolean = false,
)

class SettingsViewModel(
    private val serverSettings: ServerSettings,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState(url = displayUrl(serverSettings.currentUrl())))
    val state: StateFlow<SettingsUiState> = _state

    fun onUrl(value: String) {
        _state.update { it.copy(url = value, error = null, saved = false, sessionCleared = false) }
    }

    fun save() {
        viewModelScope.launch {
            runCatching {
                val previous = serverSettings.currentUrl()
                val saved = serverSettings.save(_state.value.url)
                val changed = previous != saved
                if (changed) {
                    authRepository.clearLocal()
                }
                saved to changed
            }.onSuccess { (saved, changed) ->
                _state.update {
                    it.copy(
                        url = displayUrl(saved),
                        saved = true,
                        sessionCleared = changed,
                        error = null,
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(error = error.message ?: "Не удалось сохранить адрес") }
            }
        }
    }

    private fun displayUrl(value: String): String = value.trimEnd('/')
}
