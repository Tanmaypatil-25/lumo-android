package com.tanmay.lumo.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmay.lumo.ui.theme.LumoBorder
import com.tanmay.lumo.ui.theme.LumoBorderStrong
import com.tanmay.lumo.ui.theme.LumoDanger
import com.tanmay.lumo.ui.theme.LumoPrimary
import com.tanmay.lumo.ui.theme.LumoShapes
import com.tanmay.lumo.ui.theme.LumoSurfaceGlass
import com.tanmay.lumo.ui.theme.LumoTextMuted
import com.tanmay.lumo.ui.theme.LumoTextPrimary
import com.tanmay.lumo.ui.theme.LumoTextSecondary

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

@Composable
fun LumoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    label: String? = null,
    placeholder: String? = null,
    errorText: String? = null,
    helperText: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    trailingIconContentDescription: String? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minHeight: Dp = if (singleLine) 48.dp else 90.dp,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    shape: Shape = LumoShapes.medium,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    var isPasswordVisible by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val effectiveVisualTransformation = when {
        isPassword -> if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation()
        else -> visualTransformation
    }

    val currentBorderColor = when {
        errorText != null -> LumoDanger
        isFocused -> LumoBorderStrong
        else -> LumoBorder
    }

    Column(modifier = modifier) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = LumoTextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = LumoSurfaceGlass,
            border = BorderStroke(1.dp, currentBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight)
                    .padding(
                        horizontal = 12.dp,
                        vertical = if (singleLine) 4.dp else 12.dp
                    ),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = LumoTextMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .align(if (singleLine) Alignment.CenterVertically else Alignment.Top)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = if (singleLine) 12.dp else 0.dp)
                        .semantics {
                            if (!errorText.isNullOrBlank()) {
                                error(errorText)
                            }
                        },
                    enabled = enabled,
                    readOnly = readOnly,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = LumoTextPrimary,
                        fontSize = 15.sp,
                        lineHeight = if (singleLine) 22.sp else 20.sp
                    ),
                    cursorBrush = SolidColor(LumoPrimary),
                    visualTransformation = effectiveVisualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    interactionSource = interactionSource,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                            if (value.isEmpty() && !placeholder.isNullOrBlank()) {
                                Text(
                                    text = placeholder,
                                    color = LumoTextMuted,
                                    fontSize = 15.sp,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp,
                                        lineHeight = if (singleLine) 22.sp else 20.sp
                                    )
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                if (isPassword) {
                    IconButton(
                        onClick = { isPasswordVisible = !isPasswordVisible },
                        modifier = Modifier
                            .align(if (singleLine) Alignment.CenterVertically else Alignment.Top)
                    ) {
                        Icon(
                            imageVector = if (isPasswordVisible) EyeOffIcon else EyeIcon,
                            contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                            tint = LumoTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (trailingIcon != null) {
                    if (onTrailingIconClick != null) {
                        IconButton(
                            onClick = onTrailingIconClick,
                            modifier = Modifier
                                .align(if (singleLine) Alignment.CenterVertically else Alignment.Top)
                        ) {
                            Icon(
                                imageVector = trailingIcon,
                                contentDescription = trailingIconContentDescription,
                                tint = LumoTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = trailingIconContentDescription,
                            tint = LumoTextMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .align(if (singleLine) Alignment.CenterVertically else Alignment.Top)
                        )
                    }
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorText,
                color = LumoDanger,
                style = MaterialTheme.typography.bodySmall
            )
        } else if (!helperText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = helperText,
                color = LumoTextMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
