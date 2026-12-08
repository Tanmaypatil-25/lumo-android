package com.tanmay.lumo.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tanmay.lumo.data.local.SessionManager
import com.tanmay.lumo.data.remote.RetrofitClient
import com.tanmay.lumo.data.repository.AuthRepository

class AuthViewModelFactory(
    private val sessionManager: SessionManager,
    private val authRepository: AuthRepository = AuthRepository(RetrofitClient.api)
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(sessionManager, authRepository) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}