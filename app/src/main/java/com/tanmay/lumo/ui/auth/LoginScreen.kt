package com.tanmay.lumo.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmay.lumo.ui.common.LumoButton
import com.tanmay.lumo.ui.common.LumoGlassCard
import com.tanmay.lumo.ui.common.LumoTextField
import com.tanmay.lumo.util.NetworkObserver

private val LumoMarkIcon: ImageVector
    get() = ImageVector.Builder(
        name = "LumoMark",
        defaultWidth = 512.dp,
        defaultHeight = 512.dp,
        viewportWidth = 512f,
        viewportHeight = 512f
    ).apply {
        path(
            fill = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF38BDF8),
                    Color(0xFF6366F1),
                    Color(0xFF8B5CF6),
                    Color(0xFFEC4899)
                )
            )
        ) {
            moveTo(156f, 76f)
            curveTo(117f, 109f, 96f, 159f, 96f, 216f)
            verticalLineTo(322f)
            curveTo(96f, 378f, 141f, 424f, 198f, 424f)
            horizontalLineTo(312f)
            curveTo(335f, 424f, 356f, 416f, 372f, 402f)
            lineTo(405f, 430f)
            curveTo(415f, 438f, 430f, 431f, 430f, 418f)
            verticalLineTo(355f)
            curveTo(430f, 328f, 408f, 306f, 381f, 306f)
            horizontalLineTo(212f)
            curveTo(191f, 306f, 174f, 289f, 174f, 268f)
            verticalLineTo(174f)
            curveTo(174f, 144f, 186f, 117f, 207f, 98f)
            lineTo(226f, 81f)
            curveTo(238f, 70f, 230f, 50f, 214f, 51f)
            curveTo(193f, 52f, 173f, 61f, 156f, 76f)
            close()
        }
        path(
            fill = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF60A5FA),
                    Color(0xFF7C3AED),
                    Color(0xFFD946EF)
                )
            )
        ) {
            moveTo(174f, 174f)
            curveTo(174f, 144f, 186f, 117f, 207f, 98f)
            lineTo(242f, 66f)
            curveTo(257f, 52f, 282f, 63f, 282f, 83f)
            verticalLineTo(139f)
            curveTo(282f, 157f, 273f, 174f, 258f, 184f)
            lineTo(206f, 219f)
            curveTo(187f, 232f, 174f, 253f, 174f, 276f)
            verticalLineTo(174f)
            close()
        }
        path(fill = SolidColor(Color(0xFFD946EF))) {
            moveTo(264f, 259f)
            curveTo(264f, 266.73f, 257.73f, 273f, 250f, 273f)
            curveTo(242.27f, 273f, 236f, 266.73f, 236f, 259f)
            curveTo(236f, 251.27f, 242.27f, 245f, 250f, 245f)
            curveTo(257.73f, 245f, 264f, 251.27f, 264f, 259f)
            close()
        }
        path(fill = SolidColor(Color(0xFF7C3AED))) {
            moveTo(314f, 259f)
            curveTo(314f, 266.73f, 307.73f, 273f, 300f, 273f)
            curveTo(292.27f, 273f, 286f, 266.73f, 286f, 259f)
            curveTo(286f, 251.27f, 292.27f, 245f, 300f, 245f)
            curveTo(307.73f, 245f, 314f, 251.27f, 314f, 259f)
            close()
        }
        path(fill = SolidColor(Color(0xFF38BDF8))) {
            moveTo(364f, 259f)
            curveTo(364f, 266.73f, 357.73f, 273f, 350f, 273f)
            curveTo(342.27f, 273f, 336f, 266.73f, 336f, 259f)
            curveTo(336f, 251.27f, 342.27f, 245f, 350f, 245f)
            curveTo(357.73f, 245f, 364f, 251.27f, 364f, 259f)
            close()
        }
    }.build()

private val MailIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Mail",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 4f)
            horizontalLineTo(4f)
            curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
            lineTo(2f, 18f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(16f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(6f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            close()
            moveTo(20f, 8f)
            lineToRelative(-8f, 5f)
            lineToRelative(-8f, -5f)
            verticalLineTo(6f)
            lineToRelative(8f, 5f)
            lineToRelative(8f, -5f)
            verticalLineTo(8f)
            close()
        }
    }.build()

private val LockIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Lock",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(18f, 8f)
            horizontalLineToRelative(-1f)
            verticalLineTo(6f)
            curveToRelative(0f, -2.76f, -2.24f, -5f, -5f, -5f)
            curveToRelative(-2.76f, 0f, -5f, 2.24f, -5f, 5f)
            verticalLineToRelative(2f)
            horizontalLineTo(6f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            verticalLineToRelative(10f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(12f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(10f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            close()
            moveTo(12f, 17f)
            curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f)
            curveToRelative(0f, -1.1f, 0.9f, -2f, 2f, -2f)
            curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
            curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f)
            close()
            moveTo(15.1f, 8f)
            horizontalLineTo(8.9f)
            verticalLineTo(6f)
            curveToRelative(0f, -1.71f, 1.39f, -3.1f, 3.1f, -3.1f)
            curveToRelative(1.71f, 0f, 3.1f, 1.39f, 3.1f, 3.1f)
            verticalLineTo(8f)
            close()
        }
    }.build()

private val ArrowRightIcon: ImageVector
    get() = ImageVector.Builder(
        name = "ArrowRight",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 4f)
            lineToRelative(-1.41f, 1.41f)
            lineTo(16.17f, 11f)
            horizontalLineTo(4f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(12.17f)
            lineToRelative(-5.58f, 5.59f)
            lineTo(12f, 20f)
            lineToRelative(8f, -8f)
            close()
        }
    }.build()

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onSignupClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Lumo Logo Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    imageVector = LumoMarkIcon,
                    contentDescription = "Lumo Logo",
                    modifier = Modifier.size(36.dp)
                )

                Text(
                    text = "Lumo",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Main Glass Card
            LumoGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 28.dp
            ) {
                Text(
                    text = "Welcome back",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Sign in to continue to your conversations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Email Field
                LumoTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email",
                    placeholder = "you@example.com",
                    leadingIcon = MailIcon,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Password Field
                LumoTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    placeholder = "Minimum 6 characters",
                    leadingIcon = LockIcon,
                    isPassword = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                if (uiState is AuthUiState.Error) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = (uiState as AuthUiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Sign In Button
                val canSubmit = email.isNotBlank() && password.isNotBlank()

                LumoButton(
                    text = "Sign in",
                    onClick = {
                        val networkObserver = NetworkObserver.getInstance(context)
                        if (networkObserver.checkConnection()) {
                            viewModel.login(email = email, password = password)
                        }
                    },
                    enabled = canSubmit,
                    isLoading = uiState is AuthUiState.Loading,
                    trailingIcon = ArrowRightIcon
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Toggle Link to Signup
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New to Lumo? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Create an account",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { onSignupClick() }
                    )
                }
            }
        }
    }
}
