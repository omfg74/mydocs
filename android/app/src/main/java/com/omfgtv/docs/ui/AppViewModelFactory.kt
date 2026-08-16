package com.omfgtv.docs.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.omfgtv.docs.AppContainer
import com.omfgtv.docs.ui.add.AddDocumentViewModel
import com.omfgtv.docs.ui.auth.AuthViewModel
import com.omfgtv.docs.ui.detail.DocumentDetailViewModel
import com.omfgtv.docs.ui.list.DocumentListViewModel
import com.omfgtv.docs.ui.settings.SettingsViewModel

class AppViewModelFactory(
    private val container: AppContainer,
    private val documentId: String? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(container.authRepository, container.serverSettings) as T
            modelClass.isAssignableFrom(DocumentListViewModel::class.java) ->
                DocumentListViewModel(container.documentRepository, container.authRepository) as T
            modelClass.isAssignableFrom(AddDocumentViewModel::class.java) ->
                AddDocumentViewModel(container.documentRepository) as T
            modelClass.isAssignableFrom(DocumentDetailViewModel::class.java) ->
                DocumentDetailViewModel(documentId ?: error("documentId required"), container.documentRepository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(container.serverSettings, container.authRepository) as T
            else -> error("Unknown ViewModel ${modelClass.name}")
        }
    }
}
