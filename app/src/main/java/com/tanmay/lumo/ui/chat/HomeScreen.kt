package com.tanmay.lumo.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.tanmay.lumo.data.model.User
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tanmay.lumo.ui.common.UserAvatar
import com.tanmay.lumo.ui.profile.ProfileScreen
import com.tanmay.lumo.ui.profile.ProfileViewModel

private val SearchIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Search",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color(0xFFA1A1AA))) {
            moveTo(15.5f, 14f)
            horizontalLineToRelative(-0.79f)
            lineToRelative(-0.28f, -0.27f)
            curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f)
            curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
            curveTo(5.91f, 3f, 3f, 5.91f, 3f, 9.5f)
            curveTo(3f, 13.09f, 5.91f, 16f, 9.5f, 16f)
            curveTo(11.11f, 16f, 12.59f, 15.41f, 13.73f, 14.43f)
            lineToRelative(0.27f, 0.28f)
            lineToRelative(0f, 0.79f)
            lineToRelative(5f, 4.99f)
            lineToRelative(1.49f, -1.49f)
            lineToRelative(-4.99f, -5f)
            close()
            moveTo(9.5f, 14f)
            curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
            curveTo(5f, 7.01f, 7.01f, 5f, 9.5f, 5f)
            curveTo(11.99f, 5f, 14f, 7.01f, 14f, 9.5f)
            curveTo(14f, 11.99f, 11.99f, 14f, 9.5f, 14f)
            close()
        }
    }.build()

private val CloseIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Close",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color(0xFFA1A1AA))) {
            moveTo(19f, 6.41f)
            lineTo(17.59f, 5f)
            lineTo(12f, 10.59f)
            lineTo(6.41f, 5f)
            lineTo(5f, 6.41f)
            lineTo(10.59f, 12f)
            lineTo(5f, 17.59f)
            lineTo(6.41f, 19f)
            lineTo(12f, 13.41f)
            lineTo(17.59f, 19f)
            lineTo(19f, 17.59f)
            lineTo(13.41f, 12f)
            close()
        }
    }.build()

private val MoreVerticalIcon: ImageVector
    get() = ImageVector.Builder(
        name = "MoreVertical",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 8f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            close()
            moveTo(12f, 10f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            close()
            moveTo(12f, 16f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            close()
        }
    }.build()

private val EditIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Edit",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 17.25f)
            verticalLineTo(21f)
            horizontalLineToRelative(3.75f)
            lineTo(17.81f, 9.94f)
            lineToRelative(-3.75f, -3.75f)
            lineTo(3f, 17.25f)
            close()
            moveTo(20.71f, 7.04f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
            lineToRelative(-2.34f, -2.34f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
            lineToRelative(-1.83f, 1.83f)
            lineToRelative(3.75f, 3.75f)
            lineToRelative(1.83f, -1.83f)
            close()
        }
    }.build()

private val LogOutIcon: ImageVector
    get() = ImageVector.Builder(
        name = "LogOut",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(17f, 7f)
            lineToRelative(-1.41f, 1.41f)
            lineTo(18.17f, 11f)
            horizontalLineTo(8f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(10.17f)
            lineToRelative(-2.58f, 2.58f)
            lineTo(17f, 17f)
            lineToRelative(5f, -5f)
            close()
            moveTo(4f, 5f)
            horizontalLineToRelative(8f)
            verticalLineTo(3f)
            horizontalLineTo(4f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            verticalLineToRelative(14f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(8f)
            verticalLineToRelative(-2f)
            horizontalLineTo(4f)
            verticalLineTo(5f)
            close()
        }
    }.build()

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
    var searchQuery by remember { mutableStateOf("") }
    var isMenuOpen by remember { mutableStateOf(false) }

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
            onRetry = { chatViewModel.retryConversation() },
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
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFF5F5F7)
            )

            Box {
                IconButton(
                    onClick = { isMenuOpen = true }
                ) {
                    Icon(
                        imageVector = MoreVerticalIcon,
                        contentDescription = "More options",
                        tint = Color(0xFFA1A1AA)
                    )
                }

                DropdownMenu(
                    expanded = isMenuOpen,
                    onDismissRequest = { isMenuOpen = false },
                    modifier = Modifier
                        .background(Color(0xFF121318))
                        .border(BorderStroke(1.dp, Color(0x14FFFFFF)), RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = EditIcon,
                                    contentDescription = null,
                                    tint = Color(0xFFF5F5F7),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Edit Profile",
                                    color = Color(0xFFF5F5F7),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        },
                        onClick = {
                            isMenuOpen = false
                            isProfileOpen = true
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = LogOutIcon,
                                    contentDescription = null,
                                    tint = Color(0xFFF87171),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Logout",
                                    color = Color(0xFFF87171),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        },
                        onClick = {
                            isMenuOpen = false
                            onLogout()
                        }
                    )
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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF8B5CF6),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Loading conversations...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )
                    }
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
                        color = Color(0xFFF87171),
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    Button(
                        onClick = {
                            chatViewModel.getUsers()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF8B5CF6),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Retry")
                    }
                }
            }

            is ChatUiState.Success -> {

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("Search users...", color = Color(0xFF71717A))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0x0CFFFFFF),
                        unfocusedContainerColor = Color(0x0CFFFFFF),
                        focusedBorderColor = Color(0x21FFFFFF),
                        unfocusedBorderColor = Color(0x14FFFFFF),
                        focusedTextColor = Color(0xFFF5F5F7),
                        unfocusedTextColor = Color(0xFFF5F5F7)
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = SearchIcon,
                            contentDescription = null,
                            tint = Color(0xFFA1A1AA)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" }
                            ) {
                                Icon(
                                    imageVector = CloseIcon,
                                    contentDescription = "Clear search",
                                    tint = Color(0xFFA1A1AA)
                                )
                            }
                        }
                    }
                )

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                val trimmedQuery = searchQuery.trim()
                val filteredUsers = if (trimmedQuery.isBlank()) {
                    state.users
                } else {
                    state.users.filter { user ->
                        user.fullName.contains(trimmedQuery, ignoreCase = true)
                    }
                }

                if (state.users.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No conversations available.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )
                    }
                } else if (filteredUsers.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No users match your search.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = filteredUsers,
                            key = { user -> user._id }
                        ) { user ->
                            UserItem(
                                user = user,
                                unseenCount = state.unseenMessages[user._id] ?: 0,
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
            },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0x14FFFFFF)),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF121318)
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            UserAvatar(
                profilePicUrl = user.profilePic,
                fullName = user.fullName,
                size = 48.dp
            )

            Spacer(
                modifier = Modifier.width(12.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = user.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFF5F5F7)
                )

                if (isOnline) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(8.dp),
                            shape = CircleShape,
                            color = Color(0xFF4ADE80)
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Online",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF4ADE80)
                        )
                    }
                }

                if (!user.bio.isNullOrBlank()) {

                    Spacer(
                        modifier = Modifier.height(4.dp)
                    )

                    Text(
                        text = user.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA1A1AA)
                    )
                }
            }

            if (unseenCount > 0) {

                Badge(
                    containerColor = Color(0xFF8B5CF6),
                    contentColor = Color.White
                ) {
                    Text(
                        text = unseenCount.toString()
                    )
                }
            }
        }
    }
}
