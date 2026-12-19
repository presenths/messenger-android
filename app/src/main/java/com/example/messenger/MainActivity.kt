package com.example.messenger

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.messenger.auth.AuthScreen
import com.example.messenger.auth.AuthViewModel
import com.example.messenger.chat.ChatRoot
import com.example.messenger.ui.theme.MessengerTheme
import com.example.messenger.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences("settings", Context.MODE_PRIVATE) }
            var themeMode by remember {
                mutableStateOf(
                    try { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.DARK.name) ?: ThemeMode.DARK.name) }
                    catch (e: Exception) { ThemeMode.DARK }
                )
            }

            MessengerTheme(themeMode = themeMode) {
                var authChecked by remember { mutableStateOf(false) }
                var authenticated by remember { mutableStateOf(false) }

                val authVm: AuthViewModel = viewModel()
                val authState by authVm.uiState.collectAsState()

                LaunchedEffect(Unit) {
                    authenticated = FirebaseAuth.getInstance().currentUser != null
                    authChecked = true
                }

                when {
                    !authChecked -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    authenticated -> ChatRoot(
                        themeMode = themeMode,
                        onThemeChange = { mode -> themeMode = mode; prefs.edit().putString("theme", mode.name).apply() },
                        onSignOut = { FirebaseAuth.getInstance().signOut(); authenticated = false }
                    )
                    else -> {
                        AuthScreen(
                            state = authState,
                            onLogin = { e, p -> authVm.login(e, p) },
                            onRegister = { e, p, n -> authVm.register(e, p, n) },
                            onClearError = { authVm.clearError() }
                        )
                        LaunchedEffect(authState.isAuthenticated) {
                            if (authState.isAuthenticated && FirebaseAuth.getInstance().currentUser != null) authenticated = true
                        }
                    }
                }
            }
        }
    }
}