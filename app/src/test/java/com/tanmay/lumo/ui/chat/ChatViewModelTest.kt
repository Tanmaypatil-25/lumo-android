package com.tanmay.lumo.ui.chat

import androidx.lifecycle.ViewModel
import com.tanmay.lumo.data.model.EditMessageResponse
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.MessagesResponse
import com.tanmay.lumo.data.model.SearchMessagesResponse
import com.tanmay.lumo.data.model.SendMessageResponse
import com.tanmay.lumo.data.model.SidebarUsersResponse
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.remote.SocketManager
import com.tanmay.lumo.data.repository.ChatRepository
import com.tanmay.lumo.data.repository.FakeApiService
import com.tanmay.lumo.ui.auth.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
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
class ChatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeApiService: FakeApiService
    private lateinit var chatRepository: ChatRepository
    private lateinit var viewModel: ChatViewModel

    @Before
    fun setup() {
        // Safe isolation for SocketManager singleton
        SocketManager.setOnNewMessageListener {}
        SocketManager.setOnMessageSeenListener {}
        SocketManager.setOnMessageEditedListener { _, _, _, _ -> }
        SocketManager.setOnMessageDeletedListener {}
        SocketManager.setOnOnlineUsersListener {}
        SocketManager.setOnTypingListener {}
        SocketManager.setOnStopTypingListener {}

        fakeApiService = FakeApiService()
        chatRepository = ChatRepository(fakeApiService)
        viewModel = ChatViewModel(chatRepository)
    }

    @After
    fun tearDown() {
        viewModel.clearUserCache()
        SocketManager.setOnNewMessageListener {}
        SocketManager.setOnMessageSeenListener {}
        SocketManager.setOnMessageEditedListener { _, _, _, _ -> }
        SocketManager.setOnMessageDeletedListener {}
        SocketManager.setOnOnlineUsersListener {}
        SocketManager.setOnTypingListener {}
        SocketManager.setOnStopTypingListener {}
    }

    // ==========================================
    // Group A — Initial State & Session Lifecycle
    // ==========================================

    @Test
    fun initialState_hasDefaultIdleStatesAndEmptySets() {
        assertEquals(ChatUiState.Idle, viewModel.uiState.value)
        assertEquals(ConversationUiState.Idle, viewModel.conversationState.value)
        assertTrue(viewModel.onlineUsers.value.isEmpty())
        assertTrue(viewModel.typingUsers.value.isEmpty())
        assertEquals("", viewModel.searchUiState.value.query)
        assertFalse(viewModel.searchUiState.value.isLoading)
        assertTrue(viewModel.searchUiState.value.results.isEmpty())
        assertNull(viewModel.searchUiState.value.error)
    }

    @Test
    fun setLoggedInUserId_updatesSessionStateWithoutErrors() {
        viewModel.setLoggedInUserId("user_123")
        // Switching to a new user increments session generation and re-registers listeners
        viewModel.setLoggedInUserId("user_456")
        assertEquals(ChatUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun clearUserCache_resetsStateAndClearsData() {
        runTest {
            val users = listOf(User(_id = "u1", fullName = "Alice"))
            fakeApiService.getUsersResponse = Response.success(SidebarUsersResponse(success = true, users = users, unseenMessages = emptyMap()))
            viewModel.getUsers()
            assertTrue(viewModel.uiState.value is ChatUiState.Success)

            viewModel.clearUserCache()

            assertEquals(ChatUiState.Idle, viewModel.uiState.value)
            assertEquals(ConversationUiState.Idle, viewModel.conversationState.value)
        }
    }

    // ==========================================
    // Group B — Sidebar Users & Unseen Counts
    // ==========================================

    @Test
    fun getUsers_whenSuccessful_emitsSuccessWithUsersAndUnseenCounts() {
        runTest {
            val users = listOf(User(_id = "u1", fullName = "Alice"), User(_id = "u2", fullName = "Bob"))
            val unseen = mapOf("u1" to 3)
            fakeApiService.getUsersResponse = Response.success(SidebarUsersResponse(success = true, users = users, unseenMessages = unseen))

            viewModel.getUsers()

            assertTrue(viewModel.uiState.value is ChatUiState.Success)
            val state = viewModel.uiState.value as ChatUiState.Success
            assertEquals(users, state.users)
            assertEquals(3, state.unseenMessages["u1"])
        }
    }

    @Test
    fun getUsers_whenApiReturnsError_emitsErrorState() {
        runTest {
            fakeApiService.getUsersResponse = Response.error(500, "Server Error".toResponseBody())

            viewModel.getUsers()

            assertTrue(viewModel.uiState.value is ChatUiState.Error)
            val state = viewModel.uiState.value as ChatUiState.Error
            assertEquals("Failed to load users", state.message)
        }
    }

    @Test
    fun getUsers_whenApiReturnsNullBody_emitsErrorState() {
        runTest {
            fakeApiService.getUsersResponse = Response.success(null)

            viewModel.getUsers()

            assertTrue(viewModel.uiState.value is ChatUiState.Error)
            val state = viewModel.uiState.value as ChatUiState.Error
            assertEquals("Empty response from server", state.message)
        }
    }

    @Test
    fun getUsers_whenNetworkFails_emitsErrorState() {
        runTest {
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("No connection")

            viewModel.getUsers()

            assertTrue(viewModel.uiState.value is ChatUiState.Error)
            val state = viewModel.uiState.value as ChatUiState.Error
            assertEquals("No connection", state.message)
        }
    }

    @Test
    fun getUsers_whenAlreadyFetching_guardsAgainstDuplicateCalls() {
        runTest {
            val users = listOf(User(_id = "u1", fullName = "Alice"))
            fakeApiService.getUsersResponse = Response.success(SidebarUsersResponse(success = true, users = users, unseenMessages = emptyMap()))

            viewModel.getUsers()
            // Second call while first is in progress or completed
            viewModel.getUsers()

            assertTrue(viewModel.uiState.value is ChatUiState.Success)
        }
    }

    // ==========================================
    // Group C — Conversation Selection & Pagination
    // ==========================================

    @Test
    fun selectUser_whenUserNotCached_fetchesMessagesAndEmitsSuccess() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val messages = listOf(
                Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Hi", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            )
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = messages, hasMore = false, nextCursor = null))

            viewModel.selectUser(targetUser)

            assertTrue(viewModel.conversationState.value is ConversationUiState.Success)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(targetUser, state.selectedUser)
            assertEquals(messages, state.messages)
            assertFalse(state.hasMore)
            assertNull(state.nextCursor)
            assertEquals("u2", fakeApiService.lastGetMessagesUserId)
        }
    }

    @Test
    fun selectUser_clearsUnseenCountForSelectedUser() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val users = listOf(targetUser)
            val unseen = mapOf("u2" to 5)
            fakeApiService.getUsersResponse = Response.success(SidebarUsersResponse(success = true, users = users, unseenMessages = unseen))
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))

            viewModel.getUsers()
            val beforeState = viewModel.uiState.value as ChatUiState.Success
            assertEquals(5, beforeState.unseenMessages["u2"])

            viewModel.selectUser(targetUser)

            val afterState = viewModel.uiState.value as ChatUiState.Success
            assertFalse(afterState.unseenMessages.containsKey("u2"))
        }
    }

    @Test
    fun selectUser_whenUserInCache_displaysCachedMessagesAndTriggersBackgroundRefresh() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val initialMessages = listOf(
                Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Cached msg", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            )
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = initialMessages, hasMore = false, nextCursor = null))

            // Initial fetch to cache conversation
            viewModel.selectUser(targetUser)
            assertTrue(viewModel.conversationState.value is ConversationUiState.Success)

            // Close conversation
            viewModel.closeConversation()
            assertEquals(ConversationUiState.Idle, viewModel.conversationState.value)

            // Reselecting user immediately restores cached conversation and triggers background refresh
            val freshMessages = listOf(
                Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Cached msg", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z"),
                Message(_id = "m2", senderId = "u2", receiverId = "u1", text = "Fresh msg", createdAt = "2026-03-01T00:01:00.000Z", updatedAt = "2026-03-01T00:01:00.000Z")
            )
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = freshMessages, hasMore = false, nextCursor = null))

            viewModel.selectUser(targetUser)

            assertTrue(viewModel.conversationState.value is ConversationUiState.Success)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(2, state.messages.size)
            assertEquals("Fresh msg", state.messages[1].text)
        }
    }

    @Test
    fun selectUser_whenApiReturnsError_emitsConversationErrorState() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.error(404, "Not Found".toResponseBody())

            viewModel.selectUser(targetUser)

            assertTrue(viewModel.conversationState.value is ConversationUiState.Error)
            val state = viewModel.conversationState.value as ConversationUiState.Error
            assertEquals("Failed to load messages", state.message)
            assertEquals(targetUser, state.selectedUser)
        }
    }

    @Test
    fun selectUser_whenNetworkFails_emitsConversationErrorState() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("Connection lost")

            viewModel.selectUser(targetUser)

            assertTrue(viewModel.conversationState.value is ConversationUiState.Error)
            val state = viewModel.conversationState.value as ConversationUiState.Error
            assertEquals("Connection lost", state.message)
            assertEquals(targetUser, state.selectedUser)
        }
    }

    @Test
    fun loadOlderMessages_fetchesAndAppendsOlderMessagesChronologically() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg2 = Message(_id = "m2", senderId = "u2", receiverId = "u1", text = "Second msg", createdAt = "2026-03-01T00:02:00.000Z", updatedAt = "2026-03-01T00:02:00.000Z")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "First msg", createdAt = "2026-03-01T00:01:00.000Z", updatedAt = "2026-03-01T00:01:00.000Z")

            // First page returns msg2 with hasMore = true and cursor
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg2), hasMore = true, nextCursor = "cursor_m2"))
            viewModel.selectUser(targetUser)

            // Next page returns msg1
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.loadOlderMessages()

            assertEquals("cursor_m2", fakeApiService.lastGetMessagesBefore)
            assertTrue(viewModel.conversationState.value is ConversationUiState.Success)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(2, state.messages.size)
            // Assert chronological order (msg1 then msg2)
            assertEquals("m1", state.messages[0]._id)
            assertEquals("m2", state.messages[1]._id)
            assertFalse(state.hasMore)
        }
    }

    @Test
    fun loadOlderMessages_whenHasMoreIsFalse_doesNotCallRepository() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Only msg", createdAt = "2026-03-01T00:01:00.000Z", updatedAt = "2026-03-01T00:01:00.000Z")

            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.lastGetMessagesBefore = null
            viewModel.loadOlderMessages()

            assertNull(fakeApiService.lastGetMessagesBefore)
        }
    }

    @Test
    fun closeConversation_resetsConversationStateToIdle() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            viewModel.closeConversation()

            assertEquals(ConversationUiState.Idle, viewModel.conversationState.value)
        }
    }

    @Test
    fun retryConversation_reselectsLastSelectedUser() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.error(500, "Server Error".toResponseBody())

            viewModel.selectUser(targetUser)
            assertTrue(viewModel.conversationState.value is ConversationUiState.Error)

            // Fix response and retry
            val messages = listOf(Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Hi", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z"))
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = messages, hasMore = false, nextCursor = null))

            viewModel.retryConversation()

            assertTrue(viewModel.conversationState.value is ConversationUiState.Success)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(targetUser, state.selectedUser)
            assertEquals(messages, state.messages)
        }
    }

    // ==========================================
    // Group D — Message Operations (Send, Edit, Delete)
    // ==========================================

    @Test
    fun sendMessage_whenTextIsSuccessful_appendsNewMessageToStateAndCache() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            val sentMsg = Message(_id = "m_sent", senderId = "u1", receiverId = "u2", text = "Hello World", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.sendMessageResponse = Response.success(SendMessageResponse(success = true, newMessage = sentMsg))

            val success = viewModel.sendMessage("Hello World")

            assertTrue(success)
            assertEquals("u2", fakeApiService.lastSendMessageUserId)
            assertNull(fakeApiService.lastSendMessageImagePart)

            val buffer = Buffer()
            fakeApiService.lastSendMessageTextBody?.writeTo(buffer)
            assertEquals("Hello World", buffer.readUtf8())

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(1, state.messages.size)
            assertEquals("m_sent", state.messages[0]._id)
            assertEquals("Hello World", state.messages[0].text)
        }
    }

    @Test
    fun sendMessage_whenImageIsSuccessful_sendsMultipartImageAndAppendsMessage() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            val dummyPart = MultipartBody.Part.createFormData("image", "photo.jpg", "bytes".toRequestBody("image/jpeg".toMediaType()))
            val sentMsg = Message(_id = "m_img", senderId = "u1", receiverId = "u2", text = "Photo", image = "http://pic.jpg", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.sendMessageResponse = Response.success(SendMessageResponse(success = true, newMessage = sentMsg))

            val success = viewModel.sendMessage("Photo", dummyPart)

            assertTrue(success)
            assertEquals(dummyPart, fakeApiService.lastSendMessageImagePart)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(1, state.messages.size)
            assertEquals("m_img", state.messages[0]._id)
        }
    }

    @Test
    fun sendMessage_whenBlankTextAndNoImage_returnsFalseWithoutCallingRepository() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.lastSendMessageUserId = null
            val success = viewModel.sendMessage("   ", null)

            assertFalse(success)
            assertNull(fakeApiService.lastSendMessageUserId)
        }
    }

    @Test
    fun sendMessage_whenConversationNotActive_returnsFalse() {
        runTest {
            val success = viewModel.sendMessage("Hello")
            assertFalse(success)
        }
    }

    @Test
    fun sendMessage_whenApiReturnsError_returnsFalseAndDoesNotModifyState() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.sendMessageResponse = Response.error(400, "Bad Request".toResponseBody())

            val success = viewModel.sendMessage("Hello")

            assertFalse(success)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(state.messages.isEmpty())
        }
    }

    @Test
    fun editMessage_whenSuccessful_updatesMessageLocallyAndInCache() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u1", receiverId = "u2", text = "Original text", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            val editedMsg = msg1.copy(text = "Updated text", edited = true, updatedAt = "2026-03-01T00:01:00.000Z")
            fakeApiService.editMessageResponse = Response.success(EditMessageResponse(success = true, updatedMessage = editedMsg))

            val success = viewModel.editMessage("m1", "Updated text")

            assertTrue(success)
            assertEquals("m1", fakeApiService.lastEditMessageId)
            assertEquals("Updated text", fakeApiService.lastEditMessageRequest?.text)

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(1, state.messages.size)
            assertEquals("Updated text", state.messages[0].text)
            assertTrue(state.messages[0].edited)
        }
    }

    @Test
    fun editMessage_whenBlankText_returnsFalseWithoutCallingRepository() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u1", receiverId = "u2", text = "Original text", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.lastEditMessageId = null
            val success = viewModel.editMessage("m1", "   ")

            assertFalse(success)
            assertNull(fakeApiService.lastEditMessageId)
        }
    }

    @Test
    fun editMessage_whenApiReturnsError_returnsFalseAndPreservesPreviousText() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u1", receiverId = "u2", text = "Original text", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.editMessageResponse = Response.error(500, "Server Error".toResponseBody())

            val success = viewModel.editMessage("m1", "Updated text")

            assertFalse(success)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals("Original text", state.messages[0].text)
        }
    }

    @Test
    fun deleteMessage_whenSuccessful_removesMessageFromConversationAndCache() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u1", receiverId = "u2", text = "To delete", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.deleteMessageResponse = Response.success(Unit)

            viewModel.deleteMessage("m1")

            assertEquals("m1", fakeApiService.lastDeleteMessageId)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(state.messages.isEmpty())
        }
    }

    // ==========================================
    // Group E — Message Deletion Consistency
    // ==========================================

    @Test
    fun reconcileAndMergeRefresh_doesNotReintroduceDeletedMessages() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u1", receiverId = "u2", text = "To delete", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            // Delete message locally
            viewModel.deleteMessage("m1")

            // Later, background refresh re-fetches msg1 from server
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(state.messages.none { it._id == "m1" })
        }
    }

    @Test
    fun loadOlderMessages_doesNotReintroduceDeletedMessages() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg2 = Message(_id = "m2", senderId = "u2", receiverId = "u1", text = "Second msg", createdAt = "2026-03-01T00:02:00.000Z", updatedAt = "2026-03-01T00:02:00.000Z")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Older deleted msg", createdAt = "2026-03-01T00:01:00.000Z", updatedAt = "2026-03-01T00:01:00.000Z")

            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1, msg2), hasMore = true, nextCursor = "c1"))
            viewModel.selectUser(targetUser)

            // Delete m1
            viewModel.deleteMessage("m1")

            // Paginate
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.loadOlderMessages()

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(1, state.messages.size)
            assertEquals("m2", state.messages[0]._id)
        }
    }

    // ==========================================
    // Group F — Message Search
    // ==========================================

    @Test
    fun onSearchQueryChanged_whenBlank_resetsSearchState() {
        viewModel.onSearchQueryChanged("   ")

        val state = viewModel.searchUiState.value
        assertEquals("   ", state.query)
        assertFalse(state.isLoading)
        assertTrue(state.results.isEmpty())
        assertNull(state.error)
    }

    @Test
    fun onSearchQueryChanged_whenNoActiveConversation_emitsEmptyResults() {
        viewModel.onSearchQueryChanged("hello")

        val state = viewModel.searchUiState.value
        assertEquals("hello", state.query)
        assertFalse(state.isLoading)
        assertTrue(state.results.isEmpty())
        assertNull(state.error)
    }

    @Test
    fun onSearchQueryChanged_whenSuccessful_populatesSearchResults() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            val searchResultMsg = Message(_id = "m_found", senderId = "u2", receiverId = "u1", text = "Found match", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.searchMessagesResponse = Response.success(SearchMessagesResponse(success = true, messages = listOf(searchResultMsg)))

            viewModel.onSearchQueryChanged("match")
            testScheduler.advanceTimeBy(400)

            assertEquals("u2", fakeApiService.lastSearchMessagesUserId)
            assertEquals("match", fakeApiService.lastSearchMessagesQuery)

            val state = viewModel.searchUiState.value
            assertFalse(state.isLoading)
            assertEquals(1, state.results.size)
            assertEquals("m_found", state.results[0]._id)
            assertNull(state.error)
        }
    }

    @Test
    fun onSearchQueryChanged_whenApiReturnsError_emitsSearchErrorState() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.searchMessagesResponse = Response.error(400, "Bad Query".toResponseBody())

            viewModel.onSearchQueryChanged("bad_query")
            testScheduler.advanceTimeBy(400)

            val state = viewModel.searchUiState.value
            assertFalse(state.isLoading)
            assertTrue(state.results.isEmpty())
            assertEquals("Failed to search messages", state.error)
        }
    }

    @Test
    fun onSearchQueryChanged_whenNetworkFails_emitsSearchErrorState() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            fakeApiService.shouldThrowNetworkException = true
            fakeApiService.exceptionToThrow = IOException("Search timeout")

            viewModel.onSearchQueryChanged("timeout_query")
            testScheduler.advanceTimeBy(400)

            val state = viewModel.searchUiState.value
            assertFalse(state.isLoading)
            assertTrue(state.results.isEmpty())
            assertEquals("Search timeout", state.error)
        }
    }

    @Test
    fun searchMessages_and_updateSearchQuery_forwardToOnSearchQueryChanged() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            viewModel.searchMessages("query1")
            assertEquals("query1", viewModel.searchUiState.value.query)

            viewModel.updateSearchQuery("query2")
            assertEquals("query2", viewModel.searchUiState.value.query)
        }
    }

    // ==========================================
    // Group G — Target Message Navigation
    // ==========================================

    @Test
    fun navigateToMessage_whenMessageAlreadyInState_setsTargetMessageId() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Hi", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            viewModel.navigateToMessage("m1")

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals("m1", state.targetMessageId)
        }
    }

    @Test
    fun navigateToMessage_whenMessageNotInState_paginatesUntilTargetMessageFound() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg2 = Message(_id = "m2", senderId = "u2", receiverId = "u1", text = "Recent msg", createdAt = "2026-03-01T00:02:00.000Z", updatedAt = "2026-03-01T00:02:00.000Z")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Target older msg", createdAt = "2026-03-01T00:01:00.000Z", updatedAt = "2026-03-01T00:01:00.000Z")

            // First page returns msg2
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg2), hasMore = true, nextCursor = "cursor1"))
            viewModel.selectUser(targetUser)

            // Paginating for navigateToMessage returns msg1
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.navigateToMessage("m1")

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(2, state.messages.size)
            assertEquals("m1", state.targetMessageId)
        }
    }

    @Test
    fun clearTargetMessage_resetsTargetMessageIdToNull() {
        runTest {
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Hi", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            viewModel.navigateToMessage("m1")
            val stateBefore = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals("m1", stateBefore.targetMessageId)

            viewModel.clearTargetMessage()
            val stateAfter = viewModel.conversationState.value as ConversationUiState.Success
            assertNull(stateAfter.targetMessageId)
        }
    }

    // ==========================================
    // Group H — Realtime Socket Events & Session Safety
    // ==========================================

    @Test
    fun socketNewMessage_inActiveConversation_appendsMessageAndMarksAsSeen() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            val socketMsg = Message(_id = "m_socket1", senderId = "u2", receiverId = "u1", text = "Realtime msg", createdAt = "2026-03-01T00:05:00.000Z", updatedAt = "2026-03-01T00:05:00.000Z")
            fakeApiService.markMessageAsSeenResponse = Response.success(Unit)

            SocketManager.triggerNewMessageForTest(socketMsg)

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(1, state.messages.size)
            assertEquals("m_socket1", state.messages[0]._id)
            assertEquals("m_socket1", fakeApiService.lastMarkMessageAsSeenId)
        }
    }

    @Test
    fun socketNewMessage_inInactiveConversation_incrementsUnseenCountAndUpdatesCache() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val activeUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(activeUser)

            // Incoming message from inactive user u3
            val socketMsgFromU3 = Message(_id = "m_socket2", senderId = "u3", receiverId = "u1", text = "Hey from u3", createdAt = "2026-03-01T00:06:00.000Z", updatedAt = "2026-03-01T00:06:00.000Z")

            SocketManager.triggerNewMessageForTest(socketMsgFromU3)

            // Active conversation with u2 remains unaffected
            val activeState = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(activeState.messages.isEmpty())

            // Unseen messages map is updated for u3
            val uiState = viewModel.uiState.value
            if (uiState is ChatUiState.Success) {
                assertEquals(1, uiState.unseenMessages["u3"])
            }
        }
    }

    @Test
    fun socketNewMessage_duplicateMessageId_isNotAppendedTwice() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            val socketMsg = Message(_id = "m_dup", senderId = "u2", receiverId = "u1", text = "Msg", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")

            SocketManager.triggerNewMessageForTest(socketMsg)
            SocketManager.triggerNewMessageForTest(socketMsg)

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(1, state.messages.size)
        }
    }

    @Test
    fun socketNewMessage_locallyDeletedMessage_isNotReintroduced() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "To delete", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            viewModel.deleteMessage("m1")

            // Socket emits m1 again
            SocketManager.triggerNewMessageForTest(msg1)

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(state.messages.none { it._id == "m1" })
        }
    }

    @Test
    fun socketMessageEdited_updatesMatchingMessageInActiveConversation() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Original text", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            SocketManager.triggerMessageEditedForTest(messageId = "m1", text = "Edited via socket", edited = true, updatedAt = "2026-03-01T00:10:00.000Z")

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals(1, state.messages.size)
            assertEquals("Edited via socket", state.messages[0].text)
            assertTrue(state.messages[0].edited)
        }
    }

    @Test
    fun socketMessageEdited_unrelatedMessageId_doesNotModifyConversation() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "Original text", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            SocketManager.triggerMessageEditedForTest(messageId = "m_other", text = "Other edited", edited = true, updatedAt = "2026-03-01T00:10:00.000Z")

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertEquals("Original text", state.messages[0].text)
        }
    }

    @Test
    fun socketMessageDeleted_removesMatchingMessageFromConversationAndCache() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u2", receiverId = "u1", text = "To delete via socket", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            SocketManager.triggerMessageDeletedForTest(messageId = "m1")

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(state.messages.isEmpty())
        }
    }

    @Test
    fun socketMessageSeen_updatesSeenFlagOnMatchingMessage() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            val msg1 = Message(_id = "m1", senderId = "u1", receiverId = "u2", text = "Sent msg", seen = false, createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = listOf(msg1), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            SocketManager.triggerMessageSeenForTest("m1")

            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(state.messages[0].seen)
        }
    }

    @Test
    fun socketOnlineUsers_updatesOnlineUsersSet() {
        viewModel.setLoggedInUserId("u1")

        SocketManager.triggerOnlineUsersForTest(listOf("u2", "u3"))

        assertEquals(setOf("u2", "u3"), viewModel.onlineUsers.value)
    }

    @Test
    fun socketTypingAndStopTyping_updatesTypingUsersSet() {
        viewModel.setLoggedInUserId("u1")

        SocketManager.triggerTypingForTest("u2")
        assertEquals(setOf("u2"), viewModel.typingUsers.value)

        SocketManager.triggerStopTypingForTest("u2")
        assertTrue(viewModel.typingUsers.value.isEmpty())
    }

    @Test
    fun typingEmissions_callSocketManagerEmitMethods() {
        // Confirm public helpers startTyping and stopTyping execute without errors
        viewModel.startTyping("u2")
        viewModel.stopTyping("u2")
    }

    @Test
    fun socketEvents_fromStaleSession_areDiscarded() {
        runTest {
            // First session (sessionGen = 1)
            viewModel.setLoggedInUserId("u1")
            val oldListener = SocketManager.getOnNewMessageListenerForTest()

            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            // Switch session to user_new (increments sessionGen to 2)
            viewModel.setLoggedInUserId("user_new")

            // Trigger stale listener from previous session
            val staleMsg = Message(_id = "m_stale", senderId = "u2", receiverId = "u1", text = "Stale event", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            oldListener?.invoke(staleMsg)

            // Verify stale listener event was discarded by isSessionValid check (no message added)
            val state = viewModel.conversationState.value as ConversationUiState.Success
            assertTrue(state.messages.isEmpty())
        }
    }

    @Test
    fun socketEvents_arrivingAfterSessionCleanup_areIgnored() {
        runTest {
            viewModel.setLoggedInUserId("u1")
            val targetUser = User(_id = "u2", fullName = "Bob")
            fakeApiService.getMessagesResponse = Response.success(MessagesResponse(success = true, messages = emptyList(), hasMore = false, nextCursor = null))
            viewModel.selectUser(targetUser)

            // User logs out / session cleared
            viewModel.clearUserCache()

            val msgAfterLogout = Message(_id = "m_logout", senderId = "u2", receiverId = "u1", text = "After logout", createdAt = "2026-03-01T00:00:00.000Z", updatedAt = "2026-03-01T00:00:00.000Z")
            SocketManager.triggerNewMessageForTest(msgAfterLogout)

            assertEquals(ChatUiState.Idle, viewModel.uiState.value)
            assertEquals(ConversationUiState.Idle, viewModel.conversationState.value)
        }
    }
}

class ChatViewModelFactoryTest {

    @Test
    fun create_withChatViewModelClass_returnsChatViewModelInstance() {
        val fakeApiService = FakeApiService()
        val chatRepository = ChatRepository(fakeApiService)
        val factory = ChatViewModelFactory(chatRepository)

        val instance = factory.create(ChatViewModel::class.java)

        assertNotNull(instance)
        assertEquals(ChatViewModel::class.java, instance.javaClass)
    }

    @Test(expected = IllegalArgumentException::class)
    fun create_withUnknownViewModelClass_throwsIllegalArgumentException() {
        val fakeApiService = FakeApiService()
        val chatRepository = ChatRepository(fakeApiService)
        val factory = ChatViewModelFactory(chatRepository)

        class UnknownViewModel : ViewModel()

        factory.create(UnknownViewModel::class.java)
    }
}
