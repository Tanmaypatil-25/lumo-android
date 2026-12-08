package com.tanmay.lumo.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanmay.lumo.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.tanmay.lumo.data.local.SessionManager

import com.tanmay.lumo.data.model.User

import kotlinx.coroutines.CancellationException

class AuthViewModel(
    private val sessionManager: SessionManager,
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)

    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)

    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    fun updateCurrentUser(user: User) {
        _currentUser.value = user
    }

    fun resetUiState() {
        _uiState.value = AuthUiState.Idle
    }

    fun checkAuth() {
        viewModelScope.launch {
            try {
                val response = repository.checkAuth()

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        _currentUser.value = body.user
                    } else {
                        sessionManager.clearSession()
                        _currentUser.value = null
                    }
                } else {
                    sessionManager.clearSession()
                    _currentUser.value = null
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                // Don't logout on network failure
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                sessionManager.clearSession()
                _currentUser.value = null
                _uiState.value = AuthUiState.Idle
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.value = AuthUiState.Error(
                    message = e.message ?: "Failed to logout. Please try again.",
                    isLogoutError = true
                )
            }
        }
    }

    fun signup(
        fullName: String,
        email: String,
        password: String,
        bio: String
    ) {
        viewModelScope.launch {

            _uiState.value = AuthUiState.Loading

            try {
                val response = repository.signup(
                    fullName,
                    email,
                    password,
                    bio
                )

                if (response.isSuccessful) {

                    val body = response.body()

                    if (body != null) {
                        sessionManager.saveToken(body.token)
                        _currentUser.value = body.userData
                        _uiState.value = AuthUiState.Success(body)
                    } else {
                        _uiState.value =
                            AuthUiState.Error("Empty response from server")
                    }

                } else {
                    _uiState.value =
                        AuthUiState.Error("Signup failed")
                }

            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.value = AuthUiState.Error(
                    e.message ?: "Something went wrong"
                )
            }
        }
    }

    fun login(
        email: String,
        password: String
    ) {
        viewModelScope.launch {

            _uiState.value = AuthUiState.Loading

            try {
                val response = repository.login(
                    email,
                    password
                )

                if (response.isSuccessful) {

                    val body = response.body()

                    if (body != null) {
                        sessionManager.saveToken(body.token)
                        _currentUser.value = body.userData
                        _uiState.value = AuthUiState.Success(body)
                    } else {
                        _uiState.value = AuthUiState.Error("Empty response from server")
                    }

                } else {
                    _uiState.value = AuthUiState.Error("Login failed")
                }

            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.value =
                    AuthUiState.Error(
                        e.message ?: "Something went wrong"
                    )
            }
        }
    }
}