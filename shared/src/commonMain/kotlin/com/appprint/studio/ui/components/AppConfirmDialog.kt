package com.appprint.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.appprint.studio.ui.strings.Str
import com.appprint.studio.ui.theme.StudioShapes

/**
 * Unified confirmation dialog — icon in a tonal circle, title, body,
 * one primary action + optional secondary action, and a plain cancel.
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
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioShapes.dialog,
        containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.95f),
        tonalElevation = 0.dp,
        icon = {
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
        },
        title = {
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
                // M3 Expressive close: liquid circle → rounded square (near-sharp corners)
                // with a real ripple. Container is `surfaceContainerHighest` (a HIGHER step
                // than the dialog's `surfaceContainerHigh`) + `zIndex`, so the button reads as
                // sitting ON the dialog instead of «تحت الخلفية».
                com.appprint.studio.ui.components.ExpressiveIconButton(
                    onClick = onDismiss,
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
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onPrimary,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(primaryLabel, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            Row {
                if (secondaryLabel != null && onSecondary != null) {
                    TextButton(onClick = onSecondary, shapes = ButtonDefaults.shapes()) {
                        Text(secondaryLabel, color = scheme.onSurfaceVariant)
                    }
                }
                if (onCancel != null) {
                    TextButton(onClick = onCancel, shapes = ButtonDefaults.shapes()) {
                        Text(cancelLabel, color = scheme.onSurfaceVariant)
                    }
                }
            }
        },
    )
}
