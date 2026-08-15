package com.omfgtv.docs.ui.add

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omfgtv.docs.data.repo.DocumentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddUiState(
    val title: String = "",
    val files: List<Uri> = emptyList(),
    val error: String? = null,
    val busy: Boolean = false,
    val createdId: String? = null,
)

class AddDocumentViewModel(
    private val documentRepository: DocumentRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AddUiState())
    val state: StateFlow<AddUiState> = _state

    fun onTitle(value: String) {
        _state.update { it.copy(title = value, error = null) }
    }

    fun addFiles(uris: List<Uri>) {
        _state.update { it.copy(files = it.files + uris, error = null) }
    }

    fun save() {
        val current = _state.value
        if (current.title.isBlank()) {
            _state.update { it.copy(error = "Укажите название") }
            return
        }
        if (current.files.isEmpty()) {
            _state.update { it.copy(error = "Добавьте хотя бы один файл") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            runCatching { documentRepository.upload(current.title.trim(), current.files) }
                .onSuccess { created -> _state.update { it.copy(busy = false, createdId = created.id) } }
                .onFailure { error -> _state.update { it.copy(busy = false, error = error.message) } }
        }
    }
}
