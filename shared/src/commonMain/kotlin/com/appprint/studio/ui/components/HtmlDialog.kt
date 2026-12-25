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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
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
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val maxDialogH = with(density) {
        (windowInfo.containerSize.height - 48.dp.roundToPx()).coerceAtLeast(160).toDp()
    }
    val scroll = rememberScrollState()

    fun dismiss() {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(0f, Motion.default())
            onDismiss()
        }
    }
    // Start only after the first layout measurement so the origin never shifts mid-animation.
    LaunchedEffect(dialogBounds != null) {
        if (dialogBounds != null && !closing) {
            progress.animateTo(1f, Motion.silk())
        }
    }
    // Trigger rect expressed in the dialog's own coordinates.
    val startRect = remember(anchorInRoot, dialogBounds) {
        val d = dialogBounds
        val a = anchorInRoot
        if (d == null || d.width <= 0f || d.height <= 0f) {
            null
        } else if (a == null || a.width <= 0f || a.height <= 0f) {
            // No anchor: bloom upward from a capsule at the bottom centre.
            Rect(d.width / 2f - 28f, d.height - 28f, d.width / 2f + 28f, d.height)
        } else {
            Rect(
                (a.left - d.left).coerceIn(0f, d.width),
                (a.top - d.top).coerceIn(0f, d.height),
                (a.right - d.left).coerceIn(0f, d.width),
                (a.bottom - d.top).coerceIn(0f, d.height),
            )
        }
    }
    val scrim = remember { MutableInteractionSource() }
    val dialog = remember { MutableInteractionSource() }
    val finalRadiusPx = with(density) { 28.dp.toPx() }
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
                // True shared-origin reveal: clip *and* its rounded corners grow from the trigger.
                .drawWithContent {
                    val p = progress.value.coerceIn(0f, 1f)
                    val w = size.width
                    val h = size.height
                    val s = startRect ?: Rect(w / 2f - 28f, h - 28f, w / 2f + 28f, h)
                    val left = s.left + (0f - s.left) * p
                    val top = s.top + (0f - s.top) * p
                    val right = maxOf(s.right + (w - s.right) * p, left + 1f)
                    val bottom = maxOf(s.bottom + (h - s.bottom) * p, top + 1f)
                    val startRadius = minOf(s.width, s.height) / 2f
                    val radius = (startRadius + (finalRadiusPx - startRadius) * p)
                        .coerceIn(0f, minOf(right - left, bottom - top) / 2f)
                    clipPath(
                        Path().apply {
                            addRoundRect(RoundRect(left, top, right, bottom, radius, radius))
                        },
                    ) {
                        this@drawWithContent.drawContent()
                    }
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
