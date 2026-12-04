package com.tanmay.lumo.data.repository

import com.tanmay.lumo.data.model.SidebarUsersResponse
import com.tanmay.lumo.data.remote.ApiService
import retrofit2.Response
import com.tanmay.lumo.data.model.MessagesResponse
import com.tanmay.lumo.data.model.SendMessageResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MultipartBody
import com.tanmay.lumo.data.model.EditMessageRequest
import com.tanmay.lumo.data.model.EditMessageResponse
import com.tanmay.lumo.data.model.SearchMessagesResponse

class ChatRepository(
    private val apiService: ApiService
) {

    suspend fun getUsers(): Response<SidebarUsersResponse> {
        return apiService.getUsers()
    }

    suspend fun getMessages(
        userId: String,
        limit: Int = 30,
        before: String? = null
    ): Response<MessagesResponse> {

        return apiService.getMessages(
            userId = userId,
            limit = limit,
            before = before
        )
    }

    suspend fun searchMessages(
        userId: String,
        query: String
    ): Response<SearchMessagesResponse> {

        return apiService.searchMessages(
            userId = userId,
            query = query
        )
    }

    suspend fun sendMessage(
        userId: String,
        text: String,
        image: MultipartBody.Part? = null
    ): Response<SendMessageResponse> {

        val textBody = text.toRequestBody(
            "text/plain".toMediaType()
        )

        return apiService.sendMessage(
            userId = userId,
            text = textBody,
            image = image
        )
    }

    suspend fun editMessage(
        messageId: String,
        text: String
    ): Response<EditMessageResponse> {

        return apiService.editMessage(
            messageId = messageId,
            request = EditMessageRequest(
                text = text
            )
        )
    }

    suspend fun deleteMessage(
        messageId: String
    ): Response<Unit> {
        return apiService.deleteMessage(messageId)
    }

    suspend fun markMessageAsSeen(
        messageId: String
    ): Response<Unit> {
        return apiService.markMessageAsSeen(messageId)
    }
}
