package com.tanmay.lumo.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanmay.lumo.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.data.remote.SocketManager
import java.util.concurrent.atomic.AtomicLong
import okhttp3.MultipartBody

data class CachedConversation(
    val user: User,
    val messages: List<Message>,
    val hasMore: Boolean,
    val nextCursor: String?,
    val isPaginated: Boolean = false,
    val lastAccessedTime: Long = System.currentTimeMillis(),
    val cacheInstanceId: Long = 0L
)

class ChatViewModel(
    private val repository: ChatRepository
) : ViewModel() {

    private val cacheIdGenerator = AtomicLong(0L)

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
    private var socketSessionGeneration = 0
    private var currentUserId: String? = null
    private val sessionLock = Any()

    fun setLoggedInUserId(userId: String?) {
        synchronized(sessionLock) {
            if (this.currentUserId != userId) {
                this.currentUserId = userId
                socketSessionGeneration++
                val newSessionGen = socketSessionGeneration
                if (userId != null) {
                    setupSocketListeners(newSessionGen)
                }
            }
        }
    }

    private fun isSessionValid(sessionGen: Int): Boolean {
        return currentUserId != null && socketSessionGeneration == sessionGen
    }

    private var cachedUsers: List<User>? = null
    private var cachedUnseenMessages: Map<String, Int> = emptyMap()
    private var isFetchingUsers = false
    private var getUsersJob: Job? = null

    private val cachedConversations = LinkedHashMap<String, CachedConversation>(16, 0.75f, true)
    private var refreshCounter = 0
    private val activeRefreshGenerations = mutableMapOf<String, Int>()
    private val pendingDeletedMessageIds = mutableMapOf<String, MutableSet<String>>()
    private val localEditedMessages = mutableMapOf<String, Message>()

    private fun markMessageDeleted(userId: String, messageId: String) {
        pendingDeletedMessageIds.getOrPut(userId) { mutableSetOf() }.add(messageId)
        localEditedMessages.remove(messageId)
    }

    private fun isMessageDeleted(userId: String, messageId: String): Boolean {
        return pendingDeletedMessageIds[userId]?.contains(messageId) == true
    }

    private fun updateConversationCacheAndState(
        targetUser: User,
        messages: List<Message>,
        hasMore: Boolean,
        nextCursor: String?,
        isPaginated: Boolean = false,
        existingCacheInstanceId: Long? = null
    ) {
        val existingEntry = cachedConversations[targetUser._id]
        val finalIsPaginated = isPaginated || (existingEntry?.isPaginated == true)
        val finalCacheInstanceId = existingCacheInstanceId ?: existingEntry?.cacheInstanceId ?: cacheIdGenerator.incrementAndGet()

        val entry = CachedConversation(
            user = targetUser,
            messages = messages,
            hasMore = hasMore,
            nextCursor = nextCursor,
            isPaginated = finalIsPaginated,
            lastAccessedTime = System.currentTimeMillis(),
            cacheInstanceId = finalCacheInstanceId
        )
        cachedConversations[targetUser._id] = entry
        trimConversationCache()

        val activeState = _conversationState.value
        val isTargetActive = when (activeState) {
            is ConversationUiState.Success -> activeState.selectedUser._id == targetUser._id
            is ConversationUiState.Loading -> lastSelectedUser?._id == targetUser._id
            is ConversationUiState.Error -> activeState.selectedUser?._id == targetUser._id
            is ConversationUiState.Idle -> false
        }

        if (isTargetActive) {
            val existingSuccess = activeState as? ConversationUiState.Success
            _conversationState.value = ConversationUiState.Success(
                selectedUser = targetUser,
                messages = messages,
                hasMore = hasMore,
                nextCursor = nextCursor,
                isLoadingOlderMessages = existingSuccess?.isLoadingOlderMessages ?: false,
                targetMessageId = existingSuccess?.targetMessageId
            )
        }
    }

    private fun updateCachedConversationIfExists(
        conversationUserId: String,
        updateBlock: (CachedConversation) -> CachedConversation
    ) {
        val cached = cachedConversations[conversationUserId] ?: return
        val updated = updateBlock(cached)
        cachedConversations[conversationUserId] = updated

        val activeState = _conversationState.value
        if (activeState is ConversationUiState.Success && activeState.selectedUser._id == conversationUserId) {
            _conversationState.value = activeState.copy(
                selectedUser = activeState.selectedUser,
                messages = updated.messages,
                hasMore = updated.hasMore,
                nextCursor = updated.nextCursor
            )
        }
    }

    private fun findConversationUserIdForMessage(messageId: String): String? {
        val activeState = _conversationState.value
        if (activeState is ConversationUiState.Success && activeState.messages.any { it._id == messageId }) {
            return activeState.selectedUser._id
        }

        return cachedConversations.entries.firstOrNull { (_, cached) ->
            cached.messages.any { it._id == messageId }
        }?.key
    }

    private fun trimConversationCache() {
        val activeUserId = (_conversationState.value as? ConversationUiState.Success)?.selectedUser?._id
        while (cachedConversations.size > 10) {
            val evictKey = cachedConversations.entries.firstOrNull { it.key != activeUserId }?.key
            if (evictKey != null) {
                cachedConversations.remove(evictKey)
                pendingDeletedMessageIds.remove(evictKey)
            } else {
                break
            }
        }
    }

    private fun triggerBackgroundRefresh(user: User) {
        val targetUserId = user._id
        if (activeRefreshGenerations.containsKey(targetUserId)) return

        val currentRefreshGen = ++refreshCounter
        activeRefreshGenerations[targetUserId] = currentRefreshGen

        val requestUsersGen = usersGeneration
        val capturedCacheInstanceId = cachedConversations[targetUserId]?.cacheInstanceId

        viewModelScope.launch {
            try {
                val response = repository.getMessages(targetUserId)

                if (requestUsersGen != usersGeneration) {
                    return@launch
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        reconcileAndMergeRefresh(
                            targetUser = user,
                            freshMessages = body.messages,
                            freshHasMore = body.hasMore,
                            freshNextCursor = body.nextCursor,
                            requestUsersGen = requestUsersGen,
                            capturedCacheInstanceId = capturedCacheInstanceId
                        )
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                if (activeRefreshGenerations[targetUserId] == currentRefreshGen) {
                    activeRefreshGenerations.remove(targetUserId)
                }
            }
        }
    }

    private fun reconcileAndMergeRefresh(
        targetUser: User,
        freshMessages: List<Message>,
        freshHasMore: Boolean,
        freshNextCursor: String?,
        requestUsersGen: Int,
        capturedCacheInstanceId: Long?
    ) {
        synchronized(sessionLock) {
            if (requestUsersGen != usersGeneration) return

            val userId = targetUser._id
            val existingCached = cachedConversations[userId]
            val activeState = _conversationState.value
            val isActiveConversation = activeState is ConversationUiState.Success && activeState.selectedUser._id == userId

            if (existingCached == null && !isActiveConversation) {
                return
            }

            if (
                existingCached != null &&
                existingCached.cacheInstanceId != capturedCacheInstanceId
            ) {
                return
            }

            val existingMessages = existingCached?.messages ?: (activeState as ConversationUiState.Success).messages

            val isDeepPaginated = existingCached?.isPaginated == true

            if (existingMessages.isEmpty()) {
                val nonDeletedFresh = freshMessages.filter { !isMessageDeleted(userId, it._id) }
                updateConversationCacheAndState(
                    targetUser = targetUser,
                    messages = nonDeletedFresh,
                    hasMore = freshHasMore,
                    nextCursor = freshNextCursor,
                    isPaginated = false,
                    existingCacheInstanceId = existingCached?.cacheInstanceId
                )
                return
            }

            val messageMap = existingMessages
                .filter { !isMessageDeleted(userId, it._id) }
                .associateBy { it._id }
                .toMutableMap()

            freshMessages.forEach { freshMsg ->
                if (!isMessageDeleted(userId, freshMsg._id)) {
                    val existing = messageMap[freshMsg._id]
                    val localEdited = localEditedMessages[freshMsg._id]

                    val finalMessage = when {
                        localEdited != null -> {
                            val isServerReflectingEdit = freshMsg.edited && freshMsg.text == localEdited.text
                            val isStrictlyNewerRemoteEdit = freshMsg.edited && freshMsg.updatedAt > localEdited.updatedAt && freshMsg.text != localEdited.text

                            if (isServerReflectingEdit || isStrictlyNewerRemoteEdit) {
                                localEditedMessages.remove(freshMsg._id)
                                freshMsg
                            } else {
                                localEdited
                            }
                        }
                        existing != null && existing.edited && !freshMsg.edited -> freshMsg.copy(
                            text = existing.text,
                            edited = true,
                            seen = freshMsg.seen || existing.seen
                        )
                        existing != null -> freshMsg.copy(
                            seen = freshMsg.seen || existing.seen
                        )
                        else -> freshMsg
                    }

                    messageMap[freshMsg._id] = finalMessage
                }
            }

            val mergedMessages = messageMap.values
                .filter { !isMessageDeleted(userId, it._id) }
                .sortedBy { it.createdAt }

            val finalHasMore = if (isDeepPaginated) {
                existingCached?.hasMore ?: freshHasMore
            } else {
                freshHasMore
            }

            val finalNextCursor = if (isDeepPaginated) {
                existingCached?.nextCursor ?: freshNextCursor
            } else {
                freshNextCursor
            }

            updateConversationCacheAndState(
                targetUser = targetUser,
                messages = mergedMessages,
                hasMore = finalHasMore,
                nextCursor = finalNextCursor,
                isPaginated = isDeepPaginated,
                existingCacheInstanceId = existingCached?.cacheInstanceId
            )
        }
    }

    private val _searchState = MutableStateFlow(SearchUiState())

    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    val searchUiState: StateFlow<SearchUiState> = searchState

    private var searchJob: Job? = null

    init {
        setupSocketListeners(socketSessionGeneration)
    }

    private fun setupSocketListeners(sessionGen: Int) {
        SocketManager.setOnNewMessageListener { message ->
            synchronized(sessionLock) {
                if (!isSessionValid(sessionGen)) return@setOnNewMessageListener

                val activeUserId = currentUserId ?: return@setOnNewMessageListener
                val conversationUserId = if (message.senderId == activeUserId) {
                    message.receiverId
                } else {
                    message.senderId
                }

                val isIncoming = message.senderId != activeUserId
                val activeState = _conversationState.value
                val isCurrentActiveChat = activeState is ConversationUiState.Success &&
                        activeState.selectedUser._id == conversationUserId

                if (isCurrentActiveChat && activeState is ConversationUiState.Success) {
                    val currentMessages = activeState.messages
                    val alreadyExists = currentMessages.any { it._id == message._id }
                    val isDeleted = isMessageDeleted(conversationUserId, message._id)

                    if (!alreadyExists && !isDeleted) {
                        val updatedMessages = currentMessages + message
                        updateConversationCacheAndState(
                            targetUser = activeState.selectedUser,
                            messages = updatedMessages,
                            hasMore = activeState.hasMore,
                            nextCursor = activeState.nextCursor
                        )
                    }

                    if (isIncoming && !isDeleted) {
                        viewModelScope.launch {
                            val valid = synchronized(sessionLock) {
                                isSessionValid(sessionGen)
                            }
                            if (!valid) return@launch

                            try {
                                repository.markMessageAsSeen(message._id)
                            } catch (e: Exception) {
                                // Handle later
                            }
                        }
                    }
                } else {
                    val isDeleted = isMessageDeleted(conversationUserId, message._id)
                    if (isIncoming && !isDeleted) {
                        val currentCount = cachedUnseenMessages[conversationUserId] ?: 0
                        val newCount = currentCount + 1
                        cachedUnseenMessages = cachedUnseenMessages + (conversationUserId to newCount)
                    }

                    updateCachedConversationIfExists(conversationUserId) { cached ->
                        val alreadyExists = cached.messages.any { it._id == message._id }
                        if (!alreadyExists && !isDeleted) {
                            cached.copy(messages = cached.messages + message)
                        } else {
                            cached
                        }
                    }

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
        }

        SocketManager.setOnMessageEditedListener { messageId, text, edited, updatedAt ->
            synchronized(sessionLock) {
                if (!isSessionValid(sessionGen)) return@setOnMessageEditedListener

                val targetUserId = findConversationUserIdForMessage(messageId) ?: return@setOnMessageEditedListener

                updateCachedConversationIfExists(targetUserId) { cached ->
                    val updatedMessages = cached.messages.map { msg ->
                        if (msg._id == messageId) {
                            val editedMsg = msg.copy(
                                text = text,
                                edited = edited,
                                updatedAt = updatedAt ?: msg.updatedAt
                            )
                            localEditedMessages[messageId] = editedMsg
                            editedMsg
                        } else {
                            msg
                        }
                    }
                    cached.copy(messages = updatedMessages)
                }
            }
        }

        SocketManager.setOnMessageDeletedListener { messageId ->
            synchronized(sessionLock) {
                if (!isSessionValid(sessionGen)) return@setOnMessageDeletedListener

                val targetUserId = findConversationUserIdForMessage(messageId) ?: return@setOnMessageDeletedListener

                markMessageDeleted(targetUserId, messageId)
                updateCachedConversationIfExists(targetUserId) { cached ->
                    val updatedMessages = cached.messages.filter { it._id != messageId }
                    cached.copy(messages = updatedMessages)
                }
            }
        }

        SocketManager.setOnMessageSeenListener { messageId ->
            synchronized(sessionLock) {
                if (!isSessionValid(sessionGen)) return@setOnMessageSeenListener

                val targetUserId = findConversationUserIdForMessage(messageId) ?: return@setOnMessageSeenListener

                updateCachedConversationIfExists(targetUserId) { cached ->
                    val updatedMessages = cached.messages.map { msg ->
                        if (msg._id == messageId) {
                            msg.copy(seen = true)
                        } else {
                            msg
                        }
                    }
                    cached.copy(messages = updatedMessages)
                }
            }
        }

        SocketManager.setOnOnlineUsersListener { users ->
            synchronized(sessionLock) {
                if (!isSessionValid(sessionGen)) return@setOnOnlineUsersListener
                _onlineUsers.value = users.toSet()
            }
        }

        SocketManager.setOnTypingListener { userId ->
            synchronized(sessionLock) {
                if (!isSessionValid(sessionGen)) return@setOnTypingListener
                _typingUsers.value = _typingUsers.value + userId
            }
        }

        SocketManager.setOnStopTypingListener { userId ->
            synchronized(sessionLock) {
                if (!isSessionValid(sessionGen)) return@setOnStopTypingListener
                _typingUsers.value = _typingUsers.value - userId
            }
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
        synchronized(sessionLock) {
            socketSessionGeneration++
            currentUserId = null
            usersGeneration++
            conversationGeneration++
            getUsersJob?.cancel()
            getUsersJob = null
            isFetchingUsers = false
            activeRefreshGenerations.clear()
            pendingDeletedMessageIds.clear()
            localEditedMessages.clear()
            cachedUsers = null
            cachedUnseenMessages = emptyMap()
            cachedConversations.clear()
            _uiState.value = ChatUiState.Idle
            _conversationState.value = ConversationUiState.Idle
        }
    }

    fun selectUser(user: User) {
        lastSelectedUser = user
        conversationGeneration++
        isLoadingOlderMessages = false
        isNavigatingToMessage = false
        resetSearchState()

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

        _conversationState.value = ConversationUiState.Loading

        val cached = cachedConversations[user._id]
        if (cached != null) {
            updateConversationCacheAndState(
                targetUser = cached.user,
                messages = cached.messages,
                hasMore = cached.hasMore,
                nextCursor = cached.nextCursor
            )
            triggerBackgroundRefresh(user)
            return
        }

        val requestGeneration = conversationGeneration
        val targetUserId = user._id

        viewModelScope.launch {
            _conversationState.value = ConversationUiState.Loading

            try {
                val response = repository.getMessages(targetUserId)

                if (response.isSuccessful) {
                    val body = response.body()

                    if (body != null) {
                        updateConversationCacheAndState(
                            targetUser = user,
                            messages = body.messages,
                            hasMore = body.hasMore,
                            nextCursor = body.nextCursor
                        )
                    } else if (requestGeneration == conversationGeneration) {
                        _conversationState.value = ConversationUiState.Error(
                            message = "Empty response from server",
                            selectedUser = user
                        )
                    }
                } else if (requestGeneration == conversationGeneration) {
                    _conversationState.value = ConversationUiState.Error(
                        message = "Failed to load messages",
                        selectedUser = user
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (requestGeneration == conversationGeneration) {
                    _conversationState.value = ConversationUiState.Error(
                        message = e.message ?: "Something went wrong",
                        selectedUser = user
                    )
                }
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

        val targetUser = currentState.selectedUser
        val userId = targetUser._id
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

                    val existingMessages = cachedConversations[userId]?.messages
                        ?: (_conversationState.value as? ConversationUiState.Success)?.messages
                        ?: emptyList()

                    val existingIds = existingMessages.map { it._id }.toSet()
                    val olderMessages = body.messages.filter { it._id !in existingIds && !isMessageDeleted(userId, it._id) }
                    val mergedMessages = olderMessages + existingMessages

                    updateConversationCacheAndState(
                        targetUser = targetUser,
                        messages = mergedMessages,
                        hasMore = body.hasMore,
                        nextCursor = body.nextCursor,
                        isPaginated = true
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                if (requestGeneration == conversationGeneration) {
                    isLoadingOlderMessages = false

                    val latestState = _conversationState.value

                    if (latestState is ConversationUiState.Success && latestState.selectedUser._id == userId) {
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

                    val existingMessages = cachedConversations[userId]?.messages
                        ?: (_conversationState.value as? ConversationUiState.Success)?.messages
                        ?: emptyList()

                    val existingIds = existingMessages.map { it._id }.toSet()

                    val newOlderMessages = body.messages.filter {
                        it._id !in existingIds
                    }

                    val updatedMessages = newOlderMessages + existingMessages
                    currentHasMore = body.hasMore
                    currentCursor = body.nextCursor

                    val targetFound = updatedMessages.any { it._id == messageId }

                    updateConversationCacheAndState(
                        targetUser = stateAfterResponse.selectedUser,
                        messages = updatedMessages,
                        hasMore = currentHasMore,
                        nextCursor = currentCursor,
                        isPaginated = true
                    )

                    if (requestGeneration == conversationGeneration) {
                        val latestState = _conversationState.value
                        if (latestState is ConversationUiState.Success && latestState.selectedUser._id == userId) {
                            _conversationState.value = latestState.copy(
                                targetMessageId = if (targetFound) messageId else null
                            )
                        }
                    }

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

        val targetUser = currentState.selectedUser
        val userId = targetUser._id
        val trimmedText = text.trim()

        if (trimmedText.isBlank() && image == null) {
            return false
        }

        return try {
            val response = repository.sendMessage(
                userId = userId,
                text = trimmedText,
                image = image
            )

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val existingMessages = cachedConversations[userId]?.messages
                        ?: (_conversationState.value as? ConversationUiState.Success)?.messages
                        ?: emptyList()

                    val alreadyExists = existingMessages.any { it._id == body.newMessage._id }
                    val updatedMessages = if (alreadyExists) existingMessages else existingMessages + body.newMessage

                    val existingHasMore = cachedConversations[userId]?.hasMore ?: currentState.hasMore
                    val existingNextCursor = cachedConversations[userId]?.nextCursor ?: currentState.nextCursor

                    updateConversationCacheAndState(
                        targetUser = targetUser,
                        messages = updatedMessages,
                        hasMore = existingHasMore,
                        nextCursor = existingNextCursor
                    )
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

        val targetUser = currentState.selectedUser
        val userId = targetUser._id

        return try {
            val response = repository.editMessage(messageId = messageId, text = trimmedText)

            if (response.isSuccessful) {
                val updatedMessage = response.body()?.updatedMessage ?: return false
                localEditedMessages[messageId] = updatedMessage

                val existingMessages = cachedConversations[userId]?.messages
                    ?: (_conversationState.value as? ConversationUiState.Success)?.messages
                    ?: emptyList()

                val updatedList = existingMessages.map { message ->
                    if (message._id == updatedMessage._id) updatedMessage else message
                }

                val existingHasMore = cachedConversations[userId]?.hasMore ?: currentState.hasMore
                val existingNextCursor = cachedConversations[userId]?.nextCursor ?: currentState.nextCursor

                updateConversationCacheAndState(
                    targetUser = targetUser,
                    messages = updatedList,
                    hasMore = existingHasMore,
                    nextCursor = existingNextCursor
                )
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

        val targetUser = currentState.selectedUser
        val userId = targetUser._id
        markMessageDeleted(userId, messageId)

        viewModelScope.launch {
            try {
                val response = repository.deleteMessage(messageId)

                if (response.isSuccessful) {
                    val existingMessages = cachedConversations[userId]?.messages
                        ?: (_conversationState.value as? ConversationUiState.Success)?.messages
                        ?: emptyList()

                    val updatedList = existingMessages.filter { it._id != messageId }

                    val existingHasMore = cachedConversations[userId]?.hasMore ?: currentState.hasMore
                    val existingNextCursor = cachedConversations[userId]?.nextCursor ?: currentState.nextCursor

                    updateConversationCacheAndState(
                        targetUser = targetUser,
                        messages = updatedList,
                        hasMore = existingHasMore,
                        nextCursor = existingNextCursor
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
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
