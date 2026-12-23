package com.appprint.studio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import com.appprint.studio.ui.theme.StudioShapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Centered modal dialog exactly like the design (`.m3-dialog`):
 * dimmed scrim, surface-high card with outlineVariant border, radius 24,
 * spring entrance (scale 0.86 → 1 + slide up). No bottom-sheet chrome.
 */
@Composable
fun HtmlDialog(
    maxWidth: Dp = 384.dp,
    onDismiss: () -> Unit,
    anchorInRoot: Rect? = null,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val progress = remember { Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    fun dismiss() {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 520f))
            onDismiss()
        }
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 420f))
    }
    val scrim = remember { MutableInteractionSource() }
    val dialog = remember { MutableInteractionSource() }
    var dialogBounds by remember { mutableStateOf<Rect?>(null) }
    val origin = remember(anchorInRoot, dialogBounds) {
        val d = dialogBounds
        val a = anchorInRoot
        if (d == null || a == null || d.width <= 0f || d.height <= 0f) {
            TransformOrigin(0.5f, 1f)
        } else {
            val x = ((a.center.x - d.left) / d.width).coerceIn(0f, 1f)
            val y = ((a.center.y - d.top) / d.height).coerceIn(0f, 1f)
            TransformOrigin(x, y)
        }
    }
    val startOffset = remember(anchorInRoot, dialogBounds) {
        val d = dialogBounds
        val a = anchorInRoot
        if (d == null || a == null) Offset.Zero else a.center - d.center
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Dialogue content must clear cutouts, status bar and system buttons.
            .safeDrawingPadding()
            .background(Color.Black.copy(alpha = 0.45f * progress.value))
            .clickable(interactionSource = scrim, indication = null, onClick = ::dismiss)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .onGloballyPositioned { dialogBounds = it.boundsInRoot() }
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = progress.value
                    val s = 0.86f + 0.14f * progress.value
                    transformOrigin = origin
                    scaleX = s
                    scaleY = s
                    translationX = startOffset.x * (1f - progress.value)
                    translationY = startOffset.y * (1f - progress.value)
                }
                .clip(StudioShapes.dialog)
                // 10% transparency so popups feel glassy, not solid slabs.
                .background(scheme.surfaceContainerHigh.copy(alpha = 0.90f))
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.80f), StudioShapes.dialog)
                .clickable(interactionSource = dialog, indication = null) { /* eat taps */ }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content(::dismiss)
        }
    }
}

/** M3 Expressive dialog header: clear title bar + prominent accessible close X. */
@Composable
fun HtmlDialogHeader(title: String, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            // NO `.clip(StudioShapes.largeIncreased)` here: that 20 dp row clip sat on top of
            // the header content and shaved the trailing 40 dp circle of the close button into
            // a wedge — the reported «زر X يظهر تحت الخلفية بشكل مثلث» in the add/save dialogs.
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
        )
        // M3 Expressive close — liquid shape morph + ripple, always with a tonal body that is
        // a HIGHER container step than the dialog surface (`surfaceContainerHigh`), so the
        // button reads as sitting ON the dialog, never «under» it. `zIndex` keeps it painted
        // above any sibling decoration.
        com.appprint.studio.ui.components.ExpressiveIconButton(
            onClick = onDismiss,
            contentDescription = "إغلاق",
            size = 40.dp,
            containerColor = scheme.surfaceContainerHighest,
            contentColor = scheme.onSurface,
            borderColor = scheme.outlineVariant.copy(alpha = 0.85f),
            modifier = Modifier.zIndex(1f),
        ) {
            Icon(
                Icons.Filled.Close,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = scheme.onSurface,
            )
        }
    }
}
