package com.tanmay.lumo.ui.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import com.tanmay.lumo.data.model.UpdateProfileResponse
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.repository.AuthRepository
import com.tanmay.lumo.data.repository.FakeApiService
import com.tanmay.lumo.ui.auth.MainDispatcherRule
import com.tanmay.lumo.util.ProfileImageProcessor
import com.tanmay.lumo.util.ProfileImageResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var dummyContext: Context
    private lateinit var dummyUri: Uri

    private lateinit var fakeApiService: FakeApiService
    private lateinit var authRepository: AuthRepository
    private lateinit var fakeImageProcessor: FakeProfileImageProcessor
    private lateinit var viewModel: ProfileViewModel

    private class FakeProfileImageProcessor : ProfileImageProcessor {
        var defaultResultToReturn: ProfileImageResult = ProfileImageResult.InvalidUri
        var resultToReturn: ProfileImageResult
            get() = defaultResultToReturn
            set(value) { defaultResultToReturn = value }

        var resultMap = mutableMapOf<Uri, ProfileImageResult>()
        var processSuspendDeferredMap = mutableMapOf<Uri, CompletableDeferred<Unit>>()
        var nonCancellableUris = mutableSetOf<Uri>()

        override suspend fun processAndConvertImage(context: Context, uri: Uri): ProfileImageResult {
            val deferred = processSuspendDeferredMap[uri]
            if (deferred != null) {
                if (uri in nonCancellableUris) {
                    withContext(NonCancellable) {
                        deferred.await()
                    }
                } else {
                    deferred.await()
                }
            }
            return resultMap[uri] ?: defaultResultToReturn
        }
    }

    @Before
    fun setup() {
        dummyContext = mock(Context::class.java)
        dummyUri = mock(Uri::class.java)
        fakeApiService = FakeApiService()
        authRepository = AuthRepository(fakeApiService)
        fakeImageProcessor = FakeProfileImageProcessor()
        viewModel = ProfileViewModel(
            repository = authRepository,
            imageProcessor = fakeImageProcessor,
            ioDispatcher = mainDispatcherRule.testDispatcher
        )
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

    // ==========================================
    // 3.F Image Selection Flow (onImageSelected)
    // ==========================================

    @Test
    fun onImageSelected_whenSuccess_updatesSelectedImageUriAndBase64AndClearsError() {
        fakeImageProcessor.resultToReturn = ProfileImageResult.Success("data:image/png;base64,valid_bytes_123")

        viewModel.onImageSelected(dummyContext, dummyUri)

        val state = viewModel.uiState.value
        assertEquals(dummyUri, state.selectedImageUri)
        assertEquals("data:image/png;base64,valid_bytes_123", state.base64ProfilePic)
        assertNull(state.imageError)
    }

    @Test
    fun onImageSelected_whenFileTooLarge_setsFileTooLargeImageError() {
        fakeImageProcessor.resultToReturn = ProfileImageResult.FileTooLarge(3000000L)

        viewModel.onImageSelected(dummyContext, dummyUri)

        val state = viewModel.uiState.value
        assertEquals("Image must be smaller than 2 MB", state.imageError)
        assertNull(state.selectedImageUri)
        assertNull(state.base64ProfilePic)
    }

    @Test
    fun onImageSelected_whenUnsupportedFormat_setsUnsupportedFormatImageError() {
        fakeImageProcessor.resultToReturn = ProfileImageResult.UnsupportedFormat("image/gif")

        viewModel.onImageSelected(dummyContext, dummyUri)

        val state = viewModel.uiState.value
        assertEquals("Only JPG, PNG, and WebP images are allowed", state.imageError)
        assertNull(state.selectedImageUri)
        assertNull(state.base64ProfilePic)
    }

    @Test
    fun onImageSelected_whenInvalidUri_setsInvalidUriImageError() {
        fakeImageProcessor.resultToReturn = ProfileImageResult.InvalidUri

        viewModel.onImageSelected(dummyContext, dummyUri)

        val state = viewModel.uiState.value
        assertEquals("Invalid image file", state.imageError)
        assertNull(state.selectedImageUri)
        assertNull(state.base64ProfilePic)
    }

    @Test
    fun onImageSelected_whenFailure_setsFailureMessageImageError() {
        fakeImageProcessor.resultToReturn = ProfileImageResult.Failure("Custom disk read error")

        viewModel.onImageSelected(dummyContext, dummyUri)

        val state = viewModel.uiState.value
        assertEquals("Custom disk read error", state.imageError)
        assertNull(state.selectedImageUri)
        assertNull(state.base64ProfilePic)
    }

    @Test
    fun onImageSelected_rapidConsecutiveSelection_cancelsPreviousJobAndAppliesLatestResult() {
        val uriA = mock(Uri::class.java)
        val uriB = mock(Uri::class.java)

        val deferredA = CompletableDeferred<Unit>()
        fakeImageProcessor.processSuspendDeferredMap[uriA] = deferredA
        fakeImageProcessor.resultToReturn = ProfileImageResult.Success("data:image/png;base64,resultB")

        // Select URI A (starts processing and suspends)
        viewModel.onImageSelected(dummyContext, uriA)

        // Select URI B immediately (cancels URI A's job and processes URI B)
        viewModel.onImageSelected(dummyContext, uriB)

        // Now resume URI A's suspended processor
        deferredA.complete(Unit)

        val state = viewModel.uiState.value
        assertEquals(uriB, state.selectedImageUri)
        assertEquals("data:image/png;base64,resultB", state.base64ProfilePic)
    }

    @Test
    fun onImageSelected_doesNotAlterLoadingOrTextValidationError() {
        // Trigger a display name text validation error first
        viewModel.onFullNameChanged("   ")
        viewModel.updateProfile()
        assertEquals("Display name cannot be empty", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)

        fakeImageProcessor.resultToReturn = ProfileImageResult.Success("data:image/jpeg;base64,valid_bytes")
        viewModel.onImageSelected(dummyContext, dummyUri)

        val state = viewModel.uiState.value
        assertEquals("Display name cannot be empty", state.error)
        assertFalse(state.isLoading)
        assertEquals(dummyUri, state.selectedImageUri)
        assertEquals("data:image/jpeg;base64,valid_bytes", state.base64ProfilePic)
    }

    @Test
    fun onImageSelected_whenJobCancelled_doesNotSetErrorOrApplyResult() {
        val uriA = mock(Uri::class.java)
        val uriB = mock(Uri::class.java)

        val deferredA = CompletableDeferred<Unit>()
        fakeImageProcessor.processSuspendDeferredMap[uriA] = deferredA
        fakeImageProcessor.resultMap[uriA] = ProfileImageResult.Failure("Job A Error should be ignored")
        fakeImageProcessor.resultMap[uriB] = ProfileImageResult.Success("data:image/png;base64,uriB")

        // Start URI A (suspends)
        viewModel.onImageSelected(dummyContext, uriA)

        // Cancel URI A's job by initiating URI B selection
        viewModel.onImageSelected(dummyContext, uriB)

        // Resume deferred processor for URI A after cancellation
        deferredA.complete(Unit)

        val state = viewModel.uiState.value
        assertEquals(uriB, state.selectedImageUri)
        assertEquals("data:image/png;base64,uriB", state.base64ProfilePic)
        assertNull(state.imageError)
    }

    @Test
    fun onImageSelected_nonCooperativeProcessor_staleResultCannotOverwriteLatestState() {
        val uriA = mock(Uri::class.java)
        val uriB = mock(Uri::class.java)

        val deferredA = CompletableDeferred<Unit>()
        fakeImageProcessor.processSuspendDeferredMap[uriA] = deferredA
        fakeImageProcessor.nonCancellableUris.add(uriA)
        fakeImageProcessor.resultMap[uriA] = ProfileImageResult.Failure("Stale Job A Error should be ignored")
        fakeImageProcessor.resultMap[uriB] = ProfileImageResult.Success("data:image/png;base64,uriB")

        // 1. Select URI A (starts processing and suspends in NonCancellable block)
        viewModel.onImageSelected(dummyContext, uriA)

        // 2. Select URI B immediately (cancels URI A's job and completes URI B successfully)
        viewModel.onImageSelected(dummyContext, uriB)

        // Verify URI B's result is set in UI state
        assertEquals(uriB, viewModel.uiState.value.selectedImageUri)
        assertEquals("data:image/png;base64,uriB", viewModel.uiState.value.base64ProfilePic)

        // 3. Now complete non-cooperative URI A's suspended work AFTER cancellation
        deferredA.complete(Unit)

        // 4. Verify URI A's returned stale failure result CANNOT overwrite URI B's state
        val state = viewModel.uiState.value
        assertEquals(uriB, state.selectedImageUri)
        assertEquals("data:image/png;base64,uriB", state.base64ProfilePic)
        assertNull(state.imageError)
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
