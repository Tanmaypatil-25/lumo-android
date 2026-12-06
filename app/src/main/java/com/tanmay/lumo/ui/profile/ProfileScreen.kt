package com.tanmay.lumo.ui.profile

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import com.tanmay.lumo.ui.common.ImageViewerDialog
import com.tanmay.lumo.util.NetworkObserver
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tanmay.lumo.util.CloudinaryImageUrl
import com.tanmay.lumo.util.ImageTransformationProfile
import com.tanmay.lumo.data.model.User
import java.util.Locale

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

private val CheckIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Check",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(9f, 16.17f)
            lineTo(4.83f, 12f)
            lineToRelative(-1.42f, 1.41f)
            lineTo(9f, 19f)
            lineTo(21f, 7f)
            lineToRelative(-1.41f, -1.41f)
            close()
        }
    }.build()

private val UploadIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Upload",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(9f, 16f)
            horizontalLineToRelative(6f)
            verticalLineToRelative(-6f)
            horizontalLineToRelative(4f)
            lineToRelative(-7f, -7f)
            lineToRelative(-7f, 7f)
            horizontalLineToRelative(4f)
            close()
            moveTo(5f, 18f)
            horizontalLineToRelative(14f)
            verticalLineToRelative(2f)
            horizontalLineTo(5f)
            close()
        }
    }.build()

private val UserIcon: ImageVector
    get() = ImageVector.Builder(
        name = "User",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 12f)
            curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f)
            curveToRelative(0f, -2.21f, -1.79f, -4f, -4f, -4f)
            curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
            curveToRelative(0f, 2.21f, 1.79f, 4f, 4f, 4f)
            close()
            moveTo(12f, 14f)
            curveToRelative(-2.67f, 0f, -8f, 1.34f, -8f, 4f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(16f)
            verticalLineToRelative(-2f)
            curveToRelative(0f, -2.66f, -5.33f, -4f, -8f, -4f)
            close()
        }
    }.build()

private val MessageSquareIcon: ImageVector
    get() = ImageVector.Builder(
        name = "MessageSquare",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 2f)
            horizontalLineTo(4f)
            curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
            lineTo(2f, 22f)
            lineToRelative(4f, -4f)
            horizontalLineToRelative(14f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(4f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            close()
        }
    }.build()

@Composable
fun ProfileScreen(
    profileViewModel: ProfileViewModel,
    currentUser: User?,
    onBack: () -> Unit,
    onSaveSuccess: (User) -> Unit
) {
    val state by profileViewModel.uiState.collectAsState()
    val context = LocalContext.current

    var activeImageViewerUrl by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = !state.isLoading) {
        onBack()
    }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            profileViewModel.initProfile(currentUser)
        }
    }

    LaunchedEffect(state.isSuccess, state.updatedUser) {
        if (state.isSuccess && state.updatedUser != null) {
            onSaveSuccess(state.updatedUser!!)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            profileViewModel.onImageSelected(context, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                enabled = !state.isLoading,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x0CFFFFFF))
                    .border(BorderStroke(1.dp, Color(0x14FFFFFF)), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = BackArrowIcon,
                    contentDescription = "Back",
                    tint = Color(0xFFA1A1AA),
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = "Profile settings",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                color = Color(0xFFF5F5F7)
            )

            Button(
                onClick = {
                    val networkObserver = NetworkObserver.getInstance(context)
                    if (networkObserver.checkConnection()) {
                        profileViewModel.updateProfile()
                    }
                },
                enabled = !state.isLoading && state.fullName.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color(0x0CFFFFFF)
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .background(
                        brush = if (!state.isLoading && state.fullName.isNotBlank()) {
                            Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
                        } else {
                            Brush.linearGradient(listOf(Color(0x0CFFFFFF), Color(0x0CFFFFFF)))
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = CheckIcon,
                            contentDescription = null,
                            tint = if (state.fullName.isNotBlank()) Color.White else Color(0xFF52525B),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Save",
                            color = if (state.fullName.isNotBlank()) Color.White else Color(0xFF52525B),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Personal Information Header Block
        Text(
            text = "PERSONAL INFORMATION",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 1.sp
            ),
            color = Color(0xFFA1A1AA)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Make your profile yours.",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFFF5F5F7)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Update your name, profile photo and bio. These details are visible to people you chat with.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = Color(0xFFA1A1AA)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Profile Photo Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF121318)
            ),
            border = BorderStroke(1.dp, Color(0x14FFFFFF))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(64.dp)
                ) {
                    val currentImageModel = state.selectedImageUri?.toString() ?: state.profilePicUrl
                    if (currentImageModel != null) {
                        val transformedModel = remember(currentImageModel) {
                            CloudinaryImageUrl.getTransformedUrl(
                                currentImageModel,
                                ImageTransformationProfile.AVATAR_LARGE
                            )
                        }
                        AsyncImage(
                            model = transformedModel,
                            contentDescription = "Profile photo",
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    activeImageViewerUrl = currentImageModel
                                },
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            color = Color(0x248B5CF6)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = state.fullName.take(1).uppercase(Locale.getDefault()).ifEmpty { "?" },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color(0xFFC4B5FD)
                                )
                            }
                        }
                    }

                    // Plus indicator badge on avatar
                    Surface(
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomEnd),
                        shape = CircleShape,
                        color = Color(0xFF8B5CF6)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Profile photo",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF5F5F7)
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "JPG, PNG or WebP. Maximum file size 2 MB.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Color(0xFF71717A)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            enabled = !state.isLoading,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0x0CFFFFFF),
                                contentColor = Color(0xFFF5F5F7)
                            ),
                            border = BorderStroke(1.dp, Color(0x14FFFFFF)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = UploadIcon,
                                    contentDescription = null,
                                    tint = Color(0xFFF5F5F7),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Change photo",
                                    fontSize = 12.sp,
                                    color = Color(0xFFF5F5F7)
                                )
                            }
                        }

                        if (state.selectedImageUri != null) {
                            TextButton(
                                onClick = { profileViewModel.clearSelectedImage() },
                                enabled = !state.isLoading,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Undo",
                                    fontSize = 12.sp,
                                    color = Color(0xFFF87171)
                                )
                            }
                        }
                    }

                    if (state.imageError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.imageError!!,
                            color = Color(0xFFF87171),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Display Name Label
        Text(
            text = "Display name",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFA1A1AA)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF121318),
            border = BorderStroke(1.dp, Color(0x14FFFFFF))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = UserIcon,
                    contentDescription = null,
                    tint = Color(0xFF71717A),
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                BasicTextField(
                    value = state.fullName,
                    onValueChange = { profileViewModel.onFullNameChanged(it) },
                    enabled = !state.isLoading,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFF5F5F7),
                        fontSize = 15.sp
                    ),
                    cursorBrush = SolidColor(Color(0xFF8B5CF6)),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (state.fullName.isEmpty()) {
                                Text(
                                    text = "Your name",
                                    color = Color(0xFF71717A),
                                    fontSize = 15.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bio Header Row (Label + Counter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bio",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFA1A1AA)
            )

            Text(
                text = "${state.bio.length}/160",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = Color(0xFF71717A)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF121318),
            border = BorderStroke(1.dp, Color(0x14FFFFFF))
        ) {
            BasicTextField(
                value = state.bio,
                onValueChange = { profileViewModel.onBioChanged(it) },
                enabled = !state.isLoading,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(0xFFF5F5F7),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                ),
                cursorBrush = SolidColor(Color(0xFF8B5CF6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 90.dp)
                    .padding(14.dp),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.TopStart) {
                        if (state.bio.isEmpty()) {
                            Text(
                                text = "Tell others a bit about yourself...",
                                color = Color(0xFF71717A),
                                fontSize = 14.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }

        if (state.error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = state.error!!,
                color = Color(0xFFF87171),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onBack,
                enabled = !state.isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x0CFFFFFF),
                    contentColor = Color(0xFFF5F5F7)
                ),
                border = BorderStroke(1.dp, Color(0x14FFFFFF)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(
                    text = "Cancel",
                    color = Color(0xFFF5F5F7),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = {
                    val networkObserver = NetworkObserver.getInstance(context)
                    if (networkObserver.checkConnection()) {
                        profileViewModel.updateProfile()
                    }
                },
                enabled = !state.isLoading && state.fullName.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color(0x0CFFFFFF)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(
                        brush = if (!state.isLoading && state.fullName.isNotBlank()) {
                            Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
                        } else {
                            Brush.linearGradient(listOf(Color(0x0CFFFFFF), Color(0x0CFFFFFF)))
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = "Save changes",
                        color = if (state.fullName.isNotBlank()) Color.White else Color(0xFF52525B),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "PREVIEW",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 1.sp
            ),
            color = Color(0xFFA1A1AA)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF121318)
            ),
            border = BorderStroke(1.dp, Color(0x14FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(72.dp)
                ) {
                    val previewModel = state.selectedImageUri?.toString() ?: state.profilePicUrl
                    if (previewModel != null) {
                        val transformedPreviewModel = remember(previewModel) {
                            CloudinaryImageUrl.getTransformedUrl(
                                previewModel,
                                ImageTransformationProfile.AVATAR_LARGE
                            )
                        }
                        AsyncImage(
                            model = transformedPreviewModel,
                            contentDescription = "Profile preview",
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    activeImageViewerUrl = previewModel
                                },
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp)),
                            color = Color(0x248B5CF6)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = state.fullName.take(1).uppercase(Locale.getDefault()).ifEmpty { "?" },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color(0xFFC4B5FD)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.BottomEnd),
                        shape = CircleShape,
                        color = Color(0xFF4ADE80),
                        border = BorderStroke(2.dp, Color(0xFF121318))
                    ) {}
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (state.fullName.isNotBlank()) state.fullName else "Your Name",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF5F5F7)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Online",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4ADE80)
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (state.bio.isNotBlank()) {
                    Text(
                        text = state.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = Color(0xFFA1A1AA)
                    )
                } else {
                    Text(
                        text = "No bio provided yet.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF71717A)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                HorizontalDivider(color = Color(0x14FFFFFF))

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x248B5CF6)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = MessageSquareIcon,
                                contentDescription = null,
                                tint = Color(0xFFC4B5FD),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Public profile",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFF5F5F7)
                        )
                        Text(
                            text = "Visible in your conversations",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF71717A)
                        )
                    }
                }
            }
        }
    }

    if (!activeImageViewerUrl.isNullOrBlank()) {
        ImageViewerDialog(
            imageUrl = activeImageViewerUrl!!,
            onDismiss = {
                activeImageViewerUrl = null
            }
        )
    }
}
