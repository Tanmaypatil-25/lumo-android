package com.tanmay.lumo.ui.profile

import android.net.Uri
import com.tanmay.lumo.data.model.User

data class ProfileUiState(
    val fullName: String = "",
    val bio: String = "",
    val profilePicUrl: String? = null,
    val selectedImageUri: Uri? = null,
    val base64ProfilePic: String? = null,
    val imageError: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val updatedUser: User? = null
)
