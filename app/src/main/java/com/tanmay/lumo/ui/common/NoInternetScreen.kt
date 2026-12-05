package com.tanmay.lumo.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val WifiOffIcon: ImageVector
    get() = ImageVector.Builder(
        name = "WifiOff",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(23.64f, 7f)
            curveToRelative(-0.45f, -0.34f, -4.93f, -4f, -11.64f, -4f)
            curveToRelative(-1.5f, 0f, -2.89f, 0.19f, -4.15f, 0.48f)
            lineToRelative(1.92f, 1.92f)
            curveTo(10.68f, 5.14f, 11.69f, 5f, 12f, 5f)
            curveToRelative(5.22f, 0f, 8.87f, 2.73f, 9.47f, 3.21f)
            lineTo(12f, 20f)
            lineToRelative(-2.07f, -2.59f)
            lineToRelative(1.43f, 1.43f)
            lineTo(12f, 20f)
            close()
            moveTo(2.81f, 2.81f)
            lineTo(1.39f, 4.22f)
            lineToRelative(2.13f, 2.13f)
            curveTo(2.16f, 7.21f, 0.82f, 8.24f, 0.36f, 8.6f)
            lineToRelative(10.23f, 12.79f)
            curveToRelative(0.39f, 0.49f, 1.02f, 0.79f, 1.68f, 0.79f)
            curveToRelative(0.48f, 0f, 0.94f, -0.16f, 1.31f, -0.46f)
            lineToRelative(2.82f, -2.82f)
            lineToRelative(3.38f, 3.38f)
            lineToRelative(1.41f, -1.41f)
            lineTo(2.81f, 2.81f)
            close()
        }
    }.build()

@Composable
fun NoInternetScreen(
    onRetry: () -> Boolean
) {
    var isChecking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0F))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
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
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // WifiOff Icon Badge
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        color = Color(0x248B5CF6),
                        border = BorderStroke(1.dp, Color(0x3B8B5CF6))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = WifiOffIcon,
                                contentDescription = "No internet",
                                tint = Color(0xFFC4B5FD),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "No Internet Connection",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFF5F5F7),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "You are currently offline. Please check your Wi-Fi or cellular network settings and try again.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = Color(0xFFA1A1AA),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    Button(
                        onClick = {
                            if (!isChecking) {
                                isChecking = true
                                scope.launch {
                                    delay(600)
                                    onRetry()
                                    isChecking = false
                                }
                            }
                        },
                        enabled = !isChecking,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color(0x0CFFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(
                                brush = if (!isChecking) {
                                    Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
                                } else {
                                    Brush.linearGradient(listOf(Color(0x0CFFFFFF), Color(0x0CFFFFFF)))
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = "Try Again",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}
