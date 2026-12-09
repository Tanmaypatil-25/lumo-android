package com.tanmay.lumo.data.local

import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private val dummyContext: Context = object : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    private fun createTestSessionManager(testFile: File, scope: TestScope): Pair<DataStore<Preferences>, SessionManager> {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { testFile }
        )
        val sessionManager = SessionManager(
            context = dummyContext,
            dataStore = dataStore
        )
        return Pair(dataStore, sessionManager)
    }

    @Test
    fun getInstance_returnsSameSingletonInstanceForContext() {
        val instance1 = SessionManager.getInstance(dummyContext)
        val instance2 = SessionManager.getInstance(dummyContext)

        assertSame(instance1, instance2)
    }

    @Test
    fun saveToken_persistsTokenAndUpdatesInMemoryCache() = runTest {
        val testFile = tmpFolder.newFile("test_session_1.preferences_pb")
        val (_, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("initial_token")

        assertEquals("initial_token", sessionManager.getCachedToken())
        assertEquals("initial_token", sessionManager.token.first())
        assertTrue(sessionManager.isLoggedIn.first())
    }

    @Test
    fun saveToken_replacingExistingToken_updatesBothDataStoreAndCache() = runTest {
        val testFile = tmpFolder.newFile("test_session_2.preferences_pb")
        val (_, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("token_v1")
        assertEquals("token_v1", sessionManager.getCachedToken())

        sessionManager.saveToken("token_v2")
        assertEquals("token_v2", sessionManager.getCachedToken())
        assertEquals("token_v2", sessionManager.token.first())
    }

    @Test
    fun clearSession_removesTokenFromDataStoreAndCache() = runTest {
        val testFile = tmpFolder.newFile("test_session_3.preferences_pb")
        val (_, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("active_token")
        assertEquals("active_token", sessionManager.getCachedToken())

        sessionManager.clearSession()

        assertNull(sessionManager.getCachedToken())
        assertNull(sessionManager.token.first())
        assertFalse(sessionManager.isLoggedIn.first())
    }

    @Test
    fun clearSessionIfTokenMatches_withMatchingToken_clearsSessionAndReturnsTrue() = runTest {
        val testFile = tmpFolder.newFile("test_session_4.preferences_pb")
        val (_, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("active_token")

        val result = sessionManager.clearSessionIfTokenMatches("active_token")

        assertTrue(result)
        assertNull(sessionManager.getCachedToken())
        assertNull(sessionManager.token.first())
    }

    @Test
    fun clearSessionIfTokenMatches_withMismatchingToken_returnsFalseAndPreservesSession() = runTest {
        val testFile = tmpFolder.newFile("test_session_5.preferences_pb")
        val (_, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("current_token")

        val result = sessionManager.clearSessionIfTokenMatches("old_stale_token")

        assertFalse(result)
        assertEquals("current_token", sessionManager.getCachedToken())
        assertEquals("current_token", sessionManager.token.first())
    }

    @Test
    fun clearSessionIfTokenMatches_withBlankToken_returnsFalseWithoutModifyingSession() = runTest {
        val testFile = tmpFolder.newFile("test_session_6.preferences_pb")
        val (_, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("active_token")

        val result = sessionManager.clearSessionIfTokenMatches("   ")

        assertFalse(result)
        assertEquals("active_token", sessionManager.getCachedToken())
    }

    @Test
    fun clearSessionIfTokenMatches_staleTokenFromOldSession_doesNotClearNewerSession() = runTest {
        val testFile = tmpFolder.newFile("test_session_7.preferences_pb")
        val (_, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("old_session_token")
        sessionManager.saveToken("new_session_token")

        val result = sessionManager.clearSessionIfTokenMatches("old_session_token")

        assertFalse(result)
        assertEquals("new_session_token", sessionManager.getCachedToken())
        assertEquals("new_session_token", sessionManager.token.first())
    }

    @Test(expected = IOException::class)
    fun saveToken_whenDataStoreFails_propagatesExceptionAndPreservesOriginalCache() = runTest {
        val testFile = tmpFolder.newFile("test_session_8.preferences_pb")
        val baseDataStore = PreferenceDataStoreFactory.create(
            scope = this,
            produceFile = { testFile }
        )
        var shouldFail = false
        val failingDataStore = object : DataStore<Preferences> by baseDataStore {
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                if (shouldFail) {
                    throw IOException("Disk write error")
                }
                return baseDataStore.updateData(transform)
            }
        }

        val failingSessionManager = SessionManager(
            context = dummyContext,
            dataStore = failingDataStore
        )

        failingSessionManager.saveToken("initial_valid_token")
        assertEquals("initial_valid_token", failingSessionManager.getCachedToken())

        shouldFail = true
        try {
            failingSessionManager.saveToken("should_fail_token")
        } finally {
            assertEquals("initial_valid_token", failingSessionManager.getCachedToken())
        }
    }

    @Test(expected = IOException::class)
    fun clearSession_whenDataStoreFails_propagatesExceptionAndPreservesCache() = runTest {
        val testFile = tmpFolder.newFile("test_session_9.preferences_pb")
        val baseDataStore = PreferenceDataStoreFactory.create(
            scope = this,
            produceFile = { testFile }
        )
        var shouldFail = false
        val failingDataStore = object : DataStore<Preferences> by baseDataStore {
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                if (shouldFail) {
                    throw IOException("Disk remove error")
                }
                return baseDataStore.updateData(transform)
            }
        }

        val failingSessionManager = SessionManager(
            context = dummyContext,
            dataStore = failingDataStore
        )

        failingSessionManager.saveToken("initial_token")
        assertEquals("initial_token", failingSessionManager.getCachedToken())

        shouldFail = true
        try {
            failingSessionManager.clearSession()
        } finally {
            assertEquals("initial_token", failingSessionManager.getCachedToken())
        }
    }

    @Test
    fun clearSessionIfTokenMatches_whenDataStoreFails_propagatesExceptionAndPreservesCache() = runTest {
        val testFile = tmpFolder.newFile("test_session_10.preferences_pb")
        val baseDataStore = PreferenceDataStoreFactory.create(
            scope = this,
            produceFile = { testFile }
        )
        var shouldFail = false
        val failingDataStore = object : DataStore<Preferences> by baseDataStore {
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                if (shouldFail) {
                    throw IOException("Disk edit error")
                }
                return baseDataStore.updateData(transform)
            }
        }

        val failingSessionManager = SessionManager(
            context = dummyContext,
            dataStore = failingDataStore
        )

        failingSessionManager.saveToken("valid_token")
        assertEquals("valid_token", failingSessionManager.getCachedToken())

        shouldFail = true
        var exceptionThrown = false
        try {
            failingSessionManager.clearSessionIfTokenMatches("valid_token")
        } catch (_: IOException) {
            exceptionThrown = true
        }

        assertTrue(exceptionThrown)
        assertEquals("valid_token", failingSessionManager.getCachedToken())
    }

    @Test
    fun concurrentSaveAndClearOperations_executeSerialitativelyWithoutCorruption() = runTest {
        val testFile = tmpFolder.newFile("test_session_11.preferences_pb")
        val (dataStore, sessionManager) = createTestSessionManager(testFile, this)
        sessionManager.clearSession()

        sessionManager.saveToken("base_token")

        val jobs = listOf(
            async { sessionManager.saveToken("token_1") },
            async { sessionManager.clearSessionIfTokenMatches("token_1") },
            async { sessionManager.saveToken("token_2") }
        )

        jobs.awaitAll()

        val tokenKey = stringPreferencesKey("auth_token")
        val finalPersistedToken = dataStore.data.first()[tokenKey]
        val finalCacheToken = sessionManager.getCachedToken()

        assertEquals(finalPersistedToken, finalCacheToken)
    }
}
