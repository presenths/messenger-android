package com.example.messenger.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.messenger.data.FirestoreRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isAuthenticated: Boolean = false
)

class AuthViewModel(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val repo: FirestoreRepository = FirestoreRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(isAuthenticated = auth.currentUser != null))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Заполните все поля")
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener {
                    _uiState.value = _uiState.value.copy(isLoading = false, isAuthenticated = true)
                    _successMessage.value = "Вы успешно вошли!"
                }
                .addOnFailureListener { e ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Ошибка входа")
                }
        }
    }

    fun register(email: String, password: String, name: String) {
        if (email.isBlank() || password.isBlank() || name.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Заполните все поля")
            return
        }
        if (password.length < 6) {
            _uiState.value = _uiState.value.copy(error = "Пароль минимум 6 символов")
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener { result ->
                    val uid = result.user?.uid ?: ""
                    repo.saveUser(uid, name.trim(), email.trim()) { }
                    _uiState.value = _uiState.value.copy(isLoading = false, isAuthenticated = true)
                    _successMessage.value = "Регистрация успешна! Добро пожаловать."
                }
                .addOnFailureListener { e ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Ошибка регистрации")
                }
        }
    }

    fun clearSuccessMessage() {
        _successMessage.value = null
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}