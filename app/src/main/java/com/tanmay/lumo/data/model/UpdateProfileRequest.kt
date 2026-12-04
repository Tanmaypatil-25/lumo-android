package com.tanmay.lumo.data.model

data class UpdateProfileRequest(
    val fullName: String,
    val bio: String,
    val profilePic: String? = null
)
