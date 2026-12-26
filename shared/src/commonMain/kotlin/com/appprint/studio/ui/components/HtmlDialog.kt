package com.appprint.studio.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.appprint.studio.ui.theme.Motion
import com.appprint.studio.ui.theme.PanelBodyAlpha
import com.appprint.studio.ui.theme.StudioShapes
import kotlinx.coroutines.launch

/**
 * ONE shared-origin modal for every popup in the app (quick actions, delete/clear confirmations,
 * share, import, swap). Fluid Motion contract:
 *
 *  - the glass card is revealed through a rounded clip that grows from the exact bounds of the
 *    triggering button/card ([anchorInRoot]) to the dialog's full bounds, with its corner radius
 *    morphing from a capsule to the dialog radius; on dismiss the same clip reverses to the
 *    trigger. Content stays at its final layout size, so text never squishes or jumps;
 *  - progress lives in an `Animatable` read only inside draw-phase lambdas — zero per-frame
 *    recomposition, velocity-preserving interruption, and no origin recalculation mid-flight;
 *  - height adapts to the actual window, so on small screens the dialog stays on screen and only
 *    scrolls internally when the content genuinely cannot fit;
 *  - body keeps 10% transparency ([PanelBodyAlpha]) while all ink stays fully opaque.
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
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    var dialogBounds by remember { mutableStateOf<Rect?>(null) }
    // Persist the press-origin anchor so dismiss reverses to the SAME point even if the
    // caller clears anchor state while the close animation is running.
    var anchor by remember { mutableStateOf(anchorInRoot) }
    if (anchorInRoot != null) anchor = anchorInRoot
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val maxDialogH = with(density) {
        (windowInfo.containerSize.height - 48.dp.roundToPx()).coerceAtLeast(160).toDp()
    }
    val scroll = rememberScrollState()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    fun dismiss() {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(0f, spatialSpec)
            onDismiss()
        }
    }
    // Start only after the first layout measurement so the origin never shifts mid-animation.
    LaunchedEffect(dialogBounds != null) {
        if (dialogBounds != null && !closing) {
            progress.animateTo(1f, spatialSpec)
        }
    }
    // Trigger rect expressed in the dialog's own coordinates (persisted anchor).
    val startRect = remember(anchor, dialogBounds) {
        val d = dialogBounds
        val a = anchor
        if (d == null || d.width <= 0f || d.height <= 0f || a == null || a.width <= 0f || a.height <= 0f) {
            null
        } else {
            Rect(
                (a.left - d.left),
                (a.top - d.top),
                (a.right - d.left),
                (a.bottom - d.top),
            )
        }
    }
    val scrim = remember { MutableInteractionSource() }
    val dialog = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Dialogue content must clear cutouts, status bar and system buttons.
            .safeDrawingPadding()
            .drawBehind {
                drawRect(Color.Black.copy(alpha = 0.45f * progress.value.coerceIn(0f, 1f)))
            }
            .clickable(interactionSource = scrim, indication = null, onClick = ::dismiss)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .onGloballyPositioned { dialogBounds = it.boundsInRoot() }
                // TRUE shared-origin spatial morph: at p=0 the dialog sits exactly on the
                // trigger's rect (scale = trigger/dialog, offset = trigger.topLeft - dialog.topLeft);
                // at p=1 it is full size at its resting place. Dismiss reverses the SAME path
                // back to the button/card — never collapsing at the centre of the screen.
                // Read progress in the draw-phase graphicsLayer lambda (zero recomposition/frame).
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    val r = startRect
                    if (r != null) {
                        val w = size.width.coerceAtLeast(1f)
                        val h = size.height.coerceAtLeast(1f)
                        val startScaleX = (r.width / w).coerceIn(0.08f, 1f)
                        val startScaleY = (r.height / h).coerceIn(0.08f, 1f)
                        scaleX = startScaleX + (1f - startScaleX) * p
                        scaleY = startScaleY + (1f - startScaleY) * p
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = r.left * (1f - p)
                        translationY = r.top * (1f - p)
                    } else {
                        // No measured anchor: soft center bloom (never a wrong-corner jump).
                        val s = 0.92f + 0.08f * p
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    alpha = (0.35f + 0.65f * p).coerceIn(0f, 1f)
                }
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = maxDialogH)
                .clip(StudioShapes.dialog)
                .background(scheme.surfaceContainerHigh.copy(alpha = PanelBodyAlpha))
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.80f), StudioShapes.dialog)
                .clickable(interactionSource = dialog, indication = null) { /* eat taps */ },
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(scroll)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content(::dismiss)
            }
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
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
        )
        // M3 Expressive close — ONE draw pass for fill + hairline, clamped radius, tonal body
        // above the dialog surface so it always reads as sitting ON the dialog.
        ExpressiveIconButton(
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
