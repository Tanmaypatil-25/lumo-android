package com.tanmay.lumo.data.remote

import android.util.Log
import io.socket.client.IO
import io.socket.client.Socket
import com.google.gson.Gson
import com.tanmay.lumo.data.model.Message
import org.json.JSONArray
import org.json.JSONObject

object SocketManager {

    private const val TAG = "LumoSocket"

    private var socket: Socket? = null

    private val gson = Gson()

    private var onNewMessageListener: ((Message) -> Unit)? = null

    private var onMessageSeenListener: ((String) -> Unit)? = null

    private var onMessageEditedListener: ((String, String, Boolean, String?) -> Unit)? = null

    fun setOnMessageSeenListener(
        listener: (String) -> Unit
    ) {
        onMessageSeenListener = listener
    }

    fun setOnMessageEditedListener(
        listener: (String, String, Boolean, String?) -> Unit
    ) {
        onMessageEditedListener = listener
    }

    private var onMessageDeletedListener: ((String) -> Unit)? = null

    fun setOnMessageDeletedListener(
        listener: (String) -> Unit
    ) {
        onMessageDeletedListener = listener
    }

    private var onOnlineUsersListener: ((List<String>) -> Unit)? = null

    private var latestOnlineUsers: List<String> = emptyList()

    fun setOnOnlineUsersListener(
        listener: (List<String>) -> Unit
    ) {
        onOnlineUsersListener = listener

        if (latestOnlineUsers.isNotEmpty()) {
            listener(latestOnlineUsers)
        }
    }

    private var onTypingListener: ((String) -> Unit)? = null
    private var onStopTypingListener: ((String) -> Unit)? = null

    fun setOnTypingListener(listener: (String) -> Unit) {
        onTypingListener = listener
    }

    fun setOnStopTypingListener(listener: (String) -> Unit) {
        onStopTypingListener = listener
    }

    fun connect(
        serverUrl: String,
        token: String
    ) {
        if (socket?.connected() == true) {
            return
        }

        try {
            val options = IO.Options().apply {
                auth = mapOf(
                    "token" to token
                )
            }

            val newSocket = IO.socket(
                serverUrl,
                options
            )
            socket = newSocket

            registerListeners(newSocket)

            newSocket.connect()

        } catch (e: Exception) {
            Log.e(
                TAG,
                "Failed to initialize socket",
                e
            )
        }
    }

    internal fun registerListeners(targetSocket: Socket) {
        targetSocket.off(Socket.EVENT_CONNECT)
        targetSocket.off(Socket.EVENT_DISCONNECT)
        targetSocket.off(Socket.EVENT_CONNECT_ERROR)
        targetSocket.off("newMessage")
        targetSocket.off("messageSeen")
        targetSocket.off("messageEdited")
        targetSocket.off("messageDeleted")
        targetSocket.off("getOnlineUsers")
        targetSocket.off("typing")
        targetSocket.off("stopTyping")

        targetSocket.on(Socket.EVENT_CONNECT) {
            Log.d(TAG, "Socket connected")
        }

        targetSocket.on(Socket.EVENT_DISCONNECT) {
            Log.d(TAG, "Socket disconnected")
        }

        targetSocket.on(Socket.EVENT_CONNECT_ERROR) { args ->
            Log.e(
                TAG,
                "Socket connection error: ${args.firstOrNull()}"
            )
        }

        targetSocket.on("newMessage") { args ->
            val messageToDeliver = try {
                parseAndValidateMessage(args.firstOrNull())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse new message", e)
                null
            }

            if (messageToDeliver != null) {
                Log.d(
                    TAG,
                    "New message received: ${messageToDeliver.text}"
                )
                onNewMessageListener?.invoke(messageToDeliver)
            }
        }

        targetSocket.on("messageSeen") { args ->
            val messageIdToDeliver = try {
                val data = args.firstOrNull() as? JSONObject
                if (data != null) getValidString(data, "messageId") else null
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process messageSeen", e)
                null
            }

            if (messageIdToDeliver != null) {
                Log.d(TAG, "Message seen: $messageIdToDeliver")
                onMessageSeenListener?.invoke(messageIdToDeliver)
            }
        }

        targetSocket.on("messageEdited") { args ->
            val editDataToDeliver = try {
                val data = args.firstOrNull() as? JSONObject
                if (data != null) {
                    val messageId = getValidString(data, "messageId")
                    val text = getValidString(data, "text")
                    if (messageId != null && text != null) {
                        val edited = data.optBoolean("edited", true)
                        val updatedAt = if (data.has("updatedAt") && !data.isNull("updatedAt")) {
                            val v = data.opt("updatedAt")
                            if (v is String && v.isNotBlank() && v != "null") v else null
                        } else {
                            null
                        }
                        EditedMessageData(messageId, text, edited, updatedAt)
                    } else {
                        null
                    }
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process messageEdited", e)
                null
            }

            if (editDataToDeliver != null) {
                Log.d(TAG, "Message edited: ${editDataToDeliver.messageId}")
                onMessageEditedListener?.invoke(
                    editDataToDeliver.messageId,
                    editDataToDeliver.text,
                    editDataToDeliver.edited,
                    editDataToDeliver.updatedAt
                )
            }
        }

        targetSocket.on("messageDeleted") { args ->
            val messageIdToDeliver = try {
                val data = args.firstOrNull() as? JSONObject
                if (data != null) getValidString(data, "messageId") else null
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process messageDeleted", e)
                null
            }

            if (messageIdToDeliver != null) {
                Log.d(TAG, "Message deleted: $messageIdToDeliver")
                onMessageDeletedListener?.invoke(messageIdToDeliver)
            }
        }

        targetSocket.on("getOnlineUsers") { args ->
            val usersToDeliver = try {
                parseOnlineUsers(args.firstOrNull())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process online users", e)
                null
            }

            if (usersToDeliver != null) {
                Log.d(TAG, "Online users: $usersToDeliver")
                latestOnlineUsers = usersToDeliver
                onOnlineUsersListener?.invoke(usersToDeliver)
            }
        }

        targetSocket.on("typing") { args ->
            val senderIdToDeliver = try {
                val data = args.firstOrNull() as? JSONObject
                if (data != null) getValidString(data, "senderId") else null
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process typing event", e)
                null
            }

            if (senderIdToDeliver != null) {
                onTypingListener?.invoke(senderIdToDeliver)
            }
        }

        targetSocket.on("stopTyping") { args ->
            val senderIdToDeliver = try {
                val data = args.firstOrNull() as? JSONObject
                if (data != null) getValidString(data, "senderId") else null
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process stopTyping event", e)
                null
            }

            if (senderIdToDeliver != null) {
                onStopTypingListener?.invoke(senderIdToDeliver)
            }
        }
    }

    private data class EditedMessageData(
        val messageId: String,
        val text: String,
        val edited: Boolean,
        val updatedAt: String?
    )

    private fun getValidString(jsonObject: JSONObject, key: String): String? {
        if (!jsonObject.has(key) || jsonObject.isNull(key)) {
            return null
        }
        val value = jsonObject.opt(key)
        return if (value is String && value.isNotBlank() && value != "null") {
            value
        } else {
            null
        }
    }

    private fun parseAndValidateMessage(data: Any?): Message? {
        if (data == null) return null
        val jsonString = when (data) {
            is JSONObject -> data.toString()
            is String -> data
            else -> return null
        }
        if (jsonString.isBlank()) return null
        val message = gson.fromJson(jsonString, Message::class.java) ?: return null

        @Suppress("UNCHECKED_CAST")
        val id = message._id as String?
        @Suppress("UNCHECKED_CAST")
        val senderId = message.senderId as String?
        @Suppress("UNCHECKED_CAST")
        val receiverId = message.receiverId as String?
        @Suppress("UNCHECKED_CAST")
        val createdAt = message.createdAt as String?
        @Suppress("UNCHECKED_CAST")
        val updatedAt = message.updatedAt as String?

        if (id.isNullOrBlank() || id == "null" ||
            senderId.isNullOrBlank() || senderId == "null" ||
            receiverId.isNullOrBlank() || receiverId == "null" ||
            createdAt.isNullOrBlank() || createdAt == "null" ||
            updatedAt.isNullOrBlank() || updatedAt == "null"
        ) {
            return null
        }
        return message
    }

    private fun parseOnlineUsers(data: Any?): List<String>? {
        val jsonArray = data as? JSONArray ?: return null
        val onlineUsers = mutableListOf<String>()
        for (i in 0 until jsonArray.length()) {
            if (jsonArray.isNull(i)) return null
            val elem = jsonArray.opt(i)
            if (elem !is String || elem.isNotBlank().not() || elem == "null") return null
            onlineUsers.add(elem)
        }
        return onlineUsers
    }

    fun disconnect() {
        socket?.disconnect()
        socket?.off()

        socket = null

        Log.d(TAG, "Socket cleared")
    }

    fun isConnected(): Boolean {
        return socket?.connected() == true
    }

    fun setOnNewMessageListener(
        listener: (Message) -> Unit
    ) {
        onNewMessageListener = listener
    }

    fun emitTyping(receiverId: String) {
        socket?.emit("typing", receiverId)
    }

    fun emitStopTyping(receiverId: String) {
        socket?.emit("stopTyping", receiverId)
    }

    // Test-only trigger methods to simulate incoming socket events deterministically
    fun getOnNewMessageListenerForTest(): ((Message) -> Unit)? = onNewMessageListener

    fun triggerNewMessageForTest(message: Message) {
        onNewMessageListener?.invoke(message)
    }

    fun triggerMessageSeenForTest(messageId: String) {
        onMessageSeenListener?.invoke(messageId)
    }

    fun triggerMessageEditedForTest(messageId: String, text: String, edited: Boolean = true, updatedAt: String? = null) {
        onMessageEditedListener?.invoke(messageId, text, edited, updatedAt)
    }

    fun triggerMessageDeletedForTest(messageId: String) {
        onMessageDeletedListener?.invoke(messageId)
    }

    fun triggerOnlineUsersForTest(users: List<String>) {
        latestOnlineUsers = users
        onOnlineUsersListener?.invoke(users)
    }

    fun triggerTypingForTest(senderId: String) {
        onTypingListener?.invoke(senderId)
    }

    fun triggerStopTypingForTest(senderId: String) {
        onStopTypingListener?.invoke(senderId)
    }
}
