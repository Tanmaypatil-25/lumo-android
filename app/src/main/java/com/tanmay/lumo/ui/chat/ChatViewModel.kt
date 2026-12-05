package com.tanmay.lumo.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanmay.lumo.data.remote.RetrofitClient
import com.tanmay.lumo.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.remote.SocketManager
import okhttp3.MultipartBody

class ChatViewModel : ViewModel() {

    private val repository = ChatRepository(
        RetrofitClient.api
    )

    private val _uiState =
        MutableStateFlow<ChatUiState>(
            ChatUiState.Idle
        )

    val uiState: StateFlow<ChatUiState> =
        _uiState.asStateFlow()

    private val _conversationState =
        MutableStateFlow<ConversationUiState>(
            ConversationUiState.Idle
        )

    val conversationState: StateFlow<ConversationUiState> =
        _conversationState.asStateFlow()

    private val _onlineUsers =
        MutableStateFlow<Set<String>>(emptySet())

    val onlineUsers: StateFlow<Set<String>> =
        _onlineUsers.asStateFlow()

    private val _typingUsers =
        MutableStateFlow<Set<String>>(emptySet())

    val typingUsers: StateFlow<Set<String>> =
        _typingUsers.asStateFlow()

    private var isLoadingOlderMessages = false

    private var isNavigatingToMessage = false

    private var lastSelectedUser: User? = null

    private var conversationGeneration = 0
    private var usersGeneration = 0

    private var cachedUsers: List<User>? = null
    private var cachedUnseenMessages: Map<String, Int> = emptyMap()
    private var isFetchingUsers = false
    private var getUsersJob: Job? = null

    private val _searchState = MutableStateFlow(SearchUiState())

    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    val searchUiState: StateFlow<SearchUiState> = searchState

    private var searchJob: Job? = null

    init {
        SocketManager.setOnNewMessageListener { message ->

            val currentConversation = _conversationState.value

            if (
                currentConversation is ConversationUiState.Success &&
                message.senderId == currentConversation.selectedUser._id
            ) {

                val alreadyExists = currentConversation.messages.any {
                    it._id == message._id
                }

                if (!alreadyExists) {
                    _conversationState.value = currentConversation.copy(
                        messages = currentConversation.messages + message
                    )
                }

                viewModelScope.launch {
                    try {
                        repository.markMessageAsSeen(message._id)
                    } catch (e: Exception) {
                        // Handle later
                    }
                }

            } else {

                val currentCount = cachedUnseenMessages[message.senderId] ?: 0
                val newCount = currentCount + 1
                cachedUnseenMessages = cachedUnseenMessages + (message.senderId to newCount)

                if (cachedUsers != null) {
                    _uiState.value = ChatUiState.Success(
                        users = cachedUsers!!,
                        unseenMessages = cachedUnseenMessages
                    )
                } else {
                    val currentUsersState = _uiState.value
                    if (currentUsersState is ChatUiState.Success) {
                        _uiState.value = currentUsersState.copy(
                            unseenMessages = cachedUnseenMessages
                        )
                    }
                }
            }
        }

        SocketManager.setOnMessageEditedListener { messageId, text, edited ->
            val currentState = _conversationState.value

            if (currentState is ConversationUiState.Success) {
                _conversationState.value = currentState.copy(
                    messages = currentState.messages.map { message ->
                        if (message._id == messageId) {
                            message.copy(
                                text = text,
                                edited = edited
                            )
                        } else {
                            message
                        }
                    }
                )
            }
        }

        SocketManager.setOnMessageDeletedListener { messageId ->
            val currentState = _conversationState.value

            if (currentState is ConversationUiState.Success) {
                _conversationState.value = currentState.copy(
                    messages = currentState.messages.filter { message ->
                        message._id != messageId
                    }
                )
            }
        }

        SocketManager.setOnMessageSeenListener { messageId ->

            val currentState = _conversationState.value

            if (currentState is ConversationUiState.Success) {

                val updatedMessages = currentState.messages.map { message ->

                    if (message._id == messageId) {
                        message.copy(seen = true)
                    } else {
                        message
                    }
                }

                _conversationState.value = currentState.copy(
                    messages = updatedMessages
                )
            }
        }

        SocketManager.setOnOnlineUsersListener { users ->

            _onlineUsers.value = users.toSet()
        }

        SocketManager.setOnTypingListener { userId ->
            _typingUsers.value = _typingUsers.value + userId
        }

        SocketManager.setOnStopTypingListener { userId ->
            _typingUsers.value = _typingUsers.value - userId
        }
    }

    fun getUsers() {
        if (isFetchingUsers) return

        isFetchingUsers = true
        val requestGeneration = ++usersGeneration

        if (cachedUsers != null) {
            _uiState.value = ChatUiState.Success(
                users = cachedUsers!!,
                unseenMessages = cachedUnseenMessages
            )
        } else {
            _uiState.value = ChatUiState.Loading
        }

        getUsersJob = viewModelScope.launch {
            try {
                val response = repository.getUsers()

                if (requestGeneration != usersGeneration) {
                    return@launch
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        cachedUsers = body.users
                        cachedUnseenMessages = body.unseenMessages

                        _uiState.value = ChatUiState.Success(
                            users = body.users,
                            unseenMessages = body.unseenMessages
                        )
                    } else if (cachedUsers == null) {
                        _uiState.value = ChatUiState.Error("Empty response from server")
                    }
                } else if (cachedUsers == null) {
                    _uiState.value = ChatUiState.Error("Failed to load users")
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (requestGeneration == usersGeneration && cachedUsers == null) {
                    _uiState.value = ChatUiState.Error(
                        e.message ?: "Something went wrong"
                    )
                }
            } finally {
                if (requestGeneration == usersGeneration) {
                    isFetchingUsers = false
                }
            }
        }
    }

    fun clearUserCache() {
        usersGeneration++
        getUsersJob?.cancel()
        getUsersJob = null
        isFetchingUsers = false
        cachedUsers = null
        cachedUnseenMessages = emptyMap()
        _uiState.value = ChatUiState.Idle
    }

    fun selectUser(user: User) {

        lastSelectedUser = user
        conversationGeneration++
        isLoadingOlderMessages = false
        isNavigatingToMessage = false
        resetSearchState()

        viewModelScope.launch {

            _conversationState.value =
                ConversationUiState.Loading

            try {

                val response =
                    repository.getMessages(user._id)

                if (response.isSuccessful) {

                    val body = response.body()

                    if (body != null) {

                        _conversationState.value =
                            ConversationUiState.Success(
                                selectedUser = user,
                                messages = body.messages,
                                hasMore = body.hasMore,
                                nextCursor = body.nextCursor
                            )

                        cachedUnseenMessages = cachedUnseenMessages - user._id
                        if (cachedUsers != null) {
                            _uiState.value = ChatUiState.Success(
                                users = cachedUsers!!,
                                unseenMessages = cachedUnseenMessages
                            )
                        } else {
                            val currentUsersState = _uiState.value
                            if (currentUsersState is ChatUiState.Success) {
                                _uiState.value = currentUsersState.copy(
                                    unseenMessages = cachedUnseenMessages
                                )
                            }
                        }

                    } else {

                        _conversationState.value =
                            ConversationUiState.Error(
                                message = "Empty response from server",
                                selectedUser = user
                            )
                    }

                } else {

                    _conversationState.value =
                        ConversationUiState.Error(
                            message = "Failed to load messages",
                            selectedUser = user
                        )
                }

            } catch (e: Exception) {

                _conversationState.value =
                    ConversationUiState.Error(
                        message = e.message
                            ?: "Something went wrong",
                        selectedUser = user
                    )
            }
        }
    }

    fun retryConversation() {
        if (_conversationState.value is ConversationUiState.Loading) return
        val user = lastSelectedUser ?: return
        selectUser(user)
    }


    fun loadOlderMessages() {
        val currentState = _conversationState.value

        if (currentState !is ConversationUiState.Success) return
        if (!currentState.hasMore) return
        if (isLoadingOlderMessages) return

        val userId = currentState.selectedUser._id
        val cursor = currentState.nextCursor ?: return
        val requestGeneration = conversationGeneration

        isLoadingOlderMessages = true

        _conversationState.value = currentState.copy(
            isLoadingOlderMessages = true
        )

        viewModelScope.launch {
            try {
                val response = repository.getMessages(
                    userId = userId,
                    before = cursor
                )

                if (response.isSuccessful) {
                    val body = response.body() ?: return@launch

                    val latestState = _conversationState.value

                    if (
                        requestGeneration != conversationGeneration ||
                        latestState !is ConversationUiState.Success ||
                        latestState.selectedUser._id != userId
                    ) {
                        return@launch
                    }

                    val existingIds = latestState.messages
                        .map { it._id }
                        .toSet()

                    val olderMessages = body.messages.filter {
                        it._id !in existingIds
                    }

                    _conversationState.value = latestState.copy(
                        messages = olderMessages + latestState.messages,
                        hasMore = body.hasMore,
                        nextCursor = body.nextCursor
                    )
                }
            } catch (e: Exception) {
                // Keep existing messages; allow retry later.
            } finally {
                if (requestGeneration == conversationGeneration) {
                    isLoadingOlderMessages = false

                    val latestState = _conversationState.value

                    if (latestState is ConversationUiState.Success) {
                        _conversationState.value = latestState.copy(
                            isLoadingOlderMessages = false
                        )
                    }
                }
            }
        }
    }


    fun closeConversation() {
        conversationGeneration++
        isLoadingOlderMessages = false
        isNavigatingToMessage = false
        resetSearchState()
        _conversationState.value = ConversationUiState.Idle
    }

    fun onSearchQueryChanged(query: String) {
        searchJob?.cancel()
        searchJob = null

        if (query.isBlank()) {
            _searchState.value = SearchUiState(query = query)
            return
        }

        val currentState = _conversationState.value
        if (currentState !is ConversationUiState.Success) {
            _searchState.value = SearchUiState(
                query = query,
                isLoading = false,
                results = emptyList(),
                error = null
            )
            return
        }

        val userId = currentState.selectedUser._id
        val currentGeneration = conversationGeneration

        _searchState.value = _searchState.value.copy(
            query = query,
            isLoading = true,
            error = null
        )

        searchJob = viewModelScope.launch {
            delay(350)

            try {
                val response = repository.searchMessages(
                    userId = userId,
                    query = query
                )

                if (currentGeneration != conversationGeneration) {
                    return@launch
                }

                val latestState = _conversationState.value
                if (latestState !is ConversationUiState.Success ||
                    latestState.selectedUser._id != userId
                ) {
                    return@launch
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        _searchState.value = _searchState.value.copy(
                            isLoading = false,
                            results = body.messages,
                            error = null
                        )
                    } else {
                        _searchState.value = _searchState.value.copy(
                            isLoading = false,
                            results = emptyList(),
                            error = "Failed to search messages"
                        )
                    }
                } else {
                    _searchState.value = _searchState.value.copy(
                        isLoading = false,
                        results = emptyList(),
                        error = "Failed to search messages"
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    throw e
                }
                if (currentGeneration == conversationGeneration) {
                    _searchState.value = _searchState.value.copy(
                        isLoading = false,
                        results = emptyList(),
                        error = e.message ?: "Failed to search messages"
                    )
                }
            }
        }
    }

    fun searchMessages(query: String) {
        onSearchQueryChanged(query)
    }

    fun updateSearchQuery(query: String) {
        onSearchQueryChanged(query)
    }

    private fun resetSearchState() {
        searchJob?.cancel()
        searchJob = null
        _searchState.value = SearchUiState()
    }

    fun navigateToMessage(messageId: String) {
        val currentState = _conversationState.value
        if (currentState !is ConversationUiState.Success) return

        if (currentState.messages.any { it._id == messageId }) {
            _conversationState.value = currentState.copy(
                targetMessageId = messageId
            )
            return
        }

        if (!currentState.hasMore || currentState.nextCursor == null || isNavigatingToMessage) {
            return
        }

        val userId = currentState.selectedUser._id
        val requestGeneration = conversationGeneration
        isNavigatingToMessage = true

        _conversationState.value = currentState.copy(
            isLoadingOlderMessages = true
        )

        viewModelScope.launch {
            try {
                var currentCursor = currentState.nextCursor
                var currentHasMore = currentState.hasMore

                while (currentHasMore && currentCursor != null) {
                    if (requestGeneration != conversationGeneration) {
                        return@launch
                    }

                    val latestState = _conversationState.value
                    if (latestState !is ConversationUiState.Success ||
                        latestState.selectedUser._id != userId
                    ) {
                        return@launch
                    }

                    val response = repository.getMessages(
                        userId = userId,
                        before = currentCursor
                    )

                    if (requestGeneration != conversationGeneration) {
                        return@launch
                    }

                    if (!response.isSuccessful) {
                        break
                    }

                    val body = response.body() ?: break

                    val stateAfterResponse = _conversationState.value
                    if (stateAfterResponse !is ConversationUiState.Success ||
                        stateAfterResponse.selectedUser._id != userId
                    ) {
                        return@launch
                    }

                    val existingIds = stateAfterResponse.messages
                        .map { it._id }
                        .toSet()

                    val newOlderMessages = body.messages.filter {
                        it._id !in existingIds
                    }

                    val updatedMessages = newOlderMessages + stateAfterResponse.messages
                    currentHasMore = body.hasMore
                    currentCursor = body.nextCursor

                    val targetFound = updatedMessages.any { it._id == messageId }

                    _conversationState.value = stateAfterResponse.copy(
                        messages = updatedMessages,
                        hasMore = currentHasMore,
                        nextCursor = currentCursor,
                        targetMessageId = if (targetFound) messageId else null
                    )

                    if (targetFound) {
                        break
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    throw e
                }
            } finally {
                if (requestGeneration == conversationGeneration) {
                    isNavigatingToMessage = false
                    val finalState = _conversationState.value
                    if (finalState is ConversationUiState.Success) {
                        _conversationState.value = finalState.copy(
                            isLoadingOlderMessages = false
                        )
                    }
                }
            }
        }
    }

    fun clearTargetMessage() {
        val currentState = _conversationState.value
        if (currentState is ConversationUiState.Success && currentState.targetMessageId != null) {
            _conversationState.value = currentState.copy(
                targetMessageId = null
            )
        }
    }

    suspend fun sendMessage(
        text: String,
        image: MultipartBody.Part? = null
    ): Boolean {
        val currentState = _conversationState.value
        if (currentState !is ConversationUiState.Success) {
            return false
        }

        val trimmedText = text.trim()
        if (trimmedText.isBlank() && image == null) {
            return false
        }

        return try {
            val response = repository.sendMessage(
                userId = currentState.selectedUser._id,
                text = trimmedText,
                image = image
            )

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val latestState = _conversationState.value
                    if (latestState is ConversationUiState.Success) {
                        val updatedMessages = latestState.messages + body.newMessage
                        _conversationState.value = latestState.copy(
                            messages = updatedMessages
                        )
                    }
                    true
                } else {
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            if (e is CancellationException) {
                throw e
            }
            false
        }
    }

    suspend fun editMessage(messageId: String, newText: String): Boolean {
        val trimmedText = newText.trim()
        if (trimmedText.isBlank()) {
            return false
        }

        val currentState = _conversationState.value
        if (currentState !is ConversationUiState.Success) {
            return false
        }

        return try {
            val response = repository.editMessage(messageId = messageId, text = trimmedText)

            if (response.isSuccessful) {
                val updatedMessage = response.body()?.updatedMessage ?: return false

                val latestState = _conversationState.value
                if (latestState is ConversationUiState.Success) {
                    _conversationState.value = latestState.copy(
                        messages = latestState.messages.map { message ->
                            if (message._id == updatedMessage._id) {
                                updatedMessage
                            } else {
                                message
                            }
                        }
                    )
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            if (e is CancellationException) {
                throw e
            }
            false
        }
    }

    fun deleteMessage(messageId: String) {
        val currentState = _conversationState.value
        if (currentState !is ConversationUiState.Success) {
            return
        }

        viewModelScope.launch {
            try {
                val response = repository.deleteMessage(messageId)

                if (response.isSuccessful) {
                    val latestState = _conversationState.value
                    if (latestState is ConversationUiState.Success) {
                        _conversationState.value = latestState.copy(
                            messages = latestState.messages.filter { it._id != messageId }
                        )
                    }
                }
            } catch (e: Exception) {
                // Proper error handling will be added
                // during the stability pass.
            }
        }
    }

    fun startTyping(receiverId: String) {
        SocketManager.emitTyping(receiverId)
    }

    fun stopTyping(receiverId: String) {
        SocketManager.emitStopTyping(receiverId)
    }
}
