package com.example.messenger

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.messenger.auth.AuthScreen
import com.example.messenger.auth.AuthViewModel
import com.example.messenger.chat.ChatRoot
import com.example.messenger.ui.Strings
import com.example.messenger.ui.theme.AppColors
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
                    catch (_: Exception) { ThemeMode.DARK }
                )
            }
            var accent by remember { mutableStateOf(Color(prefs.getInt("accent", AppColors.Accent.toArgb()))) }
            var notificationsEnabled by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
            var vibrationEnabled by remember { mutableStateOf(prefs.getBoolean("vibration", true)) }
            var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
            var fontSize by remember { mutableStateOf(prefs.getInt("fontSize", 1)) }
            var language by remember { mutableStateOf(prefs.getString("language", "ru") ?: "ru") }
            var energySaving by remember { mutableStateOf(prefs.getBoolean("energy", false)) }

            Strings.language = language
            AppColors.Accent = accent

            MessengerTheme(themeMode = themeMode, accent = accent) {
                var authChecked by remember { mutableStateOf(false) }
                var authenticated by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }

                val authVm: AuthViewModel = viewModel()
                val authState by authVm.uiState.collectAsState()
                val successMsg by authVm.successMessage.collectAsState()

                LaunchedEffect(successMsg) {
                    if (successMsg != null) {
                        Toast.makeText(this@MainActivity, successMsg, Toast.LENGTH_SHORT).show()
                        authVm.clearSuccessMessage()
                    }
                }

                LaunchedEffect(authState.isAuthenticated) {
                    if (authState.isAuthenticated) authenticated = true
                }

                LaunchedEffect(FirebaseAuth.getInstance().currentUser?.uid) {
                    if (FirebaseAuth.getInstance().currentUser != null) authenticated = true
                }

                LaunchedEffect(Unit) { authChecked = true }

                when {
                    !authChecked -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    authenticated -> {
                        key(FirebaseAuth.getInstance().currentUser?.uid) {
                            ChatRoot(
                                themeMode = themeMode,
                                onThemeChange = { mode ->
                                    themeMode = mode
                                    prefs.edit().putString("theme", mode.name).apply()
                                },
                                accent = accent,
                                onAccentChange = { color ->
                                    accent = color
                                    AppColors.Accent = color
                                    prefs.edit().putInt("accent", color.toArgb()).apply()
                                },
                                notificationsEnabled = notificationsEnabled,
                                onNotificationsChange = {
                                    notificationsEnabled = it
                                    prefs.edit().putBoolean("notifications", it).apply()
                                },
                                vibrationEnabled = vibrationEnabled,
                                onVibrationChange = {
                                    vibrationEnabled = it
                                    prefs.edit().putBoolean("vibration", it).apply()
                                },
                                soundEnabled = soundEnabled,
                                onSoundChange = {
                                    soundEnabled = it
                                    prefs.edit().putBoolean("sound", it).apply()
                                },
                                fontSize = fontSize,
                                onFontSizeChange = {
                                    fontSize = it
                                    prefs.edit().putInt("fontSize", it).apply()
                                },
                                language = language,
                                onLanguageChange = {
                                    language = it
                                    Strings.language = it
                                    prefs.edit().putString("language", it).apply()
                                },
                                energySaving = energySaving,
                                onEnergySavingChange = {
                                    energySaving = it
                                    prefs.edit().putBoolean("energy", it).apply()
                                },
                                onResetSettings = {
                                    prefs.edit().clear().apply()
                                    themeMode = ThemeMode.DARK
                                    accent = Color(0xFF00E5C3)
                                    AppColors.Accent = accent
                                    notificationsEnabled = true
                                    vibrationEnabled = true
                                    soundEnabled = true
                                    fontSize = 1
                                    language = "ru"
                                    energySaving = false
                                    Strings.language = "ru"
                                },
                                onSignOut = {
                                    FirebaseAuth.getInstance().signOut()
                                    authenticated = false
                                }
                            )
                        }
                    }
                    else -> {
                        AuthScreen(
                            state = authState,
                            onLogin = { e, p -> authVm.login(e, p) },
                            onRegister = { e, p, n -> authVm.register(e, p, n) },
                            onClearError = { authVm.clearError() }
                        )
                    }
                }
            }
        }
    }
}