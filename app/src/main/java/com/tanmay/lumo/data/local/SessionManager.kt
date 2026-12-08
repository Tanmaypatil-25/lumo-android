package com.tanmay.lumo.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
        private val mutex = Mutex()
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

    suspend fun saveToken(token: String) = mutex.withLock {
        context.dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
        inMemoryToken.set(token)
    }

    suspend fun clearSession() = mutex.withLock {
        context.dataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
        inMemoryToken.set(null)
    }

    suspend fun clearSessionIfTokenMatches(expectedToken: String): Boolean = mutex.withLock {
        if (expectedToken.isBlank()) return false
        val currentToken = inMemoryToken.get()
        if (currentToken != expectedToken) {
            return false
        }

        var cleared = false
        context.dataStore.edit { preferences ->
            val persistedToken = preferences[TOKEN_KEY]
            if (persistedToken == expectedToken) {
                preferences.remove(TOKEN_KEY)
                cleared = true
            }
        }
        if (cleared) {
            inMemoryToken.compareAndSet(expectedToken, null)
        }
        cleared
    }
}
