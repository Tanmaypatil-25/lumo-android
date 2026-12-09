package com.tanmay.lumo.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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
    private val context: Context,
    private val dataStore: DataStore<Preferences> = context.dataStore
) {

    private val inMemoryToken = AtomicReference<String?>(null)
    private val mutex = Mutex()

    companion object {
        private val TOKEN_KEY = stringPreferencesKey("auth_token")

        @Volatile
        @Suppress("StaticFieldLeak")
        private var INSTANCE: SessionManager? = null

        fun getInstance(context: Context): SessionManager {
            return INSTANCE ?: synchronized(this) {
                val appContext = try { context.applicationContext } catch (_: Exception) { context } ?: context
                INSTANCE ?: SessionManager(appContext).also { INSTANCE = it }
            }
        }
    }

    val token: Flow<String?> =
        dataStore.data.map { preferences ->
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
        dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
        inMemoryToken.set(token)
    }

    suspend fun clearSession() = mutex.withLock {
        dataStore.edit { preferences ->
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
        dataStore.edit { preferences ->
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
