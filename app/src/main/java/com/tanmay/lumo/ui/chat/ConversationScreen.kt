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
import androidx.compose.foundation.shape.CircleShape
import androidx.activity.compose.BackHandler
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.ui.common.ImageViewerDialog
import com.tanmay.lumo.ui.common.UserAvatar
import com.tanmay.lumo.util.ImageValidationResult
import com.tanmay.lumo.util.ProfileImageUtil
import com.tanmay.lumo.util.NetworkObserver
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.content.consume
import androidx.compose.runtime.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import coil3.compose.AsyncImage
import com.tanmay.lumo.util.CloudinaryImageUrl
import com.tanmay.lumo.util.ImageTransformationProfile
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import android.content.Context
import android.content.ContentResolver
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        path(fill = SolidColor(Color.White)) {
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

private val ImageIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Image",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(21f, 19f)
            verticalLineTo(5f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            horizontalLineTo(5f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            verticalLineToRelative(14f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(14f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            close()
            moveTo(8.5f, 13.5f)
            lineToRelative(2.5f, 3.01f)
            lineToRelative(3.5f, -4.51f)
            lineToRelative(4.5f, 6f)
            horizontalLineTo(5f)
            lineToRelative(3.5f, -4.5f)
            close()
        }
    }.build()

private val SendIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Send",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(2.01f, 21f)
            lineTo(23f, 12f)
            lineTo(2.01f, 3f)
            lineTo(2f, 10f)
            lineToRelative(15f, 2f)
            lineToRelative(-15f, 2f)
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

private val TrashIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Trash",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(6f, 19f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(8f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(7f)
            horizontalLineTo(6f)
            verticalLineToRelative(12f)
            close()
            moveTo(19f, 4f)
            horizontalLineToRelative(-3.5f)
            lineToRelative(-1f, -1f)
            horizontalLineToRelative(-5f)
            lineToRelative(-1f, 1f)
            horizontalLineTo(5f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(14f)
            verticalLineTo(4f)
            close()
        }
    }.build()

private val BackArrowIcon: ImageVector
    get() = ImageVector.Builder(
        name = "BackArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 11f)
            horizontalLineTo(7.83f)
            lineToRelative(5.59f, -5.59f)
            lineTo(12f, 4f)
            lineToRelative(-8f, 8f)
            lineToRelative(8f, 8f)
            lineToRelative(1.41f, -1.41f)
            lineTo(7.83f, 13f)
            horizontalLineTo(20f)
            verticalLineToRelative(-2f)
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
    onSendMessage: suspend (String, MultipartBody.Part?) -> Boolean,
    onlineUsers: Set<String>,
    typingUsers: Set<String>,
    onTyping: (String) -> Unit,
    onStopTyping: (String) -> Unit,
    onEditMessage: suspend (String, String) -> Boolean,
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
    onSendMessage: suspend (String, MultipartBody.Part?) -> Boolean,
    onEditMessage: suspend (String, String) -> Boolean,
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

    var isSubmitting by remember {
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

            IconButton(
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
                Icon(
                    imageVector = BackArrowIcon,
                    contentDescription = "Back",
                    tint = Color(0xFFA1A1AA)
                )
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
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .size(100.dp)
            ) {
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Selected image preview",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )

                IconButton(
                    onClick = {
                        selectedImageUri = null
                    },
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color(0xCC000000), CircleShape)
                ) {
                    Icon(
                        imageVector = CloseIcon,
                        contentDescription = "Remove attachment",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (editingMessageId != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0x0CFFFFFF),
                border = BorderStroke(1.dp, Color(0x14FFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Editing message",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA1A1AA)
                    )

                    TextButton(
                        onClick = {
                            editingMessageId = null
                            messageText = ""
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFF87171)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0x0CFFFFFF),
                border = BorderStroke(1.dp, Color(0x14FFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(enabled = editingMessageId == null && !isSubmitting) {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImageIcon,
                            contentDescription = "Attach image",
                            tint = if (editingMessageId == null && !isSubmitting) Color(0xFFA1A1AA) else Color(0xFF52525B),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    BasicTextField(
                        value = messageText,
                        onValueChange = { newValue ->
                            messageText = newValue

                            typingJob?.cancel()

                            if (newValue.isNotBlank()) {
                                onTyping(user._id)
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
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                            .contentReceiver(receiveContentListener),
                        enabled = !isSubmitting,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFF5F5F7),
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        cursorBrush = SolidColor(Color(0xFF8B5CF6)),
                        maxLines = 4,
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 22.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (messageText.isEmpty()) {
                                    Text(
                                        text = if (editingMessageId != null) "Edit message..." else "Message...",
                                        color = Color(0xFF71717A),
                                        fontSize = 15.sp,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 15.sp,
                                            lineHeight = 22.sp
                                        )
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
            }

            val canSubmit = if (editingMessageId != null) {
                messageText.isNotBlank()
            } else {
                messageText.isNotBlank() || selectedImageUri != null
            }

            if (editingMessageId != null) {
                Button(
                    onClick = {
                        val messageId = editingMessageId
                        if (messageId != null && messageText.isNotBlank() && !isSubmitting) {
                            isSubmitting = true
                            scope.launch {
                                try {
                                    val networkObserver = NetworkObserver.getInstance(context)
                                    if (!networkObserver.checkConnection()) {
                                        return@launch
                                    }

                                    val success = onEditMessage(messageId, messageText.trim())
                                    if (success) {
                                        editingMessageId = null
                                        messageText = ""
                                    } else {
                                        snackbarHostState.showSnackbar("Failed to edit message. Please try again.")
                                    }
                                } catch (e: Exception) {
                                    if (e is CancellationException) throw e
                                    snackbarHostState.showSnackbar("Failed to edit message. Please try again.")
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        }
                    },
                    enabled = canSubmit && !isSubmitting,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color(0x0CFFFFFF)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .background(
                            brush = if (canSubmit && !isSubmitting) {
                                Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
                            } else {
                                Brush.linearGradient(listOf(Color(0x0CFFFFFF), Color(0x0CFFFFFF)))
                            },
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Save",
                            color = if (canSubmit) Color.White else Color(0xFF52525B),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .then(
                            if (canSubmit && !isSubmitting) {
                                Modifier.background(
                                    brush = Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1))),
                                    shape = RoundedCornerShape(20.dp)
                                )
                            } else {
                                Modifier.background(Color(0x0CFFFFFF))
                            }
                        )
                        .clickable(enabled = canSubmit && !isSubmitting) {
                            if ((messageText.isNotBlank() || selectedImageUri != null) && !isSubmitting) {
                                isSubmitting = true

                                typingJob?.cancel()
                                onStopTyping(user._id)

                                val imageUriToUpload = selectedImageUri
                                val textToSend = messageText

                                scope.launch {
                                    try {
                                        val networkObserver = NetworkObserver.getInstance(context)
                                        if (!networkObserver.checkConnection()) {
                                            return@launch
                                        }

                                        val imagePart = imageUriToUpload?.let { uri ->
                                            withContext(Dispatchers.IO) {
                                                uriToMultipart(context = context, uri = uri)
                                            }
                                        }

                                        val success = onSendMessage(textToSend, imagePart)

                                        if (success) {
                                            messageText = ""
                                            selectedImageUri = null
                                        } else {
                                            snackbarHostState.showSnackbar("Failed to send message. Please try again.")
                                        }
                                    } catch (e: Exception) {
                                        if (e is CancellationException) throw e
                                        snackbarHostState.showSnackbar("Failed to send message. Please try again.")
                                    } finally {
                                        isSubmitting = false
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = SendIcon,
                            contentDescription = "Send message",
                            tint = if (canSubmit && !isSubmitting) Color.White else Color(0xFF52525B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (messageToDelete != null) {
            val targetMessage = messageToDelete!!

            AlertDialog(
                onDismissRequest = {
                    messageToDelete = null
                },
                containerColor = Color(0xFF121318),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(
                    BorderStroke(1.dp, Color(0x1AFFFFFF)),
                    RoundedCornerShape(16.dp)
                ),
                title = {
                    Text(
                        text = "Delete message?",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF5F5F7)
                    )
                },
                text = {
                    Text(
                        text = "This message will be permanently deleted for everyone in this conversation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA1A1AA)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val msgId = targetMessage._id
                            messageToDelete = null

                            if (editingMessageId == msgId) {
                                editingMessageId = null
                                messageText = ""
                            }
                            onDeleteMessage(msgId)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0x24F87171),
                            contentColor = Color(0xFFF87171)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFF87171)
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            messageToDelete = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFA1A1AA)
                        )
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

                        val transformedImageUrl = remember(message.image) {
                            CloudinaryImageUrl.getTransformedUrl(
                                message.image,
                                ImageTransformationProfile.CHAT_BUBBLE
                            )
                        }

                        AsyncImage(
                            model = transformedImageUrl,
                            contentDescription = "Message image",
                            modifier = Modifier
                                .width(220.dp)
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x1AFFFFFF))
                                .combinedClickable(
                                    onClick = {
                                        onImageClick(message.image)
                                    },
                                    onLongClick = {
                                        if (canDelete) {
                                            showMenu = true
                                        }
                                    }
                                ),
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
                },
                modifier = Modifier
                    .background(Color(0xFF121318))
                    .border(BorderStroke(1.dp, Color(0x14FFFFFF)), RoundedCornerShape(12.dp))
            ) {
                if (canEdit) {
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
                                    text = "Edit",
                                    color = Color(0xFFF5F5F7),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        },
                        onClick = {
                            showMenu = false
                            onEdit()
                        }
                    )
                }

                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = TrashIcon,
                                contentDescription = null,
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Delete",
                                color = Color(0xFFF87171),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    },
                    onClick = {
                        showMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}

private class ContentUriRequestBody(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    private val mediaType: okhttp3.MediaType?
) : RequestBody() {

    override fun contentType(): okhttp3.MediaType? = mediaType

    override fun contentLength(): Long {
        return try {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                val len = afd.length
                if (len >= 0) len else -1L
            } ?: -1L
        } catch (e: Exception) {
            -1L
        }
    }

    override fun writeTo(sink: BufferedSink) {
        val inputStream = contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open input stream for $uri")

        inputStream.use { stream ->
            val source = stream.source()
            sink.writeAll(source)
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

    val mediaType = mimeType.toMediaTypeOrNull()

    val requestBody = ContentUriRequestBody(
        contentResolver = contentResolver,
        uri = uri,
        mediaType = mediaType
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
