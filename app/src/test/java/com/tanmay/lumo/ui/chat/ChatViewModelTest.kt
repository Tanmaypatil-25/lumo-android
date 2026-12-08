package com.tanmay.lumo.ui.chat

import androidx.lifecycle.ViewModel
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.MessagesResponse
import com.tanmay.lumo.data.model.SidebarUsersResponse
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.remote.SocketManager
import com.tanmay.lumo.data.repository.ChatRepository
import com.tanmay.lumo.data.repository.FakeApiService
import com.tanmay.lumo.ui.auth.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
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
