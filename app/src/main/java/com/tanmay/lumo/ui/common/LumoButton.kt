package com.tanmay.lumo.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmay.lumo.ui.theme.LumoBorder
import com.tanmay.lumo.ui.theme.LumoPrimaryGradient
import com.tanmay.lumo.ui.theme.LumoSurfaceGlass
import com.tanmay.lumo.ui.theme.LumoTextMuted
import com.tanmay.lumo.ui.theme.LumoTextPrimary

enum class LumoButtonStyle {
    Primary,
    Secondary
}

@Composable
fun LumoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    style: LumoButtonStyle = LumoButtonStyle.Primary,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    shape: Shape = RoundedCornerShape(14.dp),
    height: Dp = 48.dp,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    val isClickable = enabled && !isLoading

    val buttonSemantics = Modifier.semantics {
        if (isLoading) {
            contentDescription = text
            stateDescription = "Loading"
        }
    }

    when (style) {
        LumoButtonStyle.Primary -> {
            Button(
                onClick = onClick,
                enabled = isClickable,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = LumoSurfaceGlass,
                    contentColor = Color.White,
                    disabledContentColor = LumoTextMuted
                ),
                modifier = modifier
                    .then(buttonSemantics)
                    .height(height)
                    .background(
                        brush = if (isClickable) {
                            Brush.linearGradient(LumoPrimaryGradient)
                        } else {
                            Brush.linearGradient(listOf(LumoSurfaceGlass, LumoSurfaceGlass))
                        },
                        shape = shape
                    )
            ) {
                ButtonContent(
                    text = text,
                    isLoading = isLoading,
                    isClickable = isClickable,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon
                )
            }
        }
        LumoButtonStyle.Secondary -> {
            Button(
                onClick = onClick,
                enabled = isClickable,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumoSurfaceGlass,
                    contentColor = LumoTextPrimary,
                    disabledContainerColor = LumoSurfaceGlass,
                    disabledContentColor = LumoTextMuted
                ),
                border = BorderStroke(1.dp, LumoBorder),
                modifier = modifier
                    .then(buttonSemantics)
                    .height(height)
            ) {
                ButtonContent(
                    text = text,
                    isLoading = isLoading,
                    isClickable = isClickable,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon
                )
            }
        }
    }
}

@Composable
private fun RowScope.ButtonContent(
    text: String,
    isLoading: Boolean,
    isClickable: Boolean,
    leadingIcon: ImageVector?,
    trailingIcon: ImageVector?
) {
    if (isLoading) {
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
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (isClickable) Color.White else LumoTextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                color = if (isClickable) Color.White else LumoTextMuted,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = if (isClickable) Color.White else LumoTextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
