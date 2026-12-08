package com.tanmay.lumo.ui.auth

import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import com.tanmay.lumo.data.local.SessionManager
import com.tanmay.lumo.data.model.AuthResponse
import com.tanmay.lumo.data.model.CheckAuthResponse
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.repository.AuthRepository
import com.tanmay.lumo.data.repository.FakeApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.Response
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private val dummyContext: Context = ContextWrapper(null)

    private lateinit var fakeApiService: FakeApiService
    private lateinit var authRepository: AuthRepository

    @Before
    fun setup() {
        fakeApiService = FakeApiService()
        authRepository = AuthRepository(fakeApiService)
    }

    private suspend fun createAuthViewModel(
        testFile: File,
        scope: CoroutineScope
    ): Triple<DataStore<Preferences>, SessionManager, AuthViewModel> {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { testFile }
        )
        val sessionManager = SessionManager(
            context = dummyContext,
            dataStore = dataStore
        )
        sessionManager.clearSession()
        val viewModel = AuthViewModel(sessionManager, authRepository)
        return Triple(dataStore, sessionManager, viewModel)
    }

    // ==========================================
    // 3.A Initial State
    // ==========================================

    @Test
    fun initialState_hasNullCurrentUserAndIdleUiState() {
        val testFile = tmpFolder.newFile("test_auth_vm_init.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            assertNull(authViewModel.currentUser.value)
            assertEquals(AuthUiState.Idle, authViewModel.uiState.value)
            assertNull(sessionManager.getCachedToken())
            assertNull(sessionManager.token.first())
        }
    }

    @Test
    fun updateCurrentUser_updatesCurrentUserStateFlow() {
        val testFile = tmpFolder.newFile("test_auth_vm_update_user.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, _, authViewModel) = createAuthViewModel(testFile, this)
            val user = User(_id = "u1", fullName = "Alice", email = "alice@example.com")
            authViewModel.updateCurrentUser(user)

            assertEquals(user, authViewModel.currentUser.value)
        }
    }

    @Test
    fun resetUiState_resetsUiStateToIdle() {
        val testFile = tmpFolder.newFile("test_auth_vm_reset_ui.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, _, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.loginResponse = Response.error(400, "Bad Request".toResponseBody())
            authViewModel.login("bad@example.com", "wrong")
            assertTrue(authViewModel.uiState.value is AuthUiState.Error)

            authViewModel.resetUiState()
            assertEquals(AuthUiState.Idle, authViewModel.uiState.value)
        }
    }

    // ==========================================
    // 3.B Login
    // ==========================================

    @Test
    fun login_whenSuccessful_savesTokenUpdatesUserAndEmitsSuccessState() {
        val testFile = tmpFolder.newFile("test_auth_vm_login_success.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            val user = User(_id = "u20", fullName = "Logged User", email = "login@example.com")
            val authResponse = AuthResponse(success = true, userData = user, token = "new_login_token", message = "OK")
            fakeApiService.loginResponse = Response.success(authResponse)

            authViewModel.login("login@example.com", "password123")

            assertEquals(user, authViewModel.currentUser.value)
            assertEquals("new_login_token", sessionManager.getCachedToken())
            assertEquals("new_login_token", sessionManager.token.first())
            assertEquals(AuthUiState.Success(authResponse), authViewModel.uiState.value)
            assertEquals("login@example.com", fakeApiService.lastLoginRequest?.email)
            assertEquals("password123", fakeApiService.lastLoginRequest?.password)
        }
    }

    @Test
    fun login_whenApiReturnsError_emitsErrorStateAndDoesNotSaveToken() {
        val testFile = tmpFolder.newFile("test_auth_vm_login_fail.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.loginResponse = Response.error(400, "Bad Request".toResponseBody())

            authViewModel.login("login@example.com", "wrong_pass")

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
            assertTrue(authViewModel.uiState.value is AuthUiState.Error)
            val errorState = authViewModel.uiState.value as AuthUiState.Error
            assertEquals("Login failed", errorState.message)
            assertFalse(errorState.isLogoutError)
        }
    }

    @Test
    fun login_whenApiReturnsNullBody_emitsEmptyResponseError() {
        val testFile = tmpFolder.newFile("test_auth_vm_login_null_body.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.loginResponse = Response.success(null)

            authViewModel.login("login@example.com", "pass")

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
            assertTrue(authViewModel.uiState.value is AuthUiState.Error)
            assertEquals("Empty response from server", (authViewModel.uiState.value as AuthUiState.Error).message)
        }
    }

    @Test
    fun login_whenRepositoryThrowsException_emitsErrorState() {
        val testFile = tmpFolder.newFile("test_auth_vm_login_exception.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("Network connection timeout")

            authViewModel.login("login@example.com", "pass")

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
            assertTrue(authViewModel.uiState.value is AuthUiState.Error)
            assertEquals("Network connection timeout", (authViewModel.uiState.value as AuthUiState.Error).message)
        }
    }

    @Test
    fun login_whenDataStoreFails_emitsErrorStateAndDoesNotUpdateUser() {
        val testFile = tmpFolder.newFile("test_auth_vm_login_ds_fail.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val baseDataStore = PreferenceDataStoreFactory.create(
                scope = this,
                produceFile = { testFile }
            )
            val user = User(_id = "u20", fullName = "Logged User", email = "login@example.com")
            val authResponse = AuthResponse(success = true, userData = user, token = "fail_token", message = "OK")
            fakeApiService.loginResponse = Response.success(authResponse)

            val failingDataStore = object : DataStore<Preferences> by baseDataStore {
                override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                    throw IOException("DataStore write failure")
                }
            }
            val failingSessionManager = SessionManager(dummyContext, failingDataStore)
            val failingViewModel = AuthViewModel(failingSessionManager, authRepository)

            failingViewModel.login("login@example.com", "password123")

            assertNull(failingViewModel.currentUser.value)
            assertTrue(failingViewModel.uiState.value is AuthUiState.Error)
            assertEquals("DataStore write failure", (failingViewModel.uiState.value as AuthUiState.Error).message)
        }
    }

    // ==========================================
    // 3.C Signup
    // ==========================================

    @Test
    fun signup_whenSuccessful_savesTokenUpdatesUserAndEmitsSuccessState() {
        val testFile = tmpFolder.newFile("test_auth_vm_signup_success.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            val user = User(_id = "u30", fullName = "Signed User", email = "signup@example.com", bio = "Hi")
            val authResponse = AuthResponse(success = true, userData = user, token = "new_signup_token", message = "OK")
            fakeApiService.signupResponse = Response.success(authResponse)

            authViewModel.signup("Signed User", "signup@example.com", "password123", "Hi")

            assertEquals(user, authViewModel.currentUser.value)
            assertEquals("new_signup_token", sessionManager.getCachedToken())
            assertEquals("new_signup_token", sessionManager.token.first())
            assertEquals(AuthUiState.Success(authResponse), authViewModel.uiState.value)
            assertEquals("Signed User", fakeApiService.lastSignupRequest?.fullName)
            assertEquals("signup@example.com", fakeApiService.lastSignupRequest?.email)
            assertEquals("password123", fakeApiService.lastSignupRequest?.password)
            assertEquals("Hi", fakeApiService.lastSignupRequest?.bio)
        }
    }

    @Test
    fun signup_whenApiReturnsError_emitsErrorStateAndDoesNotSaveToken() {
        val testFile = tmpFolder.newFile("test_auth_vm_signup_fail.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.signupResponse = Response.error(409, "User exists".toResponseBody())

            authViewModel.signup("Signed User", "signup@example.com", "password123", "Hi")

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
            assertTrue(authViewModel.uiState.value is AuthUiState.Error)
            assertEquals("Signup failed", (authViewModel.uiState.value as AuthUiState.Error).message)
        }
    }

    @Test
    fun signup_whenApiReturnsNullBody_emitsEmptyResponseError() {
        val testFile = tmpFolder.newFile("test_auth_vm_signup_null_body.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.signupResponse = Response.success(null)

            authViewModel.signup("Signed User", "signup@example.com", "password123", "Hi")

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
            assertTrue(authViewModel.uiState.value is AuthUiState.Error)
            assertEquals("Empty response from server", (authViewModel.uiState.value as AuthUiState.Error).message)
        }
    }

    @Test
    fun signup_whenRepositoryThrowsException_emitsErrorState() {
        val testFile = tmpFolder.newFile("test_auth_vm_signup_exception.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("Server error")

            authViewModel.signup("Signed User", "signup@example.com", "password123", "Hi")

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
            assertTrue(authViewModel.uiState.value is AuthUiState.Error)
            assertEquals("Server error", (authViewModel.uiState.value as AuthUiState.Error).message)
        }
    }

    @Test
    fun signup_whenDataStoreFails_emitsErrorStateAndDoesNotUpdateUser() {
        val testFile = tmpFolder.newFile("test_auth_vm_signup_ds_fail.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val baseDataStore = PreferenceDataStoreFactory.create(
                scope = this,
                produceFile = { testFile }
            )
            val user = User(_id = "u30", fullName = "Signed User", email = "signup@example.com", bio = "Hi")
            val authResponse = AuthResponse(success = true, userData = user, token = "signup_fail_token", message = "OK")
            fakeApiService.signupResponse = Response.success(authResponse)

            val failingDataStore = object : DataStore<Preferences> by baseDataStore {
                override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                    throw IOException("Disk storage failure")
                }
            }
            val failingSessionManager = SessionManager(dummyContext, failingDataStore)
            val failingViewModel = AuthViewModel(failingSessionManager, authRepository)

            failingViewModel.signup("Signed User", "signup@example.com", "password123", "Hi")

            assertNull(failingViewModel.currentUser.value)
            assertTrue(failingViewModel.uiState.value is AuthUiState.Error)
            assertEquals("Disk storage failure", (failingViewModel.uiState.value as AuthUiState.Error).message)
        }
    }

    // ==========================================
    // checkAuth
    // ==========================================

    @Test
    fun checkAuth_whenSuccessful_updatesCurrentUser() {
        val testFile = tmpFolder.newFile("test_auth_vm_check_auth_success.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, _, authViewModel) = createAuthViewModel(testFile, this)
            val user = User(_id = "u10", fullName = "Valid User", email = "valid@example.com")
            fakeApiService.checkAuthResponse = Response.success(CheckAuthResponse(success = true, user = user))

            authViewModel.checkAuth()

            assertEquals(user, authViewModel.currentUser.value)
        }
    }

    @Test
    fun checkAuth_whenSuccessful_butSuccessFlagFalse_clearsSessionAndCurrentUser() {
        val testFile = tmpFolder.newFile("test_auth_vm_check_auth_success_false.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            sessionManager.saveToken("valid_token")
            authViewModel.updateCurrentUser(User(_id = "u10", fullName = "Old User", email = "old@example.com"))

            fakeApiService.checkAuthResponse = Response.success(CheckAuthResponse(success = false, user = User(_id = "u0", fullName = "", email = "")))

            authViewModel.checkAuth()

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
        }
    }

    @Test
    fun checkAuth_whenResponseNullBody_clearsSessionAndCurrentUser() {
        val testFile = tmpFolder.newFile("test_auth_vm_check_auth_null_body.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            sessionManager.saveToken("valid_token")
            authViewModel.updateCurrentUser(User(_id = "u10", fullName = "Old User", email = "old@example.com"))

            fakeApiService.checkAuthResponse = Response.success(null)

            authViewModel.checkAuth()

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
        }
    }

    @Test
    fun checkAuth_whenUnsuccessful_clearsSessionAndCurrentUser() {
        val testFile = tmpFolder.newFile("test_auth_vm_check_auth_fail.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            sessionManager.saveToken("valid_token")
            authViewModel.updateCurrentUser(User(_id = "u10", fullName = "Old", email = "old@example.com"))

            fakeApiService.checkAuthResponse = Response.error(401, "Unauthorized".toResponseBody())

            authViewModel.checkAuth()

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
        }
    }

    @Test
    fun checkAuth_whenNetworkFails_preservesCurrentUserAndSession() {
        val testFile = tmpFolder.newFile("test_auth_vm_check_auth_net_fail.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            val user = User(_id = "u10", fullName = "Offline User", email = "offline@example.com")
            sessionManager.saveToken("offline_token")
            authViewModel.updateCurrentUser(user)

            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("No route to host")

            authViewModel.checkAuth()

            assertEquals(user, authViewModel.currentUser.value)
            assertEquals("offline_token", sessionManager.getCachedToken())
        }
    }

    // ==========================================
    // 3.D Logout
    // ==========================================

    @Test
    fun logout_whenSuccessful_clearsSessionUserAndResetsUiStateToIdle() {
        val testFile = tmpFolder.newFile("test_auth_vm_logout_success.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            val user = User(_id = "u1", fullName = "Alice", email = "alice@example.com")
            sessionManager.saveToken("active_session_token")
            authViewModel.updateCurrentUser(user)

            authViewModel.logout()

            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
            assertEquals(AuthUiState.Idle, authViewModel.uiState.value)
        }
    }

    @Test
    fun logout_whenDataStoreFails_preservesUserAndEmitsLogoutError() {
        val testFile = tmpFolder.newFile("test_auth_vm_logout_ds_fail.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val baseDataStore = PreferenceDataStoreFactory.create(
                scope = this,
                produceFile = { testFile }
            )
            val user = User(_id = "u1", fullName = "Alice", email = "alice@example.com")

            val failingDataStore = object : DataStore<Preferences> by baseDataStore {
                override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                    throw IOException("DataStore delete failure")
                }
            }
            val failingSessionManager = SessionManager(dummyContext, failingDataStore)
            val failingViewModel = AuthViewModel(failingSessionManager, authRepository)
            failingViewModel.updateCurrentUser(user)

            failingViewModel.logout()

            assertEquals(user, failingViewModel.currentUser.value)
            assertTrue(failingViewModel.uiState.value is AuthUiState.Error)
            val error = failingViewModel.uiState.value as AuthUiState.Error
            assertTrue(error.isLogoutError)
            assertEquals("DataStore delete failure", error.message)
        }
    }

    @Test
    fun logout_isLogoutErrorProperty_distinguishesLogoutErrorFromOtherErrors() {
        val testFile = tmpFolder.newFile("test_auth_vm_logout_is_logout_error.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val baseDataStore = PreferenceDataStoreFactory.create(
                scope = this,
                produceFile = { testFile }
            )
            val failingDataStore = object : DataStore<Preferences> by baseDataStore {
                override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                    throw IOException("Disk error")
                }
            }
            val failingSessionManager = SessionManager(dummyContext, failingDataStore)
            val viewModel = AuthViewModel(failingSessionManager, authRepository)

            // Test normal login error (isLogoutError should be false)
            fakeApiService.loginResponse = Response.error(400, "Bad Request".toResponseBody())
            viewModel.login("a@b.com", "pass")
            val loginError = viewModel.uiState.value as AuthUiState.Error
            assertFalse(loginError.isLogoutError)

            // Test logout error (isLogoutError should be true)
            viewModel.logout()
            val logoutError = viewModel.uiState.value as AuthUiState.Error
            assertTrue(logoutError.isLogoutError)
        }
    }

    // ==========================================
    // 3.E Coroutine Cancellation
    // ==========================================

    @Test
    fun logout_whenCancelled_rethrowsCancellationException() {
        val testFile = tmpFolder.newFile("test_auth_vm_logout_cancel.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val baseDataStore = PreferenceDataStoreFactory.create(
                scope = this,
                produceFile = { testFile }
            )
            val user = User(_id = "u1", fullName = "Alice", email = "alice@example.com")
            val cancellingDataStore = object : DataStore<Preferences> by baseDataStore {
                override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                    throw CancellationException("Logout job cancelled")
                }
            }
            val cancellingSessionManager = SessionManager(dummyContext, cancellingDataStore)
            val cancellingViewModel = AuthViewModel(cancellingSessionManager, authRepository)
            cancellingViewModel.updateCurrentUser(user)

            cancellingViewModel.logout()

            assertEquals(user, cancellingViewModel.currentUser.value)
            assertFalse(cancellingViewModel.uiState.value is AuthUiState.Error)
        }
    }

    @Test
    fun login_whenCancelled_rethrowsCancellationException() {
        val testFile = tmpFolder.newFile("test_auth_vm_login_cancel.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = CancellationException("Login request cancelled")

            authViewModel.login("test@example.com", "pass")

            assertFalse(authViewModel.uiState.value is AuthUiState.Error)
            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
        }
    }

    @Test
    fun signup_whenCancelled_rethrowsCancellationException() {
        val testFile = tmpFolder.newFile("test_auth_vm_signup_cancel.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, sessionManager, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = CancellationException("Signup request cancelled")

            authViewModel.signup("User", "test@example.com", "pass", "bio")

            assertFalse(authViewModel.uiState.value is AuthUiState.Error)
            assertNull(authViewModel.currentUser.value)
            assertNull(sessionManager.getCachedToken())
        }
    }

    @Test
    fun checkAuth_whenCancelled_rethrowsCancellationException() {
        val testFile = tmpFolder.newFile("test_auth_vm_check_auth_cancel.preferences_pb")
        runTest(mainDispatcherRule.testDispatcher) {
            val (_, _, authViewModel) = createAuthViewModel(testFile, this)
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = CancellationException("CheckAuth request cancelled")

            authViewModel.checkAuth()

            assertNull(authViewModel.currentUser.value)
        }
    }
}

class AuthViewModelFactoryTest {

    @Test
    fun create_withAuthViewModelClass_returnsAuthViewModelInstance() {
        val dummyContext: Context = ContextWrapper(null)
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { File.createTempFile("test_factory", ".preferences_pb") }
        )
        val sessionManager = SessionManager(dummyContext, dataStore)
        val fakeApiService = FakeApiService()
        val authRepository = AuthRepository(fakeApiService)
        val factory = AuthViewModelFactory(sessionManager, authRepository)

        val viewModel = factory.create(AuthViewModel::class.java)

        assertNotNull(viewModel)
        assertEquals(AuthViewModel::class.java, viewModel.javaClass)
    }

    @Test(expected = IllegalArgumentException::class)
    fun create_withUnknownViewModelClass_throwsIllegalArgumentException() {
        val dummyContext: Context = ContextWrapper(null)
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { File.createTempFile("test_factory2", ".preferences_pb") }
        )
        val sessionManager = SessionManager(dummyContext, dataStore)
        val fakeApiService = FakeApiService()
        val authRepository = AuthRepository(fakeApiService)
        val factory = AuthViewModelFactory(sessionManager, authRepository)

        class UnknownViewModel : ViewModel()

        factory.create(UnknownViewModel::class.java)
    }
}
