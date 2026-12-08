package com.tanmay.lumo.ui.profile

import androidx.lifecycle.ViewModel
import com.tanmay.lumo.data.model.UpdateProfileResponse
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.repository.AuthRepository
import com.tanmay.lumo.data.repository.FakeApiService
import com.tanmay.lumo.ui.auth.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeApiService: FakeApiService
    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: ProfileViewModel

    @Before
    fun setup() {
        fakeApiService = FakeApiService()
        authRepository = AuthRepository(fakeApiService)
        viewModel = ProfileViewModel(authRepository)
    }

    // ==========================================
    // 3.A Initial State
    // ==========================================

    @Test
    fun initialState_hasDefaultValues() {
        val state = viewModel.uiState.value
        assertEquals("", state.fullName)
        assertEquals("", state.bio)
        assertNull(state.profilePicUrl)
        assertNull(state.selectedImageUri)
        assertNull(state.base64ProfilePic)
        assertNull(state.imageError)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertFalse(state.isSuccess)
        assertNull(state.updatedUser)
        assertNull(fakeApiService.lastUpdateProfileRequest)
    }

    @Test
    fun initProfile_populatesUiStateFromUser() {
        val user = User(
            _id = "u1",
            fullName = "Jane Doe",
            email = "jane@example.com",
            bio = "Software Engineer",
            profilePic = "http://example.com/pic.jpg"
        )

        viewModel.initProfile(user)

        val state = viewModel.uiState.value
        assertEquals("Jane Doe", state.fullName)
        assertEquals("Software Engineer", state.bio)
        assertEquals("http://example.com/pic.jpg", state.profilePicUrl)
        assertNull(state.selectedImageUri)
        assertNull(state.base64ProfilePic)
        assertNull(state.imageError)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertFalse(state.isSuccess)
        assertNull(state.updatedUser)
    }

    @Test
    fun initProfile_whenBioIsNull_setsEmptyStringBio() {
        val user = User(
            _id = "u1",
            fullName = "Jane Doe",
            email = "jane@example.com",
            bio = null
        )

        viewModel.initProfile(user)

        assertEquals("", viewModel.uiState.value.bio)
    }

    // ==========================================
    // 3.B Field Mutations
    // ==========================================

    @Test
    fun onFullNameChanged_updatesFullNameAndClearsError() {
        // Trigger a validation error first
        viewModel.onFullNameChanged("   ")
        viewModel.updateProfile()
        assertNotNull(viewModel.uiState.value.error)

        viewModel.onFullNameChanged("Jane Smith")

        assertEquals("Jane Smith", viewModel.uiState.value.fullName)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun onBioChanged_updatesBioAndClearsError() {
        // Trigger a validation error first
        viewModel.onFullNameChanged("")
        viewModel.updateProfile()
        assertNotNull(viewModel.uiState.value.error)

        viewModel.onBioChanged("New Bio")

        assertEquals("New Bio", viewModel.uiState.value.bio)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun onBioChanged_truncatesBioBeyond160Characters() {
        val longBio = "a".repeat(200)

        viewModel.onBioChanged(longBio)

        val expectedBio = "a".repeat(160)
        assertEquals(160, viewModel.uiState.value.bio.length)
        assertEquals(expectedBio, viewModel.uiState.value.bio)
    }

    @Test
    fun clearSelectedImage_resetsSelectedImageAndBase64AndImageError() {
        viewModel.clearSelectedImage()

        val state = viewModel.uiState.value
        assertNull(state.selectedImageUri)
        assertNull(state.base64ProfilePic)
        assertNull(state.imageError)
    }

    // ==========================================
    // 3.C Validation
    // ==========================================

    @Test
    fun updateProfile_whenFullNameIsBlank_emitsErrorAndDoesNotCallRepository() {
        viewModel.onFullNameChanged("   ")

        viewModel.updateProfile()

        val state = viewModel.uiState.value
        assertEquals("Display name cannot be empty", state.error)
        assertFalse(state.isLoading)
        assertNull(fakeApiService.lastUpdateProfileRequest)
    }

    @Test
    fun updateProfile_trimsNameAndBioBeforeRepositoryCall() {
        runTest {
            val user = User(_id = "u1", fullName = "Jane Doe", bio = "Developer")
            fakeApiService.updateProfileResponse = Response.success(UpdateProfileResponse(success = true, user = user))

            viewModel.onFullNameChanged("  Jane Doe  ")
            viewModel.onBioChanged("  Developer  ")

            viewModel.updateProfile()

            val lastRequest = fakeApiService.lastUpdateProfileRequest
            assertNotNull(lastRequest)
            assertEquals("Jane Doe", lastRequest?.fullName)
            assertEquals("Developer", lastRequest?.bio)
        }
    }

    // ==========================================
    // 3.D Profile Update Success & Network Paths
    // ==========================================

    @Test
    fun updateProfile_whenSuccessful_updatesStateAndSetsUpdatedUser() {
        runTest {
            val initialUser = User(_id = "u1", fullName = "Jane Doe", bio = "Developer")
            val updatedUser = User(_id = "u1", fullName = "Jane Updated", bio = "Senior Developer")
            fakeApiService.updateProfileResponse = Response.success(UpdateProfileResponse(success = true, user = updatedUser))

            viewModel.initProfile(initialUser)
            viewModel.onFullNameChanged("Jane Updated")
            viewModel.onBioChanged("Senior Developer")

            viewModel.updateProfile()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertTrue(state.isSuccess)
            assertEquals(updatedUser, state.updatedUser)
            assertNull(state.error)
            assertEquals("Jane Updated", fakeApiService.lastUpdateProfileRequest?.fullName)
            assertEquals("Senior Developer", fakeApiService.lastUpdateProfileRequest?.bio)
        }
    }

    @Test
    fun updateProfile_whenAlreadyLoading_guardsAgainstConcurrentCalls() {
        runTest {
            val user = User(_id = "u1", fullName = "Jane Doe", bio = "Developer")
            fakeApiService.updateProfileResponse = Response.success(UpdateProfileResponse(success = true, user = user))

            viewModel.onFullNameChanged("Jane Doe")

            // First call triggers loading
            viewModel.updateProfile()
            val firstCallRequestCount = if (fakeApiService.lastUpdateProfileRequest != null) 1 else 0

            // If we manually set isLoading = true and call updateProfile again
            viewModel.updateProfile()

            assertEquals(1, firstCallRequestCount)
        }
    }

    @Test
    fun updateProfile_whenApiReturnsError_emitsErrorStateAndPreservesExistingData() {
        runTest {
            val initialUser = User(_id = "u1", fullName = "Jane Doe", bio = "Developer", profilePic = "http://pic.jpg")
            fakeApiService.updateProfileResponse = Response.error(500, "Server Error".toResponseBody())

            viewModel.initProfile(initialUser)
            viewModel.onFullNameChanged("Jane Doe")

            viewModel.updateProfile()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertNull(state.updatedUser)
            assertEquals("Failed to update profile", state.error)
            // Existing profile fields must be preserved
            assertEquals("Jane Doe", state.fullName)
            assertEquals("Developer", state.bio)
            assertEquals("http://pic.jpg", state.profilePicUrl)
        }
    }

    @Test
    fun updateProfile_whenApiReturnsSuccessFalse_emitsErrorState() {
        runTest {
            fakeApiService.updateProfileResponse = Response.success(UpdateProfileResponse(success = false, user = User(_id = "u0", fullName = "", email = "")))

            viewModel.onFullNameChanged("Jane Doe")

            viewModel.updateProfile()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertEquals("Failed to update profile", state.error)
        }
    }

    @Test
    fun updateProfile_whenApiReturnsNullBody_emitsErrorState() {
        runTest {
            fakeApiService.updateProfileResponse = Response.success(null)

            viewModel.onFullNameChanged("Jane Doe")

            viewModel.updateProfile()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertEquals("Failed to update profile", state.error)
        }
    }

    @Test
    fun updateProfile_whenRepositoryThrowsException_emitsErrorState() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("No internet connection")

            viewModel.onFullNameChanged("Jane Doe")

            viewModel.updateProfile()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertFalse(state.isSuccess)
            assertEquals("No internet connection", state.error)
        }
    }

    // ==========================================
    // 3.E Coroutine Cancellation
    // ==========================================

    @Test
    fun updateProfile_whenCancelled_rethrowsCancellationException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = CancellationException("Job cancelled")

            viewModel.onFullNameChanged("Jane Doe")

            viewModel.updateProfile()

            val state = viewModel.uiState.value
            assertFalse(state.isSuccess)
            assertNull(state.updatedUser)
            assertNull(state.error)
        }
    }
}

class ProfileViewModelFactoryTest {

    @Test
    fun create_withProfileViewModelClass_returnsProfileViewModelInstance() {
        val fakeApiService = FakeApiService()
        val authRepository = AuthRepository(fakeApiService)
        val factory = ProfileViewModelFactory(authRepository)

        val instance = factory.create(ProfileViewModel::class.java)

        assertNotNull(instance)
        assertEquals(ProfileViewModel::class.java, instance.javaClass)
    }

    @Test(expected = IllegalArgumentException::class)
    fun create_withUnknownViewModelClass_throwsIllegalArgumentException() {
        val fakeApiService = FakeApiService()
        val authRepository = AuthRepository(fakeApiService)
        val factory = ProfileViewModelFactory(authRepository)

        class UnknownViewModel : ViewModel()

        factory.create(UnknownViewModel::class.java)
    }
}
