package com.omfgtv.docs.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.omfgtv.docs.AppContainer
import com.omfgtv.docs.ui.add.AddDocumentScreen
import com.omfgtv.docs.ui.add.AddDocumentViewModel
import com.omfgtv.docs.ui.auth.AuthScreen
import com.omfgtv.docs.ui.auth.AuthViewModel
import com.omfgtv.docs.ui.detail.DocumentDetailScreen
import com.omfgtv.docs.ui.detail.DocumentDetailViewModel
import com.omfgtv.docs.ui.list.DocumentListScreen
import com.omfgtv.docs.ui.list.DocumentListViewModel
import com.omfgtv.docs.ui.settings.SettingsScreen
import com.omfgtv.docs.ui.settings.SettingsViewModel

@Composable
fun DocsNav(container: AppContainer) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val authViewModel: AuthViewModel = viewModel(factory = AppViewModelFactory(container))
    val authState by authViewModel.state.collectAsStateWithLifecycle()
    var register by remember { mutableStateOf(false) }

    LaunchedEffect(authState.ready, authState.user, currentRoute) {
        if (!authState.ready) return@LaunchedEffect
        if (authState.user == null) {
            if (currentRoute == "settings") return@LaunchedEffect
            if (currentRoute != "auth") {
                navController.navigate("auth") {
                    popUpTo(0)
                }
            }
        } else if (currentRoute == "auth" || currentRoute == "splash" || currentRoute == null) {
            navController.navigate("list") {
                popUpTo(0)
            }
        }
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        NavHost(navController = navController, startDestination = "splash") {
            composable("splash") { }
            composable("auth") {
                AuthScreen(
                    state = authState,
                    isRegister = register,
                    onEmail = authViewModel::onEmail,
                    onPassword = authViewModel::onPassword,
                    onSubmit = { if (register && authState.registrationOpen) authViewModel.register() else authViewModel.login() },
                    onToggle = { if (authState.registrationOpen) register = !register },
                    onSettings = { navController.navigate("settings") },
                )
            }
            composable("list") {
                val listViewModel: DocumentListViewModel = viewModel(factory = AppViewModelFactory(container))
                val extras by listViewModel.state.collectAsStateWithLifecycle()
                val documents by listViewModel.documents.collectAsStateWithLifecycle()
                DocumentListScreen(
                    documents = documents,
                    query = extras.query,
                    refreshing = extras.refreshing,
                    error = extras.error,
                    onQuery = listViewModel::onQuery,
                    onRefresh = listViewModel::refresh,
                    onOpen = { navController.navigate("detail/$it") },
                    onAdd = { navController.navigate("add") },
                    onLogout = {
                        listViewModel.logout {
                            authViewModel.logout()
                        }
                    },
                    onSettings = { navController.navigate("settings") },
                )
            }
            composable("settings") {
                val settingsViewModel: SettingsViewModel = viewModel(factory = AppViewModelFactory(container))
                val state by settingsViewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(state.sessionCleared) {
                    if (state.sessionCleared) {
                        authViewModel.onServerChanged()
                    }
                }
                SettingsScreen(
                    state = state,
                    onUrl = settingsViewModel::onUrl,
                    onSave = settingsViewModel::save,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("add") {
                val addViewModel: AddDocumentViewModel = viewModel(factory = AppViewModelFactory(container))
                val state by addViewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(state.createdId) {
                    state.createdId?.let { navController.navigate("detail/$it") { popUpTo("list") } }
                }
                AddDocumentScreen(
                    state = state,
                    onTitle = addViewModel::onTitle,
                    onFiles = addViewModel::addFiles,
                    onSave = addViewModel::save,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id") ?: return@composable
                val detailViewModel: DocumentDetailViewModel =
                    viewModel(factory = AppViewModelFactory(container, id))
                val document by detailViewModel.document.collectAsStateWithLifecycle()
                val state by detailViewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(state.deleted) {
                    if (state.deleted) navController.popBackStack()
                }
                DocumentDetailScreen(
                    document = document,
                    state = state,
                    onLoadFiles = { detailViewModel.loadFiles(document) },
                    onDelete = detailViewModel::delete,
                    onShare = { detailViewModel.share(document?.files.orEmpty()) },
                    onShareConsumed = detailViewModel::shareConsumed,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
