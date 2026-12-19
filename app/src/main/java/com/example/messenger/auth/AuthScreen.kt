package com.example.messenger.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.messenger.ui.theme.AppColors

@Composable
fun AuthScreen(
    state: AuthUiState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onClearError: () -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val bgBrush = Brush.verticalGradient(listOf(Color(0xFF04070E), Color(0xFF0B1424), Color(0xFF04070E)))

    Box(Modifier.fillMaxSize().background(bgBrush)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(84.dp).clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(AppColors.Accent, Color(0xFF0077B6)))),
                contentAlignment = Alignment.Center
            ) {
                Text("M", color = Color(0xFF00251F), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(18.dp))
            Text("NovaChat", style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Text(if (isRegister) "Создайте новый аккаунт" else "Добро пожаловать обратно",
                style = MaterialTheme.typography.bodyMedium, color = AppColors.TextSecondaryDark)
            Spacer(Modifier.height(28.dp))

            Surface(shape = RoundedCornerShape(28.dp), color = Color(0xFF101826), shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    if (isRegister) {
                        OutlinedTextField(
                            value = name, onValueChange = { name = it; onClearError() },
                            label = { Text("Имя") }, leadingIcon = { Icon(Icons.Default.Person, null) },
                            singleLine = true, shape = RoundedCornerShape(16.dp),
                            colors = darkFieldColors(), modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    OutlinedTextField(
                        value = email, onValueChange = { email = it; onClearError() },
                        label = { Text("Email") }, leadingIcon = { Icon(Icons.Default.Email, null) },
                        singleLine = true, shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = darkFieldColors(), modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password, onValueChange = { password = it; onClearError() },
                        label = { Text("Пароль") }, leadingIcon = { Icon(Icons.Default.Lock, null) },
                        singleLine = true, shape = RoundedCornerShape(16.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = darkFieldColors(), modifier = Modifier.fillMaxWidth()
                    )
                    if (state.error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(state.error, color = AppColors.Danger, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { if (isRegister) onRegister(email, password, name) else onLogin(email, password) },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color(0xFF00251F)),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color(0xFF00251F), strokeWidth = 2.dp)
                        } else {
                            Text(if (isRegister) "Зарегистрироваться" else "Войти", fontWeight = FontWeight.Bold, color = Color(0xFF00251F))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = { isRegister = !isRegister; onClearError() }) {
                Text(if (isRegister) "Уже есть аккаунт? Войти" else "Нет аккаунта? Создать", color = AppColors.Accent)
            }
        }
    }
}

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedBorderColor = AppColors.Accent,
    unfocusedBorderColor = Color(0xFF2A3A52),
    focusedLabelColor = AppColors.Accent,
    unfocusedLabelColor = AppColors.TextSecondaryDark,
    cursorColor = AppColors.Accent,
    focusedLeadingIconColor = AppColors.Accent,
    unfocusedLeadingIconColor = AppColors.TextSecondaryDark
)