package com.tanmay.lumo.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.ui.common.ImageViewerDialog
import com.tanmay.lumo.ui.common.UserAvatar
import com.tanmay.lumo.util.ImageValidationResult
import com.tanmay.lumo.util.ProfileImageUtil
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.content.consume
import androidx.compose.runtime.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import coil3.compose.AsyncImage
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import android.content.Context
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

private val SearchIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Search",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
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
        path(fill = SolidColor(Color.Black)) {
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

@Composable
fun ConversationScreen(
    state: ConversationUiState,
    searchState: SearchUiState,
    onSearchQueryChanged: (String) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSendMessage: (String, MultipartBody.Part?) -> Unit,
    onlineUsers: Set<String>,
    typingUsers: Set<String>,
    onTyping: (String) -> Unit,
    onStopTyping: (String) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onLoadOlderMessages: () -> Unit,
    onNavigateToMessage: (String) -> Unit,
    onClearTargetMessage: () -> Unit,
) {

    when (state) {

        ConversationUiState.Idle -> Unit

        ConversationUiState.Loading -> {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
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
                        text = "Loading messages...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA1A1AA)
                    )
                }
            }
        }

        is ConversationUiState.Error -> {

            BackHandler {
                onSearchQueryChanged("")
                onBack()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(16.dp),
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

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onSearchQueryChanged("")
                            onBack()
                        }
                    ) {
                        Text("Back", color = Color(0xFFA1A1AA))
                    }

                    Button(
                        onClick = onRetry,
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
        }

        is ConversationUiState.Success -> {

            ConversationContent(
                user = state.selectedUser,
                messages = state.messages,
                searchState = searchState,
                targetMessageId = state.targetMessageId,
                onSearchQueryChanged = onSearchQueryChanged,
                onBack = onBack,
                onSendMessage = onSendMessage,
                onEditMessage = onEditMessage,
                onDeleteMessage = onDeleteMessage,
                isOnline = state.selectedUser._id in onlineUsers,
                isTyping = state.selectedUser._id in typingUsers,
                onTyping = onTyping,
                onStopTyping = onStopTyping,
                onLoadOlderMessages = onLoadOlderMessages,
                isLoadingOlderMessages = state.isLoadingOlderMessages,
                hasMore = state.hasMore,
                onNavigateToMessage = onNavigateToMessage,
                onClearTargetMessage = onClearTargetMessage,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationContent(
    user: User,
    messages: List<Message>,
    searchState: SearchUiState,
    targetMessageId: String?,
    onSearchQueryChanged: (String) -> Unit,
    onBack: () -> Unit,
    onSendMessage: (String, MultipartBody.Part?) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    isOnline: Boolean,
    isTyping: Boolean,
    onTyping: (String) -> Unit,
    onStopTyping: (String) -> Unit,
    onLoadOlderMessages: () -> Unit,
    isLoadingOlderMessages: Boolean,
    hasMore: Boolean,
    onNavigateToMessage: (String) -> Unit,
    onClearTargetMessage: () -> Unit,
) {

    var isSearchActive by remember {
        mutableStateOf(false)
    }

    var messageText by remember {
        mutableStateOf("")
    }

    var selectedImageUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var editingMessageId by remember {
        mutableStateOf<String?>(null)
    }

    var highlightedMessageId by remember {
        mutableStateOf<String?>(null)
    }

    var messageToDelete by remember {
        mutableStateOf<Message?>(null)
    }

    var activeImageViewerUrl by remember {
        mutableStateOf<String?>(null)
    }

    var isDetailsSheetOpen by remember {
        mutableStateOf(false)
    }

    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isDetailsSheetOpen, activeImageViewerUrl) {
        if (isDetailsSheetOpen || !activeImageViewerUrl.isNullOrBlank()) {
            keyboardController?.hide()
        }
    }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val imagePickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->

            if (uri != null) {
                when (val result = ProfileImageUtil.validateImage(context, uri)) {
                    is ImageValidationResult.Valid -> {
                        selectedImageUri = uri
                    }
                    is ImageValidationResult.FileTooLarge -> {
                        selectedImageUri = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Image size must not exceed 2 MB.")
                        }
                    }
                    is ImageValidationResult.UnsupportedFormat -> {
                        selectedImageUri = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Only JPG, PNG, and WebP images are allowed.")
                        }
                    }
                    is ImageValidationResult.InvalidUri -> {
                        selectedImageUri = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Failed to load or access the selected image.")
                        }
                    }
                    is ImageValidationResult.Failure -> {
                        selectedImageUri = null
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                result.message
                            )
                        }
                    }
                }
            }
        }

    @OptIn(ExperimentalFoundationApi::class)
    val receiveContentListener = remember {
        ReceiveContentListener { transferableContent ->
            if (transferableContent.hasMediaType(MediaType.Image)) {
                var handledUri: Uri? = null
                transferableContent.consume { item ->
                    val uri = item.uri
                    if (uri != null && handledUri == null) {
                        handledUri = uri
                        true
                    } else {
                        false
                    }
                }

                if (handledUri != null) {
                    val uri = handledUri!!
                    when (val result = ProfileImageUtil.validateImage(context, uri)) {
                        is ImageValidationResult.Valid -> {
                            selectedImageUri = uri
                        }
                        is ImageValidationResult.FileTooLarge -> {
                            selectedImageUri = null
                            scope.launch {
                                snackbarHostState.showSnackbar("Image size must not exceed 2 MB.")
                            }
                        }
                        is ImageValidationResult.UnsupportedFormat -> {
                            selectedImageUri = null
                            scope.launch {
                                snackbarHostState.showSnackbar("Only JPG, PNG, and WebP images are allowed.")
                            }
                        }
                        is ImageValidationResult.InvalidUri -> {
                            selectedImageUri = null
                            scope.launch {
                                snackbarHostState.showSnackbar("Failed to load or access the selected image.")
                            }
                        }
                        is ImageValidationResult.Failure -> {
                            selectedImageUri = null
                            scope.launch {
                                snackbarHostState.showSnackbar(result.message)
                            }
                        }
                    }
                }
                null
            } else {
                transferableContent
            }
        }
    }

    var typingJob by remember {
        mutableStateOf<Job?>(null)
    }

    BackHandler {
        if (!activeImageViewerUrl.isNullOrBlank()) {
            activeImageViewerUrl = null
        } else if (isDetailsSheetOpen) {
            isDetailsSheetOpen = false
        } else if (isSearchActive) {
            isSearchActive = false
            onSearchQueryChanged("")
        } else {
            typingJob?.cancel()
            onStopTyping(user._id)
            onBack()
        }
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = messages.lastIndex.coerceAtLeast(0)
    )

    val currentHasMore by rememberUpdatedState(hasMore)
    val currentIsLoading by rememberUpdatedState(isLoadingOlderMessages)
    val currentOnLoad by rememberUpdatedState(onLoadOlderMessages)

    // Detect when the user reaches the older messages boundary.
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex
        }.collect { firstVisibleIndex ->

            if (
                firstVisibleIndex <= 3 &&
                currentHasMore &&
                !currentIsLoading
            ) {
                currentOnLoad()
            }
        }
    }

    // Handle scroll to target message from search navigation.
    LaunchedEffect(targetMessageId) {
        val currentTarget = targetMessageId ?: return@LaunchedEffect
        val index = messages.indexOfFirst { it._id == currentTarget }
        if (index != -1) {
            listState.scrollToItem(index)
            highlightedMessageId = currentTarget
        }
        onClearTargetMessage()
    }

    // Handle auto-clearing message highlight after 2 seconds.
    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(2000)
            highlightedMessageId = null
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .padding(16.dp)
        ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(
                onClick = {
                    if (isSearchActive) {
                        isSearchActive = false
                        onSearchQueryChanged("")
                    }
                    typingJob?.cancel()
                    onStopTyping(user._id)
                    onBack()
                }
            ) {
                Text("Back", color = Color(0xFFA1A1AA))
            }

            Spacer(
                modifier = Modifier.width(8.dp)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        isDetailsSheetOpen = true
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    profilePicUrl = user.profilePic,
                    fullName = user.fullName,
                    size = 40.dp,
                    textStyle = MaterialTheme.typography.titleSmall
                )

                Spacer(
                    modifier = Modifier.width(12.dp)
                )

                Column {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF5F5F7)
                    )

                    Text(
                        text = when {
                            isTyping -> "Typing..."
                            isOnline -> "Online"
                            else -> "Offline"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            isTyping -> Color(0xFFC4B5FD)
                            isOnline -> Color(0xFF4ADE80)
                            else -> Color(0xFF71717A)
                        }
                    )
                }
            }

            IconButton(
                onClick = {
                    if (isSearchActive) {
                        isSearchActive = false
                        onSearchQueryChanged("")
                    } else {
                        isSearchActive = true
                    }
                }
            ) {
                Icon(
                    imageVector = if (isSearchActive) CloseIcon else SearchIcon,
                    contentDescription = if (isSearchActive) "Close search" else "Search messages",
                    tint = Color(0xFFA1A1AA)
                )
            }
        }

        if (isSearchActive) {
            Spacer(
                modifier = Modifier.height(8.dp)
            )

            OutlinedTextField(
                value = searchState.query,
                onValueChange = { newValue ->
                    onSearchQueryChanged(newValue)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Search in conversation...", color = Color(0xFF71717A))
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
                    if (searchState.query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onSearchQueryChanged("")
                            }
                        ) {
                            Icon(
                                imageVector = CloseIcon,
                                contentDescription = "Clear query",
                                tint = Color(0xFFA1A1AA)
                            )
                        }
                    }
                }
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = Color(0x14FFFFFF)
        )

        val isSearching = isSearchActive && searchState.query.isNotBlank()

        if (isSearching) {

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    searchState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF8B5CF6),
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    searchState.error != null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = searchState.error,
                                color = Color(0xFFF87171),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    searchState.results.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching messages found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFA1A1AA)
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = searchState.results,
                                key = { message -> message._id }
                            ) { message ->
                                SearchResultItem(
                                    message = message,
                                    selectedUser = user,
                                    onClick = {
                                        isSearchActive = false
                                        onSearchQueryChanged("")
                                        onNavigateToMessage(message._id)
                                    }
                                )
                            }
                        }
                    }
                }
            }

        } else {

            if (messages.isEmpty()) {

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No messages yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA1A1AA)
                    )
                }

            } else {

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    if (isLoadingOlderMessages) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color(0xFF8B5CF6),
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = messages,
                            key = { message -> message._id }
                        ) { message ->

                            MessageItem(
                                message = message,
                                selectedUser = user,
                                isHighlighted = message._id == highlightedMessageId,
                                onImageClick = { imageUrl ->
                                    activeImageViewerUrl = imageUrl
                                },
                                onEdit = {
                                    typingJob?.cancel()
                                    onStopTyping(user._id)

                                    selectedImageUri = null
                                    editingMessageId = message._id
                                    messageText = message.text.orEmpty()
                                },
                                onDelete = {
                                    messageToDelete = message
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(
            modifier = Modifier.height(8.dp)
        )

        if (selectedImageUri != null) {

            Box(
                modifier = Modifier.size(110.dp)
            ) {

                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Selected image",
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )

                TextButton(
                    onClick = {
                        selectedImageUri = null
                    },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text("X")
                }
            }
        }

        if (editingMessageId != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Editing message")

                TextButton(
                    onClick = {
                        editingMessageId = null
                        messageText = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {

            TextButton(
                onClick = {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                },
                enabled = editingMessageId == null
            ) {
                Text("Image", color = Color(0xFFA1A1AA))
            }

            OutlinedTextField(
                value = messageText,
                onValueChange = { newValue ->

                    messageText = newValue

                    // Cancel the previous stop-typing timer
                    typingJob?.cancel()

                    if (newValue.isNotBlank()) {

                        onTyping(user._id)

                        // If there are no more keystrokes for 1 second,
                        // consider the user to have stopped typing
                        typingJob = scope.launch {
                            delay(1000)
                            onStopTyping(user._id)
                        }

                    } else {
                        onStopTyping(user._id)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .contentReceiver(receiveContentListener),
                placeholder = {
                    Text(
                        if (editingMessageId != null) {
                            "Edit message..."
                        } else {
                            "Type a message..."
                        },
                        color = Color(0xFF71717A)
                    )
                },
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0x0CFFFFFF),
                    unfocusedContainerColor = Color(0x0CFFFFFF),
                    focusedBorderColor = Color(0x21FFFFFF),
                    unfocusedBorderColor = Color(0x14FFFFFF),
                    focusedTextColor = Color(0xFFF5F5F7),
                    unfocusedTextColor = Color(0xFFF5F5F7)
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Default
                )
            )

            Spacer(
                modifier = Modifier.width(8.dp)
            )

            val canSubmit = messageText.isNotBlank() || selectedImageUri != null || editingMessageId != null

            Button(
                onClick = {
                    val messageId = editingMessageId

                    if (messageId != null) {

                        if (messageText.isNotBlank()) {
                            onEditMessage(
                                messageId,
                                messageText.trim()
                            )

                            editingMessageId = null
                            messageText = ""
                        }

                    } else if (
                        messageText.isNotBlank() ||
                        selectedImageUri != null
                    ) {

                        typingJob?.cancel()
                        onStopTyping(user._id)

                        val imagePart = selectedImageUri?.let { uri ->
                            uriToMultipart(
                                context = context,
                                uri = uri
                            )
                        }

                        onSendMessage(
                            messageText,
                            imagePart
                        )

                        messageText = ""
                        selectedImageUri = null
                    }
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color(0x0DFFFFFF)
                ),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier
                    .height(48.dp)
                    .background(
                        brush = if (canSubmit) {
                            Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
                        } else {
                            Brush.linearGradient(listOf(Color(0x0DFFFFFF), Color(0x0DFFFFFF)))
                        },
                        shape = RoundedCornerShape(15.dp)
                    )
            ) {
                Text(
                    if (editingMessageId != null) "Save" else "Send",
                    color = if (canSubmit) Color.White else Color(0xFF71717A)
                )
            }
        }

        if (messageToDelete != null) {
            val targetMessage = messageToDelete!!

            AlertDialog(
                onDismissRequest = {
                    messageToDelete = null
                },
                title = {
                    Text("Delete message?")
                },
                text = {
                    Text("This message will be permanently deleted for everyone in this conversation.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val msgId = targetMessage._id
                            messageToDelete = null

                            if (editingMessageId == msgId) {
                                editingMessageId = null
                                messageText = ""
                            }
                            onDeleteMessage(msgId)
                        }
                    ) {
                        Text(
                            text = "Delete",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            messageToDelete = null
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

        if (isDetailsSheetOpen) {
            ConversationDetailsSheet(
                user = user,
                messages = messages,
                isOnline = isOnline,
                onImageClick = { imageUrl ->
                    activeImageViewerUrl = imageUrl
                },
                onDismiss = {
                    isDetailsSheetOpen = false
                }
            )
        }

        if (!activeImageViewerUrl.isNullOrBlank()) {
            ImageViewerDialog(
                imageUrl = activeImageViewerUrl!!,
                onDismiss = {
                    activeImageViewerUrl = null
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .imePadding()
                .padding(bottom = 72.dp),
            snackbar = { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    containerColor = Color(0xFF121318),
                    contentColor = Color(0xFFF5F5F7),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        )
    }
}

@Composable
private fun SearchResultItem(
    message: Message,
    selectedUser: User,
    onClick: () -> Unit
) {
    val receivedMessage = message.senderId == selectedUser._id
    val isOwnMessage = !receivedMessage
    val formattedTime = remember(message.createdAt) {
        formatMessageTime(message.createdAt)
    }

    val bubbleShape = if (receivedMessage) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
    }

    val bubbleBorder = if (isOwnMessage) BorderStroke(1.dp, Color(0x4DA78BFA)) else BorderStroke(1.dp, Color(0x14FFFFFF))

    val outgoingBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0x407C3AED),
                Color(0x338B5CF6),
                Color(0x406366F1)
            )
        )
    }

    val incomingColor = Color(0x0FFFFFFF)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            if (receivedMessage) {
                Arrangement.Start
            } else {
                Arrangement.End
            },
        verticalAlignment = Alignment.Bottom
    ) {
        if (receivedMessage) {
            UserAvatar(
                profilePicUrl = selectedUser.profilePic,
                fullName = selectedUser.fullName,
                size = 28.dp,
                textStyle = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .clip(bubbleShape)
                .then(
                    if (isOwnMessage) {
                        Modifier.background(outgoingBrush)
                    } else {
                        Modifier.background(incomingColor)
                    }
                )
                .border(bubbleBorder, bubbleShape)
                .clickable { onClick() }
        ) {
            Column(
                modifier = Modifier
                    .padding(
                        horizontal = 16.dp,
                        vertical = 10.dp
                    )
                    .widthIn(max = 280.dp)
            ) {
                if (!message.image.isNullOrBlank()) {
                    Text(
                        text = "📷 Photo",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA1A1AA)
                    )

                    if (!message.text.isNullOrBlank()) {
                        Spacer(
                            modifier = Modifier.height(4.dp)
                        )
                    }
                }

                if (!message.text.isNullOrBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = Color(0xFFF5F5F7)
                    )
                }

                if (formattedTime.isNotBlank() || message.edited || isOwnMessage) {
                    Spacer(
                        modifier = Modifier.height(4.dp)
                    )

                    Row(
                        modifier = Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (message.edited) {
                            Text(
                                text = "edited",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color(0xFFA1A1AA)
                            )
                        }

                        if (formattedTime.isNotBlank()) {
                            if (message.edited) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFFA1A1AA)
                                )
                            }

                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color(0xFFA1A1AA)
                            )
                        }

                        if (isOwnMessage) {
                            if (message.edited || formattedTime.isNotBlank()) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFFA1A1AA)
                                )
                            }

                            Text(
                                text = if (message.seen) "Seen" else "Sent",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color(0xFFA1A1AA)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageItem(
    message: Message,
    selectedUser: User,
    isHighlighted: Boolean = false,
    onImageClick: (String) -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {

    val receivedMessage = message.senderId == selectedUser._id
    val isOwnMessage = !receivedMessage

    var showMenu by remember {
        mutableStateOf(false)
    }

    val canDelete = !receivedMessage
    val canEdit = !receivedMessage && !message.text.isNullOrBlank()

    val formattedTime = remember(message.createdAt) {
        formatMessageTime(message.createdAt)
    }

    val bubbleShape = if (receivedMessage) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
    }

    val bubbleBorder = when {
        isHighlighted -> BorderStroke(2.dp, Color(0x668B5CF6))
        isOwnMessage -> BorderStroke(1.dp, Color(0x4DA78BFA))
        else -> BorderStroke(1.dp, Color(0x14FFFFFF))
    }

    val outgoingBrush = remember(isHighlighted) {
        if (isHighlighted) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x667C3AED),
                    Color(0x558B5CF6),
                    Color(0x666366F1)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x407C3AED),
                    Color(0x338B5CF6),
                    Color(0x406366F1)
                )
            )
        }
    }

    val incomingColor = if (isHighlighted) Color(0x338B5CF6) else Color(0x0FFFFFFF)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            if (receivedMessage) {
                Arrangement.Start
            } else {
                Arrangement.End
            },
        verticalAlignment = Alignment.Bottom
    ) {
        if (receivedMessage) {
            UserAvatar(
                profilePicUrl = selectedUser.profilePic,
                fullName = selectedUser.fullName,
                size = 28.dp,
                textStyle = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box {

            Box(
                modifier = Modifier
                    .clip(bubbleShape)
                    .then(
                        if (isOwnMessage) {
                            Modifier.background(outgoingBrush)
                        } else {
                            Modifier.background(incomingColor)
                        }
                    )
                    .border(bubbleBorder, bubbleShape)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            if (canDelete) {
                                showMenu = true
                            }
                        }
                    )
            ) {

                Column(
                    modifier = Modifier
                        .padding(
                            horizontal = 16.dp,
                            vertical = 10.dp
                        )
                        .widthIn(max = 280.dp)
                ) {

                    if (!message.image.isNullOrBlank()) {

                        AsyncImage(
                            model = message.image,
                            contentDescription = "Message image",
                            modifier = Modifier
                                .width(220.dp)
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onImageClick(message.image)
                                },
                            contentScale = ContentScale.Crop
                        )
                    }

                    if (!message.text.isNullOrBlank()) {

                        if (!message.image.isNullOrBlank()) {
                            Spacer(
                                modifier = Modifier.height(8.dp)
                            )
                        }

                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            ),
                            color = Color(0xFFF5F5F7)
                        )
                    }

                    if (formattedTime.isNotBlank() || message.edited || isOwnMessage) {

                        Spacer(
                            modifier = Modifier.height(4.dp)
                        )

                        Row(
                            modifier = Modifier.align(Alignment.End),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (message.edited) {
                                Text(
                                    text = "edited",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFFA1A1AA)
                                )
                            }

                            if (formattedTime.isNotBlank()) {
                                if (message.edited) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = Color(0xFFA1A1AA)
                                    )
                                }

                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFFA1A1AA)
                                )
                            }

                            if (isOwnMessage) {
                                if (message.edited || formattedTime.isNotBlank()) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = Color(0xFFA1A1AA)
                                    )
                                }

                                Text(
                                    text = if (message.seen) "Seen" else "Sent",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFFA1A1AA)
                                )
                            }
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = {
                    showMenu = false
                }
            ) {
                if (canEdit) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            showMenu = false
                            onEdit()
                        }
                    )
                }

                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = {
                        showMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}

private fun uriToMultipart(
    context: Context,
    uri: Uri
): MultipartBody.Part? {

    val contentResolver = context.contentResolver

    val mimeType =
        contentResolver.getType(uri) ?: "image/jpeg"

    val inputStream =
        contentResolver.openInputStream(uri) ?: return null

    val bytes = inputStream.use {
        it.readBytes()
    }

    val requestBody = bytes.toRequestBody(
        mimeType.toMediaTypeOrNull()
    )

    return MultipartBody.Part.createFormData(
        name = "image",
        filename = "image_${System.currentTimeMillis()}",
        body = requestBody
    )
}

private fun formatMessageTime(isoTimestamp: String?): String {
    if (isoTimestamp.isNullOrBlank()) return ""
    return try {
        val instant = Instant.parse(isoTimestamp)
        val zonedDateTime = instant.atZone(ZoneId.systemDefault())
        val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
        zonedDateTime.format(formatter)
    } catch (e: Exception) {
        try {
            val sdfInput = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            sdfInput.timeZone = TimeZone.getTimeZone("UTC")
            val date = sdfInput.parse(isoTimestamp)
            if (date != null) {
                val sdfOutput = SimpleDateFormat("h:mm a", Locale.getDefault())
                sdfOutput.format(date)
            } else {
                ""
            }
        } catch (ex: Exception) {
            ""
        }
    }
}
