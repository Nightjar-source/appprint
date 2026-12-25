package com.appprint.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.appprint.studio.ui.strings.Str
import com.appprint.studio.ui.theme.StudioShapes

/**
 * Unified confirmation dialog built on [HtmlDialog] — shares the exact same fluid shared-origin
 * morph as every other popup, with 10% transparent glass and AA-safe ink.
 */
@Composable
fun AppConfirmDialog(
    icon: ImageVector,
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    cancelLabel: String = Str.cancel,
    onCancel: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    anchorInRoot: Rect? = null,
) {
    val scheme = MaterialTheme.colorScheme
    HtmlDialog(maxWidth = 384.dp, onDismiss = onDismiss, anchorInRoot = anchorInRoot) { dismiss ->
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(scheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.onSecondaryContainer,
                modifier = Modifier.size(26.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            ExpressiveIconButton(
                onClick = dismiss,
                contentDescription = Str.close,
                size = 40.dp,
                containerColor = scheme.surfaceContainerHighest,
                contentColor = scheme.onSurface,
                borderColor = scheme.outlineVariant.copy(alpha = 0.85f),
                modifier = Modifier.zIndex(1f),
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onPrimary,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Text(primaryLabel, fontWeight = FontWeight.ExtraBold)
            }
            if (secondaryLabel != null && onSecondary != null) {
                TextButton(onClick = onSecondary) {
                    Text(secondaryLabel, color = scheme.onSurfaceVariant)
                }
            }
            if (onCancel != null) {
                TextButton(onClick = onCancel) {
                    Text(cancelLabel, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}
