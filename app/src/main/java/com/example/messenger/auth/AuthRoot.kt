package com.example.messenger.auth

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState

@Composable
fun AuthRoot(
    viewModel: AuthViewModel = viewModel(),
    onAuthenticated: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    var showRegister by remember { mutableStateOf(false) }

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) onAuthenticated()
    }

    Scaffold { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        if (showRegister) {
            RegisterScreen(
                state = state,
                onRegister = { email, pass, name -> viewModel.register(email, pass, name) },
                onGoToLogin = { showRegister = false; viewModel.clearError() },
                onClearError = viewModel::clearError
            )
        } else {
            LoginScreen(
                state = state,
                onLogin = { email, pass -> viewModel.login(email, pass) },
                onGoToRegister = { showRegister = true; viewModel.clearError() },
                onClearError = viewModel::clearError
            )
        }
    }
}