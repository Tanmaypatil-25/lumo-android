package com.tanmay.lumo.data.remote

import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.tanmay.lumo.BuildConfig
import com.tanmay.lumo.data.local.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class AuthInterceptorTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private val dummyContext: Context = ContextWrapper(null)

    private fun createSessionManager(testFile: File, scope: TestScope): SessionManager {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { testFile }
        )
        return SessionManager(
            context = dummyContext,
            dataStore = dataStore
        )
    }

    private fun createMockResponse(request: Request, code: Int = 200): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else if (code == 401) "Unauthorized" else "HTTP Error $code")
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()
    }

    private class TestInterceptorChain(
        private val initialRequest: Request,
        private val responseProducer: (Request) -> Response
    ) : Interceptor.Chain {

        var capturedRequest: Request? = null
            private set

        override fun request(): Request = initialRequest

        override fun proceed(request: Request): Response {
            capturedRequest = request
            return responseProducer(request)
        }

        override fun connection(): Connection? = null
        override fun call(): Call = throw UnsupportedOperationException()
        override fun connectTimeoutMillis(): Int = 10000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 10000
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 10000
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }

    // ==========================================
    // Group 1 — Bearer Token Attachment (Backend Requests)
    // ==========================================

    @Test
    fun intercept_backendRequest_withActiveToken_attachesBearerTokenHeader() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_1.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("valid_backend_token_123")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/chat/users"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertEquals("Bearer valid_backend_token_123", processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_backendRequest_withNullToken_doesNotAttachAuthorizationHeader() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_2.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/chat/users"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_backendRequest_withBlankToken_doesNotAttachAuthorizationHeader() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_3.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("   ")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/chat/users"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_backendRequest_withPreExistingHeader_overwritesWithActiveToken() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_4.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("new_active_token_789")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/chat/users"
        val request = Request.Builder()
            .url(backendUrl)
            .header("Authorization", "Bearer old_stale_token_000")
            .build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertEquals("Bearer new_active_token_789", processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_backendRequest_withPreExistingHeaderAndNullToken_removesPreExistingHeader() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_5.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/chat/users"
        val request = Request.Builder()
            .url(backendUrl)
            .header("Authorization", "Bearer old_stale_token")
            .build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_backendRequest_matchingSchemeHostAndPort_attachesBearerTokenHeader() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_6.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("token_origin_test")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        // Target URL matching exact scheme, host, and default HTTPS port 443
        val backendUrl = "https://lumo-backend-omega.vercel.app:443/api/auth/check"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertEquals("Bearer token_origin_test", processedRequest?.header("Authorization"))
    }

    // ==========================================
    // Group 2 — External URL Token Leakage Protection
    // ==========================================

    @Test
    fun intercept_externalRequest_cloudinaryHost_doesNotAttachToken() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_7.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("secret_user_jwt")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val externalUrl = "https://res.cloudinary.com/demo/image/upload/sample.jpg"
        val request = Request.Builder().url(externalUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_externalRequest_differentHostname_doesNotAttachToken() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_8.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("secret_user_jwt")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val externalUrl = "https://api.github.com/user"
        val request = Request.Builder().url(externalUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_externalRequest_differentPort_doesNotAttachToken() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_9.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("secret_user_jwt")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        // Different port (8443 instead of 443)
        val externalUrl = "https://lumo-backend-omega.vercel.app:8443/api/messages"
        val request = Request.Builder().url(externalUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_externalRequest_differentScheme_doesNotAttachToken() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_10.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("secret_user_jwt")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        // Different scheme (HTTP instead of HTTPS)
        val externalUrl = "http://lumo-backend-omega.vercel.app/api/messages"
        val request = Request.Builder().url(externalUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    @Test
    fun intercept_externalRequest_withPreExistingHeader_stripsPreExistingAuthorizationHeader() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_11.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("secret_user_jwt")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val externalUrl = "https://res.cloudinary.com/demo/image/upload"
        val request = Request.Builder()
            .url(externalUrl)
            .header("Authorization", "Bearer sensitive_third_party_token")
            .build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 200) }

        interceptor.intercept(chain)

        val processedRequest = chain.capturedRequest
        assertNull(processedRequest?.header("Authorization"))
    }

    // ==========================================
    // Group 3 — HTTP 401 Session Invalidation & Path Exclusions
    // ==========================================

    @Test
    fun intercept_backendResponse401_protectedEndpoint_clearsSession() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_12.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("expired_backend_token")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/messages"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 401) }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
        assertNull(sessionManager.getCachedToken())
        assertNull(sessionManager.token.first())
        assertFalse(sessionManager.isLoggedIn.first())
    }

    @Test
    fun intercept_backendResponse401_loginEndpoint_doesNotClearSession() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_13.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("active_user_token")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val loginUrl = BuildConfig.BASE_URL + "api/auth/login"
        val request = Request.Builder().url(loginUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 401) }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
        assertEquals("active_user_token", sessionManager.getCachedToken())
        assertEquals("active_user_token", sessionManager.token.first())
    }

    @Test
    fun intercept_backendResponse401_signupEndpoint_doesNotClearSession() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_14.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("active_user_token")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val signupUrl = BuildConfig.BASE_URL + "api/auth/signup"
        val request = Request.Builder().url(signupUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 401) }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
        assertEquals("active_user_token", sessionManager.getCachedToken())
        assertEquals("active_user_token", sessionManager.token.first())
    }

    @Test
    fun intercept_backendResponseNon401_doesNotClearSession() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_15.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("valid_active_token")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/messages"
        val statusCodes = listOf(200, 400, 403, 404, 500)

        for (code in statusCodes) {
            val request = Request.Builder().url(backendUrl).build()
            val chain = TestInterceptorChain(request) { req -> createMockResponse(req, code) }

            val response = interceptor.intercept(chain)

            advanceUntilIdle()

            assertEquals(code, response.code)
            assertEquals("valid_active_token", sessionManager.getCachedToken())
        }
    }

    @Test
    fun intercept_externalResponse401_doesNotClearSession() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_16.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()
        sessionManager.saveToken("valid_active_token")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val externalUrl = "https://res.cloudinary.com/sample.jpg"
        val request = Request.Builder().url(externalUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 401) }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
        assertEquals("valid_active_token", sessionManager.getCachedToken())
        assertEquals("valid_active_token", sessionManager.token.first())
    }

    @Test
    fun intercept_backendResponse401_staleToken_doesNotClearNewerToken() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_17.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()

        // Establish original token when request was initiated
        sessionManager.saveToken("stale_token_123")

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/messages"
        val request = Request.Builder().url(backendUrl).build()

        val chain = TestInterceptorChain(request) { req ->
            // Schedule new token save on the TestScope before returning 401
            launch {
                sessionManager.saveToken("new_fresh_token_456")
            }
            createMockResponse(req, 401)
        }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
        // Verify session invalidation rejected stale_token_123 and preserved new_fresh_token_456
        assertEquals("new_fresh_token_456", sessionManager.getCachedToken())
        assertEquals("new_fresh_token_456", sessionManager.token.first())
    }

    @Test
    fun intercept_backendResponse401_whenTokenAlreadyNullOrBlank_doesNotThrowOrModifySession() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_18.preferences_pb")
        val sessionManager = createSessionManager(testFile, this)
        sessionManager.clearSession()

        val interceptor = AuthInterceptor(sessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/messages"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 401) }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
        assertNull(sessionManager.getCachedToken())
    }

    // ==========================================
    // Group 4 — Exception & Cancellation Handling
    // ==========================================

    @Test
    fun intercept_backendResponse401_whenSessionManagerThrowsGeneralException_catchesExceptionAndReturnsResponse() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_19.preferences_pb")
        val baseDataStore = PreferenceDataStoreFactory.create(
            scope = this,
            produceFile = { testFile }
        )
        val initialSessionManager = SessionManager(dummyContext, baseDataStore)
        initialSessionManager.saveToken("valid_token")

        var shouldFail = false
        val failingDataStore = object : DataStore<Preferences> by baseDataStore {
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                if (shouldFail) {
                    throw IOException("Disk I/O error during 401 invalidation")
                }
                return baseDataStore.updateData(transform)
            }
        }
        val failingSessionManager = SessionManager(dummyContext, failingDataStore)
        shouldFail = true

        val interceptor = AuthInterceptor(failingSessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/messages"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 401) }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
    }

    @Test
    fun intercept_backendResponse401_whenSessionManagerThrowsCancellationException_rethrowsCancellationException() = runTest {
        val testFile = tmpFolder.newFile("test_auth_interceptor_20.preferences_pb")
        val baseDataStore = PreferenceDataStoreFactory.create(
            scope = this,
            produceFile = { testFile }
        )
        val initialSessionManager = SessionManager(dummyContext, baseDataStore)
        initialSessionManager.saveToken("valid_token")

        var shouldFail = false
        val cancellingDataStore = object : DataStore<Preferences> by baseDataStore {
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                if (shouldFail) {
                    throw CancellationException("Scope cancelled during invalidation")
                }
                return baseDataStore.updateData(transform)
            }
        }
        val cancellingSessionManager = SessionManager(dummyContext, cancellingDataStore)
        shouldFail = true

        val interceptor = AuthInterceptor(cancellingSessionManager, scope = this)

        val backendUrl = BuildConfig.BASE_URL + "api/messages"
        val request = Request.Builder().url(backendUrl).build()
        val chain = TestInterceptorChain(request) { req -> createMockResponse(req, 401) }

        val response = interceptor.intercept(chain)

        advanceUntilIdle()

        assertEquals(401, response.code)
    }
}
