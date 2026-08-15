package com.omfgtv.docs.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omfgtv.docs.data.db.DocumentWithFiles
import com.omfgtv.docs.data.repo.AuthRepository
import com.omfgtv.docs.data.repo.DocumentRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListUiState(
    val query: String = "",
    val documents: List<DocumentWithFiles> = emptyList(),
    val refreshing: Boolean = false,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentListViewModel(
    private val documentRepository: DocumentRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val extras = MutableStateFlow(ListUiState())

    val documents = query.flatMapLatest { documentRepository.observeDocuments(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val state: StateFlow<ListUiState> = extras

    init {
        refresh()
    }

    fun onQuery(value: String) {
        query.value = value
        extras.update { it.copy(query = value) }
    }

    fun refresh() {
        viewModelScope.launch {
            extras.update { it.copy(refreshing = true, error = null) }
            runCatching { documentRepository.refresh(query.value) }
                .onFailure { error -> extras.update { it.copy(error = error.message) } }
            extras.update { it.copy(refreshing = false) }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onDone()
        }
    }
}
