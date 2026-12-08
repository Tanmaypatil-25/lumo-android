package com.tanmay.lumo.data.repository

import com.tanmay.lumo.data.model.AuthResponse
import com.tanmay.lumo.data.model.CheckAuthResponse
import com.tanmay.lumo.data.model.EditMessageRequest
import com.tanmay.lumo.data.model.EditMessageResponse
import com.tanmay.lumo.data.model.LoginRequest
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.MessagesResponse
import com.tanmay.lumo.data.model.SearchMessagesResponse
import com.tanmay.lumo.data.model.SendMessageResponse
import com.tanmay.lumo.data.model.SidebarUsersResponse
import com.tanmay.lumo.data.model.SignupRequest
import com.tanmay.lumo.data.model.UpdateProfileRequest
import com.tanmay.lumo.data.model.UpdateProfileResponse
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.remote.ApiService
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import java.io.IOException

class FakeApiService : ApiService {

    var checkAuthResponse: Response<CheckAuthResponse> = Response.success(
        CheckAuthResponse(success = true, user = User(_id = "u1", fullName = "Test User", email = "test@example.com"))
    )
    var loginResponse: Response<AuthResponse> = Response.success(
        AuthResponse(success = true, userData = User(_id = "u1", fullName = "Test User", email = "test@example.com"), token = "jwt_token_123", message = "Login successful")
    )
    var signupResponse: Response<AuthResponse> = Response.success(
        AuthResponse(success = true, userData = User(_id = "u2", fullName = "New User", email = "new@example.com"), token = "jwt_token_456", message = "Signup successful")
    )
    var updateProfileResponse: Response<UpdateProfileResponse> = Response.success(
        UpdateProfileResponse(success = true, user = User(_id = "u1", fullName = "Updated User", email = "test@example.com"))
    )
    var getUsersResponse: Response<SidebarUsersResponse> = Response.success(
        SidebarUsersResponse(success = true, users = emptyList(), unseenMessages = emptyMap())
    )
    var getMessagesResponse: Response<MessagesResponse> = Response.success(
        MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null)
    )
    var searchMessagesResponse: Response<SearchMessagesResponse> = Response.success(
        SearchMessagesResponse(success = true, messages = emptyList())
    )
    var sendMessageResponse: Response<SendMessageResponse> = Response.success(
        SendMessageResponse(success = true, newMessage = Message(_id = "msg1", senderId = "u1", receiverId = "u2", text = "Hello", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z"))
    )
    var editMessageResponse: Response<EditMessageResponse> = Response.success(
        EditMessageResponse(success = true, updatedMessage = Message(_id = "msg1", senderId = "u1", receiverId = "u2", text = "Edited", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z"))
    )
    var deleteMessageResponse: Response<Unit> = Response.success(Unit)
    var markMessageAsSeenResponse: Response<Unit> = Response.success(Unit)
    var serverStatusResponse: Response<String> = Response.success("OK")

    var shouldThrowNetworkException: Boolean = false
    var exceptionToThrow: Throwable = IOException("Network Error")

    var lastLoginRequest: LoginRequest? = null
    var lastSignupRequest: SignupRequest? = null
    var lastUpdateProfileRequest: UpdateProfileRequest? = null
    var lastGetMessagesUserId: String? = null
    var lastGetMessagesLimit: Int? = null
    var lastGetMessagesBefore: String? = null
    var lastSearchMessagesUserId: String? = null
    var lastSearchMessagesQuery: String? = null
    var lastSendMessageUserId: String? = null
    var lastSendMessageTextBody: RequestBody? = null
    var lastSendMessageImagePart: MultipartBody.Part? = null
    var lastEditMessageId: String? = null
    var lastEditMessageRequest: EditMessageRequest? = null
    var lastDeleteMessageId: String? = null
    var lastMarkMessageAsSeenId: String? = null

    override suspend fun getServerStatus(): Response<String> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        return serverStatusResponse
    }

    override suspend fun login(request: LoginRequest): Response<AuthResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastLoginRequest = request
        return loginResponse
    }

    override suspend fun checkAuth(): Response<CheckAuthResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        return checkAuthResponse
    }

    override suspend fun getUsers(): Response<SidebarUsersResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        return getUsersResponse
    }

    override suspend fun getMessages(userId: String, limit: Int, before: String?): Response<MessagesResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastGetMessagesUserId = userId
        lastGetMessagesLimit = limit
        lastGetMessagesBefore = before
        return getMessagesResponse
    }

    override suspend fun searchMessages(userId: String, query: String): Response<SearchMessagesResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastSearchMessagesUserId = userId
        lastSearchMessagesQuery = query
        return searchMessagesResponse
    }

    override suspend fun signup(request: SignupRequest): Response<AuthResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastSignupRequest = request
        return signupResponse
    }

    override suspend fun updateProfile(request: UpdateProfileRequest): Response<UpdateProfileResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastUpdateProfileRequest = request
        return updateProfileResponse
    }

    override suspend fun markMessageAsSeen(messageId: String): Response<Unit> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastMarkMessageAsSeenId = messageId
        return markMessageAsSeenResponse
    }

    override suspend fun editMessage(messageId: String, request: EditMessageRequest): Response<EditMessageResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastEditMessageId = messageId
        lastEditMessageRequest = request
        return editMessageResponse
    }

    override suspend fun sendMessage(userId: String, text: RequestBody, image: MultipartBody.Part?): Response<SendMessageResponse> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastSendMessageUserId = userId
        lastSendMessageTextBody = text
        lastSendMessageImagePart = image
        return sendMessageResponse
    }

    override suspend fun deleteMessage(messageId: String): Response<Unit> {
        if (shouldThrowNetworkException) throw exceptionToThrow
        lastDeleteMessageId = messageId
        return deleteMessageResponse
    }
}
