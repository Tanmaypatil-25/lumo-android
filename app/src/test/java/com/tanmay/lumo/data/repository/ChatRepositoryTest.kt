package com.tanmay.lumo.data.repository

import com.tanmay.lumo.data.model.EditMessageResponse
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.MessagesResponse
import com.tanmay.lumo.data.model.SearchMessagesResponse
import com.tanmay.lumo.data.model.SendMessageResponse
import com.tanmay.lumo.data.model.SidebarUsersResponse
import com.tanmay.lumo.data.model.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ChatRepositoryTest {

    private lateinit var fakeApiService: FakeApiService
    private lateinit var chatRepository: ChatRepository

    @Before
    fun setup() {
        fakeApiService = FakeApiService()
        chatRepository = ChatRepository(fakeApiService)
    }

    @Test
    fun getUsers_returnsSuccessfulResponse() {
        runTest {
            val users = listOf(User(_id = "u1", fullName = "Alice"), User(_id = "u2", fullName = "Bob"))
            val unseen = mapOf("u1" to 2)
            fakeApiService.getUsersResponse = Response.success(SidebarUsersResponse(success = true, users = users, unseenMessages = unseen))

            val response = chatRepository.getUsers()

            assertTrue(response.isSuccessful)
            assertEquals(users, response.body()?.users)
            assertEquals(unseen, response.body()?.unseenMessages)
        }
    }

    @Test
    fun getUsers_returnsErrorResponse() {
        runTest {
            fakeApiService.getUsersResponse = Response.error(500, "Internal error".toResponseBody())

            val response = chatRepository.getUsers()

            assertFalse(response.isSuccessful)
            assertEquals(500, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun getUsers_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("Network error")

            chatRepository.getUsers()
        }
    }

    @Test
    fun getMessages_forwardsUserIdAndPaginationParameters() {
        runTest {
            val messages = listOf(Message(_id = "m1", senderId = "u1", receiverId = "u2", text = "Hi", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z"))
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = messages, hasMore = true, nextCursor = "m1_cursor"))

            val response = chatRepository.getMessages(userId = "target_u2", limit = 20, before = "cursor_123")

            assertTrue(response.isSuccessful)
            assertEquals("target_u2", fakeApiService.lastGetMessagesUserId)
            assertEquals(20, fakeApiService.lastGetMessagesLimit)
            assertEquals("cursor_123", fakeApiService.lastGetMessagesBefore)
            assertEquals(messages, response.body()?.messages)
            assertTrue(response.body()?.hasMore == true)
            assertEquals("m1_cursor", response.body()?.nextCursor)
        }
    }

    @Test
    fun getMessages_returnsErrorResponse() {
        runTest {
            fakeApiService.getMessagesResponse = Response.error(404, "User not found".toResponseBody())

            val response = chatRepository.getMessages("target_u2")

            assertFalse(response.isSuccessful)
            assertEquals(404, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun getMessages_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            chatRepository.getMessages("target_u2")
        }
    }

    @Test
    fun searchMessages_forwardsUserIdAndQuery() {
        runTest {
            val searchResults = listOf(Message(_id = "m2", senderId = "u1", receiverId = "u2", text = "Found match", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z"))
            fakeApiService.searchMessagesResponse = Response.success(SearchMessagesResponse(success = true, messages = searchResults))

            val response = chatRepository.searchMessages(userId = "u2", query = "match")

            assertTrue(response.isSuccessful)
            assertEquals("u2", fakeApiService.lastSearchMessagesUserId)
            assertEquals("match", fakeApiService.lastSearchMessagesQuery)
            assertEquals(searchResults, response.body()?.messages)
        }
    }

    @Test
    fun searchMessages_returnsErrorResponse() {
        runTest {
            fakeApiService.searchMessagesResponse = Response.error(400, "Invalid query".toResponseBody())

            val response = chatRepository.searchMessages("u2", "bad_query")

            assertFalse(response.isSuccessful)
            assertEquals(400, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun searchMessages_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            chatRepository.searchMessages("u2", "query")
        }
    }

    @Test
    fun sendMessage_forwardsUserIdTextBodyAndImagePart() {
        runTest {
            val sentMsg = Message(_id = "m3", senderId = "u1", receiverId = "u2", text = "Hello World", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.sendMessageResponse = Response.success(SendMessageResponse(success = true, newMessage = sentMsg))

            val dummyPart = MultipartBody.Part.createFormData("image", "photo.jpg", "dummy_bytes".toRequestBody("image/jpeg".toMediaType()))
            val response = chatRepository.sendMessage(userId = "u2", text = "Hello World", image = dummyPart)

            assertTrue(response.isSuccessful)
            assertEquals("u2", fakeApiService.lastSendMessageUserId)

            val textBuffer = Buffer()
            fakeApiService.lastSendMessageTextBody?.writeTo(textBuffer)
            assertEquals("Hello World", textBuffer.readUtf8())
            assertEquals(dummyPart, fakeApiService.lastSendMessageImagePart)
        }
    }

    @Test
    fun sendMessage_withoutImagePart_sendsNullImagePart() {
        runTest {
            val sentMsg = Message(_id = "m4", senderId = "u1", receiverId = "u2", text = "Text only", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.sendMessageResponse = Response.success(SendMessageResponse(success = true, newMessage = sentMsg))

            val response = chatRepository.sendMessage(userId = "u2", text = "Text only", image = null)

            assertTrue(response.isSuccessful)
            assertNull(fakeApiService.lastSendMessageImagePart)
        }
    }

    @Test
    fun sendMessage_returnsErrorResponse() {
        runTest {
            fakeApiService.sendMessageResponse = Response.error(413, "Payload too large".toResponseBody())

            val response = chatRepository.sendMessage("u2", "Hello")

            assertFalse(response.isSuccessful)
            assertEquals(413, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun sendMessage_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            chatRepository.sendMessage("u2", "Hello")
        }
    }

    @Test
    fun editMessage_forwardsMessageIdAndEditRequestPayload() {
        runTest {
            val editedMsg = Message(_id = "m5", senderId = "u1", receiverId = "u2", text = "New Text", edited = true, createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.editMessageResponse = Response.success(EditMessageResponse(success = true, updatedMessage = editedMsg))

            val response = chatRepository.editMessage(messageId = "m5", text = "New Text")

            assertTrue(response.isSuccessful)
            assertEquals("m5", fakeApiService.lastEditMessageId)
            assertEquals("New Text", fakeApiService.lastEditMessageRequest?.text)
        }
    }

    @Test
    fun editMessage_returnsErrorResponse() {
        runTest {
            fakeApiService.editMessageResponse = Response.error(403, "Not allowed".toResponseBody())

            val response = chatRepository.editMessage("m5", "New Text")

            assertFalse(response.isSuccessful)
            assertEquals(403, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun editMessage_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            chatRepository.editMessage("m5", "New Text")
        }
    }

    @Test
    fun deleteMessage_forwardsMessageId() {
        runTest {
            fakeApiService.deleteMessageResponse = Response.success(Unit)

            val response = chatRepository.deleteMessage(messageId = "m6")

            assertTrue(response.isSuccessful)
            assertEquals("m6", fakeApiService.lastDeleteMessageId)
        }
    }

    @Test
    fun deleteMessage_returnsErrorResponse() {
        runTest {
            fakeApiService.deleteMessageResponse = Response.error(404, "Not found".toResponseBody())

            val response = chatRepository.deleteMessage("m6")

            assertFalse(response.isSuccessful)
            assertEquals(404, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun deleteMessage_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            chatRepository.deleteMessage("m6")
        }
    }

    @Test
    fun markMessageAsSeen_forwardsMessageId() {
        runTest {
            fakeApiService.markMessageAsSeenResponse = Response.success(Unit)

            val response = chatRepository.markMessageAsSeen(messageId = "m7")

            assertTrue(response.isSuccessful)
            assertEquals("m7", fakeApiService.lastMarkMessageAsSeenId)
        }
    }

    @Test
    fun markMessageAsSeen_returnsErrorResponse() {
        runTest {
            fakeApiService.markMessageAsSeenResponse = Response.error(500, "Error".toResponseBody())

            val response = chatRepository.markMessageAsSeen("m7")

            assertFalse(response.isSuccessful)
            assertEquals(500, response.code())
        }
    }

    @Test(expected = IOException::class)
    fun markMessageAsSeen_propagatesNetworkException() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true

            chatRepository.markMessageAsSeen("m7")
        }
    }
}
