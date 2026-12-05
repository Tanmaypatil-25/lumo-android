package com.tanmay.lumo.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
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

private val EyeIcon: ImageVector
    get() = ImageVector.Builder(
        name = "Eye",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 4.5f)
            curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
            curveToRelative(1.73f, 4.39f, 6f, 7.5f, 11f, 7.5f)
            curveToRelative(5f, 0f, 9.27f, -3.11f, 11f, -7.5f)
            curveToRelative(-1.73f, -4.39f, -6f, -7.5f, -11f, -7.5f)
            close()
            moveTo(12f, 17f)
            curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
            curveToRelative(0f, -2.76f, 2.24f, -5f, 5f, -5f)
            curveToRelative(2.76f, 0f, 5f, 2.24f, 5f, 5f)
            curveToRelative(0f, 2.76f, -2.24f, 5f, -5f, 5f)
            close()
            moveTo(12f, 9f)
            curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f)
            curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
            curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f)
            curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f)
            close()
        }
    }.build()

private val EyeOffIcon: ImageVector
    get() = ImageVector.Builder(
        name = "EyeOff",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 7f)
            curveToRelative(2.76f, 0f, 5f, 2.24f, 5f, 5f)
            curveToRelative(0f, 0.65f, -0.13f, 1.26f, -0.36f, 1.83f)
            lineToRelative(2.92f, 2.92f)
            curveToRelative(1.51f, -1.26f, 2.7f, -2.89f, 3.44f, -4.75f)
            curveToRelative(-1.73f, -4.39f, -6f, -7.5f, -11f, -7.5f)
            curveToRelative(-1.4f, 0f, -2.74f, 0.25f, -3.98f, 0.7f)
            lineToRelative(2.16f, 2.16f)
            curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f)
            close()
            moveTo(2f, 4.27f)
            lineToRelative(2.28f, 2.28f)
            lineToRelative(0.46f, 0.46f)
            curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f)
            curveToRelative(1.73f, 4.39f, 6f, 7.5f, 11f, 7.5f)
            curveToRelative(1.55f, 0f, 3.03f, -0.3f, 4.38f, -0.84f)
            lineToRelative(0.42f, 0.42f)
            lineTo(19.73f, 22f)
            lineTo(21f, 20.73f)
            lineTo(3.27f, 3f)
            lineTo(2f, 4.27f)
            close()
            moveTo(7.53f, 9.8f)
            lineToRelative(1.55f, 1.55f)
            curveToRelative(-0.05f, 0.21f, -0.08f, 0.43f, -0.08f, 0.65f)
            curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
            curveToRelative(0.22f, 0f, 0.44f, -0.03f, 0.65f, -0.08f)
            lineToRelative(1.55f, 1.55f)
            curveTo(13.43f, 16.83f, 12.73f, 17f, 12f, 17f)
            curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
            curveToRelative(0f, -0.73f, 0.17f, -1.43f, 0.53f, -2.2f)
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
fun SignupScreen(
    viewModel: AuthViewModel,
    onLoginClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isTermsAccepted by remember { mutableStateOf(true) }
    var step by remember { mutableIntStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0F))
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
                    color = Color(0xFFF5F5F7)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Main Glass Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF121318)
                ),
                border = BorderStroke(1.dp, Color(0x14FFFFFF))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp)
                ) {
                    Text(
                        text = "Create your account",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFF5F5F7)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Join Lumo and start your conversations.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = Color(0xFFA1A1AA)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Stepper Indicator Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (step >= 1) Color(0xFF8B5CF6) else Color(0x14FFFFFF))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "ACCOUNT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (step >= 1) Color(0xFFF5F5F7) else Color(0xFF71717A)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (step >= 2) Color(0xFF8B5CF6) else Color(0x14FFFFFF))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "PROFILE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (step >= 2) Color(0xFFF5F5F7) else Color(0xFF71717A)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (step == 1) {
                        // STEP 1: Account Info
                        Text(
                            text = "Full name",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x0CFFFFFF),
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
                                    value = fullName,
                                    onValueChange = { fullName = it },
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
                                            if (fullName.isEmpty()) {
                                                Text(
                                                    text = "Enter your full name",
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

                        Text(
                            text = "Email",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x0CFFFFFF),
                            border = BorderStroke(1.dp, Color(0x14FFFFFF))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = MailIcon,
                                    contentDescription = null,
                                    tint = Color(0xFF71717A),
                                    modifier = Modifier.size(18.dp)
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                BasicTextField(
                                    value = email,
                                    onValueChange = { email = it },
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
                                            if (email.isEmpty()) {
                                                Text(
                                                    text = "you@example.com",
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

                        Text(
                            text = "Password",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x0CFFFFFF),
                            border = BorderStroke(1.dp, Color(0x14FFFFFF))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = LockIcon,
                                    contentDescription = null,
                                    tint = Color(0xFF71717A),
                                    modifier = Modifier.size(18.dp)
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                BasicTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    singleLine = true,
                                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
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
                                            if (password.isEmpty()) {
                                                Text(
                                                    text = "Minimum 6 characters",
                                                    color = Color(0xFF71717A),
                                                    fontSize = 15.sp
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )

                                IconButton(
                                    onClick = { isPasswordVisible = !isPasswordVisible },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) EyeOffIcon else EyeIcon,
                                        contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                                        tint = Color(0xFF71717A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isTermsAccepted = !isTermsAccepted }
                        ) {
                            Checkbox(
                                checked = isTermsAccepted,
                                onCheckedChange = { isTermsAccepted = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF8B5CF6),
                                    uncheckedColor = Color(0xFF71717A)
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "I agree to the Terms of Use and Privacy Policy.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = Color(0xFFA1A1AA)
                            )
                        }

                    } else {
                        // STEP 2: Profile Bio Optional
                        Text(
                            text = "Bio (Optional)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x0CFFFFFF),
                            border = BorderStroke(1.dp, Color(0x14FFFFFF))
                        ) {
                            BasicTextField(
                                value = bio,
                                onValueChange = { bio = it },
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
                                        if (bio.isEmpty()) {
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
                    }

                    if (uiState is AuthUiState.Error) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = (uiState as AuthUiState.Error).message,
                            color = Color(0xFFF87171),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Next / Submit Button
                    val canContinueStep1 = fullName.isNotBlank() && email.isNotBlank() && password.length >= 6 && isTermsAccepted

                    if (step == 1) {
                        Button(
                            onClick = { step = 2 },
                            enabled = canContinueStep1,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                disabledContainerColor = Color(0x0CFFFFFF)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(
                                    brush = if (canContinueStep1) {
                                        Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
                                    } else {
                                        Brush.linearGradient(listOf(Color(0x0CFFFFFF), Color(0x0CFFFFFF)))
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Continue",
                                    color = if (canContinueStep1) Color.White else Color(0xFF52525B),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                                )
                                Icon(
                                    imageVector = ArrowRightIcon,
                                    contentDescription = null,
                                    tint = if (canContinueStep1) Color.White else Color(0xFF52525B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { step = 1 },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0x0CFFFFFF),
                                    contentColor = Color(0xFFF5F5F7)
                                ),
                                border = BorderStroke(1.dp, Color(0x14FFFFFF)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Back", color = Color(0xFFF5F5F7))
                            }

                            Button(
                                onClick = {
                                    val networkObserver = NetworkObserver.getInstance(context)
                                    if (networkObserver.checkConnection()) {
                                        viewModel.signup(
                                            fullName = fullName,
                                            email = email,
                                            password = password,
                                            bio = bio
                                        )
                                    }
                                },
                                enabled = uiState !is AuthUiState.Loading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    disabledContainerColor = Color(0x0CFFFFFF)
                                ),
                                modifier = Modifier
                                    .weight(2f)
                                    .height(48.dp)
                                    .background(
                                        brush = if (uiState !is AuthUiState.Loading) {
                                            Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
                                        } else {
                                            Brush.linearGradient(listOf(Color(0x0CFFFFFF), Color(0x0CFFFFFF)))
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                if (uiState is AuthUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Create account",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                                        )
                                        Icon(
                                            imageVector = ArrowRightIcon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Toggle Link to Sign in
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Already have an account? ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFA1A1AA)
                        )
                        Text(
                            text = "Sign in",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFF5F5F7),
                            modifier = Modifier.clickable { onLoginClick() }
                        )
                    }
                }
            }
        }
    }
}
