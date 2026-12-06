package com.tanmay.lumo.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tanmay.lumo.data.model.Message
import com.tanmay.lumo.data.model.User
import com.tanmay.lumo.ui.common.UserAvatar
import com.tanmay.lumo.util.CloudinaryImageUrl
import com.tanmay.lumo.util.ImageTransformationProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationDetailsSheet(
    user: User,
    messages: List<Message>,
    isOnline: Boolean,
    onImageClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val sharedImages = remember(messages) {
        messages.filter { !it.image.isNullOrBlank() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF121318),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = Color(0xFF71717A)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Conversation details",
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFFF5F5F7)
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "Profile and shared media",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFA1A1AA)
            )

            Spacer(modifier = Modifier.height(24.dp))

            val profilePicUrl = user.profilePic
            UserAvatar(
                profilePicUrl = profilePicUrl,
                fullName = user.fullName,
                size = 80.dp,
                textStyle = MaterialTheme.typography.headlineMedium,
                modifier = if (!profilePicUrl.isNullOrBlank()) {
                    Modifier.clickable {
                        onImageClick(profilePicUrl)
                    }
                } else {
                    Modifier
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = user.fullName,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFF5F5F7)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                shape = CircleShape,
                color = if (isOnline) {
                    Color(0x204ADE80)
                } else {
                    Color(0x1AFFFFFF)
                }
            ) {
                Text(
                    text = if (isOnline) "● Online" else "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnline) {
                        Color(0xFF4ADE80)
                    } else {
                        Color(0xFF71717A)
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (!user.bio.isNullOrBlank()) user.bio else "No bio provided",
                style = MaterialTheme.typography.bodyMedium,
                color = if (!user.bio.isNullOrBlank()) Color(0xFFA1A1AA) else Color(0xFF71717A),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider(color = Color(0x14FFFFFF))

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = "Shared media (${sharedImages.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFF5F5F7)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (sharedImages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No shared media",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA1A1AA)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = sharedImages,
                        key = { message -> message._id }
                    ) { message ->
                        val transformedImageUrl = remember(message.image) {
                            CloudinaryImageUrl.getTransformedUrl(
                                message.image,
                                ImageTransformationProfile.GRID_THUMBNAIL
                            )
                        }
                        AsyncImage(
                            model = transformedImageUrl,
                            contentDescription = "Shared media item",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    message.image?.let { url ->
                                        onImageClick(url)
                                    }
                                },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}
