package com.tanmay.lumo.ui.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanmay.lumo.data.model.UpdateProfileRequest
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.repository.AuthRepository
import com.tanmay.lumo.util.ProfileImageProcessor
import com.tanmay.lumo.util.ProfileImageResult
import com.tanmay.lumo.util.ProfileImageUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileViewModel(
    private val repository: AuthRepository,
    private val imageProcessor: ProfileImageProcessor = ProfileImageProcessor { context, uri ->
        ProfileImageUtil.processAndConvertImage(context, uri)
    },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun initProfile(user: User) {
        _uiState.value = ProfileUiState(
            fullName = user.fullName,
            bio = user.bio.orEmpty(),
            profilePicUrl = user.profilePic,
            selectedImageUri = null,
            base64ProfilePic = null,
            imageError = null,
            isLoading = false,
            error = null,
            isSuccess = false,
            updatedUser = null
        )
    }

    fun onFullNameChanged(newName: String) {
        _uiState.value = _uiState.value.copy(
            fullName = newName,
            error = null
        )
    }

    fun onBioChanged(newBio: String) {
        val trimmedBio = if (newBio.length > 160) {
            newBio.substring(0, 160)
        } else {
            newBio
        }
        _uiState.value = _uiState.value.copy(
            bio = trimmedBio,
            error = null
        )
    }

    private var imageProcessingJob: Job? = null

    fun onImageSelected(context: Context, uri: Uri) {
        imageProcessingJob?.cancel()

        var currentJob: Job? = null
        currentJob = viewModelScope.launch(ioDispatcher) {
            val result = imageProcessor.processAndConvertImage(context, uri)
            if (!isActive) return@launch

            withContext(Dispatchers.Main) {
                if (!isActive) return@withContext
                when (result) {
                    is ProfileImageResult.Success -> {
                        _uiState.value = _uiState.value.copy(
                            selectedImageUri = uri,
                            base64ProfilePic = result.dataUri,
                            imageError = null
                        )
                    }
                    is ProfileImageResult.FileTooLarge -> {
                        _uiState.value = _uiState.value.copy(
                            imageError = "Image must be smaller than 2 MB"
                        )
                    }
                    is ProfileImageResult.UnsupportedFormat -> {
                        _uiState.value = _uiState.value.copy(
                            imageError = "Only JPG, PNG, and WebP images are allowed"
                        )
                    }
                    is ProfileImageResult.InvalidUri -> {
                        _uiState.value = _uiState.value.copy(
                            imageError = "Invalid image file"
                        )
                    }
                    is ProfileImageResult.Failure -> {
                        _uiState.value = _uiState.value.copy(
                            imageError = result.message
                        )
                    }
                }
            }
        }
        imageProcessingJob = currentJob
    }

    fun clearSelectedImage() {
        _uiState.value = _uiState.value.copy(
            selectedImageUri = null,
            base64ProfilePic = null,
            imageError = null
        )
    }

    fun updateProfile() {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        val cleanName = currentState.fullName.trim()
        val cleanBio = currentState.bio.trim()

        if (cleanName.isBlank()) {
            _uiState.value = currentState.copy(
                error = "Display name cannot be empty"
            )
            return
        }

        if (cleanBio.length > 160) {
            _uiState.value = currentState.copy(
                error = "Bio cannot exceed 160 characters"
            )
            return
        }

        _uiState.value = currentState.copy(
            isLoading = true,
            error = null
        )

        viewModelScope.launch {
            try {
                val request = UpdateProfileRequest(
                    fullName = cleanName,
                    bio = cleanBio,
                    profilePic = currentState.base64ProfilePic
                )

                val response = repository.updateProfile(request)

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSuccess = true,
                            updatedUser = body.user,
                            error = null
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "Failed to update profile"
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Failed to update profile"
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Something went wrong"
                )
            }
        }
    }
}
