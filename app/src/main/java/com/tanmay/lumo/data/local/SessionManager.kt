package com.tanmay.lumo.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import java.util.concurrent.atomic.AtomicReference

private val Context.dataStore by preferencesDataStore(
    name = "lumo_session"
)

class SessionManager(
    private val context: Context
) {

    companion object {
        private val TOKEN_KEY = stringPreferencesKey("auth_token")
        private val inMemoryToken = AtomicReference<String?>(null)
    }

    val token: Flow<String?> =
        context.dataStore.data.map { preferences ->
            preferences[TOKEN_KEY]
        }.onEach { savedToken ->
            inMemoryToken.set(savedToken)
        }

    val isLoggedIn: Flow<Boolean> =
        token.map { savedToken ->
            !savedToken.isNullOrBlank()
        }

    fun getCachedToken(): String? {
        return inMemoryToken.get()
    }

    suspend fun saveToken(token: String) {
        inMemoryToken.set(token)
        context.dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    suspend fun clearSession() {
        inMemoryToken.set(null)
        context.dataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
    }
}