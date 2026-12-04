package com.tanmay.lumo.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tanmay.lumo.data.model.User
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tanmay.lumo.ui.profile.ProfileScreen
import com.tanmay.lumo.ui.profile.ProfileViewModel

@Composable
fun HomeScreen(
    chatViewModel: ChatViewModel,
    currentUser: User?,
    onLogout: () -> Unit,
    onUpdateCurrentUser: (User) -> Unit
) {

    val uiState by chatViewModel.uiState.collectAsState()
    val conversationState by chatViewModel.conversationState.collectAsState()
    val searchState by chatViewModel.searchState.collectAsState()
    val onlineUsers by chatViewModel.onlineUsers.collectAsState()
    val typingUsers by chatViewModel.typingUsers.collectAsState()

    var isProfileOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        chatViewModel.getUsers()
    }

    if (isProfileOpen && currentUser != null) {
        val profileViewModel: ProfileViewModel = viewModel()
        ProfileScreen(
            profileViewModel = profileViewModel,
            currentUser = currentUser,
            onBack = { isProfileOpen = false },
            onSaveSuccess = { updatedUser ->
                onUpdateCurrentUser(updatedUser)
                isProfileOpen = false
            }
        )
        return
    }

    if (conversationState !is ConversationUiState.Idle) {

        ConversationScreen(
            state = conversationState,
            searchState = searchState,
            onSearchQueryChanged = { query ->
                chatViewModel.onSearchQueryChanged(query)
            },
            onBack = { chatViewModel.closeConversation() },
            onSendMessage = { text, image ->
                chatViewModel.sendMessage(
                    text = text,
                    image = image
                )
            },
            onlineUsers = onlineUsers,
            typingUsers = typingUsers,
            onTyping = { receiverId ->
                chatViewModel.startTyping(receiverId)
            },
            onEditMessage = { messageId, newText ->
                chatViewModel.editMessage(
                    messageId = messageId,
                    newText = newText
                )
            },
            onDeleteMessage = { messageId ->
                chatViewModel.deleteMessage(messageId)
            },
            onStopTyping = { receiverId ->
                chatViewModel.stopTyping(receiverId)
            },
            onLoadOlderMessages = {
                chatViewModel.loadOlderMessages()
            },
            onNavigateToMessage = { messageId ->
                chatViewModel.navigateToMessage(messageId)
            },
            onClearTargetMessage = {
                chatViewModel.clearTargetMessage()
            },
        )

        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "Lumo",
                style = MaterialTheme.typography.headlineMedium
            )

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { isProfileOpen = true }
                ) {
                    Text("Edit Profile")
                }

                TextButton(
                    onClick = onLogout
                ) {
                    Text("Logout")
                }
            }
        }

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        when (val state = uiState) {

            ChatUiState.Idle,
            ChatUiState.Loading -> {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is ChatUiState.Error -> {

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error
                    )

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    Button(
                        onClick = {
                            chatViewModel.getUsers()
                        }
                    ) {
                        Text("Retry")
                    }
                }
            }

            is ChatUiState.Success -> {

                LazyColumn(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    items(
                        items = state.users,
                        key = { user -> user._id }
                    ) { user ->

                        UserItem(
                            user = user,
                            unseenCount =
                                state.unseenMessages[user._id] ?: 0,
                            isOnline = user._id in onlineUsers,
                            onClick = {
                                chatViewModel.selectUser(user)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserItem(
    user: User,
    unseenCount: Int,
    isOnline: Boolean,
    onClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            }
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = user.fullName,
                    style =
                        MaterialTheme.typography.titleMedium
                )

                if (isOnline) {
                    Text(
                        text = "Online",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!user.bio.isNullOrBlank()) {

                    Spacer(
                        modifier = Modifier.height(4.dp)
                    )

                    Text(
                        text = user.bio,
                        style =
                            MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (unseenCount > 0) {

                Badge {
                    Text(
                        text = unseenCount.toString()
                    )
                }
            }
        }
    }
}