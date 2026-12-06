package com.tanmay.lumo.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanmay.lumo.ui.theme.LumoSuccess
import com.tanmay.lumo.ui.theme.LumoSuccessBg
import com.tanmay.lumo.ui.theme.LumoTextMuted

@Composable
fun OnlineStatusBadge(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    asPill: Boolean = false,
    dotSize: Dp = 8.dp
) {
    val statusColor = if (isOnline) LumoSuccess else LumoTextMuted
    val statusText = if (isOnline) "Online" else "Offline"

    if (asPill) {
        val pillBg = if (isOnline) LumoSuccessBg else Color(0x1AFFFFFF)

        Surface(
            modifier = modifier.semantics(mergeDescendants = true) {
                contentDescription = statusText
            },
            shape = CircleShape,
            color = pillBg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(6.dp),
                    shape = CircleShape,
                    color = statusColor
                ) {}
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
        }
    } else {
        Row(
            modifier = modifier.semantics(mergeDescendants = true) {
                contentDescription = statusText
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                modifier = Modifier.size(dotSize),
                shape = CircleShape,
                color = statusColor
            ) {}

            if (showLabel) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
            }
        }
    }
}
