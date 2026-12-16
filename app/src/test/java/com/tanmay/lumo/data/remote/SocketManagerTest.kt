package com.tanmay.lumo.data.remote

import com.tanmay.lumo.data.model.Message
import io.socket.client.Socket
import io.socket.emitter.Emitter.Listener
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class SocketManagerTest {

    private lateinit var mockSocket: Socket
    private val listenerCaptors = mutableMapOf<String, Listener>()

    @Before
    fun setUp() {
        mockSocket = mock(Socket::class.java)

        `when`(mockSocket.on(anyString(), any(Listener::class.java))).thenAnswer { invocation ->
            val event = invocation.getArgument<String>(0)
            val listener = invocation.getArgument<Listener>(1)
            listenerCaptors[event] = listener
            mockSocket
        }

        SocketManager.registerListeners(mockSocket)
    }

    @After
    fun tearDown() {
        SocketManager.disconnect()
        SocketManager.triggerOnlineUsersForTest(emptyList())
        SocketManager.setOnNewMessageListener {}
        SocketManager.setOnMessageSeenListener {}
        SocketManager.setOnMessageEditedListener { _, _, _, _ -> }
        SocketManager.setOnMessageDeletedListener {}
        SocketManager.setOnOnlineUsersListener {}
        SocketManager.setOnTypingListener {}
        SocketManager.setOnStopTypingListener {}
    }

    private fun triggerEvent(event: String, vararg args: Any?) {
        val listener = listenerCaptors[event] ?: throw AssertionError("No listener registered for event: $event")
        listener.call(*args)
    }

    // --- 3.A. newMessage tests ---

    @Test
    fun newMessage_validJsonObject_invokesListenerWithCorrectMessage() {
        var received: Message? = null
        SocketManager.setOnNewMessageListener { received = it }

        val json = JSONObject().apply {
            put("_id", "m1")
            put("senderId", "u1")
            put("receiverId", "u2")
            put("text", "Hello World")
            put("seen", false)
            put("edited", false)
            put("createdAt", "2026-01-01T00:00:00Z")
            put("updatedAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)

        assertEquals("m1", received?._id)
        assertEquals("u1", received?.senderId)
        assertEquals("u2", received?.receiverId)
        assertEquals("Hello World", received?.text)
        assertFalse(received?.seen == true)
        assertFalse(received?.edited == true)
    }

    @Test
    fun newMessage_validJsonString_invokesListenerWithCorrectMessage() {
        var received: Message? = null
        SocketManager.setOnNewMessageListener { received = it }

        val rawStr = """{"_id":"m2","senderId":"u1","receiverId":"u2","text":"Str msg","createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z"}"""

        triggerEvent("newMessage", rawStr)

        assertEquals("m2", received?._id)
        assertEquals("Str msg", received?.text)
    }

    @Test
    fun newMessage_missingId_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        val json = JSONObject().apply {
            put("senderId", "u1")
            put("receiverId", "u2")
            put("text", "No ID")
            put("createdAt", "2026-01-01T00:00:00Z")
            put("updatedAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_missingSenderId_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        val json = JSONObject().apply {
            put("_id", "m1")
            put("receiverId", "u2")
            put("createdAt", "2026-01-01T00:00:00Z")
            put("updatedAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_missingReceiverId_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        val json = JSONObject().apply {
            put("_id", "m1")
            put("senderId", "u1")
            put("createdAt", "2026-01-01T00:00:00Z")
            put("updatedAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_missingCreatedAt_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        val json = JSONObject().apply {
            put("_id", "m1")
            put("senderId", "u1")
            put("receiverId", "u2")
            put("updatedAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_missingUpdatedAt_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        val json = JSONObject().apply {
            put("_id", "m1")
            put("senderId", "u1")
            put("receiverId", "u2")
            put("createdAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_explicitJsonNullInRequiredField_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        val json = JSONObject().apply {
            put("_id", JSONObject.NULL)
            put("senderId", "u1")
            put("receiverId", "u2")
            put("createdAt", "2026-01-01T00:00:00Z")
            put("updatedAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_blankRequiredFields_areRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        val json = JSONObject().apply {
            put("_id", "   ")
            put("senderId", "u1")
            put("receiverId", "u2")
            put("createdAt", "2026-01-01T00:00:00Z")
            put("updatedAt", "2026-01-01T00:00:00Z")
        }

        triggerEvent("newMessage", json)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_malformedJsonString_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        triggerEvent("newMessage", "{bad json")
        assertFalse(invoked)
    }

    @Test
    fun newMessage_emptyJsonString_isRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        triggerEvent("newMessage", "")
        triggerEvent("newMessage", "   ")
        assertFalse(invoked)
    }

    @Test
    fun newMessage_jsonNull_isRejectedSafely() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        triggerEvent("newMessage", JSONObject.NULL)
        triggerEvent("newMessage", "null")
        triggerEvent("newMessage", null)
        assertFalse(invoked)
    }

    @Test
    fun newMessage_unexpectedPrimitiveAndArrayPayloads_areRejected() {
        var invoked = false
        SocketManager.setOnNewMessageListener { invoked = true }

        triggerEvent("newMessage", 12345)
        triggerEvent("newMessage", true)
        triggerEvent("newMessage", JSONArray("""["a", "b"]"""))
        assertFalse(invoked)
    }

    @Test
    fun newMessage_validOptionalFields_retainValuesAndDefaults() {
        var received: Message? = null
        SocketManager.setOnNewMessageListener { received = it }

        val json = JSONObject().apply {
            put("_id", "m1")
            put("senderId", "u1")
            put("receiverId", "u2")
            put("createdAt", "2026-01-01T00:00:00Z")
            put("updatedAt", "2026-01-01T00:00:00Z")
            put("image", "http://example.com/img.png")
            put("imagePublicId", "pub123")
            put("seen", true)
            put("edited", true)
        }

        triggerEvent("newMessage", json)

        assertNull(received?.text)
        assertEquals("http://example.com/img.png", received?.image)
        assertEquals("pub123", received?.imagePublicId)
        assertTrue(received?.seen == true)
        assertTrue(received?.edited == true)
    }

    // --- 3.B. messageSeen tests ---

    @Test
    fun messageSeen_validMessageId_invokesListener() {
        var seenId: String? = null
        SocketManager.setOnMessageSeenListener { seenId = it }

        val json = JSONObject().apply {
            put("messageId", "m_seen_1")
        }

        triggerEvent("messageSeen", json)
        assertEquals("m_seen_1", seenId)
    }

    @Test
    fun messageSeen_missingId_isRejected() {
        var invoked = false
        SocketManager.setOnMessageSeenListener { invoked = true }

        triggerEvent("messageSeen", JSONObject())
        assertFalse(invoked)
    }

    @Test
    fun messageSeen_explicitJsonNull_isRejected() {
        var invoked = false
        SocketManager.setOnMessageSeenListener { invoked = true }

        val json = JSONObject().apply {
            put("messageId", JSONObject.NULL)
        }

        triggerEvent("messageSeen", json)
        assertFalse(invoked)
    }

    @Test
    fun messageSeen_blankId_isRejected() {
        var invoked = false
        SocketManager.setOnMessageSeenListener { invoked = true }

        val json = JSONObject().apply {
            put("messageId", "   ")
        }

        triggerEvent("messageSeen", json)
        assertFalse(invoked)
    }

    @Test
    fun messageSeen_numericId_isRejected() {
        var invoked = false
        SocketManager.setOnMessageSeenListener { invoked = true }

        val json = JSONObject().apply {
            put("messageId", 12345)
        }

        triggerEvent("messageSeen", json)
        assertFalse(invoked)
    }

    @Test
    fun messageSeen_wrongPayloadType_isIgnoredSafely() {
        var invoked = false
        SocketManager.setOnMessageSeenListener { invoked = true }

        triggerEvent("messageSeen", "m1")
        triggerEvent("messageSeen", JSONArray("""["m1"]"""))
        triggerEvent("messageSeen", null)
        assertFalse(invoked)
    }

    // --- 3.C. messageEdited tests ---

    @Test
    fun messageEdited_validRequiredAndOptionalFields_deliveredCorrectly() {
        var resultId: String? = null
        var resultText: String? = null
        var resultEdited: Boolean? = null
        var resultUpdatedAt: String? = null

        SocketManager.setOnMessageEditedListener { id, txt, ed, up ->
            resultId = id
            resultText = txt
            resultEdited = ed
            resultUpdatedAt = up
        }

        val json = JSONObject().apply {
            put("messageId", "m1")
            put("text", "Edited text")
            put("edited", true)
            put("updatedAt", "2026-01-01T12:00:00Z")
        }

        triggerEvent("messageEdited", json)

        assertEquals("m1", resultId)
        assertEquals("Edited text", resultText)
        assertTrue(resultEdited == true)
        assertEquals("2026-01-01T12:00:00Z", resultUpdatedAt)
    }

    @Test
    fun messageEdited_missingEdited_defaultsToTrue() {
        var resultEdited: Boolean? = null
        SocketManager.setOnMessageEditedListener { _, _, ed, _ -> resultEdited = ed }

        val json = JSONObject().apply {
            put("messageId", "m1")
            put("text", "Edited text")
        }

        triggerEvent("messageEdited", json)

        assertTrue(resultEdited == true)
    }

    @Test
    fun messageEdited_missingUpdatedAt_producesNull() {
        var resultUpdatedAt: String? = "initial"
        SocketManager.setOnMessageEditedListener { _, _, _, up -> resultUpdatedAt = up }

        val json = JSONObject().apply {
            put("messageId", "m1")
            put("text", "Edited text")
        }

        triggerEvent("messageEdited", json)

        assertNull(resultUpdatedAt)
    }

    @Test
    fun messageEdited_explicitNullUpdatedAt_producesNull() {
        var resultUpdatedAt: String? = "initial"
        SocketManager.setOnMessageEditedListener { _, _, _, up -> resultUpdatedAt = up }

        val json = JSONObject().apply {
            put("messageId", "m1")
            put("text", "Edited text")
            put("updatedAt", JSONObject.NULL)
        }

        triggerEvent("messageEdited", json)

        assertNull(resultUpdatedAt)
    }

    @Test
    fun messageEdited_missingMessageIdOrText_isRejected() {
        var invoked = false
        SocketManager.setOnMessageEditedListener { _, _, _, _ -> invoked = true }

        val noId = JSONObject().apply { put("text", "Text") }
        val noText = JSONObject().apply { put("messageId", "m1") }

        triggerEvent("messageEdited", noId)
        triggerEvent("messageEdited", noText)

        assertFalse(invoked)
    }

    @Test
    fun messageEdited_explicitNullOrBlankRequiredFields_areRejected() {
        var invoked = false
        SocketManager.setOnMessageEditedListener { _, _, _, _ -> invoked = true }

        val nullId = JSONObject().apply { put("messageId", JSONObject.NULL); put("text", "Text") }
        val blankText = JSONObject().apply { put("messageId", "m1"); put("text", "   ") }

        triggerEvent("messageEdited", nullId)
        triggerEvent("messageEdited", blankText)

        assertFalse(invoked)
    }

    @Test
    fun messageEdited_wrongPayloadType_isIgnoredSafely() {
        var invoked = false
        SocketManager.setOnMessageEditedListener { _, _, _, _ -> invoked = true }

        triggerEvent("messageEdited", "m1")
        triggerEvent("messageEdited", null)

        assertFalse(invoked)
    }

    // --- 3.D. messageDeleted tests ---

    @Test
    fun messageDeleted_validMessageId_invokesListener() {
        var deletedId: String? = null
        SocketManager.setOnMessageDeletedListener { deletedId = it }

        val json = JSONObject().apply { put("messageId", "m_del_1") }

        triggerEvent("messageDeleted", json)
        assertEquals("m_del_1", deletedId)
    }

    @Test
    fun messageDeleted_missingNullBlankNumericAndWrongType_areRejected() {
        var invoked = false
        SocketManager.setOnMessageDeletedListener { invoked = true }

        triggerEvent("messageDeleted", JSONObject())
        triggerEvent("messageDeleted", JSONObject().apply { put("messageId", JSONObject.NULL) })
        triggerEvent("messageDeleted", JSONObject().apply { put("messageId", "  ") })
        triggerEvent("messageDeleted", JSONObject().apply { put("messageId", 999) })
        triggerEvent("messageDeleted", "m_del_1")
        triggerEvent("messageDeleted", null)

        assertFalse(invoked)
    }

    // --- 3.E. getOnlineUsers tests ---

    @Test
    fun getOnlineUsers_validJsonArray_updatesStateAndInvokesListener() {
        var users: List<String>? = null
        SocketManager.setOnOnlineUsersListener { users = it }

        val array = JSONArray().apply {
            put("u1")
            put("u2")
        }

        triggerEvent("getOnlineUsers", array)

        assertEquals(listOf("u1", "u2"), users)
    }

    @Test
    fun getOnlineUsers_emptyJsonArray_followsIntendedEmptyListBehaviour() {
        var users: List<String>? = null
        SocketManager.setOnOnlineUsersListener { users = it }

        triggerEvent("getOnlineUsers", JSONArray())

        assertEquals(emptyList<String>(), users)
    }

    @Test
    fun getOnlineUsers_jsonNullElements_rejectsEntirePayload() {
        var users: List<String>? = null
        SocketManager.setOnOnlineUsersListener { users = it }

        val array = JSONArray().apply {
            put("u1")
            put(JSONObject.NULL)
            put("u2")
        }

        triggerEvent("getOnlineUsers", array)

        assertNull(users)
    }

    @Test
    fun getOnlineUsers_numericObjectArrayAndBlankElements_rejectsEntirePayload() {
        var invoked = false
        SocketManager.setOnOnlineUsersListener { invoked = true }

        triggerEvent("getOnlineUsers", JSONArray().apply { put("u1"); put(123) })
        triggerEvent("getOnlineUsers", JSONArray().apply { put("u1"); put(JSONObject()) })
        triggerEvent("getOnlineUsers", JSONArray().apply { put("u1"); put("   ") })

        assertFalse(invoked)
    }

    @Test
    fun getOnlineUsers_failedPayload_preservesPreviousValidState() {
        // Valid payload first
        val validArray = JSONArray().apply { put("u1"); put("u2") }
        triggerEvent("getOnlineUsers", validArray)

        // Invalid payload second
        val invalidArray = JSONArray().apply { put("u1"); put(JSONObject.NULL) }
        triggerEvent("getOnlineUsers", invalidArray)

        // Re-attaching listener emits previous valid state
        var reAttachedUsers: List<String>? = null
        SocketManager.setOnOnlineUsersListener { reAttachedUsers = it }
        assertEquals(listOf("u1", "u2"), reAttachedUsers)
    }

    @Test
    fun getOnlineUsers_subsequentValidPayload_worksAfterFailedPayload() {
        val invalidArray = JSONArray().apply { put("u1"); put(JSONObject.NULL) }
        triggerEvent("getOnlineUsers", invalidArray)

        var users: List<String>? = null
        SocketManager.setOnOnlineUsersListener { users = it }
        assertNull(users)

        val validArray = JSONArray().apply { put("u3"); put("u4") }
        triggerEvent("getOnlineUsers", validArray)
        assertEquals(listOf("u3", "u4"), users)
    }

    // --- 3.F. typing and stopTyping tests ---

    @Test
    fun typing_validSenderId_invokesListener() {
        var sender: String? = null
        SocketManager.setOnTypingListener { sender = it }

        val json = JSONObject().apply { put("senderId", "u_type") }
        triggerEvent("typing", json)

        assertEquals("u_type", sender)
    }

    @Test
    fun typing_missingSenderId_isRejected() {
        var invoked = false
        SocketManager.setOnTypingListener { invoked = true }

        triggerEvent("typing", JSONObject())
        assertFalse(invoked)
    }

    @Test
    fun typing_explicitNull_isRejected() {
        var invoked = false
        SocketManager.setOnTypingListener { invoked = true }

        triggerEvent("typing", JSONObject().apply { put("senderId", JSONObject.NULL) })
        assertFalse(invoked)
    }

    @Test
    fun typing_blankSenderId_isRejected() {
        var invoked = false
        SocketManager.setOnTypingListener { invoked = true }

        triggerEvent("typing", JSONObject().apply { put("senderId", "   ") })
        assertFalse(invoked)
    }

    @Test
    fun typing_numericSenderId_isRejected() {
        var invoked = false
        SocketManager.setOnTypingListener { invoked = true }

        triggerEvent("typing", JSONObject().apply { put("senderId", 123) })
        assertFalse(invoked)
    }

    @Test
    fun typing_wrongPayloadType_isIgnoredSafely() {
        var invoked = false
        SocketManager.setOnTypingListener { invoked = true }

        triggerEvent("typing", "u1")
        triggerEvent("typing", null)
        assertFalse(invoked)
    }

    @Test
    fun stopTyping_validSenderId_invokesListener() {
        var sender: String? = null
        SocketManager.setOnStopTypingListener { sender = it }

        val json = JSONObject().apply { put("senderId", "u_stop") }
        triggerEvent("stopTyping", json)

        assertEquals("u_stop", sender)
    }

    @Test
    fun stopTyping_missingSenderId_isRejected() {
        var invoked = false
        SocketManager.setOnStopTypingListener { invoked = true }

        triggerEvent("stopTyping", JSONObject())
        assertFalse(invoked)
    }

    @Test
    fun stopTyping_explicitNull_isRejected() {
        var invoked = false
        SocketManager.setOnStopTypingListener { invoked = true }

        triggerEvent("stopTyping", JSONObject().apply { put("senderId", JSONObject.NULL) })
        assertFalse(invoked)
    }

    @Test
    fun stopTyping_blankSenderId_isRejected() {
        var invoked = false
        SocketManager.setOnStopTypingListener { invoked = true }

        triggerEvent("stopTyping", JSONObject().apply { put("senderId", "   ") })
        assertFalse(invoked)
    }

    @Test
    fun stopTyping_numericSenderId_isRejected() {
        var invoked = false
        SocketManager.setOnStopTypingListener { invoked = true }

        triggerEvent("stopTyping", JSONObject().apply { put("senderId", 123) })
        assertFalse(invoked)
    }

    @Test
    fun stopTyping_wrongPayloadType_isIgnoredSafely() {
        var invoked = false
        SocketManager.setOnStopTypingListener { invoked = true }

        triggerEvent("stopTyping", "u1")
        triggerEvent("stopTyping", null)
        assertFalse(invoked)
    }

    // --- 3.G. Sequential resilience tests ---

    @Test
    fun sequentialEvents_malformedPayloadFollowedByValidPayload_invokesListenerOnceForValidPayload() {
        var callCount = 0
        var lastId: String? = null
        SocketManager.setOnMessageSeenListener {
            callCount++
            lastId = it
        }

        // 1. Malformed payload
        triggerEvent("messageSeen", JSONObject().apply { put("messageId", JSONObject.NULL) })
        assertEquals(0, callCount)

        // 2. Valid payload
        triggerEvent("messageSeen", JSONObject().apply { put("messageId", "m_valid") })
        assertEquals(1, callCount)
        assertEquals("m_valid", lastId)
    }

    @Test
    fun sequentialEvents_invalidOnlineUsersPayload_doesNotCorruptPreviousValidState() {
        var lastReceivedUsers: List<String>? = null
        SocketManager.setOnOnlineUsersListener { lastReceivedUsers = it }

        // Valid payload first
        triggerEvent("getOnlineUsers", JSONArray().apply { put("u1"); put("u2") })
        assertEquals(listOf("u1", "u2"), lastReceivedUsers)

        // Malformed payload second
        triggerEvent("getOnlineUsers", JSONArray().apply { put("u3"); put(JSONObject.NULL) })

        // Value remains the previous valid list
        assertEquals(listOf("u1", "u2"), lastReceivedUsers)
    }

    // --- 3.H. Listener callback failure test ---

    @Test
    fun listenerCallbackFailure_exceptionInAppListener_isNotSwallowedOrMisclassifiedAsParsingError() {
        SocketManager.setOnMessageSeenListener {
            throw IllegalStateException("Simulated application-level exception in listener")
        }

        val json = JSONObject().apply { put("messageId", "m_fail") }

        try {
            triggerEvent("messageSeen", json)
            fail("Expected IllegalStateException thrown by application listener to escape")
        } catch (e: IllegalStateException) {
            assertEquals("Simulated application-level exception in listener", e.message)
        }
    }
}
