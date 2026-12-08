package com.tanmay.lumo.data.repository

import com.tanmay.lumo.data.model.AuthResponse
import com.tanmay.lumo.data.model.CheckAuthResponse
import com.tanmay.lumo.data.model.UpdateProfileRequest
import com.tanmay.lumo.data.model.UpdateProfileResponse
import com.tanmay.lumo.data.model.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryTest {

    private lateinit var fakeApiService: FakeApiService
    private lateinit var authRepository: AuthRepository

    @Before
    fun setup() {
        fakeApiService = FakeApiService()
        authRepository = AuthRepository(fakeApiService)
    }

    @Test
    fun checkAuth_returnsSuccessfulResponse() {
        runTest {
            val user = User(_id = "u1", fullName = "Alice", email = "alice@example.com")
            fakeApiService.checkAuthResponse = Response.success(CheckAuthResponse(success = true, user = user))

            val response = authRepository.checkAuth()

            assertTrue(response.isSuccessful)
            assertEquals(user, response.body()?.user)
        }
    }

    @Test
    fun checkAuth_returnsErrorResponse() {
        runTest {
            fakeApiService.checkAuthResponse = Response.error(401, "Unauthorized".toResponseBody())

            val response = authRepository.checkAuth()

            assertFalse(response.isSuccessful)
            assertEquals(401, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun checkAuth_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("Connection reset")

            authRepository.checkAuth()
        }
    }

    @Test
    fun login_forwardsRequestPayloadAndReturnsSuccessfulResponse() {
        runTest {
            val user = User(_id = "u2", fullName = "Bob", email = "bob@example.com")
            fakeApiService.loginResponse = Response.success(AuthResponse(success = true, userData = user, token = "token123", message = "Login successful"))

            val response = authRepository.login("bob@example.com", "password123")

            assertTrue(response.isSuccessful)
            assertEquals("bob@example.com", fakeApiService.lastLoginRequest?.email)
            assertEquals("password123", fakeApiService.lastLoginRequest?.password)
            assertEquals("token123", response.body()?.token)
        }
    }

    @Test
    fun login_returnsErrorResponseOnFailure() {
        runTest {
            fakeApiService.loginResponse = Response.error(400, "Invalid credentials".toResponseBody())

            val response = authRepository.login("bad@example.com", "wrong")

            assertFalse(response.isSuccessful)
            assertEquals(400, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun login_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            authRepository.login("bob@example.com", "pass")
        }
    }

    @Test
    fun signup_forwardsRequestPayloadAndReturnsSuccessfulResponse() {
        runTest {
            val user = User(_id = "u3", fullName = "Charlie", email = "charlie@example.com", bio = "Developer")
            fakeApiService.signupResponse = Response.success(AuthResponse(success = true, userData = user, token = "token456", message = "Signup successful"))

            val response = authRepository.signup("Charlie", "charlie@example.com", "pass1234", "Developer")

            assertTrue(response.isSuccessful)
            assertEquals("Charlie", fakeApiService.lastSignupRequest?.fullName)
            assertEquals("charlie@example.com", fakeApiService.lastSignupRequest?.email)
            assertEquals("pass1234", fakeApiService.lastSignupRequest?.password)
            assertEquals("Developer", fakeApiService.lastSignupRequest?.bio)
        }
    }

    @Test
    fun signup_returnsErrorResponseOnFailure() {
        runTest {
            fakeApiService.signupResponse = Response.error(409, "User already exists".toResponseBody())

            val response = authRepository.signup("Charlie", "charlie@example.com", "pass1234", "Developer")

            assertFalse(response.isSuccessful)
            assertEquals(409, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun signup_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            authRepository.signup("Charlie", "charlie@example.com", "pass1234", "Developer")
        }
    }

    @Test
    fun updateProfile_withRequestObject_forwardsPayloadAndReturnsSuccess() {
        runTest {
            val request = UpdateProfileRequest(fullName = "Updated Name", bio = "New Bio", profilePic = "http://pic.jpg")
            val user = User(_id = "u1", fullName = "Updated Name", bio = "New Bio")
            fakeApiService.updateProfileResponse = Response.success(UpdateProfileResponse(success = true, user = user))

            val response = authRepository.updateProfile(request)

            assertTrue(response.isSuccessful)
            assertEquals(request, fakeApiService.lastUpdateProfileRequest)
        }
    }

    @Test
    fun updateProfile_withParameters_forwardsPayloadAndReturnsSuccess() {
        runTest {
            val user = User(_id = "u1", fullName = "Jane", bio = "Designer", profilePic = "http://pic2.jpg")
            fakeApiService.updateProfileResponse = Response.success(UpdateProfileResponse(success = true, user = user))

            val response = authRepository.updateProfile("Jane", "Designer", "http://pic2.jpg")

            assertTrue(response.isSuccessful)
            assertEquals("Jane", fakeApiService.lastUpdateProfileRequest?.fullName)
            assertEquals("Designer", fakeApiService.lastUpdateProfileRequest?.bio)
            assertEquals("http://pic2.jpg", fakeApiService.lastUpdateProfileRequest?.profilePic)
        }
    }

    @Test
    fun updateProfile_returnsErrorResponse() {
        runTest {
            fakeApiService.updateProfileResponse = Response.error(500, "Server error".toResponseBody())

            val response = authRepository.updateProfile("Jane", "Designer")

            assertFalse(response.isSuccessful)
            assertEquals(500, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun updateProfile_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            authRepository.updateProfile("Jane", "Designer")
        }
    }
}
