package com.tanmay.lumo.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.tanmay.lumo.util.CloudinaryImageUrl
import com.tanmay.lumo.util.ImageTransformationProfile

@Composable
fun UserAvatar(
    profilePicUrl: String?,
    fullName: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium
) {
    val initial = fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    val profile = if (size > 48.dp) {
        ImageTransformationProfile.AVATAR_LARGE
    } else {
        ImageTransformationProfile.AVATAR_SMALL
    }

    val transformedUrl = remember(profilePicUrl, profile) {
        CloudinaryImageUrl.getTransformedUrl(profilePicUrl, profile)
    }

    if (!transformedUrl.isNullOrBlank()) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            var isSuccess by remember(transformedUrl) { mutableStateOf(false) }

            if (!isSuccess) {
                FallbackAvatar(
                    initial = initial,
                    size = size,
                    textStyle = textStyle
                )
            }

            AsyncImage(
                model = transformedUrl,
                contentDescription = "Avatar for $fullName",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onState = { state ->
                    isSuccess = state is AsyncImagePainter.State.Success
                }
            )
        }
    } else {
        FallbackAvatar(
            initial = initial,
            size = size,
            textStyle = textStyle,
            modifier = modifier
        )
    }
}

@Composable
private fun FallbackAvatar(
    initial: String,
    size: Dp,
    textStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initial,
                style = textStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
