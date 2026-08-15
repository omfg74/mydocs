package com.omfgtv.docs.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omfgtv.docs.data.db.DocumentFileEntity
import com.omfgtv.docs.data.db.DocumentWithFiles
import com.omfgtv.docs.data.repo.DocumentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class DetailUiState(
    val error: String? = null,
    val busy: Boolean = false,
    val deleted: Boolean = false,
    val localFiles: Map<String, File> = emptyMap(),
    val shareFiles: List<File>? = null,
)

class DocumentDetailViewModel(
    private val documentId: String,
    private val documentRepository: DocumentRepository,
) : ViewModel() {
    val document = documentRepository.observeDocument(documentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state

    fun loadFiles(current: DocumentWithFiles?) {
        val files = current?.files.orEmpty()
        viewModelScope.launch {
            files.forEach { file ->
                runCatching { documentRepository.ensureFile(file) }
                    .onSuccess { local ->
                        _state.update { it.copy(localFiles = it.localFiles + (file.id to local)) }
                    }
                    .onFailure { error ->
                        _state.update { it.copy(error = error.message) }
                    }
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            runCatching { documentRepository.delete(documentId) }
                .onSuccess { _state.update { it.copy(busy = false, deleted = true) } }
                .onFailure { error -> _state.update { it.copy(busy = false, error = error.message) } }
        }
    }

    fun share(files: List<DocumentFileEntity>) {
        viewModelScope.launch {
            runCatching { documentRepository.shareFiles(files) }
                .onSuccess { shared -> _state.update { it.copy(shareFiles = shared) } }
                .onFailure { error -> _state.update { it.copy(error = error.message) } }
        }
    }

    fun shareConsumed() {
        _state.update { it.copy(shareFiles = null) }
    }
}
